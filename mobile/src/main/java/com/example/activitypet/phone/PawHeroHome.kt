package com.example.activitypet.phone

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.activitypet.engine.*
import java.util.Locale

private object HeroHomeColors {
    val Background = Color(0xFF0A171B)
    val Panel = Color(0xFF12262B)
    val Text = Color(0xFFF0F4EC)
    val Muted = Color(0xFFA5BAB8)
    val Green = Color(0xFF8CDEC0)
    val Gold = Color(0xFFF4C77B)
    val Blue = Color(0xFF86CCED)
    val Purple = Color(0xFFC0AFED)
    val Border = Color(0xFF2B4245)
}

/** Native home: every displayed progress value comes from the persisted phone state. */
@Composable
fun PawHeroHome(
    state: PhoneAppState,
    result: EngineResult,
    hasHealthPermission: Boolean,
    onWater: () -> Unit,
    onHealth: () -> Unit,
    onSleep: () -> Unit,
    onFood: () -> Unit,
    onTraining: () -> Unit,
    onRog: () -> Unit,
    onSurvivor: () -> Unit,
    onStats: () -> Unit,
    onSettings: () -> Unit,
    onChallenge: (List<DailyChallengeExercise>) -> Unit,
    onExercise: (DailyChallengeExercise) -> Unit,
) {
    val ru = state.language == AppLanguage.RU
    val c = HeroHomeColors
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(c.Background),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(13.dp), color = c.Gold.copy(alpha = .12f)) {
                    Icon(Icons.Outlined.Pets, null, tint = c.Gold, modifier = Modifier.padding(10.dp).size(24.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("PAWHERO", color = c.Text, fontSize = 20.sp, letterSpacing = 2.sp, fontWeight = FontWeight.ExtraBold)
                    Text(if (ru) "ТВОЙ РОСТ. ТВОЯ ИСТОРИЯ." else "YOUR GROWTH. YOUR STORY.", color = c.Muted, fontSize = 9.sp, letterSpacing = 1.sp)
                }
                IconButton(onClick = onSettings) {
                    Icon(Icons.Outlined.Settings, if (ru) "Настройки профиля" else "Profile settings", tint = c.Muted)
                }
            }
        }
        item { HomeFoxSanctuary(state, result, ru) }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (ru) "Сильнее с каждым днём" else "Stronger every day", color = c.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text(if (ru) "Твои привычки питают силу духа" else "Your habits power your spirit", color = c.Muted, fontSize = 12.sp)
                }
                TextButton(onClick = onStats) { Icon(Icons.Outlined.Insights, if (ru) "История прогресса" else "Progress history", tint = c.Green) }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HomeHabitTile(
                        title = if (ru) "Движение" else "Movement",
                        value = number(state.stats.steps),
                        goal = if (ru) "из ${number(result.targets.stepGoal)} шагов" else "of ${number(result.targets.stepGoal)} steps",
                        progress = state.stats.steps.toFloat() / result.targets.stepGoal.coerceAtLeast(1),
                        icon = Icons.Outlined.DirectionsWalk, accent = c.Green, modifier = Modifier.weight(1f), onClick = onHealth
                    )
                    HomeHabitTile(
                        title = if (ru) "Вода" else "Water",
                        value = String.format(Locale.getDefault(), "%.2f", state.stats.waterMl / 1000f),
                        goal = if (ru) "из ${String.format(Locale.getDefault(), "%.1f", result.targets.waterMl / 1000f)} л" else "of ${String.format(Locale.getDefault(), "%.1f", result.targets.waterMl / 1000f)} L",
                        progress = state.stats.waterMl.toFloat() / result.targets.waterMl.coerceAtLeast(1),
                        icon = Icons.Outlined.WaterDrop, accent = c.Blue, modifier = Modifier.weight(1f), onClick = onWater
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HomeHabitTile(
                        title = if (ru) "Питание" else "Nutrition", value = number(state.stats.caloriesEaten),
                        goal = if (ru) "из ${number(result.targets.calories)} ккал" else "of ${number(result.targets.calories)} kcal",
                        progress = state.stats.caloriesEaten.toFloat() / result.targets.calories.coerceAtLeast(1),
                        icon = Icons.Outlined.Restaurant, accent = c.Gold, modifier = Modifier.weight(1f), onClick = onFood
                    )
                    HomeHabitTile(
                        title = if (ru) "Сон" else "Sleep", value = String.format(Locale.getDefault(), "%.1f", state.stats.sleepHours),
                        goal = if (ru) "из ${result.targets.sleepGoalHours} часов" else "of ${result.targets.sleepGoalHours} hours",
                        progress = state.stats.sleepHours / result.targets.sleepGoalHours.coerceAtLeast(.1f),
                        icon = Icons.Outlined.Bedtime, accent = c.Purple, modifier = Modifier.weight(1f), onClick = onSleep
                    )
                }
                FilledTonalButton(
                    onClick = onWater, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = c.Blue.copy(alpha = .12f), contentColor = c.Blue),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Outlined.Add, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (ru) "Выпил воды · +250 мл" else "Log water · +250 ml", fontWeight = FontWeight.SemiBold)
                }
            }
        }
        if (!hasHealthPermission) item {
            HomePanel(onClick = onHealth) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.FavoriteBorder, null, tint = c.Green, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Health Connect", color = c.Text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text(if (ru) "Подключи шаги и сон с телефона и часов" else "Connect steps and sleep from phone and watch", color = c.Muted, fontSize = 12.sp)
                    }
                    Icon(Icons.Outlined.ChevronRight, null, tint = c.Green)
                }
            }
        }
        item {
            HomeSectionHeading(if (ru) "За гранью обычного" else "Beyond the everyday", if (ru) "ДВА МИРА · ОДИН ГЕРОЙ" else "TWO WORLDS · ONE HERO")
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HomeModeCard(
                    title = if (ru) "Путь героя" else "Hero's journey", genre = "ROGUELIKE",
                    detail = if (ru) "Бросай D6. Исследуй. Собирай силы." else "Roll D6. Explore. Build your power.",
                    image = R.drawable.spiritpaw_bg_map_balanced_grove, accent = c.Green,
                    modifier = Modifier.weight(1f), onClick = onRog
                )
                HomeModeCard(
                    title = if (ru) "Разлом" else "The rift", genre = "SURVIVOR",
                    detail = if (ru) "Волны врагов. Порталы. Прежний ты." else "Enemy waves. Portals. Your past self.",
                    image = R.drawable.spiritpaw_bg_map_auto_rift, accent = c.Purple,
                    modifier = Modifier.weight(1f), onClick = onSurvivor
                )
            }
        }
        item {
            HomeDailyChallenge(state, ru, onChallenge, onExercise, onTraining)
        }
        item {
            HomePanel(onClick = onTraining) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = c.Gold.copy(alpha = .12f), shape = CircleShape) {
                        Icon(Icons.Outlined.FitnessCenter, null, tint = c.Gold, modifier = Modifier.padding(12.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(if (ru) "Тренировка с камерой" else "Camera workout", color = c.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(if (ru) "Повторения, йога и голосовые подсказки" else "Repetitions, yoga and voice guidance", color = c.Muted, fontSize = 12.sp)
                    }
                    Icon(Icons.Outlined.ChevronRight, null, tint = c.Gold)
                }
            }
        }
        item {
            Text(
                if (ru) "Каждый маленький шаг в жизни — часть большого приключения." else "Every small step in life is part of a bigger adventure.",
                color = c.Muted.copy(alpha = .8f), fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun HomeFoxSanctuary(state: PhoneAppState, result: EngineResult, ru: Boolean) {
    val c = HeroHomeColors
    val float = rememberInfiniteTransition(label = "foxSpirit")
    val bob by float.animateFloat(initialValue = 0f, targetValue = -8f, animationSpec = infiniteRepeatable(tween(2200), RepeatMode.Reverse), label = "float")
    val foxImage = when (state.progress.evolutionStage.coerceIn(1, 9)) {
        2 -> R.drawable.pet_fox_tail_2; 3 -> R.drawable.pet_fox_tail_3; 4 -> R.drawable.pet_fox_tail_4
        5 -> R.drawable.pet_fox_tail_5; 6 -> R.drawable.pet_fox_tail_6; 7 -> R.drawable.pet_fox_tail_7
        8 -> R.drawable.pet_fox_tail_8; 9 -> R.drawable.pet_fox_tail_9; else -> R.drawable.pet_fox_tail_1
    }
    Box(Modifier.fillMaxWidth().height(352.dp).clip(RoundedCornerShape(26.dp))) {
        Image(painterResource(R.drawable.spiritpaw_bg_pet_shrine_01), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = Alignment.TopCenter)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xCC0B2022), Color.Transparent, Color(0xEE0A171B)))))
        Column(Modifier.fillMaxSize().padding(18.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(if (ru) "ТВОЙ ПИТОМЕЦ-ДУХ" else "YOUR SPIRIT COMPANION", color = c.Gold, fontSize = 9.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
                    Text(state.appearance.name.ifBlank { "Lumi" }, color = c.Text, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                }
                Surface(shape = RoundedCornerShape(10.dp), color = c.Background.copy(alpha = .7f), border = BorderStroke(1.dp, c.Gold.copy(alpha = .4f))) {
                    Text("LVL ${state.progress.level}", color = c.Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp))
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Image(
                    painterResource(foxImage), if (ru) "Лис ${state.appearance.name}, уровень ${state.progress.level}" else "Fox ${state.appearance.name}, level ${state.progress.level}",
                    modifier = Modifier.size(210.dp).graphicsLayer { translationY = bob }, contentScale = ContentScale.Fit
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                HomeSpiritValue(if (ru) "НАСТРОЕНИЕ" else "MOOD", result.petState.mood, c.Green)
                HomeSpiritValue(if (ru) "ГИДРАТАЦИЯ" else "HYDRATION", result.petState.hydration, c.Blue)
                HomeSpiritValue(if (ru) "ЭНЕРГИЯ" else "ENERGY", result.petState.energy, c.Gold)
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (ru) "${state.progress.streak} дн. подряд" else "${state.progress.streak} day streak", color = c.Muted, fontSize = 11.sp)
                Text(if (ru) "${state.rpgMeta.crystals} кристаллов" else "${state.rpgMeta.crystals} crystals", color = c.Gold, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun HomeSpiritValue(label: String, value: Int, color: Color) {
    Column {
        Text(label, color = HeroHomeColors.Muted, fontSize = 8.sp, letterSpacing = .5.sp)
        Text("${value.coerceIn(0, 100)}%", color = color, fontSize = 19.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun HomeHabitTile(title: String, value: String, goal: String, progress: Float, icon: ImageVector, accent: Color, modifier: Modifier, onClick: () -> Unit) {
    val c = HeroHomeColors
    Surface(modifier = modifier, color = c.Panel, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, c.Border)) {
        Column(Modifier.clickable(onClick = onClick).padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(title, color = c.Muted, fontSize = 12.sp)
            }
            Text(value, color = c.Text, fontSize = 25.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(goal, color = c.Muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            LinearProgressIndicator(progress = progress.coerceIn(0f, 1f), modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape), color = accent, trackColor = accent.copy(alpha = .12f))
        }
    }
}

@Composable
private fun HomeSectionHeading(title: String, eyebrow: String) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(eyebrow, color = HeroHomeColors.Gold, fontSize = 9.sp, letterSpacing = 1.3.sp, fontWeight = FontWeight.Bold)
        Text(title, color = HeroHomeColors.Text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun HomeModeCard(title: String, genre: String, detail: String, image: Int, accent: Color, modifier: Modifier, onClick: () -> Unit) {
    val c = HeroHomeColors
    Box(modifier.heightIn(min = 220.dp).clip(RoundedCornerShape(20.dp)).clickable(onClick = onClick)) {
        Image(painterResource(image), null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color(0x550A171B), Color(0xFA0A171B)))))
        Column(Modifier.padding(15.dp)) {
            Text(genre, color = accent, fontSize = 9.sp, letterSpacing = 1.3.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(52.dp))
            Text(title, color = c.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(detail, color = c.Muted, fontSize = 11.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 5.dp).heightIn(min = 46.dp))
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (genre == "ROGUELIKE") "D6" else "∞", color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Icon(Icons.Outlined.ArrowForward, null, tint = accent, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun HomeDailyChallenge(state: PhoneAppState, ru: Boolean, onAccept: (List<DailyChallengeExercise>) -> Unit, onExercise: (DailyChallengeExercise) -> Unit, onTraining: () -> Unit) {
    val c = HeroHomeColors
    var selectedNames by rememberSaveable(state.stats.date) { mutableStateOf(listOf<String>()) }
    val challenge = state.dailyChallenge
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HomeSectionHeading(if (ru) "Твой квест на сегодня" else "Today's quest", if (ru) "РЕАЛЬНЫЕ УСИЛИЯ → ИГРОВАЯ СИЛА" else "REAL EFFORT → IN-GAME POWER")
        HomePanel {
            if (!challenge.accepted) {
                Text(if (ru) "Выбери 3 из 5 упражнений" else "Choose 3 of 5 exercises", color = c.Text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text(if (ru) "Выполняй в своём темпе. Перерывы разрешены." else "Go at your pace. Take breaks when needed.", color = c.Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 5.dp, bottom = 10.dp))
                DailyChallengeRules.selectableExercises.forEach { exercise ->
                    val checked = exercise.name in selectedNames
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(10.dp)).clickable {
                            selectedNames = if (checked) selectedNames - exercise.name else if (selectedNames.size < DailyChallengeRules.REQUIRED_EXERCISES) selectedNames + exercise.name else selectedNames
                        }, verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = checked, onCheckedChange = null, colors = CheckboxDefaults.colors(checkedColor = c.Green, uncheckedColor = c.Muted, checkmarkColor = c.Background))
                        Spacer(Modifier.width(8.dp))
                        Text(homeExerciseTitle(exercise, ru), color = c.Text, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Text("${DailyChallengeRules.targetFor(exercise, state.progress.level)}", color = c.Muted, fontSize = 13.sp)
                        Spacer(Modifier.width(5.dp))
                    }
                }
                Button(
                    onClick = { onAccept(selectedNames.map { DailyChallengeExercise.valueOf(it) }) },
                    enabled = selectedNames.size == DailyChallengeRules.REQUIRED_EXERCISES,
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp).heightIn(min = 48.dp), shape = RoundedCornerShape(13.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = c.Green, contentColor = c.Background, disabledContainerColor = c.Border, disabledContentColor = c.Muted)
                ) { Text(if (ru) "Принять квест · ${selectedNames.size}/3" else "Accept quest · ${selectedNames.size}/3", fontWeight = FontWeight.Bold) }
            } else {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (challenge.completed) { if (ru) "Квест выполнен" else "Quest complete" } else { if (ru) "Квест принят" else "Quest accepted" }, color = c.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Icon(if (challenge.completed) Icons.Outlined.CheckCircle else Icons.Outlined.LocalFireDepartment, null, tint = c.Gold)
                }
                Spacer(Modifier.height(10.dp))
                challenge.exercises.forEach { exercise ->
                    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(10.dp)).clickable { onExercise(exercise.exercise) }, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(homeExerciseTitle(exercise.exercise, ru), color = c.Text, fontSize = 13.sp)
                            Spacer(Modifier.height(5.dp))
                            LinearProgressIndicator(progress = (exercise.completedReps.toFloat() / exercise.target.coerceAtLeast(1)).coerceIn(0f, 1f), color = c.Green, trackColor = c.Green.copy(alpha = .12f), modifier = Modifier.fillMaxWidth(.85f).height(3.dp))
                        }
                        Text("${exercise.completedReps.coerceAtMost(exercise.target)}/${exercise.target}", color = c.Muted, fontSize = 12.sp)
                        Icon(Icons.Outlined.ChevronRight, null, tint = c.Green, modifier = Modifier.size(20.dp))
                    }
                }
                if (!challenge.completed) TextButton(onClick = onTraining, modifier = Modifier.fillMaxWidth()) { Text(if (ru) "Открыть тренировку" else "Open workout", color = c.Green) }
                else Text(if (ru) "Награда зачислена. Хорошая работа!" else "Reward added. Well done!", color = c.Green, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
}

@Composable
private fun HomePanel(onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Surface(color = HeroHomeColors.Panel, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, HeroHomeColors.Border)) {
        Column(Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(16.dp), content = content)
    }
}

private fun homeExerciseTitle(exercise: DailyChallengeExercise, ru: Boolean): String = when (exercise) {
    DailyChallengeExercise.PUSH_UP -> if (ru) "Отжимания" else "Push-ups"
    DailyChallengeExercise.SQUAT -> if (ru) "Приседания" else "Squats"
    DailyChallengeExercise.PULL_UP -> if (ru) "Подтягивания" else "Pull-ups"
    DailyChallengeExercise.ABS -> if (ru) "Скручивания" else "Crunches"
    DailyChallengeExercise.DUMBBELL -> if (ru) "Сгибания с гантелями" else "Dumbbell curls"
}

private fun number(value: Int): String = String.format(Locale.getDefault(), "%,d", value).replace(',', ' ')
