package com.example.activitypet.phone

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.AspectRatio
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.example.activitypet.engine.AppLanguage
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

internal enum class TrainingActivityMode { EXERCISE, YOGA }

internal enum class YogaPoseId(
    val title: String,
    val icon: String,
    val shortHint: String,
    val cameraHint: String,
) {
    MOUNTAIN(
        title = "Mountain pose",
        icon = "🧘",
        shortHint = "Stand tall with straight legs and relaxed arms.",
        cameraHint = "Face the front camera and keep your whole body visible.",
    ),
    STAR(
        title = "Star pose",
        icon = "⭐",
        shortHint = "Spread your feet and extend both arms to the sides.",
        cameraHint = "Face the front camera with wrists and ankles inside the frame.",
    ),
    GODDESS(
        title = "Goddess pose",
        icon = "🌙",
        shortHint = "Take a wide stance, bend both knees and raise your arms.",
        cameraHint = "Face the front camera and keep both feet fully visible.",
    ),
    WARRIOR_LEFT(
        title = "Warrior II — left",
        icon = "⚔️",
        shortHint = "Bend the left knee, straighten the right leg and open the arms.",
        cameraHint = "Face the front camera and keep a wide stance in the frame.",
    ),
    WARRIOR_RIGHT(
        title = "Warrior II — right",
        icon = "⚔️",
        shortHint = "Bend the right knee, straighten the left leg and open the arms.",
        cameraHint = "Face the front camera and keep a wide stance in the frame.",
    ),
}

private enum class YogaHoldPhase {
    SEARCHING,
    POSE_ENTERED,
    CONFIRMING,
    HOLDING,
    COMPLETED,
}

private enum class MoveNetPart {
    NOSE,
    LEFT_EYE,
    RIGHT_EYE,
    LEFT_EAR,
    RIGHT_EAR,
    LEFT_SHOULDER,
    RIGHT_SHOULDER,
    LEFT_ELBOW,
    RIGHT_ELBOW,
    LEFT_WRIST,
    RIGHT_WRIST,
    LEFT_HIP,
    RIGHT_HIP,
    LEFT_KNEE,
    RIGHT_KNEE,
    LEFT_ANKLE,
    RIGHT_ANKLE,
}

private data class MoveNetPoint(
    val x: Float,
    val y: Float,
    val score: Float,
)

private data class MoveNetPose(
    val points: Map<MoveNetPart, MoveNetPoint> = emptyMap(),
    val sourceWidth: Int = 1,
    val sourceHeight: Int = 1,
    val mirrored: Boolean = true,
    val averageScore: Float = 0f,
)

private data class YogaPoseEvaluation(
    val matched: Boolean = false,
    val confidence: Float = 0f,
    val feedback: String = "Step into the frame.",
    val voiceCue: PawHeroVoiceCue? = PawHeroVoiceCue.ENTER_FRAME,
)

private data class PoseRule(
    val feedback: String,
    val score: Float,
    val critical: Boolean = false,
    val voiceCue: PawHeroVoiceCue = PawHeroVoiceCue.ADJUST_POSITION,
)

private data class NormalizedPoint(val x: Float, val y: Float)

@Composable
internal fun FriendlyTrainingModeSwitcher(
    selected: TrainingActivityMode,
    language: AppLanguage,
    onSelected: (TrainingActivityMode) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = FriendlyUi.InkPanel,
        border = BorderStroke(1.dp, FriendlyUi.Outline),
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            TrainingModeButton(
                label = uiTranslate(language, "Exercises"),
                iconRes = R.drawable.ic_ai_exercises,
                selected = selected == TrainingActivityMode.EXERCISE,
                accent = FriendlyUi.Cyan,
                modifier = Modifier.weight(1f),
                onClick = { onSelected(TrainingActivityMode.EXERCISE) },
            )
            TrainingModeButton(
                label = uiTranslate(language, "Yoga"),
                iconRes = R.drawable.ic_ai_yoga,
                selected = selected == TrainingActivityMode.YOGA,
                accent = FriendlyUi.Cyan,
                modifier = Modifier.weight(1f),
                onClick = { onSelected(TrainingActivityMode.YOGA) },
            )
        }
    }
}

@Composable
internal fun FriendlyVoiceCoachToggle(
    enabled: Boolean,
    language: AppLanguage,
    onEnabledChange: (Boolean) -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .clickable { onEnabledChange(!enabled) },
        shape = RoundedCornerShape(15.dp),
        color = if (enabled) FriendlyUi.Mint else FriendlyUi.SurfaceMuted,
        border = BorderStroke(
            1.dp,
            if (enabled) FriendlyUi.Green.copy(alpha = 0.34f) else FriendlyUi.Outline,
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Text(if (enabled) "🔊" else "🔇", fontSize = 16.sp)
            Column(modifier = Modifier.weight(1f)) {
                Text(uiTranslate(language, "Voice coach"), color = FriendlyUi.Text, fontSize = 10.sp, fontWeight = FontWeight.Black)
                Text(uiTranslate(language, "Calm female voice · Russian"), color = FriendlyUi.TextSecondary, fontSize = 8.sp, fontWeight = FontWeight.SemiBold)
            }
            Text(
                if (enabled) uiTranslate(language, "ON") else uiTranslate(language, "OFF"),
                color = if (enabled) FriendlyUi.Green else FriendlyUi.TextMuted,
                fontSize = 8.sp,
                fontWeight = FontWeight.Black,
            )
        }
    }
}

@Composable
private fun TrainingModeButton(
    label: String,
    iconRes: Int,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .height(42.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(6.dp),
        color = if (selected) accent.copy(alpha = 0.14f) else Color.Transparent,
        border = BorderStroke(1.dp, if (selected) accent.copy(alpha = 0.78f) else Color.Transparent),
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Image(
                painter = painterResource(id = iconRes),
                contentDescription = label,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                label,
                color = if (selected) accent else FriendlyUi.CreamText.copy(alpha = 0.72f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
            )
        }
    }
}

@Composable
internal fun YogaTrainingTab(
    modifier: Modifier = Modifier,
    language: AppLanguage,
    voiceCoachEnabled: Boolean,
    onVoiceCoachEnabledChange: (Boolean) -> Unit,
    onSessionCompleted: (verifiedHoldSeconds: Int, completedPoses: Int) -> Unit,
) {
    val context = LocalContext.current
    val voiceCoach = remember(context) { PawHeroVoiceCoach(context) }
    var selectedPose by rememberSaveable { mutableStateOf(YogaPoseId.MOUNTAIN) }
    var selectedDurationSeconds by rememberSaveable { mutableStateOf(60) }
    var showYogaSetup by rememberSaveable { mutableStateOf(false) }
    var sessionActive by rememberSaveable { mutableStateOf(false) }
    var showResult by rememberSaveable { mutableStateOf(false) }
    var resultSeconds by rememberSaveable { mutableStateOf(0) }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED,
        )
    }

    DisposableEffect(voiceCoach) {
        onDispose { voiceCoach.close() }
    }
    DisposableEffect(voiceCoachEnabled) {
        if (!voiceCoachEnabled) voiceCoach.stop()
        onDispose { }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
        if (granted) {
            sessionActive = true
            if (voiceCoachEnabled) voiceCoach.play(PawHeroVoiceCue.STARTING_WORKOUT, force = true)
        }
    }

    fun startYoga() {
        if (hasCameraPermission) {
            sessionActive = true
            if (voiceCoachEnabled) voiceCoach.play(PawHeroVoiceCue.STARTING_WORKOUT, force = true)
        }
        else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)) {
                Text(
                    uiTranslate(language, "Choose a pose"),
                    color = FriendlyUi.Text,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Black,
                )
                Text(
                    uiTranslate(language, "Select an activity and continue"),
                    color = FriendlyUi.TextSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        items(YogaPoseId.entries.toList().chunked(2)) { rowPoses ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowPoses.forEach { pose ->
                    YogaPoseChoiceCard(
                        pose = pose,
                        language = language,
                        selected = pose == selectedPose,
                        modifier = Modifier.weight(1f),
                        onClick = { selectedPose = pose },
                    )
                }
                if (rowPoses.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        item {
            FriendlyCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp,
                color = FriendlyUi.Surface,
                padding = PaddingValues(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        modifier = Modifier.size(44.dp),
                        shape = RoundedCornerShape(15.dp),
                        color = FriendlyUi.Mint,
                    ) {
                        Box(contentAlignment = Alignment.Center) { Text(selectedPose.icon, fontSize = 22.sp) }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            uiTranslate(language, selectedPose.title),
                            color = FriendlyUi.Text,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                        )
                        Text(
                            uiTranslate(language, "MoveNet Thunder checks the pose on your device"),
                            color = FriendlyUi.TextSecondary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                Spacer(Modifier.height(11.dp))
                FriendlyPrimaryButton(
                    text = uiTranslate(language, "Continue"),
                    icon = "›",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { showYogaSetup = true },
                )
            }
        }
    }

    if (showYogaSetup) {
        AlertDialog(
            onDismissRequest = { showYogaSetup = false },
            icon = { Text(selectedPose.icon, fontSize = 30.sp) },
            title = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        uiTranslate(language, selectedPose.title),
                        color = FriendlyUi.Text,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        uiTranslate(language, "Yoga setup"),
                        color = FriendlyUi.TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        uiTranslate(language, selectedPose.shortHint),
                        color = FriendlyUi.TextSecondary,
                        fontSize = 10.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        uiTranslate(language, "Hold duration"),
                        color = FriendlyUi.Text,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(60, 90, 120).forEach { seconds ->
                            YogaDurationChip(
                                seconds = seconds,
                                selected = selectedDurationSeconds == seconds,
                                modifier = Modifier.weight(1f),
                                onClick = { selectedDurationSeconds = seconds },
                            )
                        }
                    }
                    FriendlyVoiceCoachToggle(
                        enabled = voiceCoachEnabled,
                        language = language,
                        onEnabledChange = onVoiceCoachEnabledChange,
                    )
                    Text(
                        uiTranslate(language, "The camera recognizes the pose but does not provide a medical assessment. Stop if you feel pain or dizziness."),
                        color = FriendlyUi.TextMuted,
                        fontSize = 9.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showYogaSetup = false
                        startYoga()
                    },
                ) {
                    Text(
                        if (hasCameraPermission) uiTranslate(language, "Start yoga")
                        else uiTranslate(language, "Allow camera and start"),
                        color = FriendlyUi.Green,
                        fontWeight = FontWeight.Black,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showYogaSetup = false }) {
                    Text(uiTranslate(language, "Cancel"), fontWeight = FontWeight.Bold)
                }
            },
        )
    }

    if (sessionActive) {
        YogaActiveSessionDialog(
            language = language,
            pose = selectedPose,
            targetSeconds = selectedDurationSeconds,
            voiceCoach = voiceCoach,
            voiceCoachEnabled = voiceCoachEnabled,
            onCancel = {
                if (voiceCoachEnabled) voiceCoach.play(PawHeroVoiceCue.WORKOUT_STOPPED, force = true)
                sessionActive = false
            },
            onComplete = { verifiedSeconds ->
                if (voiceCoachEnabled) voiceCoach.play(PawHeroVoiceCue.EXERCISE_COMPLETE, force = true)
                sessionActive = false
                resultSeconds = verifiedSeconds
                showResult = true
                onSessionCompleted(verifiedSeconds, 1)
            },
        )
    }

    if (showResult) {
        AlertDialog(
            onDismissRequest = { showResult = false },
            icon = { Text("✨", fontSize = 30.sp) },
            title = { Text(uiTranslate(language, "Yoga pose completed"), fontWeight = FontWeight.Black) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(uiTranslate(language, selectedPose.title), fontWeight = FontWeight.Bold)
                    Text("${uiTranslate(language, "Verified hold")}: ${formatYogaTime(resultSeconds)}")
                    Text(uiTranslate(language, "The result was added to today's activity."), color = FriendlyUi.TextSecondary)
                }
            },
            confirmButton = {
                TextButton(onClick = { showResult = false }) { Text(uiTranslate(language, "Done"), fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showResult = false
                        startYoga()
                    },
                ) { Text(uiTranslate(language, "Repeat"), fontWeight = FontWeight.Bold) }
            },
        )
    }
}

@Composable
private fun YogaPoseChoiceCard(
    pose: YogaPoseId,
    language: AppLanguage,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .height(92.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(17.dp),
        color = if (selected) FriendlyUi.Mint else FriendlyUi.Surface,
        border = BorderStroke(1.dp, if (selected) FriendlyUi.Green.copy(alpha = 0.45f) else FriendlyUi.Outline),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(pose.icon, fontSize = 20.sp)
            Spacer(Modifier.height(4.dp))
            Text(
                uiTranslate(language, pose.title),
                color = if (selected) FriendlyUi.Green else FriendlyUi.Text,
                fontSize = 10.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.Black,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun YogaDurationChip(
    seconds: Int,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .height(44.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) FriendlyUi.Green else FriendlyUi.SurfaceMuted,
        border = BorderStroke(1.dp, if (selected) FriendlyUi.Green else FriendlyUi.Outline),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                formatYogaTime(seconds),
                color = if (selected) Color(0xFF101525) else FriendlyUi.Text,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
            )
        }
    }
}

@Composable
private fun YogaActiveSessionDialog(
    language: AppLanguage,
    pose: YogaPoseId,
    targetSeconds: Int,
    voiceCoach: PawHeroVoiceCoach,
    voiceCoachEnabled: Boolean,
    onCancel: () -> Unit,
    onComplete: (verifiedSeconds: Int) -> Unit,
) {
    var phase by remember(pose, targetSeconds) { mutableStateOf(YogaHoldPhase.SEARCHING) }
    var evaluation by remember(pose, targetSeconds) { mutableStateOf(YogaPoseEvaluation()) }
    var poseFrame by remember(pose, targetSeconds) { mutableStateOf(MoveNetPose()) }
    var verifiedHoldMs by rememberSaveable(pose, targetSeconds) { mutableLongStateOf(0L) }
    var phaseStartedAtMs by remember(pose, targetSeconds) { mutableLongStateOf(0L) }
    var mismatchStartedAtMs by remember(pose, targetSeconds) { mutableLongStateOf(0L) }
    var lastFrameAtMs by remember(pose, targetSeconds) { mutableLongStateOf(0L) }
    var completionDelivered by remember(pose, targetSeconds) { mutableStateOf(false) }
    var modelError by remember(pose, targetSeconds) { mutableStateOf<String?>(null) }
    var showStopConfirmation by rememberSaveable { mutableStateOf(false) }
    var liveConfidence by remember { mutableFloatStateOf(0f) }
    val correctionVoiceGate = remember(pose, targetSeconds) { StableVoiceCueGate(stableForMs = 950L) }
    var poseLostAnnounced by remember(pose, targetSeconds) { mutableStateOf(false) }
    var thirtySecondsAnnounced by remember(pose, targetSeconds) { mutableStateOf(false) }
    var tenSecondsAnnounced by remember(pose, targetSeconds) { mutableStateOf(false) }

    val targetMs = targetSeconds * 1_000L
    val progress = (verifiedHoldMs.toFloat() / targetMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
    val remainingSeconds = ((targetMs - verifiedHoldMs).coerceAtLeast(0L) / 1_000L).toInt()

    fun processPose(nextPose: MoveNetPose, nextEvaluation: YogaPoseEvaluation) {
        val now = SystemClock.elapsedRealtime()
        val frameDelta = if (lastFrameAtMs == 0L) 0L else (now - lastFrameAtMs).coerceIn(0L, 250L)
        lastFrameAtMs = now
        poseFrame = nextPose
        evaluation = nextEvaluation
        liveConfidence = nextEvaluation.confidence

        if (nextEvaluation.matched) {
            correctionVoiceGate.reset()
            poseLostAnnounced = false
            mismatchStartedAtMs = 0L
            when (phase) {
                YogaHoldPhase.SEARCHING -> {
                    phase = YogaHoldPhase.POSE_ENTERED
                    phaseStartedAtMs = now
                    if (voiceCoachEnabled) {
                        voiceCoach.play(PawHeroVoiceCue.POSE_RECOGNIZED_HOLD_POSITION)
                    }
                }
                YogaHoldPhase.POSE_ENTERED -> {
                    if (now - phaseStartedAtMs >= 350L) {
                        phase = YogaHoldPhase.CONFIRMING
                        phaseStartedAtMs = now
                    }
                }
                YogaHoldPhase.CONFIRMING -> {
                    if (now - phaseStartedAtMs >= 1_500L) {
                        phase = YogaHoldPhase.HOLDING
                        phaseStartedAtMs = now
                        if (voiceCoachEnabled) {
                            voiceCoach.play(PawHeroVoiceCue.GREAT_KEEP_HOLDING_POSE)
                        }
                    }
                }
                YogaHoldPhase.HOLDING -> {
                    verifiedHoldMs = (verifiedHoldMs + frameDelta).coerceAtMost(targetMs)
                    val voiceRemainingSeconds = ((targetMs - verifiedHoldMs).coerceAtLeast(0L) / 1_000L).toInt()
                    if (!thirtySecondsAnnounced && targetSeconds > 30 && voiceRemainingSeconds <= 30) {
                        thirtySecondsAnnounced = true
                        if (voiceCoachEnabled) voiceCoach.play(PawHeroVoiceCue.THIRTY_SECONDS_REMAINING)
                    }
                    if (!tenSecondsAnnounced && voiceRemainingSeconds <= 10) {
                        tenSecondsAnnounced = true
                        if (voiceCoachEnabled) voiceCoach.play(PawHeroVoiceCue.TEN_SECONDS_REMAINING)
                    }
                    if (verifiedHoldMs >= targetMs && !completionDelivered) {
                        phase = YogaHoldPhase.COMPLETED
                        completionDelivered = true
                        onComplete(targetSeconds)
                    }
                }
                YogaHoldPhase.COMPLETED -> Unit
            }
        } else {
            if (mismatchStartedAtMs == 0L) mismatchStartedAtMs = now
            val missingForMs = now - mismatchStartedAtMs
            if (voiceCoachEnabled && phase != YogaHoldPhase.HOLDING) {
                correctionVoiceGate.observe(nextEvaluation.voiceCue, now)?.let { cue ->
                    voiceCoach.play(cue)
                }
            }
            when (phase) {
                YogaHoldPhase.POSE_ENTERED,
                YogaHoldPhase.CONFIRMING -> {
                    if (missingForMs > 600L) {
                        phase = YogaHoldPhase.SEARCHING
                        phaseStartedAtMs = 0L
                    }
                }
                YogaHoldPhase.HOLDING -> {
                    // Brief landmark jitter does not erase a valid hold. After one
                    // second the timer pauses and the pose must be confirmed again.
                    if (missingForMs > 1_000L) {
                        if (voiceCoachEnabled && !poseLostAnnounced) {
                            poseLostAnnounced = true
                            voiceCoach.play(PawHeroVoiceCue.POSE_LOST_ADJUST_POSITION, force = true)
                        }
                        phase = YogaHoldPhase.SEARCHING
                        phaseStartedAtMs = 0L
                    }
                }
                YogaHoldPhase.SEARCHING,
                YogaHoldPhase.COMPLETED -> Unit
            }
        }
    }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            MoveNetYogaCameraPreview(
                modifier = Modifier.matchParentSize(),
                targetPose = pose,
                onPoseResult = ::processPose,
                onError = { modelError = it },
            )
            MoveNetPoseOverlay(
                pose = poseFrame,
                matched = evaluation.matched,
                modifier = Modifier.matchParentSize(),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0f to Color.Black.copy(alpha = 0.68f),
                                0.22f to Color.Transparent,
                                0.68f to Color.Transparent,
                                1f to Color.Black.copy(alpha = 0.78f),
                            ),
                        ),
                    ),
            )

            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(17.dp),
                    color = Color.Black.copy(alpha = 0.58f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(pose.icon, fontSize = 20.sp)
                        Column {
                            Text(uiTranslate(language, pose.title), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Black)
                            Text(if (language == AppLanguage.RU) "Помощник позы" else "Pose guide", color = Color.White.copy(alpha = 0.68f), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                Surface(
                    modifier = Modifier.clickable { showStopConfirmation = true },
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFD94B45).copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                ) {
                    Text(
                        uiTranslate(language, "Stop"),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 88.dp),
                shape = RoundedCornerShape(26.dp),
                color = Color.Black.copy(alpha = 0.60f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 26.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        formatYogaTime(remainingSeconds),
                        color = Color.White,
                        fontSize = 39.sp,
                        lineHeight = 42.sp,
                        fontWeight = FontWeight.Black,
                    )
                    Text(
                        uiTranslate(language, if (phase == YogaHoldPhase.HOLDING) "HOLD" else "READY"),
                        color = if (phase == YogaHoldPhase.HOLDING) Color(0xFFA3C5B3) else Color.White.copy(alpha = 0.70f),
                        fontSize = 9.sp,
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                shape = RoundedCornerShape(22.dp),
                color = Color.Black.copy(alpha = 0.68f),
                border = BorderStroke(
                    1.dp,
                    if (evaluation.matched) FriendlyUi.Green.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.18f),
                ),
            ) {
                Column(modifier = Modifier.padding(horizontal = 15.dp, vertical = 13.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            modifier = Modifier.size(36.dp),
                            shape = CircleShape,
                            color = if (evaluation.matched) FriendlyUi.Green else Color(0xFFFFB14A),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(if (evaluation.matched) "✓" else "○", color = Color(0xFF101525), fontWeight = FontWeight.Black)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                uiTranslate(language, yogaPhaseText(phase)),
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                            )
                            Text(
                                uiTranslate(language, modelError ?: evaluation.feedback),
                                color = Color.White.copy(alpha = 0.75f),
                                fontSize = 10.sp,
                                lineHeight = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                            )
                        }
                        Text(
                            "${(liveConfidence * 100).roundToInt()}%",
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = progress,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(CircleShape),
                        color = FriendlyUi.Green,
                        trackColor = Color.White.copy(alpha = 0.14f),
                        strokeCap = StrokeCap.Round,
                    )
                }
            }
        }
    }

    if (showStopConfirmation) {
        AlertDialog(
            onDismissRequest = { showStopConfirmation = false },
            title = { Text(uiTranslate(language, "Stop yoga?")) },
            text = { Text(uiTranslate(language, "The current hold will not be saved.")) },
            confirmButton = {
                TextButton(onClick = onCancel) { Text(uiTranslate(language, "Stop"), color = FriendlyUi.Red, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showStopConfirmation = false }) { Text(uiTranslate(language, "Continue"), fontWeight = FontWeight.Bold) }
            },
        )
    }
}

private fun yogaPhaseText(phase: YogaHoldPhase): String = when (phase) {
    YogaHoldPhase.SEARCHING -> "Find the pose"
    YogaHoldPhase.POSE_ENTERED -> "Pose recognized"
    YogaHoldPhase.CONFIRMING -> "Stay still — confirming"
    YogaHoldPhase.HOLDING -> "Hold the pose"
    YogaHoldPhase.COMPLETED -> "Pose completed"
}

private fun formatYogaTime(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val minutes = safe / 60
    val seconds = safe % 60
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}

private fun Context.findYogaLifecycleOwner(): LifecycleOwner? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is LifecycleOwner) return current
        current = current.baseContext
    }
    return current as? LifecycleOwner
}

@SuppressLint("MissingPermission")
@Composable
private fun MoveNetYogaCameraPreview(
    targetPose: YogaPoseId,
    onPoseResult: (MoveNetPose, YogaPoseEvaluation) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = remember(context) { context.findYogaLifecycleOwner() }
    val latestPose = rememberUpdatedState(targetPose)
    val latestResult = rememberUpdatedState(onPoseResult)
    val latestError = rememberUpdatedState(onError)
    val engine = remember { runCatching { MoveNetThunderEngine(context) } }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val released = remember { AtomicBoolean(false) }
    val engineClosed = remember { AtomicBoolean(false) }
    val boundProvider = remember { AtomicReference<ProcessCameraProvider?>(null) }
    val boundAnalysis = remember { AtomicReference<ImageAnalysis?>(null) }

    fun closeEngineOnce() {
        if (engineClosed.compareAndSet(false, true)) {
            engine.getOrNull()?.close()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            // MoveNet's native Interpreter must never be closed while an inference
            // is still running. Stop CameraX first, then enqueue cleanup on the same
            // single-thread executor so it runs after the current frame finishes.
            released.set(true)
            boundAnalysis.getAndSet(null)?.clearAnalyzer()
            boundProvider.getAndSet(null)?.let { provider ->
                runCatching { provider.unbindAll() }
            }
            runCatching {
                analysisExecutor.execute(::closeEngineOnce)
                analysisExecutor.shutdown()
            }.onFailure {
                closeEngineOnce()
            }
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { viewContext ->
            PreviewView(viewContext).apply {
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                scaleType = PreviewView.ScaleType.FIT_CENTER

                val owner = lifecycleOwner
                val moveNet = engine.getOrElse {
                    latestError.value("MoveNet Thunder could not be loaded.")
                    return@apply
                }
                if (owner == null) {
                    latestError.value("Camera lifecycle is unavailable.")
                    return@apply
                }

                val providerFuture = ProcessCameraProvider.getInstance(viewContext)
                val isProcessing = AtomicBoolean(false)
                val isFrontCamera = AtomicBoolean(true)
                val lastAnalysisAt = AtomicLong(0L)
                val mainExecutor = ContextCompat.getMainExecutor(viewContext)

                providerFuture.addListener(
                    {
                        if (released.get()) return@addListener
                        runCatching {
                            val provider = providerFuture.get()
                            if (released.get()) return@runCatching
                            boundProvider.set(provider)
                            val preview = Preview.Builder()
                                .setTargetAspectRatio(AspectRatio.RATIO_4_3)
                                .build()
                                .also { it.setSurfaceProvider(surfaceProvider) }
                            val analysis = ImageAnalysis.Builder()
                                .setTargetAspectRatio(AspectRatio.RATIO_4_3)
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                                .build()
                            boundAnalysis.set(analysis)
                            analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                                if (released.get()) {
                                    imageProxy.close()
                                    return@setAnalyzer
                                }
                                val now = SystemClock.elapsedRealtime()
                                val previous = lastAnalysisAt.get()
                                // Static yoga does not need rep-counter framerate. Limiting
                                // inference to ~10 FPS keeps Thunder responsive and cooler.
                                if (now - previous < 100L || !lastAnalysisAt.compareAndSet(previous, now)) {
                                    imageProxy.close()
                                    return@setAnalyzer
                                }
                                if (!isProcessing.compareAndSet(false, true)) {
                                    imageProxy.close()
                                    return@setAnalyzer
                                }

                                try {
                                    runCatching {
                                        imageProxy.toUprightBitmap().useBitmap { bitmap ->
                                            val pose = moveNet.estimate(bitmap, mirrored = isFrontCamera.get())
                                            val evaluation = evaluateYogaPose(pose, latestPose.value)
                                            mainExecutor.execute {
                                                if (!released.get()) latestResult.value(pose, evaluation)
                                            }
                                        }
                                    }.onFailure { error ->
                                        mainExecutor.execute {
                                            if (!released.get()) {
                                                latestError.value(error.message ?: "MoveNet inference failed.")
                                            }
                                        }
                                    }
                                } finally {
                                    isProcessing.set(false)
                                    imageProxy.close()
                                }
                            }

                            if (released.get()) {
                                analysis.clearAnalyzer()
                                boundAnalysis.compareAndSet(analysis, null)
                                boundProvider.compareAndSet(provider, null)
                                return@runCatching
                            }
                            provider.unbindAll()
                            runCatching {
                                provider.bindToLifecycle(
                                    owner,
                                    CameraSelector.DEFAULT_FRONT_CAMERA,
                                    preview,
                                    analysis,
                                )
                            }.recoverCatching {
                                provider.unbindAll()
                                isFrontCamera.set(false)
                                provider.bindToLifecycle(
                                    owner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    analysis,
                                )
                            }.getOrThrow()
                        }.onFailure {
                            if (!released.get()) {
                                latestError.value(it.message ?: "Camera could not be started.")
                            }
                        }
                    },
                    mainExecutor,
                )
            }
        },
    )
}

private inline fun Bitmap.useBitmap(block: (Bitmap) -> Unit) {
    try {
        block(this)
    } finally {
        if (!isRecycled) recycle()
    }
}

private fun ImageProxy.toUprightBitmap(): Bitmap {
    val source = toBitmap()
    val rotation = imageInfo.rotationDegrees
    if (rotation == 0) return source
    val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
    val rotated = Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    if (rotated !== source) source.recycle()
    return rotated
}

private class MoveNetThunderEngine(context: Context) : AutoCloseable {
    companion object {
        private const val MODEL_ASSET = "movenet_singlepose_thunder.tflite"
        private const val MODEL_SIZE = 256
        private const val KEYPOINT_COUNT = 17
    }

    private val interpreter = Interpreter(
        loadMappedModel(context, MODEL_ASSET),
        Interpreter.Options().apply { setNumThreads(4) },
    )
    private val inputBuffer: ByteBuffer = ByteBuffer
        .allocateDirect(MODEL_SIZE * MODEL_SIZE * 3 * 4)
        .order(ByteOrder.nativeOrder())
    private val pixels = IntArray(MODEL_SIZE * MODEL_SIZE)
    private val output = Array(1) { Array(1) { Array(KEYPOINT_COUNT) { FloatArray(3) } } }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    fun estimate(source: Bitmap, mirrored: Boolean): MoveNetPose {
        val sourceWidth = source.width.coerceAtLeast(1)
        val sourceHeight = source.height.coerceAtLeast(1)
        val scale = min(MODEL_SIZE.toFloat() / sourceWidth, MODEL_SIZE.toFloat() / sourceHeight)
        val drawnWidth = sourceWidth * scale
        val drawnHeight = sourceHeight * scale
        val offsetX = (MODEL_SIZE - drawnWidth) / 2f
        val offsetY = (MODEL_SIZE - drawnHeight) / 2f

        val modelBitmap = Bitmap.createBitmap(MODEL_SIZE, MODEL_SIZE, Bitmap.Config.ARGB_8888)
        try {
            val canvas = AndroidCanvas(modelBitmap)
            canvas.drawColor(AndroidColor.BLACK)
            canvas.drawBitmap(
                source,
                null,
                RectF(offsetX, offsetY, offsetX + drawnWidth, offsetY + drawnHeight),
                paint,
            )
            modelBitmap.getPixels(pixels, 0, MODEL_SIZE, 0, 0, MODEL_SIZE, MODEL_SIZE)
            inputBuffer.rewind()
            pixels.forEach { pixel ->
                inputBuffer.putFloat(((pixel shr 16) and 0xFF).toFloat())
                inputBuffer.putFloat(((pixel shr 8) and 0xFF).toFloat())
                inputBuffer.putFloat((pixel and 0xFF).toFloat())
            }
            inputBuffer.rewind()
            interpreter.run(inputBuffer, output)
        } finally {
            modelBitmap.recycle()
        }

        val points = MoveNetPart.entries.mapIndexed { index, part ->
            val yInModel = output[0][0][index][0] * MODEL_SIZE
            val xInModel = output[0][0][index][1] * MODEL_SIZE
            val score = output[0][0][index][2].coerceIn(0f, 1f)
            val x = ((xInModel - offsetX) / scale / sourceWidth).coerceIn(0f, 1f)
            val y = ((yInModel - offsetY) / scale / sourceHeight).coerceIn(0f, 1f)
            part to MoveNetPoint(x = x, y = y, score = score)
        }.toMap()
        return MoveNetPose(
            points = points,
            sourceWidth = sourceWidth,
            sourceHeight = sourceHeight,
            mirrored = mirrored,
            averageScore = points.values.map { it.score }.average().toFloat(),
        )
    }

    override fun close() {
        interpreter.close()
    }

    private fun loadMappedModel(context: Context, assetName: String): MappedByteBuffer {
        context.assets.openFd(assetName).use { descriptor ->
            FileInputStream(descriptor.fileDescriptor).use { stream ->
                return stream.channel.map(
                    FileChannel.MapMode.READ_ONLY,
                    descriptor.startOffset,
                    descriptor.declaredLength,
                )
            }
        }
    }
}

private fun evaluateYogaPose(pose: MoveNetPose, target: YogaPoseId): YogaPoseEvaluation {
    val required = listOf(
        MoveNetPart.LEFT_SHOULDER,
        MoveNetPart.RIGHT_SHOULDER,
        MoveNetPart.LEFT_ELBOW,
        MoveNetPart.RIGHT_ELBOW,
        MoveNetPart.LEFT_WRIST,
        MoveNetPart.RIGHT_WRIST,
        MoveNetPart.LEFT_HIP,
        MoveNetPart.RIGHT_HIP,
        MoveNetPart.LEFT_KNEE,
        MoveNetPart.RIGHT_KNEE,
        MoveNetPart.LEFT_ANKLE,
        MoveNetPart.RIGHT_ANKLE,
    )
    val visible = required.mapNotNull { pose.points[it] }.count { it.score >= 0.28f }
    if (visible < 10) {
        return YogaPoseEvaluation(
            matched = false,
            confidence = (visible / required.size.toFloat()).coerceIn(0f, 1f),
            feedback = "Step farther back so your full body is visible.",
            voiceCue = PawHeroVoiceCue.MOVE_BACK_FULL_BODY,
        )
    }

    val leftShoulder = pose.point(MoveNetPart.LEFT_SHOULDER) ?: return YogaPoseEvaluation()
    val rightShoulder = pose.point(MoveNetPart.RIGHT_SHOULDER) ?: return YogaPoseEvaluation()
    val leftElbow = pose.point(MoveNetPart.LEFT_ELBOW) ?: return YogaPoseEvaluation()
    val rightElbow = pose.point(MoveNetPart.RIGHT_ELBOW) ?: return YogaPoseEvaluation()
    val leftWrist = pose.point(MoveNetPart.LEFT_WRIST) ?: return YogaPoseEvaluation()
    val rightWrist = pose.point(MoveNetPart.RIGHT_WRIST) ?: return YogaPoseEvaluation()
    val leftHip = pose.point(MoveNetPart.LEFT_HIP) ?: return YogaPoseEvaluation()
    val rightHip = pose.point(MoveNetPart.RIGHT_HIP) ?: return YogaPoseEvaluation()
    val leftKnee = pose.point(MoveNetPart.LEFT_KNEE) ?: return YogaPoseEvaluation()
    val rightKnee = pose.point(MoveNetPart.RIGHT_KNEE) ?: return YogaPoseEvaluation()
    val leftAnkle = pose.point(MoveNetPart.LEFT_ANKLE) ?: return YogaPoseEvaluation()
    val rightAnkle = pose.point(MoveNetPart.RIGHT_ANKLE) ?: return YogaPoseEvaluation()

    val midShoulders = midpoint(leftShoulder, rightShoulder)
    val midHips = midpoint(leftHip, rightHip)
    val torsoLength = distance(midShoulders, midHips).coerceAtLeast(0.08f)
    val shoulderWidth = distance(leftShoulder, rightShoulder).coerceAtLeast(0.06f)
    val stanceRatio = distance(leftAnkle, rightAnkle) / shoulderWidth
    val wristSpanRatio = distance(leftWrist, rightWrist) / shoulderWidth
    val leftKneeAngle = angle(leftHip, leftKnee, leftAnkle)
    val rightKneeAngle = angle(rightHip, rightKnee, rightAnkle)
    val leftElbowAngle = angle(leftShoulder, leftElbow, leftWrist)
    val rightElbowAngle = angle(rightShoulder, rightElbow, rightWrist)
    val torsoLean = abs(midShoulders.x - midHips.x) / torsoLength
    val armsLevel = max(abs(leftWrist.y - leftShoulder.y), abs(rightWrist.y - rightShoulder.y)) / torsoLength
    val visibilityScore = required.mapNotNull { pose.points[it]?.score }.average().toFloat().rescale(0.20f, 0.65f)

    val common = mutableListOf(
        PoseRule(
            "Step farther back so your full body is visible.",
            visibilityScore,
            critical = true,
            voiceCue = PawHeroVoiceCue.MOVE_BACK_FULL_BODY,
        ),
        PoseRule(
            "Keep your torso upright.",
            scoreMax(torsoLean, 0.26f, 0.38f),
            voiceCue = PawHeroVoiceCue.KEEP_TORSO_STRAIGHT,
        ),
    )

    val rules = when (target) {
        YogaPoseId.MOUNTAIN -> common + listOf(
            PoseRule("Straighten your left leg.", scoreMin(leftKneeAngle, 154f, 138f), voiceCue = PawHeroVoiceCue.STRAIGHTEN_LEFT_LEG),
            PoseRule("Straighten your right leg.", scoreMin(rightKneeAngle, 154f, 138f), voiceCue = PawHeroVoiceCue.STRAIGHTEN_RIGHT_LEG),
            PoseRule("Bring your feet a little closer.", scoreMax(stanceRatio, 1.35f, 1.9f), voiceCue = PawHeroVoiceCue.MOVE_FEET_CLOSER),
            PoseRule(
                "Lower your arms alongside your body.",
                scoreBoolean(leftWrist.y > leftElbow.y && rightWrist.y > rightElbow.y),
                voiceCue = PawHeroVoiceCue.LOWER_ARMS_ALONG_BODY,
            ),
        )
        YogaPoseId.STAR -> common + listOf(
            PoseRule("Spread your feet wider.", scoreMin(stanceRatio, 1.75f, 1.30f), voiceCue = PawHeroVoiceCue.WIDEN_STANCE),
            PoseRule("Straighten both legs.", min(scoreMin(leftKneeAngle, 150f, 132f), scoreMin(rightKneeAngle, 150f, 132f)), voiceCue = PawHeroVoiceCue.STRAIGHTEN_BOTH_LEGS),
            PoseRule("Extend both arms wider.", scoreMin(wristSpanRatio, 2.35f, 1.70f), voiceCue = PawHeroVoiceCue.SPREAD_ARMS_WIDER),
            PoseRule("Straighten both elbows.", min(scoreMin(leftElbowAngle, 145f, 120f), scoreMin(rightElbowAngle, 145f, 120f)), voiceCue = PawHeroVoiceCue.STRAIGHTEN_BOTH_ELBOWS),
        )
        YogaPoseId.GODDESS -> common + listOf(
            PoseRule("Spread your feet wider.", scoreMin(stanceRatio, 1.75f, 1.35f), voiceCue = PawHeroVoiceCue.WIDEN_STANCE),
            PoseRule("Bend both knees a little more.", min(scoreRange(leftKneeAngle, 72f, 145f, 22f), scoreRange(rightKneeAngle, 72f, 145f, 22f)), voiceCue = PawHeroVoiceCue.BEND_BOTH_LEGS_MORE),
            PoseRule("Open both knees to the sides.", scoreMin(distance(leftKnee, rightKnee) / shoulderWidth, 1.20f, 0.90f), voiceCue = PawHeroVoiceCue.MOVE_KNEES_OUTWARD),
            PoseRule(
                "Raise your hands above your elbows.",
                scoreBoolean(leftWrist.y < leftElbow.y && rightWrist.y < rightElbow.y),
                voiceCue = PawHeroVoiceCue.RAISE_WRISTS_ABOVE_ELBOWS,
            ),
            PoseRule("Bend your elbows to a right angle.", min(scoreRange(leftElbowAngle, 62f, 125f, 28f), scoreRange(rightElbowAngle, 62f, 125f, 28f)), voiceCue = PawHeroVoiceCue.BEND_ELBOWS_90_DEGREES),
        )
        YogaPoseId.WARRIOR_LEFT -> common + warriorRules(
            stanceRatio = stanceRatio,
            armsLevel = armsLevel,
            wristSpanRatio = wristSpanRatio,
            leftElbowAngle = leftElbowAngle,
            rightElbowAngle = rightElbowAngle,
            bentKneeAngle = leftKneeAngle,
            straightKneeAngle = rightKneeAngle,
            sideName = "left",
            bentKneeCue = PawHeroVoiceCue.BEND_LEFT_KNEE_MORE,
        )
        YogaPoseId.WARRIOR_RIGHT -> common + warriorRules(
            stanceRatio = stanceRatio,
            armsLevel = armsLevel,
            wristSpanRatio = wristSpanRatio,
            leftElbowAngle = leftElbowAngle,
            rightElbowAngle = rightElbowAngle,
            bentKneeAngle = rightKneeAngle,
            straightKneeAngle = leftKneeAngle,
            sideName = "right",
            bentKneeCue = PawHeroVoiceCue.BEND_RIGHT_KNEE_MORE,
        )
    }

    val confidence = rules.map { it.score.coerceIn(0f, 1f) }.average().toFloat().coerceIn(0f, 1f)
    val weakest = rules.minByOrNull { it.score }
    val criticalFailed = rules.any { it.critical && it.score < 0.55f }
    val matched = !criticalFailed && confidence >= 0.74f && (weakest?.score ?: 0f) >= 0.40f
    return YogaPoseEvaluation(
        matched = matched,
        confidence = confidence,
        feedback = if (matched) "Pose recognized. Stay steady." else weakest?.feedback ?: "Adjust your position.",
        voiceCue = if (matched) null else weakest?.voiceCue ?: PawHeroVoiceCue.ADJUST_POSITION,
    )
}

private fun warriorRules(
    stanceRatio: Float,
    armsLevel: Float,
    wristSpanRatio: Float,
    leftElbowAngle: Float,
    rightElbowAngle: Float,
    bentKneeAngle: Float,
    straightKneeAngle: Float,
    sideName: String,
    bentKneeCue: PawHeroVoiceCue,
): List<PoseRule> = listOf(
    PoseRule("Spread your feet wider.", scoreMin(stanceRatio, 1.85f, 1.40f), voiceCue = PawHeroVoiceCue.WIDEN_STANCE),
    PoseRule("Raise both arms to shoulder height.", scoreMax(armsLevel, 0.48f, 0.78f), voiceCue = PawHeroVoiceCue.RAISE_ARMS_SHOULDER_LEVEL),
    PoseRule("Extend both arms wider.", scoreMin(wristSpanRatio, 2.30f, 1.70f), voiceCue = PawHeroVoiceCue.SPREAD_ARMS_WIDER),
    PoseRule("Straighten both elbows.", min(scoreMin(leftElbowAngle, 145f, 120f), scoreMin(rightElbowAngle, 145f, 120f)), voiceCue = PawHeroVoiceCue.STRAIGHTEN_BOTH_ELBOWS),
    PoseRule("Bend your $sideName knee a little more.", scoreRange(bentKneeAngle, 72f, 140f, 25f), voiceCue = bentKneeCue),
    PoseRule("Straighten the opposite leg.", scoreMin(straightKneeAngle, 150f, 132f), voiceCue = PawHeroVoiceCue.STRAIGHTEN_OPPOSITE_LEG),
)

private fun MoveNetPose.point(part: MoveNetPart): NormalizedPoint? = points[part]
    ?.takeIf { it.score >= 0.20f }
    ?.let { NormalizedPoint(it.x, it.y) }

private fun midpoint(a: NormalizedPoint, b: NormalizedPoint) = NormalizedPoint(
    x = (a.x + b.x) / 2f,
    y = (a.y + b.y) / 2f,
)

private fun distance(a: NormalizedPoint, b: NormalizedPoint): Float {
    val dx = a.x - b.x
    val dy = a.y - b.y
    return sqrt(dx * dx + dy * dy)
}

private fun angle(a: NormalizedPoint, middle: NormalizedPoint, c: NormalizedPoint): Float {
    val first = atan2((a.y - middle.y).toDouble(), (a.x - middle.x).toDouble())
    val second = atan2((c.y - middle.y).toDouble(), (c.x - middle.x).toDouble())
    var value = abs(Math.toDegrees(second - first)).toFloat()
    if (value > 180f) value = 360f - value
    return value
}

private fun Float.rescale(low: Float, high: Float): Float = ((this - low) / (high - low)).coerceIn(0f, 1f)

private fun scoreMin(value: Float, target: Float, softMinimum: Float): Float = value.rescale(softMinimum, target)

private fun scoreMax(value: Float, target: Float, softMaximum: Float): Float =
    (1f - value.rescale(target, softMaximum)).coerceIn(0f, 1f)

private fun scoreRange(value: Float, minimum: Float, maximum: Float, tolerance: Float): Float = when {
    value in minimum..maximum -> 1f
    value < minimum -> value.rescale(minimum - tolerance, minimum)
    else -> 1f - value.rescale(maximum, maximum + tolerance)
}.coerceIn(0f, 1f)

private fun scoreBoolean(value: Boolean): Float = if (value) 1f else 0f

@Composable
private fun MoveNetPoseOverlay(
    pose: MoveNetPose,
    matched: Boolean,
    modifier: Modifier = Modifier,
) {
    val connections = remember {
        listOf(
            MoveNetPart.LEFT_EAR to MoveNetPart.LEFT_SHOULDER,
            MoveNetPart.RIGHT_EAR to MoveNetPart.RIGHT_SHOULDER,
            MoveNetPart.LEFT_SHOULDER to MoveNetPart.RIGHT_SHOULDER,
            MoveNetPart.LEFT_SHOULDER to MoveNetPart.LEFT_ELBOW,
            MoveNetPart.LEFT_ELBOW to MoveNetPart.LEFT_WRIST,
            MoveNetPart.RIGHT_SHOULDER to MoveNetPart.RIGHT_ELBOW,
            MoveNetPart.RIGHT_ELBOW to MoveNetPart.RIGHT_WRIST,
            MoveNetPart.LEFT_SHOULDER to MoveNetPart.LEFT_HIP,
            MoveNetPart.RIGHT_SHOULDER to MoveNetPart.RIGHT_HIP,
            MoveNetPart.LEFT_HIP to MoveNetPart.RIGHT_HIP,
            MoveNetPart.LEFT_HIP to MoveNetPart.LEFT_KNEE,
            MoveNetPart.LEFT_KNEE to MoveNetPart.LEFT_ANKLE,
            MoveNetPart.RIGHT_HIP to MoveNetPart.RIGHT_KNEE,
            MoveNetPart.RIGHT_KNEE to MoveNetPart.RIGHT_ANKLE,
        )
    }
    Canvas(modifier = modifier) {
        if (pose.points.isEmpty()) return@Canvas
        val sourceW = pose.sourceWidth.toFloat().coerceAtLeast(1f)
        val sourceH = pose.sourceHeight.toFloat().coerceAtLeast(1f)
        val scale = min(size.width / sourceW, size.height / sourceH)
        val drawW = sourceW * scale
        val drawH = sourceH * scale
        val left = (size.width - drawW) / 2f
        val top = (size.height - drawH) / 2f
        val lineColor = if (matched) Color(0xFF9DBBB1) else Color(0xFFE7A05A)

        fun map(point: MoveNetPoint): Offset {
            val normalizedX = if (pose.mirrored) 1f - point.x else point.x
            return Offset(
                x = left + normalizedX * drawW,
                y = top + point.y * drawH,
            )
        }

        connections.forEach { (startPart, endPart) ->
            val start = pose.points[startPart]
            val end = pose.points[endPart]
            if (start != null && end != null && start.score >= 0.25f && end.score >= 0.25f) {
                drawLine(
                    color = lineColor.copy(alpha = 0.88f),
                    start = map(start),
                    end = map(end),
                    strokeWidth = 5f,
                    cap = StrokeCap.Round,
                )
            }
        }
        pose.points.values.forEach { point ->
            if (point.score >= 0.25f) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.95f),
                    radius = 6f,
                    center = map(point),
                )
                drawCircle(
                    color = lineColor,
                    radius = 3.5f,
                    center = map(point),
                )
            }
        }
    }
}
