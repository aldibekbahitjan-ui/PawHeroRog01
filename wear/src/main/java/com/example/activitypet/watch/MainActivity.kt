package com.example.activitypet.watch

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val viewModel: WatchViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val payload by viewModel.payload.collectAsState()
            val language = payload?.language ?: com.example.activitypet.engine.AppLanguage.EN
            var drinkTick by remember { mutableStateOf(0) }

            LaunchedEffect(drinkTick) {
                if (drinkTick > 0) {
                    delay(1200)
                    drinkTick = 0
                }
            }

            AppScaffold {
                ScreenScaffold {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(watchUiText(language, "Fox Cat"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp))

                        if (payload == null) {
                            Card(onClick = { viewModel.requestSync() }) {
                                Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(watchUiText(language, "No sync yet"))
                                    Text(watchUiText(language, "Open phone app once"))
                                }
                            }
                        } else {
                            val p = payload!!
                            val animationState = when {
                                drinkTick > 0 -> FoxCatAnimationState.DRINK
                                p.energy < 40 -> FoxCatAnimationState.SLEEPY
                                p.mood >= 75 -> FoxCatAnimationState.HAPPY
                                else -> FoxCatAnimationState.IDLE
                            }

                            // Питомец с ФОНОМ ЛЕСА
                            Box(
                                modifier = Modifier
                                    .size(160.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(Color.Black),
                                contentAlignment = Alignment.Center
                            ) {
                                ForestBackground(modifier = Modifier.fillMaxSize())
                                FoxCatPet(
                                    evolutionStage = p.evolutionStage,
                                    animationState = animationState,
                                    modifier = Modifier.size(110.dp)
                                )
                            }

                            Card(
                                onClick = {},
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.5f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(watchUiText(language, "${p.petName} • Lv ${p.level}"), style = MaterialTheme.typography.labelMedium)
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text("\ud83d\ude0a ${p.mood}%")
                                        Text("\u26a1 ${p.energy}%")
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text("\ud83d\udca7 ${p.hydration}%")
                                        Text("\ud83c\udf54 ${p.hunger}%")
                                    }
                                }
                            }

                            Card(
                                onClick = {},
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.34f))
                            ) {
                                Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("PawHealth", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        Text("${p.readinessScore}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        NutrientMiniStat("😴", "${p.sleepScore}")
                                        NutrientMiniStat("↻", "${p.recoveryScore}")
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        NutrientMiniStat("⚡", "${p.pawEnergyScore}")
                                        NutrientMiniStat("HRV", p.hrvRmssdMs?.let { String.format("%.0f", it) } ?: "—")
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        NutrientMiniStat("Load", "${p.acuteTrainingLoad7d}")
                                        NutrientMiniStat("Rec", if (p.recoveryTimeHours > 0) "${p.recoveryTimeHours}h" else "✓")
                                    }
                                }
                            }

                            // Кнопка воды с надписью +200
                            Button(
                                onClick = { drinkTick += 1; viewModel.addWater() },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("💧")
                                    Spacer(Modifier.padding(horizontal = 2.dp))
                                    Text("+200", fontSize = 14.sp)
                                }
                            }

                            // 📊 План питания (ИИ)
                            Card(
                                onClick = {},
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.3f))
                            ) {
                                Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("📊 " + watchUiText(language, "Meal plan (AI)"), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    
                                    val calProgress = (p.caloriesEaten.toFloat() / p.calorieTarget.toFloat()).coerceIn(0f, 1f)
                                    val barColor = if (p.caloriesEaten > p.calorieTarget) Color.Red else Color(0xFFFFA726)
                                    
                                    // Custom ProgressBar
                                    Box(modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(barColor.copy(alpha = 0.2f))) {
                                        Box(modifier = Modifier.fillMaxWidth(calProgress).fillMaxHeight().background(barColor))
                                    }
                                    
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        NutrientMiniStat("🔥", "${p.caloriesEaten}")
                                        NutrientMiniStat("🥩", watchUiText(language, "${p.proteinEaten}g"))
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        NutrientMiniStat("🍞", watchUiText(language, "${p.carbsEaten}g"))
                                        NutrientMiniStat("🥑", watchUiText(language, "${p.fatEaten}g"))
                                    }
                                }
                            }

                            Card(onClick = {}) {
                                Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("\ud83d\udc5f ${p.steps} / ${p.stepGoal}")
                                    Text("\ud83d\udca7 ${p.waterMl} / ${p.waterTargetMl}")
                                    Text(watchUiText(language, "\ud83d\ude34 ${p.sleepHours}h / ${p.sleepGoalHours.toInt()}h"))
                                    Text(watchUiText(language, "🔥 ${p.caloriesEaten} / ${p.calorieTarget} kcal"))
                                }
                            }

                            // Переместил кнопку синхронизации в самый низ
                            Button(
                                onClick = { viewModel.requestSync() },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("🔄")
                                    Spacer(Modifier.padding(horizontal = 2.dp))
                                    Text(watchUiText(language, "Sync"), fontSize = 14.sp)
                                }
                            }
                            
                            Spacer(Modifier.height(20.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NutrientMiniStat(emoji: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(emoji, fontSize = 10.sp)
        Spacer(Modifier.width(2.dp))
        Text(value, style = MaterialTheme.typography.labelSmall, fontSize = 10.sp)
    }
}

@Composable
private fun ForestBackground(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        // Небо (Градиент)
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF81D4FA), Color(0xFFE1F5FE))
            ),
            size = size
        )

        // Дальние горы/холмы
        val hillPath = Path().apply {
            moveTo(0f, size.height * 0.7f)
            quadraticTo(size.width * 0.25f, size.height * 0.55f, size.width * 0.5f, size.height * 0.65f)
            quadraticTo(size.width * 0.75f, size.height * 0.5f, size.width, size.height * 0.7f)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(hillPath, Color(0xFF81C784))

        // Земля (Трава)
        drawRect(
            color = Color(0xFF4CAF50),
            topLeft = Offset(0f, size.height * 0.75f),
            size = Size(size.width, size.height * 0.25f)
        )

        // Деревья
        drawTree(Offset(size.width * 0.15f, size.height * 0.75f), 40f)
        drawTree(Offset(size.width * 0.85f, size.height * 0.72f), 35f)
        drawTree(Offset(size.width * 0.75f, size.height * 0.82f), 50f)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTree(base: Offset, treeSize: Float) {
    // Ствол
    drawRect(
        color = Color(0xFF795548),
        topLeft = Offset(base.x - treeSize * 0.1f, base.y - treeSize * 0.2f),
        size = Size(treeSize * 0.2f, treeSize * 0.4f)
    )
    // Крона (Треугольник)
    val path = Path().apply {
        moveTo(base.x, base.y - treeSize * 1.2f)
        lineTo(base.x - treeSize * 0.5f, base.y - treeSize * 0.2f)
        lineTo(base.x + treeSize * 0.5f, base.y - treeSize * 0.2f)
        close()
    }
    drawPath(path, Color(0xFF2E7D32))
}

private enum class FoxCatAnimationState {
    IDLE, HAPPY, SLEEPY, DRINK,
}

@Composable
private fun FoxCatPet(
    evolutionStage: Int,
    animationState: FoxCatAnimationState,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "foxcat")

    val bodyOffsetY by transition.animateFloat(
        initialValue = 0f,
        targetValue = when (animationState) {
            FoxCatAnimationState.HAPPY -> -7f
            FoxCatAnimationState.SLEEPY -> 4f
            FoxCatAnimationState.DRINK -> 2f
            FoxCatAnimationState.IDLE -> -2f
        },
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (animationState) {
                    FoxCatAnimationState.HAPPY -> 480
                    FoxCatAnimationState.SLEEPY -> 1800
                    FoxCatAnimationState.DRINK -> 650
                    FoxCatAnimationState.IDLE -> 1400
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bodyOffsetY"
    )

    val headTilt by transition.animateFloat(
        initialValue = when (animationState) {
            FoxCatAnimationState.DRINK -> -8f
            FoxCatAnimationState.SLEEPY -> -3f
            else -> -2f
        },
        targetValue = when (animationState) {
            FoxCatAnimationState.DRINK -> 8f
            FoxCatAnimationState.HAPPY -> 4f
            FoxCatAnimationState.SLEEPY -> -4f
            FoxCatAnimationState.IDLE -> 2f
        },
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (animationState) {
                    FoxCatAnimationState.DRINK -> 700
                    FoxCatAnimationState.HAPPY -> 700
                    FoxCatAnimationState.SLEEPY -> 1800
                    FoxCatAnimationState.IDLE -> 1500
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "headTilt"
    )

    val tailSwing by transition.animateFloat(
        initialValue = -8f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (animationState) {
                    FoxCatAnimationState.HAPPY -> 520
                    FoxCatAnimationState.SLEEPY -> 2200
                    else -> 1200
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tailSwing"
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f + bodyOffsetY
            val unit = size.width / 100f

            // Хвост
            rotate(tailSwing, pivot = Offset(cx + 20 * unit, cy + 20 * unit)) {
                val tailPath = Path().apply {
                    moveTo(cx + 10 * unit, cy + 15 * unit)
                    quadraticTo(cx + 35 * unit, cy + 10 * unit, cx + 30 * unit, cy - 10 * unit)
                    quadraticTo(cx + 45 * unit, cy + 25 * unit, cx + 10 * unit, cy + 25 * unit)
                    close()
                }
                drawPath(tailPath, Color(0xFFFB8C00))
            }

            // Тело
            drawOval(
                color = Color(0xFFFF9800),
                topLeft = Offset(cx - 25 * unit, cy - 10 * unit),
                size = Size(50 * unit, 45 * unit)
            )

            // Голова
            rotate(headTilt, pivot = Offset(cx, cy - 15 * unit)) {
                // Уши
                val leftEar = Path().apply {
                    moveTo(cx - 18 * unit, cy - 25 * unit)
                    lineTo(cx - 25 * unit, cy - 45 * unit)
                    lineTo(cx - 5 * unit, cy - 30 * unit)
                    close()
                }
                val rightEar = Path().apply {
                    moveTo(cx + 18 * unit, cy - 25 * unit)
                    lineTo(cx + 25 * unit, cy - 45 * unit)
                    lineTo(cx + 5 * unit, cy - 30 * unit)
                    close()
                }
                drawPath(leftEar, Color(0xFFE65100))
                drawPath(rightEar, Color(0xFFE65100))

                // Лицо
                drawCircle(Color(0xFFFFB74D), radius = 22 * unit, center = Offset(cx, cy - 15 * unit))

                // Глаза
                if (animationState == FoxCatAnimationState.SLEEPY) {
                    // Закрытые глаза
                    drawArc(
                        color = Color.Black,
                        startAngle = 0f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(cx - 12 * unit, cy - 20 * unit),
                        size = Size(6 * unit, 4 * unit),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f * unit, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = Color.Black,
                        startAngle = 0f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(cx + 6 * unit, cy - 20 * unit),
                        size = Size(6 * unit, 4 * unit),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f * unit, cap = StrokeCap.Round)
                    )
                } else {
                    drawCircle(Color.Black, radius = 2.5f * unit, center = Offset(cx - 8 * unit, cy - 18 * unit))
                    drawCircle(Color.Black, radius = 2.5f * unit, center = Offset(cx + 8 * unit, cy - 18 * unit))
                }

                // Нос
                drawCircle(Color(0xFF3E2723), radius = 1.5f * unit, center = Offset(cx, cy - 12 * unit))

                // Рот
                if (animationState == FoxCatAnimationState.HAPPY) {
                    drawArc(
                        color = Color(0xFFD84315),
                        startAngle = 0f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(cx - 4 * unit, cy - 10 * unit),
                        size = Size(8 * unit, 6 * unit)
                    )
                } else if (animationState == FoxCatAnimationState.DRINK) {
                    drawCircle(Color(0xFF81D4FA), radius = 3 * unit, center = Offset(cx, cy - 7 * unit))
                }
            }
        }
    }
}
