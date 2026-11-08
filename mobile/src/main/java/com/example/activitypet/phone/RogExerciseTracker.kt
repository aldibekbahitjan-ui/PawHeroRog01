package com.example.activitypet.phone

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.AspectRatio
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.Pose
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.PoseLandmark
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt

internal enum class RogExercise(val title: String, val icon: String, val timedHold: Boolean = false) {
    SQUATS("Приседания", "🦵"),
    PUSH_UPS("Отжимания", "💪"),
    PLANK("Планка", "⏱️", timedHold = true),
    CRUNCHES("Пресс", "🔥"),
    ARM_CURLS("Сгибания рук", "🏋️")
}

private enum class RogRepPhase { START, ACTIVE, TRANSITION, INVALID }
private enum class RogCameraLens { FRONT, BACK }

private data class RogPoseDetection(
    val phase: RogRepPhase = RogRepPhase.INVALID,
    val title: String = "Встаньте в кадр",
    val feedback: String = "Покажите нужные суставы полностью.",
    val confidence: Float = 0f,
    val valid: Boolean = false,
    val floorRequired: Boolean = false,
    val floorDetected: Boolean = false,
    val supportContactValid: Boolean = true,
    val floorConfidence: Float = 0f,
    val floorFeedback: String? = null
)

private data class RogPosePoint(
    val x: Float,
    val y: Float,
    val likelihood: Float
)

private data class RogFloorLine(
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val confidence: Float,
    val contactValid: Boolean
)

private data class RogPoseFrame(
    val points: Map<Int, RogPosePoint> = emptyMap(),
    val sourceWidth: Int = 1,
    val sourceHeight: Int = 1,
    val mirrored: Boolean = false,
    val floorLine: RogFloorLine? = null
)

private data class RogFloorEstimate(
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val confidence: Float,
    val contactValid: Boolean,
    val supportCount: Int
)

private data class SquatSide(
    val shoulder: PoseLandmark,
    val hip: PoseLandmark,
    val knee: PoseLandmark,
    val ankle: PoseLandmark,
    val score: Float
)

private data class PushUpSide(
    val shoulder: PoseLandmark,
    val elbow: PoseLandmark,
    val wrist: PoseLandmark,
    val hip: PoseLandmark?,
    val knee: PoseLandmark?,
    val ankle: PoseLandmark?,
    val score: Float
)

private data class CrunchSide(
    val shoulder: PoseLandmark,
    val hip: PoseLandmark,
    val knee: PoseLandmark,
    val ankle: PoseLandmark,
    val score: Float
)

/**
 * Локальный трекер испытаний PawHero Rog.
 * Логика фаз, адаптивный скелет и линия пола синхронизированы с трекером
 * основного приложения. Кадры камеры не сохраняются и не отправляются.
 */
@Composable
internal fun RogExerciseTracker(
    exercise: RogExercise,
    running: Boolean,
    onStart: () -> Unit,
    onRepDetected: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var lens by remember { mutableStateOf(RogCameraLens.FRONT) }
    var detection by remember(exercise) { mutableStateOf(RogPoseDetection()) }
    var poseFrame by remember(exercise, lens) { mutableStateOf(RogPoseFrame()) }
    var hasSeenStart by remember(exercise, running) { mutableStateOf(false) }
    var hasSeenActive by remember(exercise, running) { mutableStateOf(false) }
    var invalidFrames by remember(exercise, running) { mutableIntStateOf(0) }
    var lastCountAt by remember(exercise, running) { mutableLongStateOf(0L) }
    var plankHolding by remember(exercise, running) { mutableStateOf(false) }
    var plankValidFrames by remember(exercise, running) { mutableIntStateOf(0) }
    var plankInvalidFrames by remember(exercise, running) { mutableIntStateOf(0) }
    var lastStablePlankAt by remember(exercise, running) { mutableLongStateOf(0L) }
    // CameraX keeps the analyzer alive while the start/stop UI changes.  The
    // analyzer may therefore retain the callback created before `running`
    // became true.  Read the current value through rememberUpdatedState so a
    // stale camera callback can never keep the counter permanently disabled.
    val latestRunning = rememberUpdatedState(running)
    val latestStartCallback = rememberUpdatedState(onStart)
    val latestRepCallback = rememberUpdatedState(onRepDetected)
    var status by remember(exercise, running) {
        mutableStateOf(if (running) "Ищу исходную позицию" else exerciseSetupText(exercise))
    }

    fun resetCycle() {
        hasSeenStart = false
        hasSeenActive = false
        invalidFrames = 0
        lastCountAt = 0L
        plankHolding = false
        plankValidFrames = 0
        plankInvalidFrames = 0
        lastStablePlankAt = 0L
    }

    fun processDetection(next: RogPoseDetection) {
        detection = next

        // PawHero_1.01 GitHub tracker uses a deterministic phase cycle:
        // START -> ACTIVE -> START. A transition by itself can never add a rep.
        // Plank is a timed hold and keeps its dedicated validation path.
        if (exercise == RogExercise.PLANK) {
            val now = android.os.SystemClock.elapsedRealtime()
            val holdValid = next.valid && next.phase != RogRepPhase.INVALID && next.confidence >= 0.56f
            if (holdValid) {
                plankValidFrames += 1
                plankInvalidFrames = 0
                lastStablePlankAt = now
                if (plankValidFrames >= 2) plankHolding = true
                status = if (latestRunning.value && plankHolding) "Планка удерживается — таймер идёт" else "Поза распознана. Можно начинать."
            } else {
                plankValidFrames = 0
                plankInvalidFrames += 1
                val withinTrackingGrace = plankHolding && lastStablePlankAt > 0L && now - lastStablePlankAt <= 1_500L
                if (!withinTrackingGrace) plankHolding = false
                status = when {
                    latestRunning.value && withinTrackingGrace -> "Поза на мгновение потеряна — таймер сохранён"
                    next.floorRequired && !next.floorDetected -> "Покажите пол и точки опоры"
                    next.floorRequired && !next.supportContactValid -> "Пол найден — проверьте упор"
                    else -> next.feedback
                }
            }
            return
        }

        if (!latestRunning.value) {
            status = when {
                next.valid -> "Поза распознана. Можно начинать."
                else -> next.feedback
            }
            return
        }

        if (!next.valid) {
            invalidFrames += 1
            // Exact PawHero_1.01 behavior: tolerate a short landmark dropout,
            // but disarm the cycle after 10 consecutive invalid detections.
            if (invalidFrames >= 10) {
                hasSeenStart = false
                hasSeenActive = false
            }
            status = when {
                next.floorRequired && !next.floorDetected -> "Покажите пол и точки опоры"
                next.floorRequired && !next.supportContactValid -> "Пол найден — проверьте упор"
                else -> next.feedback
            }
            return
        }

        invalidFrames = 0
        val minimumConfidence = when (exercise) {
            RogExercise.SQUATS -> 0.58f
            RogExercise.CRUNCHES -> 0.56f
            RogExercise.PUSH_UPS, RogExercise.ARM_CURLS -> 0.72f
            RogExercise.PLANK -> 0.56f
        }
        if (next.confidence < minimumConfidence || next.phase == RogRepPhase.INVALID) {
            status = next.feedback
            return
        }

        when (next.phase) {
            RogRepPhase.START -> {
                val now = System.currentTimeMillis()
                if (hasSeenStart && hasSeenActive && now - lastCountAt > 1100L) {
                    latestRepCallback.value.invoke()
                    lastCountAt = now
                    hasSeenActive = false
                    status = "+1 повторение ✓"
                } else {
                    hasSeenStart = true
                    status = "Исходная позиция распознана"
                }
            }
            RogRepPhase.ACTIVE -> {
                if (hasSeenStart) {
                    hasSeenActive = true
                    status = "Контрольная точка распознана — вернитесь в исходную"
                } else {
                    status = "Сначала примите исходную позицию"
                }
            }
            RogRepPhase.TRANSITION -> {
                status = "Продолжайте движение плавно"
            }
            RogRepPhase.INVALID -> {
                status = next.feedback
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (granted) latestStartCallback.value.invoke()
    }

    LaunchedEffect(exercise, running) {
        if (!running) resetCycle()
    }


    LaunchedEffect(exercise, running, plankHolding) {
        if (exercise == RogExercise.PLANK && running && plankHolding) {
            // Первый зачтённый интервал появляется только после полной секунды
            // подтверждённого удержания.
            delay(1_000L)
            while (running && plankHolding) {
                latestRepCallback.value.invoke()
                delay(1_000L)
            }
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().weight(1f),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF090D16),
            border = BorderStroke(1.dp, if (detection.valid) Color(0xFF56D6A0) else Color(0xFF45506B))
        ) {
            Box(Modifier.fillMaxSize()) {
                if (hasPermission) {
                    key(exercise, lens) {
                        RogCameraPreview(
                            exercise = exercise,
                            lens = lens,
                            onDetection = ::processDetection,
                            onPoseFrame = { incoming -> poseFrame = smoothPoseFrame(poseFrame, incoming) },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    RogPoseGuideOverlay(
                        exercise = exercise,
                        detection = detection,
                        poseFrame = poseFrame,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        modifier = Modifier.align(Alignment.Center).padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("📷", fontSize = 36.sp)
                        Text(
                            "Камера нужна только для локального подсчёта повторений.",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            "Видео не сохраняется и не отправляется на сервер.",
                            color = Color(0xFFAAB4C8),
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        Text(
            status,
            color = if (detection.valid) Color(0xFF45B985) else Color(0xFFD48A32),
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            detection.feedback,
            color = Color(0xFF738092),
            fontSize = 9.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { lens = RogCameraLens.FRONT },
                enabled = lens != RogCameraLens.FRONT,
                modifier = Modifier.weight(1f)
            ) { Text("Фронтальная", fontSize = 10.sp) }
            OutlinedButton(
                onClick = { lens = RogCameraLens.BACK },
                enabled = lens != RogCameraLens.BACK,
                modifier = Modifier.weight(1f)
            ) { Text("Основная", fontSize = 10.sp) }
        }

        if (!running) {
            Button(
                onClick = {
                    resetCycle()
                    if (hasPermission) latestStartCallback.value.invoke()
                    else permissionLauncher.launch(Manifest.permission.CAMERA)
                },
                modifier = Modifier.fillMaxWidth().height(44.dp)
            ) {
                Text(
                    if (exercise == RogExercise.PLANK) "НАЧАТЬ УДЕРЖАНИЕ ПЛАНКИ" else "ЗАПУСТИТЬ ТРЕКЕР НА 90 СЕКУНД",
                    fontWeight = FontWeight.Black
                )
            }
        } else {
            OutlinedButton(
                onClick = onFinish,
                modifier = Modifier.fillMaxWidth().height(42.dp)
            ) {
                Text("Завершить раньше")
            }
        }

        Surface(
            color = Color(0xFF1B2435),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, Color(0xFF35415B))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(26.dp),
                    shape = CircleShape,
                    color = if (detection.valid) Color(0xFF1E5B48) else Color(0xFF4A3825)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(if (detection.valid) "✓" else "○", color = Color.White, fontWeight = FontWeight.Black)
                    }
                }
                Spacer(Modifier.size(8.dp))
                Column {
                    Text(
                        when {
                            exercise == RogExercise.PLANK && detection.floorRequired && !detection.floorDetected -> "Покажите линию пола"
                            exercise == RogExercise.PLANK && detection.floorRequired && !detection.supportContactValid -> "Проверьте точки опоры"
                            detection.valid -> "Тело распознано"
                            else -> "Настройте положение камеры"
                        },
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                    Text(
                        "Уверенность ${(detection.confidence.coerceIn(0f, 1f) * 100).toInt()}%",
                        color = Color(0xFF9DA8BD),
                        fontSize = 9.sp
                    )
                }
            }
        }
    }
}

private fun exerciseSetupText(exercise: RogExercise): String = when (exercise) {
    RogExercise.SQUATS -> "Поставьте телефон вертикально и покажите тело от плеч до стоп."
    RogExercise.PUSH_UPS -> "Поставьте телефон сбоку: покажите плечо, локоть, кисть, таз и опору стопами или коленями."
    RogExercise.PLANK -> "Поставьте телефон сбоку на уровне пола: покажите плечо, таз, колено и точки опоры локтями или кистями и стопами."
    RogExercise.CRUNCHES -> "Поставьте телефон сбоку на уровне пола и покажите корпус, таз и колени."
    RogExercise.ARM_CURLS -> "Встаньте к камере; плечо, локоть, кисть и корпус должны быть видны."
}

@androidx.annotation.OptIn(markerClass = [ExperimentalGetImage::class])
@SuppressLint("MissingPermission")
@Composable
private fun RogCameraPreview(
    exercise: RogExercise,
    lens: RogCameraLens,
    onDetection: (RogPoseDetection) -> Unit,
    onPoseFrame: (RogPoseFrame) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestExercise = rememberUpdatedState(exercise)
    val latestDetectionCallback = rememberUpdatedState(onDetection)
    val latestPoseCallback = rememberUpdatedState(onPoseFrame)
    val poseDetector = remember {
        PoseDetection.getClient(
            PoseDetectorOptions.Builder()
                .setDetectorMode(PoseDetectorOptions.STREAM_MODE)
                .build()
        )
    }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose {
            poseDetector.close()
            analysisExecutor.shutdownNow()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { viewContext ->
            PreviewView(viewContext).apply {
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                scaleType = PreviewView.ScaleType.FIT_CENTER

                val providerFuture = ProcessCameraProvider.getInstance(viewContext)
                val isProcessing = AtomicBoolean(false)
                val lastAnalysisStartedAt = AtomicLong(0L)
                val mainExecutor = ContextCompat.getMainExecutor(viewContext)
                providerFuture.addListener(cameraReady@{
                    val provider = runCatching { providerFuture.get() }.getOrElse {
                        latestDetectionCallback.value(RogPoseDetection(
                            title = "Камера недоступна",
                            feedback = "Проверь разрешение камеры и закрой другие приложения, использующие её. Можно выйти и попробовать снова.",
                        ))
                        return@cameraReady
                    }
                    val preview = Preview.Builder()
                        .setTargetAspectRatio(AspectRatio.RATIO_4_3)
                        .build()
                        .also { it.setSurfaceProvider(surfaceProvider) }

                    val analysis = ImageAnalysis.Builder()
                        .setTargetAspectRatio(AspectRatio.RATIO_4_3)
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()

                    // Run CameraX analysis away from the UI thread.  The old main-thread
                    // analyzer competed with Compose and PreviewView during exercise, which
                    // could make the preview/skeleton look shaky on slower phones.
                    analysis.setAnalyzer(analysisExecutor) { imageProxy: ImageProxy ->
                        val now = android.os.SystemClock.elapsedRealtime()
                        val previousStart = lastAnalysisStartedAt.get()
                        // Human exercise does not need 30+ ML frames per second.  Capping pose
                        // inference near 15 FPS reduces heat/UI contention and makes landmarks
                        // temporally more stable without hurting rep detection.
                        if (now - previousStart < 65L || !lastAnalysisStartedAt.compareAndSet(previousStart, now)) {
                            imageProxy.close()
                            return@setAnalyzer
                        }
                        val mediaImage = imageProxy.image
                        if (mediaImage == null || !isProcessing.compareAndSet(false, true)) {
                            imageProxy.close()
                            return@setAnalyzer
                        }
                        val rotationDegrees = imageProxy.imageInfo.rotationDegrees
                        val uprightWidth = if (rotationDegrees % 180 == 0) imageProxy.width else imageProxy.height
                        val uprightHeight = if (rotationDegrees % 180 == 0) imageProxy.height else imageProxy.width
                        val image = InputImage.fromMediaImage(mediaImage, rotationDegrees)
                        poseDetector.process(image)
                            .addOnSuccessListener(mainExecutor) { pose ->
                                val currentExercise = latestExercise.value
                                val floorEstimate = estimateFloor(
                                    pose = pose,
                                    exercise = currentExercise,
                                    frameWidth = uprightWidth
                                )
                                latestDetectionCallback.value(
                                    recognizeExercise(
                                        pose = pose,
                                        exercise = currentExercise,
                                        floorEstimate = floorEstimate
                                    )
                                )
                                latestPoseCallback.value(
                                    buildPoseFrame(
                                        pose = pose,
                                        sourceWidth = uprightWidth,
                                        sourceHeight = uprightHeight,
                                        mirrored = lens == RogCameraLens.FRONT,
                                        floorEstimate = floorEstimate
                                    )
                                )
                            }
                            .addOnFailureListener(mainExecutor) {
                                latestDetectionCallback.value(
                                    RogPoseDetection(
                                        title = "Поза не распознана",
                                        feedback = "Проверьте освещение и войдите в кадр полностью."
                                    )
                                )
                                latestPoseCallback.value(RogPoseFrame())
                            }
                            .addOnCompleteListener(mainExecutor) {
                                isProcessing.set(false)
                                imageProxy.close()
                            }
                    }

                    val desired = if (lens == RogCameraLens.FRONT) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    } else {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    }
                    val fallback = if (lens == RogCameraLens.FRONT) {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    } else {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    }

                    provider.unbindAll()
                    runCatching {
                        provider.bindToLifecycle(lifecycleOwner, desired, preview, analysis)
                    }.onFailure {
                        runCatching {
                            provider.unbindAll()
                            provider.bindToLifecycle(lifecycleOwner, fallback, preview, analysis)
                        }.onFailure {
                            latestDetectionCallback.value(RogPoseDetection(
                                title = "Камера недоступна",
                                feedback = "Не удалось открыть камеру. Проверь разрешение и попробуй снова.",
                            ))
                        }
                    }
                }, ContextCompat.getMainExecutor(viewContext))
            }
        }
    )
}

@Composable
private fun RogPoseGuideOverlay(
    exercise: RogExercise,
    detection: RogPoseDetection,
    poseFrame: RogPoseFrame,
    modifier: Modifier = Modifier
) {
    val poseReady = detection.valid
    val floorBlocked = detection.floorRequired && (!detection.floorDetected || !detection.supportContactValid)
    val liveColor = when {
        poseReady -> Color(0xFF65E0A4)
        floorBlocked -> Color(0xFFFFB14A)
        else -> Color.White
    }
    val guideColor = Color(0xFF59B9FF).copy(alpha = if (poseFrame.points.isEmpty()) 0.30f else 0.42f)

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val sourceWidth = poseFrame.sourceWidth.coerceAtLeast(1).toFloat()
            val sourceHeight = poseFrame.sourceHeight.coerceAtLeast(1).toFloat()
            val scale = minOf(size.width / sourceWidth, size.height / sourceHeight)
            val displayWidth = sourceWidth * scale
            val displayHeight = sourceHeight * scale
            val displayLeft = (size.width - displayWidth) / 2f
            val displayTop = (size.height - displayHeight) / 2f

            fun mapNorm(x: Float, y: Float): Offset {
                val mappedX = if (poseFrame.mirrored) 1f - x else x
                return Offset(
                    x = displayLeft + mappedX.coerceIn(0f, 1f) * displayWidth,
                    y = displayTop + y.coerceIn(0f, 1f) * displayHeight
                )
            }

            fun mapped(type: Int): Offset? {
                val point = poseFrame.points[type] ?: return null
                if (point.likelihood < 0.40f) return null
                return mapNorm(point.x, point.y)
            }

            fun segment(a: Offset, b: Offset, color: Color, width: Float) {
                drawLine(color = color, start = a, end = b, strokeWidth = width, cap = StrokeCap.Round)
            }

            val liveEdges = listOf(
                PoseLandmark.NOSE to PoseLandmark.LEFT_SHOULDER,
                PoseLandmark.NOSE to PoseLandmark.RIGHT_SHOULDER,
                PoseLandmark.LEFT_SHOULDER to PoseLandmark.RIGHT_SHOULDER,
                PoseLandmark.LEFT_SHOULDER to PoseLandmark.LEFT_ELBOW,
                PoseLandmark.LEFT_ELBOW to PoseLandmark.LEFT_WRIST,
                PoseLandmark.RIGHT_SHOULDER to PoseLandmark.RIGHT_ELBOW,
                PoseLandmark.RIGHT_ELBOW to PoseLandmark.RIGHT_WRIST,
                PoseLandmark.LEFT_SHOULDER to PoseLandmark.LEFT_HIP,
                PoseLandmark.RIGHT_SHOULDER to PoseLandmark.RIGHT_HIP,
                PoseLandmark.LEFT_HIP to PoseLandmark.RIGHT_HIP,
                PoseLandmark.LEFT_HIP to PoseLandmark.LEFT_KNEE,
                PoseLandmark.LEFT_KNEE to PoseLandmark.LEFT_ANKLE,
                PoseLandmark.RIGHT_HIP to PoseLandmark.RIGHT_KNEE,
                PoseLandmark.RIGHT_KNEE to PoseLandmark.RIGHT_ANKLE,
                PoseLandmark.LEFT_ANKLE to PoseLandmark.LEFT_HEEL,
                PoseLandmark.LEFT_HEEL to PoseLandmark.LEFT_FOOT_INDEX,
                PoseLandmark.RIGHT_ANKLE to PoseLandmark.RIGHT_HEEL,
                PoseLandmark.RIGHT_HEEL to PoseLandmark.RIGHT_FOOT_INDEX
            )

            val coreTypes = setOf(
                PoseLandmark.NOSE,
                PoseLandmark.LEFT_SHOULDER, PoseLandmark.RIGHT_SHOULDER,
                PoseLandmark.LEFT_ELBOW, PoseLandmark.RIGHT_ELBOW,
                PoseLandmark.LEFT_WRIST, PoseLandmark.RIGHT_WRIST,
                PoseLandmark.LEFT_HIP, PoseLandmark.RIGHT_HIP,
                PoseLandmark.LEFT_KNEE, PoseLandmark.RIGHT_KNEE,
                PoseLandmark.LEFT_ANKLE, PoseLandmark.RIGHT_ANKLE,
                PoseLandmark.LEFT_HEEL, PoseLandmark.RIGHT_HEEL,
                PoseLandmark.LEFT_FOOT_INDEX, PoseLandmark.RIGHT_FOOT_INDEX
            )
            val bodyPoints = coreTypes.mapNotNull(::mapped)
            val (templatePoints, templateEdges) = guideTemplate(exercise)

            if (bodyPoints.size >= 4) {
                val minX = bodyPoints.minOf { it.x }
                val maxX = bodyPoints.maxOf { it.x }
                val minY = bodyPoints.minOf { it.y }
                val maxY = bodyPoints.maxOf { it.y }
                val rawWidth = (maxX - minX).coerceAtLeast(displayWidth * 0.16f)
                val rawHeight = (maxY - minY).coerceAtLeast(displayHeight * 0.18f)
                val targetLeft = (minX - rawWidth * 0.08f).coerceAtLeast(displayLeft)
                val targetRight = (maxX + rawWidth * 0.08f).coerceAtMost(displayLeft + displayWidth)
                val targetTop = (minY - rawHeight * 0.08f).coerceAtLeast(displayTop)
                val targetBottom = (maxY + rawHeight * 0.08f).coerceAtMost(displayTop + displayHeight)
                val targetWidth = (targetRight - targetLeft).coerceAtLeast(1f)
                val targetHeight = (targetBottom - targetTop).coerceAtLeast(1f)

                val templateMinX = templatePoints.minOf { it.x }
                val templateMaxX = templatePoints.maxOf { it.x }
                val templateMinY = templatePoints.minOf { it.y }
                val templateMaxY = templatePoints.maxOf { it.y }
                val shoulderX = listOfNotNull(mapped(PoseLandmark.LEFT_SHOULDER), mapped(PoseLandmark.RIGHT_SHOULDER))
                    .takeIf { it.isNotEmpty() }?.map { it.x }?.average()?.toFloat()
                val lowerX = listOfNotNull(
                    mapped(PoseLandmark.LEFT_KNEE), mapped(PoseLandmark.RIGHT_KNEE),
                    mapped(PoseLandmark.LEFT_ANKLE), mapped(PoseLandmark.RIGHT_ANKLE),
                    mapped(PoseLandmark.LEFT_FOOT_INDEX), mapped(PoseLandmark.RIGHT_FOOT_INDEX)
                ).takeIf { it.isNotEmpty() }?.map { it.x }?.average()?.toFloat()
                val flipHorizontal = (exercise == RogExercise.PUSH_UPS || exercise == RogExercise.PLANK || exercise == RogExercise.CRUNCHES) &&
                    shoulderX != null && lowerX != null && shoulderX > lowerX

                val adaptedGuide = templatePoints.map { point ->
                    var nx = (point.x - templateMinX) / (templateMaxX - templateMinX).coerceAtLeast(0.001f)
                    if (flipHorizontal) nx = 1f - nx
                    val ny = (point.y - templateMinY) / (templateMaxY - templateMinY).coerceAtLeast(0.001f)
                    Offset(targetLeft + nx * targetWidth, targetTop + ny * targetHeight)
                }
                templateEdges.forEach { (a, b) -> segment(adaptedGuide[a], adaptedGuide[b], guideColor, 3.5f) }
                adaptedGuide.forEach { point -> drawCircle(guideColor.copy(alpha = 0.58f), radius = 3.8f, center = point) }
            }

            poseFrame.floorLine?.let { line ->
                val floorColor = if (line.contactValid) Color(0xFF6EE7A6) else Color(0xFFFFB14A)
                segment(
                    mapNorm(line.startX, line.startY),
                    mapNorm(line.endX, line.endY),
                    floorColor.copy(alpha = 0.88f),
                    6f
                )
            }

            val liveLineColor = liveColor.copy(alpha = if (poseReady) 0.94f else 0.78f)
            liveEdges.forEach { (from, to) ->
                val a = mapped(from)
                val b = mapped(to)
                if (a != null && b != null) segment(a, b, liveLineColor, 5f)
            }
            coreTypes.forEach { type ->
                mapped(type)?.let { point ->
                    drawCircle(
                        color = liveColor.copy(alpha = 0.96f),
                        radius = if (type == PoseLandmark.NOSE) 7f else 4.6f,
                        center = point
                    )
                }
            }
        }

        val guideText = when {
            exercise == RogExercise.PLANK && detection.floorRequired && !detection.floorDetected -> "Покажите пол и точки опоры"
            exercise == RogExercise.PLANK && detection.floorRequired && !detection.supportContactValid -> "Проверьте упор в пол"
            poseReady -> detection.title
            poseFrame.points.size >= 4 -> "Скелет подстраивается под вас"
            else -> exerciseGuideText(exercise)
        }
        Surface(
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 10.dp, start = 10.dp, end = 10.dp),
            shape = RoundedCornerShape(999.dp),
            color = Color(0xD9111827),
            border = BorderStroke(1.dp, liveColor.copy(alpha = 0.64f))
        ) {
            Text(
                text = guideText,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                color = if (poseReady) Color(0xFFBDF7D5) else Color.White,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center
            )
        }

        if (detection.floorRequired) {
            val floorReady = detection.floorDetected && detection.supportContactValid
            Surface(
                modifier = Modifier.align(Alignment.TopStart).padding(start = 10.dp, top = 48.dp),
                shape = RoundedCornerShape(999.dp),
                color = Color(0xCC111827),
                border = BorderStroke(1.dp, if (floorReady) Color(0xFF6EE7A6) else Color(0xFFFFB14A))
            ) {
                Text(
                    if (floorReady) "Пол ✓" else "Пол …",
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    color = Color.White,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

private fun exerciseGuideText(exercise: RogExercise): String = when (exercise) {
    RogExercise.SQUATS -> "Покажите плечи, таз, колени и стопы"
    RogExercise.PUSH_UPS -> "Повернитесь боком и покажите руки, таз и опору"
    RogExercise.PLANK -> "Повернитесь боком и удерживайте прямую линию плечи–таз–ноги"
    RogExercise.CRUNCHES -> "Лягте боком и покажите корпус, таз и колени"
    RogExercise.ARM_CURLS -> "Покажите плечо, локоть, кисть и корпус"
}

private fun guideTemplate(exercise: RogExercise): Pair<List<Offset>, List<Pair<Int, Int>>> = when (exercise) {
    RogExercise.SQUATS -> Pair(
        listOf(
            Offset(.50f, .08f), Offset(.50f, .20f), Offset(.36f, .25f), Offset(.64f, .25f),
            Offset(.31f, .42f), Offset(.69f, .42f), Offset(.29f, .58f), Offset(.71f, .58f),
            Offset(.42f, .49f), Offset(.58f, .49f), Offset(.33f, .70f), Offset(.67f, .70f),
            Offset(.27f, .96f), Offset(.73f, .96f)
        ),
        listOf(0 to 1, 1 to 2, 1 to 3, 2 to 4, 4 to 6, 3 to 5, 5 to 7, 2 to 8, 3 to 9, 8 to 9, 8 to 10, 9 to 11, 10 to 12, 11 to 13)
    )

    RogExercise.PUSH_UPS -> Pair(
        listOf(
            Offset(.05f, .35f), Offset(.18f, .43f), Offset(.37f, .50f), Offset(.43f, .80f),
            Offset(.55f, .49f), Offset(.74f, .53f), Offset(.96f, .57f), Offset(.35f, .44f), Offset(.45f, .74f)
        ),
        listOf(0 to 1, 1 to 4, 4 to 5, 5 to 6, 1 to 2, 2 to 3, 1 to 7, 7 to 8)
    )

    RogExercise.PLANK -> Pair(
        listOf(
            Offset(.05f, .32f), Offset(.18f, .42f), Offset(.42f, .49f), Offset(.66f, .53f),
            Offset(.96f, .57f), Offset(.25f, .73f), Offset(.38f, .79f)
        ),
        listOf(0 to 1, 1 to 2, 2 to 3, 3 to 4, 1 to 5, 5 to 6)
    )

    RogExercise.CRUNCHES -> Pair(
        listOf(
            Offset(.06f, .33f), Offset(.20f, .44f), Offset(.42f, .62f), Offset(.57f, .75f),
            Offset(.76f, .60f), Offset(.96f, .79f), Offset(.26f, .37f), Offset(.41f, .51f)
        ),
        listOf(0 to 1, 1 to 2, 2 to 3, 3 to 4, 4 to 5, 1 to 6, 6 to 7)
    )

    RogExercise.ARM_CURLS -> Pair(
        listOf(
            Offset(.50f, .07f), Offset(.50f, .19f), Offset(.36f, .26f), Offset(.64f, .26f),
            Offset(.39f, .47f), Offset(.61f, .47f), Offset(.25f, .36f), Offset(.75f, .36f),
            Offset(.42f, .53f), Offset(.58f, .53f), Offset(.42f, .75f), Offset(.58f, .75f),
            Offset(.38f, .98f), Offset(.62f, .98f)
        ),
        listOf(0 to 1, 1 to 2, 1 to 3, 2 to 4, 4 to 6, 3 to 5, 5 to 7, 2 to 8, 3 to 9, 8 to 9, 8 to 10, 9 to 11, 10 to 12, 11 to 13)
    )
}

private fun recognizeExercise(
    pose: Pose,
    exercise: RogExercise,
    floorEstimate: RogFloorEstimate?
): RogPoseDetection {
    val visiblePoints = pose.allPoseLandmarks.count { it.inFrameLikelihood >= 0.45f }
    val base = when (exercise) {
        RogExercise.PUSH_UPS -> recognizePushUp(pose, visiblePoints)
        RogExercise.PLANK -> recognizePlank(pose, visiblePoints)
        RogExercise.SQUATS -> if (visiblePoints < 8) missing("Приседания", "Покажите плечи, таз, колени и стопы.") else recognizeSquat(pose, visiblePoints)
        RogExercise.CRUNCHES -> if (visiblePoints < 7) missing("Пресс", "Покажите корпус, таз, колени и стопы сбоку.") else recognizeCrunch(pose, visiblePoints)
        RogExercise.ARM_CURLS -> if (visiblePoints < 5) missing("Сгибания рук", "Покажите плечо, локоть, кисть и корпус.") else recognizeArmCurl(pose, visiblePoints)
    }
    return applyFloorValidation(base, exercise, floorEstimate)
}

private fun recognizeSquat(pose: Pose, visiblePoints: Int): RogPoseDetection {
    val candidates = squatSideCandidates(pose)
    if (candidates.isEmpty()) return missing("Приседания", "Покажите одну полную сторону: плечо, таз, колено и стопу.")
    val primary = candidates.maxByOrNull { it.score } ?: return missing("Приседания", "Покажите одну полную сторону тела.")
    if (!isSquatBodySetup(primary)) {
        return RogPoseDetection(
            title = "Настройте положение",
            feedback = "Встаньте ровнее и держите плечи, таз, колени и стопы в кадре.",
            confidence = 0.35f,
            valid = false
        )
    }
    val reliableAngles = candidates.filter { it.score >= 0.42f }.map { jointAngle(it.hip, it.knee, it.ankle) }
    val kneeAngle = if (reliableAngles.isNotEmpty()) reliableAngles.average().toFloat() else jointAngle(primary.hip, primary.knee, primary.ankle)
    return when {
        kneeAngle <= 125f -> RogPoseDetection(
            RogRepPhase.ACTIVE,
            "Нижняя точка",
            "Нижняя точка распознана — выпрямитесь, чтобы засчитать повторение.",
            ((135f - kneeAngle) / 28f).coerceIn(0.78f, 1f),
            true
        )
        kneeAngle >= 155f -> RogPoseDetection(
            RogRepPhase.START,
            "Исходная стойка",
            "Исходная позиция распознана — начинайте приседание.",
            ((kneeAngle - 148f) / 24f).coerceIn(0.78f, 1f),
            true
        )
        else -> RogPoseDetection(
            RogRepPhase.TRANSITION,
            "Приседание",
            "Продолжайте движение: опуститесь ниже или полностью выпрямитесь.",
            0.66f,
            true
        )
    }
}


private fun recognizePushUp(pose: Pose, visiblePoints: Int): RogPoseDetection {
    val side = pushUpSideLandmarks(pose)
        ?: return missing("Отжимания", "Покажите одну руку полностью: плечо, локоть и кисть.")

    val shoulder = side.shoulder
    val elbow = side.elbow
    val wrist = side.wrist
    val hip = side.hip
    val knee = side.knee
    val ankle = side.ankle

    val fullBodyValid = hip != null && knee != null && ankle != null &&
        isPushUpBodySetup(shoulder, wrist, hip, knee, ankle)
    val closeUpperBodyValid = hip != null &&
        isPushUpCloseUpperBodySetup(shoulder, elbow, wrist, hip)

    if (!fullBodyValid && !closeUpperBodyValid) {
        return RogPoseDetection(
            title = "Проверьте положение",
            feedback = "Стопы могут быть частично вне кадра, но плечо, таз, локоть и кисть должны показывать боковое положение отжимания.",
            confidence = 0f,
            valid = false
        )
    }

    val elbowAngle = jointAngle(shoulder, elbow, wrist)
    val downThreshold = if (fullBodyValid) 88f else 95f
    val topThreshold = if (fullBodyValid) 168f else 158f
    val downConfidence = ((topThreshold - elbowAngle) / (topThreshold - downThreshold).coerceAtLeast(1f)).coerceIn(0f, 1f)
    val topConfidence = ((elbowAngle - downThreshold) / (topThreshold - downThreshold).coerceAtLeast(1f)).coerceIn(0f, 1f)
    val mode = if (fullBodyValid) "Полная планка" else "Крупный план"

    return when {
        elbowAngle < downThreshold -> RogPoseDetection(
            RogRepPhase.ACTIVE,
            "Нижняя точка · $mode",
            "Нижняя точка распознана — разогните руки.",
            downConfidence,
            true
        )
        elbowAngle > topThreshold -> RogPoseDetection(
            RogRepPhase.START,
            "Верхняя точка · $mode",
            "Исходная позиция распознана — согните локти.",
            topConfidence,
            true
        )
        else -> RogPoseDetection(
            RogRepPhase.TRANSITION,
            "Отжимание · $mode",
            "Поза отжимания распознана. Сильнее согните локти и вернитесь наверх.",
            0.62f,
            true
        )
    }
}


private fun recognizePlank(pose: Pose, visiblePoints: Int): RogPoseDetection {
    val side = pushUpSideLandmarks(pose)
        ?: return missing("Планка", "Покажите сбоку плечо, локоть, кисть, таз и нижнюю опору.")
    val hip = side.hip
        ?: return missing("Планка", "Таз должен быть виден, чтобы проверить прямую линию корпуса.")
    val knee = side.knee
        ?: return missing("Планка", "Покажите колено и нижнюю опору сбоку.")

    val shoulder = side.shoulder
    val elbow = side.elbow
    val wrist = side.wrist
    val ankle = side.ankle
    val bodyAngle = if (ankle != null) {
        minOf(jointAngle(shoulder, hip, knee), jointAngle(hip, knee, ankle))
    } else {
        jointAngle(shoulder, hip, knee)
    }
    val torsoDx = hip.position.x - shoulder.position.x
    val torsoDy = hip.position.y - shoulder.position.y
    val torsoTilt = abs(atan2(torsoDy, torsoDx) * 57.29578f).let { angle ->
        val normalized = if (angle > 90f) 180f - angle else angle
        abs(normalized)
    }
    val elbowAngle = jointAngle(shoulder, elbow, wrist)
    val armSupportValid = elbowAngle in 50f..180f
    val straightBody = bodyAngle >= 138f
    val horizontalEnough = torsoTilt <= 48f

    if (!armSupportValid) {
        return RogPoseDetection(
            title = "Настройте опору",
            feedback = "Поставьте локти или кисти устойчиво и держите руку полностью в кадре.",
            confidence = 0.35f,
            valid = false
        )
    }
    if (!straightBody || !horizontalEnough) {
        return RogPoseDetection(
            RogRepPhase.TRANSITION,
            "Выровняйте корпус",
            "Не поднимайте и не опускайте таз: плечи, таз и ноги должны образовывать почти прямую линию.",
            0.54f,
            false
        )
    }

    val bodyConfidence = ((bodyAngle - 134f) / 38f).coerceIn(0f, 1f)
    val tiltConfidence = ((52f - torsoTilt) / 34f).coerceIn(0f, 1f)
    val confidence = (0.62f + bodyConfidence * 0.22f + tiltConfidence * 0.16f).coerceIn(0f, 1f)
    return RogPoseDetection(
        RogRepPhase.START,
        "Планка удерживается",
        "Сохраняйте ровную линию корпуса. Таймер идёт только при подтверждённой позе.",
        confidence,
        true
    )
}

private fun recognizeCrunch(pose: Pose, visiblePoints: Int): RogPoseDetection {
    val side = crunchSideLandmarks(pose)
        ?: return missing("Пресс", "Покажите плечо, таз, колено и стопу сбоку.")
    if (!isCrunchBodySetup(side.shoulder, side.hip, side.knee, side.ankle)) {
        return RogPoseDetection(
            title = "Настройте положение",
            feedback = "Лягте боком к камере с согнутыми коленями.",
            confidence = 0f,
            valid = false
        )
    }
    val torsoAngle = jointAngle(side.shoulder, side.hip, side.knee)
    val torsoLength = distance(side.shoulder, side.hip).coerceAtLeast(1f)
    val shoulderRise = ((side.hip.position.y - side.shoulder.position.y) / torsoLength).coerceIn(-0.25f, 1.25f)
    val activeByAngle = torsoAngle <= 128f
    val activeByRise = shoulderRise >= 0.50f && torsoAngle <= 138f
    val startByAngle = torsoAngle >= 146f
    val startByRise = shoulderRise <= 0.30f && torsoAngle >= 136f
    val activeSignal = maxOf(((138f - torsoAngle) / 28f).coerceIn(0f, 1f), ((shoulderRise - 0.34f) / 0.34f).coerceIn(0f, 1f))
    val startSignal = maxOf(((torsoAngle - 136f) / 28f).coerceIn(0f, 1f), ((0.42f - shoulderRise) / 0.34f).coerceIn(0f, 1f))
    return when {
        activeByAngle || activeByRise -> RogPoseDetection(
            RogRepPhase.ACTIVE, "Скручивание", "Вернитесь в исходное положение.",
            0.60f + activeSignal * 0.40f, true
        )
        startByAngle || startByRise -> RogPoseDetection(
            RogRepPhase.START, "Корпус опущен", "Поднимите плечи и верх корпуса.",
            0.60f + startSignal * 0.40f, true
        )
        else -> RogPoseDetection(RogRepPhase.TRANSITION, "Движение корпуса", "Завершите подъём или возврат.", 0.62f, true)
    }
}

private fun recognizeArmCurl(pose: Pose, visiblePoints: Int): RogPoseDetection {
    val shoulder = bestLandmark(pose, PoseLandmark.LEFT_SHOULDER, PoseLandmark.RIGHT_SHOULDER)
    val elbow = bestLandmark(pose, PoseLandmark.LEFT_ELBOW, PoseLandmark.RIGHT_ELBOW)
    val wrist = bestLandmark(pose, PoseLandmark.LEFT_WRIST, PoseLandmark.RIGHT_WRIST)
    val hip = bestLandmark(pose, PoseLandmark.LEFT_HIP, PoseLandmark.RIGHT_HIP)
    if (shoulder == null || elbow == null || wrist == null || hip == null) {
        return missing("Сгибания рук", "Покажите плечо, локоть, кисть и корпус.")
    }
    if (!isArmCurlSetup(shoulder, elbow, hip)) {
        return RogPoseDetection(
            title = "Локоть слишком далеко",
            feedback = "Держите локоть ближе к корпусу, без широких махов.",
            confidence = 0f,
            valid = false
        )
    }
    val elbowAngle = jointAngle(shoulder, elbow, wrist)
    return when {
        elbowAngle < 70f -> RogPoseDetection(
            RogRepPhase.ACTIVE, "Рука согнута", "Опустите предплечье до полного разгибания.",
            ((105f - elbowAngle) / 45f).coerceIn(0.72f, 1f), true
        )
        elbowAngle > 158f -> RogPoseDetection(
            RogRepPhase.START, "Рука разогнута", "Согните предплечье к плечу.",
            ((elbowAngle - 148f) / 32f).coerceIn(0.72f, 1f), true
        )
        else -> RogPoseDetection(RogRepPhase.TRANSITION, "Сгибание руки", "Выполните полную контролируемую амплитуду.", 0.62f, true)
    }
}

private fun applyFloorValidation(
    detection: RogPoseDetection,
    exercise: RogExercise,
    floorEstimate: RogFloorEstimate?
): RogPoseDetection {
    if (!exerciseNeedsFloor(exercise)) return detection

    // Ported from PawHero_1.01: support geometry is a hard gate for squat and
    // push-up so random arm/torso motion cannot complete a repetition. Crunch
    // keeps the floor as guidance; plank remains strict because it is a timed hold.
    if (floorEstimate == null || floorEstimate.supportCount < 2) {
        if (exercise == RogExercise.CRUNCHES) {
            return detection.copy(
                floorRequired = true,
                floorDetected = false,
                supportContactValid = true,
                floorConfidence = floorEstimate?.confidence ?: 0f,
                floorFeedback = floorInstruction(exercise)
            )
        }
        return detection.copy(
            phase = RogRepPhase.INVALID,
            title = "Пол не найден",
            feedback = floorInstruction(exercise),
            confidence = minOf(detection.confidence, 0.35f),
            valid = false,
            floorRequired = true,
            floorDetected = false,
            supportContactValid = false,
            floorConfidence = floorEstimate?.confidence ?: 0f,
            floorFeedback = floorInstruction(exercise)
        )
    }

    if (!floorEstimate.contactValid) {
        if (exercise == RogExercise.CRUNCHES) {
            return detection.copy(
                floorRequired = true,
                floorDetected = true,
                supportContactValid = false,
                floorConfidence = floorEstimate.confidence,
                floorFeedback = "Линия пола найдена; удерживайте корпус и колени в кадре."
            )
        }
        return detection.copy(
            phase = RogRepPhase.INVALID,
            title = "Опора не подтверждена",
            feedback = "Линия пола найдена, но точки опоры расположены нестабильно. Поставьте телефон устойчиво и покажите опору целиком.",
            confidence = minOf(detection.confidence, 0.45f),
            valid = false,
            floorRequired = true,
            floorDetected = true,
            supportContactValid = false,
            floorConfidence = floorEstimate.confidence,
            floorFeedback = "Проверьте контакт кистей или стоп с линией пола."
        )
    }

    return detection.copy(
        floorRequired = true,
        floorDetected = true,
        supportContactValid = true,
        floorConfidence = floorEstimate.confidence,
        floorFeedback = "Пол найден, точки опоры видны."
    )
}

private fun exerciseNeedsFloor(exercise: RogExercise): Boolean = when (exercise) {
    RogExercise.SQUATS, RogExercise.PUSH_UPS, RogExercise.PLANK, RogExercise.CRUNCHES -> true
    RogExercise.ARM_CURLS -> false
}

private fun floorInstruction(exercise: RogExercise): String = when (exercise) {
    RogExercise.SQUATS -> "Покажите обе стопы целиком, чтобы определить линию пола."
    RogExercise.PUSH_UPS -> "Покажите кисть и стопы целиком — по ним подтверждается опора."
    RogExercise.PLANK -> "Покажите локоть или кисть и стопы целиком для проверки опоры."
    RogExercise.CRUNCHES -> "Покажите таз и стопы рядом с полом, не обрезая нижнюю часть тела."
    RogExercise.ARM_CURLS -> ""
}

private fun estimateFloor(pose: Pose, exercise: RogExercise, frameWidth: Int): RogFloorEstimate? {
    if (!exerciseNeedsFloor(exercise)) return null
    val width = frameWidth.coerceAtLeast(1).toFloat()

    fun visible(type: Int, minimum: Float = 0.38f): PoseLandmark? =
        pose.getPoseLandmark(type)?.takeIf { it.inFrameLikelihood >= minimum }

    fun lowest(vararg types: Int): PoseLandmark? {
        var result: PoseLandmark? = null
        for (type in types) {
            val landmark = visible(type) ?: continue
            val current = result
            if (current == null || landmark.position.y > current.position.y) result = landmark
        }
        return result
    }

    fun extendLine(first: PoseLandmark, second: PoseLandmark, contactValid: Boolean): RogFloorEstimate {
        val dx = second.position.x - first.position.x
        val dy = second.position.y - first.position.y
        val confidence = ((first.inFrameLikelihood + second.inFrameLikelihood) / 2f).coerceIn(0f, 1f)
        if (abs(dx) < 1f) {
            val y = (first.position.y + second.position.y) / 2f
            return RogFloorEstimate(0f, y, width, y, confidence, contactValid, 2)
        }
        val slope = dy / dx
        val yStart = first.position.y + slope * (0f - first.position.x)
        val yEnd = first.position.y + slope * (width - first.position.x)
        return RogFloorEstimate(0f, yStart, width, yEnd, confidence, contactValid, 2)
    }

    return when (exercise) {
        RogExercise.SQUATS -> {
            val left = lowest(PoseLandmark.LEFT_ANKLE, PoseLandmark.LEFT_HEEL, PoseLandmark.LEFT_FOOT_INDEX)
            val right = lowest(PoseLandmark.RIGHT_ANKLE, PoseLandmark.RIGHT_HEEL, PoseLandmark.RIGHT_FOOT_INDEX)
            when {
                left != null && right != null -> extendLine(left, right, true)
                left != null -> RogFloorEstimate(0f, left.position.y, width, left.position.y, left.inFrameLikelihood, false, 1)
                right != null -> RogFloorEstimate(0f, right.position.y, width, right.position.y, right.inFrameLikelihood, false, 1)
                else -> null
            }
        }

        RogExercise.PUSH_UPS -> {
            val wrist = listOfNotNull(
                visible(PoseLandmark.LEFT_WRIST, 0.48f),
                visible(PoseLandmark.RIGHT_WRIST, 0.48f)
            ).maxByOrNull { it.inFrameLikelihood }
            val foot = lowest(
                PoseLandmark.LEFT_ANKLE, PoseLandmark.RIGHT_ANKLE,
                PoseLandmark.LEFT_HEEL, PoseLandmark.RIGHT_HEEL,
                PoseLandmark.LEFT_FOOT_INDEX, PoseLandmark.RIGHT_FOOT_INDEX
            )
            if (wrist != null && foot != null) {
                val span = distance(wrist, foot).coerceAtLeast(1f)
                val stable = abs(wrist.position.y - foot.position.y) <= span * 0.58f
                extendLine(wrist, foot, stable)
            } else {
                val single = wrist ?: foot
                single?.let { RogFloorEstimate(0f, it.position.y, width, it.position.y, it.inFrameLikelihood, false, 1) }
            }
        }

        RogExercise.PLANK -> {
            val wrist = listOfNotNull(
                visible(PoseLandmark.LEFT_WRIST, 0.48f),
                visible(PoseLandmark.RIGHT_WRIST, 0.48f)
            ).maxByOrNull { it.inFrameLikelihood }
            val elbow = listOfNotNull(
                visible(PoseLandmark.LEFT_ELBOW, 0.48f),
                visible(PoseLandmark.RIGHT_ELBOW, 0.48f)
            ).maxByOrNull { it.inFrameLikelihood }
            val upperSupport = listOfNotNull(wrist, elbow).maxByOrNull { it.position.y }
            val lowerSupport = lowest(
                PoseLandmark.LEFT_ANKLE, PoseLandmark.RIGHT_ANKLE,
                PoseLandmark.LEFT_HEEL, PoseLandmark.RIGHT_HEEL,
                PoseLandmark.LEFT_FOOT_INDEX, PoseLandmark.RIGHT_FOOT_INDEX
            )
            if (upperSupport != null && lowerSupport != null) {
                val span = distance(upperSupport, lowerSupport).coerceAtLeast(1f)
                val stable = abs(upperSupport.position.y - lowerSupport.position.y) <= span * 0.72f
                extendLine(upperSupport, lowerSupport, stable)
            } else {
                val single = upperSupport ?: lowerSupport
                single?.let { RogFloorEstimate(0f, it.position.y, width, it.position.y, it.inFrameLikelihood, false, 1) }
            }
        }

        RogExercise.CRUNCHES -> {
            val hip = bestLandmark(pose, PoseLandmark.LEFT_HIP, PoseLandmark.RIGHT_HIP)
            val foot = lowest(
                PoseLandmark.LEFT_ANKLE, PoseLandmark.RIGHT_ANKLE,
                PoseLandmark.LEFT_HEEL, PoseLandmark.RIGHT_HEEL,
                PoseLandmark.LEFT_FOOT_INDEX, PoseLandmark.RIGHT_FOOT_INDEX
            )
            if (hip != null && foot != null) {
                val span = distance(hip, foot).coerceAtLeast(1f)
                extendLine(hip, foot, abs(hip.position.y - foot.position.y) <= span * 0.82f)
            } else {
                val single = hip ?: foot
                single?.let { RogFloorEstimate(0f, it.position.y, width, it.position.y, it.inFrameLikelihood, false, 1) }
            }
        }

        RogExercise.ARM_CURLS -> null
    }
}

private fun buildPoseFrame(
    pose: Pose,
    sourceWidth: Int,
    sourceHeight: Int,
    mirrored: Boolean,
    floorEstimate: RogFloorEstimate?
): RogPoseFrame {
    val width = sourceWidth.coerceAtLeast(1).toFloat()
    val height = sourceHeight.coerceAtLeast(1).toFloat()
    val points = pose.allPoseLandmarks.associate { landmark ->
        landmark.landmarkType to RogPosePoint(
            x = (landmark.position.x / width).coerceIn(0f, 1f),
            y = (landmark.position.y / height).coerceIn(0f, 1f),
            likelihood = landmark.inFrameLikelihood.coerceIn(0f, 1f)
        )
    }
    val floorLine = floorEstimate?.let {
        RogFloorLine(
            startX = (it.startX / width).coerceIn(0f, 1f),
            startY = (it.startY / height).coerceIn(0f, 1f),
            endX = (it.endX / width).coerceIn(0f, 1f),
            endY = (it.endY / height).coerceIn(0f, 1f),
            confidence = it.confidence,
            contactValid = it.contactValid
        )
    }
    return RogPoseFrame(points, sourceWidth.coerceAtLeast(1), sourceHeight.coerceAtLeast(1), mirrored, floorLine)
}

private fun smoothPoseFrame(previous: RogPoseFrame, next: RogPoseFrame, alpha: Float = 0.24f): RogPoseFrame {
    if (previous.points.isEmpty() || previous.sourceWidth != next.sourceWidth || previous.sourceHeight != next.sourceHeight || previous.mirrored != next.mirrored) {
        return next
    }
    fun mix(old: Float, fresh: Float, factor: Float = alpha): Float = old + (fresh - old) * factor
    val points = next.points.mapValues { (type, fresh) ->
        val old = previous.points[type]
        if (old == null) fresh else {
            val jump = maxOf(abs(fresh.x - old.x), abs(fresh.y - old.y))
            // ML Kit can swap the visible/occluded side for a single frame in side-view
            // exercises.  Damp only those large one-frame jumps; normal motion keeps the
            // regular smoothing factor so the overlay still follows the user responsively.
            val pointAlpha = if (jump > 0.18f) 0.10f else alpha
            RogPosePoint(mix(old.x, fresh.x, pointAlpha), mix(old.y, fresh.y, pointAlpha), fresh.likelihood)
        }
    }
    val floor = if (previous.floorLine != null && next.floorLine != null) {
        RogFloorLine(
            mix(previous.floorLine.startX, next.floorLine.startX),
            mix(previous.floorLine.startY, next.floorLine.startY),
            mix(previous.floorLine.endX, next.floorLine.endX),
            mix(previous.floorLine.endY, next.floorLine.endY),
            next.floorLine.confidence,
            next.floorLine.contactValid
        )
    } else next.floorLine
    return next.copy(points = points, floorLine = floor)
}

private fun squatSideCandidates(pose: Pose): List<SquatSide> {
    fun build(shoulderType: Int, hipType: Int, kneeType: Int, ankleType: Int): SquatSide? {
        val shoulder = pose.getPoseLandmark(shoulderType) ?: return null
        val hip = pose.getPoseLandmark(hipType) ?: return null
        val knee = pose.getPoseLandmark(kneeType) ?: return null
        val ankle = pose.getPoseLandmark(ankleType) ?: return null
        val likelihoods = listOf(shoulder.inFrameLikelihood, hip.inFrameLikelihood, knee.inFrameLikelihood, ankle.inFrameLikelihood)
        if ((likelihoods.minOrNull() ?: 0f) < 0.34f) return null
        return SquatSide(shoulder, hip, knee, ankle, likelihoods.average().toFloat())
    }
    return listOfNotNull(
        build(PoseLandmark.LEFT_SHOULDER, PoseLandmark.LEFT_HIP, PoseLandmark.LEFT_KNEE, PoseLandmark.LEFT_ANKLE),
        build(PoseLandmark.RIGHT_SHOULDER, PoseLandmark.RIGHT_HIP, PoseLandmark.RIGHT_KNEE, PoseLandmark.RIGHT_ANKLE)
    )
}

private fun isSquatBodySetup(side: SquatSide): Boolean {
    val bodyHeight = distance(side.shoulder, side.ankle).coerceAtLeast(1f)
    val torso = distance(side.shoulder, side.hip).coerceAtLeast(1f)
    val shoulderAboveHip = side.shoulder.position.y < side.hip.position.y + bodyHeight * 0.06f
    val ankleBelowKnee = side.ankle.position.y > side.knee.position.y - bodyHeight * 0.06f
    val torsoVerticalSpan = abs(side.shoulder.position.y - side.hip.position.y)
    val torsoHorizontalSpan = abs(side.shoulder.position.x - side.hip.position.x)
    return shoulderAboveHip && ankleBelowKnee && torsoVerticalSpan > torsoHorizontalSpan * 0.30f && bodyHeight > 120f && torso > 35f
}

private fun pushUpSideLandmarks(pose: Pose): PushUpSide? {
    fun build(left: Boolean): PushUpSide? {
        val shoulder = landmarkOrNull(pose, if (left) PoseLandmark.LEFT_SHOULDER else PoseLandmark.RIGHT_SHOULDER, 0.58f) ?: return null
        val elbow = landmarkOrNull(pose, if (left) PoseLandmark.LEFT_ELBOW else PoseLandmark.RIGHT_ELBOW, 0.58f) ?: return null
        val wrist = landmarkOrNull(pose, if (left) PoseLandmark.LEFT_WRIST else PoseLandmark.RIGHT_WRIST, 0.58f) ?: return null
        val hip = landmarkOrNull(pose, if (left) PoseLandmark.LEFT_HIP else PoseLandmark.RIGHT_HIP, 0.48f)
        val knee = landmarkOrNull(pose, if (left) PoseLandmark.LEFT_KNEE else PoseLandmark.RIGHT_KNEE, 0.45f)
        val ankle = landmarkOrNull(pose, if (left) PoseLandmark.LEFT_ANKLE else PoseLandmark.RIGHT_ANKLE, 0.42f)
        val torsoBonus = if (hip != null) 0.35f else 0f
        val lowerBonus = listOfNotNull(knee, ankle).size * 0.08f
        val score = (shoulder.inFrameLikelihood + elbow.inFrameLikelihood + wrist.inFrameLikelihood) / 3f + torsoBonus + lowerBonus
        return PushUpSide(shoulder, elbow, wrist, hip, knee, ankle, score)
    }
    return listOfNotNull(build(true), build(false)).maxByOrNull { it.score }
}


private fun isPushUpBodySetup(
    shoulder: PoseLandmark,
    wrist: PoseLandmark,
    hip: PoseLandmark,
    knee: PoseLandmark,
    ankle: PoseLandmark
): Boolean {
    val bodyLength = distance(shoulder, ankle).coerceAtLeast(1f)
    val horizontalSpan = abs(shoulder.position.x - ankle.position.x)
    val verticalSpan = abs(shoulder.position.y - ankle.position.y)
    val hipLineError = pointLineDistance(hip, shoulder, ankle) / bodyLength
    val kneeLineError = pointLineDistance(knee, shoulder, ankle) / bodyLength
    val wristBelowOrNearShoulder = wrist.position.y > shoulder.position.y - bodyLength * 0.16f
    val diagonalOrSideBodyLine = horizontalSpan > verticalSpan * 0.62f
    val bodyStraightEnough = hipLineError < 0.34f && kneeLineError < 0.40f
    return diagonalOrSideBodyLine && bodyStraightEnough && wristBelowOrNearShoulder
}


private fun isKneePushUpSetup(
    shoulder: PoseLandmark,
    elbow: PoseLandmark,
    wrist: PoseLandmark,
    hip: PoseLandmark,
    knee: PoseLandmark
): Boolean {
    val bodyLength = distance(shoulder, knee).coerceAtLeast(1f)
    val horizontalSpan = abs(shoulder.position.x - knee.position.x)
    val verticalSpan = abs(shoulder.position.y - knee.position.y)
    val hipLineError = pointLineDistance(hip, shoulder, knee) / bodyLength
    val armReadable = distance(shoulder, elbow) > 22f && distance(elbow, wrist) > 22f
    val wristNearFloorSide = wrist.position.y > shoulder.position.y - bodyLength * 0.12f
    return bodyLength > 75f && horizontalSpan > verticalSpan * 0.46f && hipLineError < 0.42f && armReadable && wristNearFloorSide
}

private fun isPushUpCloseUpperBodySetup(
    shoulder: PoseLandmark,
    elbow: PoseLandmark,
    wrist: PoseLandmark,
    hip: PoseLandmark
): Boolean {
    val torso = distance(shoulder, hip).coerceAtLeast(1f)
    val torsoDx = abs(shoulder.position.x - hip.position.x)
    val torsoDy = abs(shoulder.position.y - hip.position.y)
    val armSpan = distance(shoulder, wrist).coerceAtLeast(1f)
    val upperArmSpan = distance(shoulder, elbow)
    val forearmSpan = distance(elbow, wrist)

    val torsoVisible = torso > 48f
    val torsoIsNotVertical = torsoDx > torsoDy * 0.46f
    val wristBelowOrNearShoulder = wrist.position.y > shoulder.position.y - torso * 0.10f
    val elbowBelowOrNearShoulder = elbow.position.y > shoulder.position.y - torso * 0.14f
    val handNotTooCloseToShoulder = armSpan > torso * 0.34f
    val elbowHasReadableDistance = upperArmSpan > 24f && forearmSpan > 24f

    return torsoVisible &&
        torsoIsNotVertical &&
        wristBelowOrNearShoulder &&
        elbowBelowOrNearShoulder &&
        handNotTooCloseToShoulder &&
        elbowHasReadableDistance
}


private fun crunchSideLandmarks(pose: Pose): CrunchSide? {
    fun build(left: Boolean): CrunchSide? {
        val shoulder = landmarkOrNull(pose, if (left) PoseLandmark.LEFT_SHOULDER else PoseLandmark.RIGHT_SHOULDER, 0.42f) ?: return null
        val hip = landmarkOrNull(pose, if (left) PoseLandmark.LEFT_HIP else PoseLandmark.RIGHT_HIP, 0.42f) ?: return null
        val knee = landmarkOrNull(pose, if (left) PoseLandmark.LEFT_KNEE else PoseLandmark.RIGHT_KNEE, 0.38f) ?: return null
        val ankle = landmarkOrNull(pose, if (left) PoseLandmark.LEFT_ANKLE else PoseLandmark.RIGHT_ANKLE, 0.32f) ?: return null
        val score = (shoulder.inFrameLikelihood + hip.inFrameLikelihood + knee.inFrameLikelihood + ankle.inFrameLikelihood) / 4f
        return CrunchSide(shoulder, hip, knee, ankle, score)
    }
    return listOfNotNull(build(true), build(false)).maxByOrNull { it.score }
}

private fun isCrunchBodySetup(shoulder: PoseLandmark, hip: PoseLandmark, knee: PoseLandmark, ankle: PoseLandmark): Boolean {
    val bodyLength = distance(shoulder, ankle).coerceAtLeast(1f)
    val horizontalSpan = abs(shoulder.position.x - ankle.position.x)
    val verticalSpan = abs(shoulder.position.y - ankle.position.y)
    val kneeAngle = jointAngle(hip, knee, ankle)
    return horizontalSpan > verticalSpan * 0.45f && kneeAngle < 168f && distance(shoulder, hip) > 36f && bodyLength > 70f
}

private fun isArmCurlSetup(shoulder: PoseLandmark, elbow: PoseLandmark, hip: PoseLandmark): Boolean {
    val torso = distance(shoulder, hip).coerceAtLeast(1f)
    return distance(elbow, shoulder) < torso * 1.45f && shoulder.position.y < hip.position.y
}

private fun landmarkOrNull(pose: Pose, type: Int, minimum: Float): PoseLandmark? =
    pose.getPoseLandmark(type)?.takeIf { it.inFrameLikelihood >= minimum }

private fun bestLandmark(pose: Pose, firstType: Int, secondType: Int): PoseLandmark? =
    listOfNotNull(pose.getPoseLandmark(firstType), pose.getPoseLandmark(secondType))
        .filter { it.inFrameLikelihood >= 0.52f }
        .maxByOrNull { it.inFrameLikelihood }

private fun distance(first: PoseLandmark, second: PoseLandmark): Float {
    val dx = first.position.x - second.position.x
    val dy = first.position.y - second.position.y
    return sqrt(dx * dx + dy * dy)
}

private fun pointLineDistance(point: PoseLandmark, lineStart: PoseLandmark, lineEnd: PoseLandmark): Float {
    val px = point.position.x
    val py = point.position.y
    val x1 = lineStart.position.x
    val y1 = lineStart.position.y
    val x2 = lineEnd.position.x
    val y2 = lineEnd.position.y
    val numerator = abs((y2 - y1) * px - (x2 - x1) * py + x2 * y1 - y2 * x1)
    val denominator = sqrt((y2 - y1) * (y2 - y1) + (x2 - x1) * (x2 - x1)).coerceAtLeast(1f)
    return numerator / denominator
}

private fun jointAngle(first: PoseLandmark, middle: PoseLandmark, last: PoseLandmark): Float {
    val firstAngle = atan2(
        (first.position.y - middle.position.y).toDouble(),
        (first.position.x - middle.position.x).toDouble()
    )
    val secondAngle = atan2(
        (last.position.y - middle.position.y).toDouble(),
        (last.position.x - middle.position.x).toDouble()
    )
    var angle = abs(Math.toDegrees(secondAngle - firstAngle)).toFloat()
    if (angle > 180f) angle = 360f - angle
    return angle
}

private fun missing(title: String, feedback: String) = RogPoseDetection(
    phase = RogRepPhase.INVALID,
    title = "$title: настройка камеры",
    feedback = feedback,
    confidence = 0f,
    valid = false
)
