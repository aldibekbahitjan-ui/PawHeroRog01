package com.example.activitypet.phone

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.activitypet.engine.*
import java.util.Locale

private object HeroHomeColors {
    val Background = Color(0xFF101525)
    val Panel = Color(0xFF202239)
    val Text = Color(0xFFE8E3D4)
    val Muted = Color(0xFFB6B6C8)
    val Green = Color(0xFFA3C5B3)
    val Gold = Color(0xFFE7A05A)
    val Blue = Color(0xFFA6C6E5)
    val Purple = Color(0xFFDAB6D2)
    val Border = Color(0xFF4B4665)
}

/** Native home: every displayed progress value comes from the persisted phone state. */
@Composable
@OptIn(ExperimentalComposeUiApi::class)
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
        modifier = Modifier.fillMaxSize().semantics { testTagsAsResourceId = true }.background(Brush.verticalGradient(listOf(c.Background, Color(0xFF201B32), c.Background))),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Brightness3, null, tint = c.Gold, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("PAWHERO", color = c.Text, fontSize = 22.sp, letterSpacing = 3.sp, fontWeight = FontWeight.Medium)
                    Text(if (ru) "СИЛА НАЧИНАЕТСЯ С ТЕБЯ" else "YOUR STRENGTH STARTS WITH YOU", color = c.Muted, fontSize = 11.sp, letterSpacing = 1.sp)
                }
                IconButton(onClick = onSettings, modifier = Modifier.testTag("product_settings_open")) {
                    Icon(Icons.Outlined.Settings, if (ru) "Настройки профиля" else "Profile settings", tint = c.Text)
                }
            }
        }
        item { HomeFoxSanctuary(state, result, ru) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onRog, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp), shape = RoundedCornerShape(24.dp), colors = ButtonDefaults.buttonColors(containerColor = c.Gold, contentColor = c.Background)) {
                    Icon(Icons.Outlined.AutoAwesome, null, Modifier.size(21.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(if (ru) "НАЧАТЬ ПУТЬ" else "BEGIN YOUR JOURNEY", fontSize = 15.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(12.dp))
                    Icon(Icons.Outlined.ArrowForward, null, Modifier.size(20.dp))
                }
                OutlinedButton(onClick = onTraining, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = RoundedCornerShape(22.dp), border = BorderStroke(1.dp, c.Purple.copy(alpha = .45f)), colors = ButtonDefaults.outlinedButtonColors(contentColor = c.Text)) {
                    Icon(Icons.Outlined.FitnessCenter, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(if (ru) "Тренировка и йога" else "Workout and yoga", fontSize = 14.sp)
                }
            }
        }
        item {
            HomePanel {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (ru) "Свет твоего дня" else "The light of your day", color = c.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    IconButton(onClick = onStats, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Outlined.Insights, if (ru) "История прогресса" else "Progress history", tint = c.Purple)
                    }
                }
                HomeHabitRow(if (ru) "ШАГИ" else "STEPS", "${number(state.stats.steps)} / ${number(result.targets.stepGoal)}", state.stats.steps.toFloat() / result.targets.stepGoal.coerceAtLeast(1), Icons.Outlined.DirectionsWalk, c.Green, onHealth)
                HomeHabitRow(if (ru) "ВОДА" else "WATER", "${state.stats.waterMl} / ${result.targets.waterMl} ${if (ru) "мл" else "ml"}", state.stats.waterMl.toFloat() / result.targets.waterMl.coerceAtLeast(1), Icons.Outlined.WaterDrop, c.Blue, onWater, if (ru) "+250 мл" else "+250 ml", valueTag = "product_water_value", actionTag = "product_water_add_250")
                HomeHabitRow(if (ru) "ЕДА" else "FOOD", "${number(state.stats.caloriesEaten)} / ${number(result.targets.calories)} ${if (ru) "ккал" else "kcal"}", state.stats.caloriesEaten.toFloat() / result.targets.calories.coerceAtLeast(1), Icons.Outlined.Eco, c.Gold, onFood)
                HomeHabitRow(if (ru) "СОН" else "REST", String.format(Locale.getDefault(), "%.1f / %.1f %s", state.stats.sleepHours, result.targets.sleepGoalHours, if (ru) "ч" else "h"), state.stats.sleepHours / result.targets.sleepGoalHours.coerceAtLeast(.1f), Icons.Outlined.Bedtime, c.Purple, onSleep)
            }
        }
        if (!hasHealthPermission) item {
            HomePanel(onClick = onHealth) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.FavoriteBorder, null, tint = c.Blue, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Health Connect", color = c.Text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text(if (ru) "Разреши доступ к доступным шагам и сну" else "Allow access to available steps and sleep", color = c.Muted, fontSize = 12.sp)
                    }
                    Icon(Icons.Outlined.ChevronRight, null, tint = c.Blue)
                }
            }
        }
        item { HomeSectionHeading(if (ru) "Два пути одного героя" else "Two paths. One hero.", if (ru) "ТВОЯ ИСТОРИЯ ПРОДОЛЖАЕТСЯ" else "YOUR STORY CONTINUES") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HomeModeCard(if (ru) "Лунный поход" else "Moonlit journey", "ROGUELIKE", if (ru) "Бросай D6. Исследуй. Создавай сборку." else "Roll D6. Explore. Build your power.", R.drawable.moon_world, c.Gold, Modifier.weight(1f), onRog)
                HomeModeCard(if (ru) "Разлом эха" else "Echo rift", "SURVIVOR", if (ru) "Волны врагов. Порталы. Прежний ты." else "Enemy waves. Portals. Your former self.", R.drawable.moon_arena, c.Purple, Modifier.weight(1f), onSurvivor)
            }
        }
        item { HomeDailyChallenge(state, ru, onChallenge, onExercise, onTraining) }
        item {
            HomePanel(onClick = onTraining) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = c.Purple.copy(alpha = .12f), shape = CircleShape) { Icon(Icons.Outlined.Videocam, null, tint = c.Purple, modifier = Modifier.padding(12.dp)) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(if (ru) "Движение становится силой" else "Movement becomes power", color = c.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text(if (ru) "Камера считает повторения и удержание поз" else "Camera tracks repetitions and held poses", color = c.Muted, fontSize = 12.sp)
                    }
                    Icon(Icons.Outlined.ChevronRight, null, tint = c.Purple)
                }
            }
        }
        item { Text(if (ru) "Каждый маленький шаг зажигает свет в твоём мире." else "Every small step lights up your world.", color = c.Muted, fontSize = 12.sp, lineHeight = 18.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) }
    }
}

@Composable
private fun HomeFoxSanctuary(state: PhoneAppState, result: EngineResult, ru: Boolean) {
    val c = HeroHomeColors
    Box(Modifier.fillMaxWidth().height(348.dp).clip(RoundedCornerShape(26.dp)).border(1.dp, c.Border.copy(alpha = .7f), RoundedCornerShape(26.dp))) {
        Image(painterResource(R.drawable.moon_sanctuary), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = Alignment.TopCenter)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x33101525), Color.Transparent, Color(0xF0101525)))))
        Column(Modifier.fillMaxSize().padding(18.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(if (ru) "ХРАНИТЕЛЬ ТВОЕГО СВЕТА" else "KEEPER OF YOUR LIGHT", color = c.Purple, fontSize = 11.sp, letterSpacing = 1.1.sp, fontWeight = FontWeight.Medium)
                    Text(state.appearance.name.ifBlank { if (ru) "Твой хранитель" else "Your guardian" }, color = c.Text, fontSize = 27.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Surface(shape = RoundedCornerShape(13.dp), color = c.Background.copy(alpha = .78f), border = BorderStroke(1.dp, c.Purple.copy(alpha = .45f))) {
                    Text("${if (ru) "УР." else "LV"} ${state.progress.level}", color = c.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp))
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                MoonFoxArt(modifier = Modifier.size(222.dp), animated = true)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                HomeSpiritValue(if (ru) "НАСТРОЕНИЕ" else "MOOD", result.petState.mood, c.Green)
                HomeSpiritValue(if (ru) "ГИДРАТАЦИЯ" else "HYDRATION", result.petState.hydration, c.Blue)
                HomeSpiritValue(if (ru) "ЭНЕРГИЯ" else "ENERGY", result.petState.energy, c.Gold)
            }
            Spacer(Modifier.height(9.dp))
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
        Text(label, color = HeroHomeColors.Muted, fontSize = 11.sp, letterSpacing = .4.sp)
        Text("${value.coerceIn(0, 100)}%", color = color, fontSize = 19.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun HomeHabitRow(title: String, value: String, progress: Float, icon: ImageVector, accent: Color, onClick: () -> Unit, actionLabel: String? = null, valueTag: String? = null, actionTag: String? = null) {
    val c = HeroHomeColors
    Row(Modifier.fillMaxWidth().heightIn(min = 55.dp).clip(RoundedCornerShape(12.dp)).then(if (actionLabel == null) Modifier.clickable(onClick = onClick) else Modifier).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = accent, modifier = Modifier.size(23.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = c.Text, fontSize = 11.sp, letterSpacing = .7.sp, modifier = Modifier.weight(1f))
                Text(value, color = c.Muted, fontSize = 11.sp, maxLines = 1, modifier = if (valueTag != null) Modifier.testTag(valueTag) else Modifier)
            }
            LinearProgressIndicator(progress = { progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape), color = accent, trackColor = c.Text.copy(alpha = .10f))
        }
        Spacer(Modifier.width(10.dp))
        if (actionLabel != null) TextButton(onClick = onClick, modifier = Modifier.heightIn(min = 48.dp).then(if (actionTag != null) Modifier.testTag(actionTag) else Modifier)) {
            Text(actionLabel, color = accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
        else Icon(Icons.Outlined.ChevronRight, null, tint = c.Muted, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun HomeSectionHeading(title: String, eyebrow: String) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(eyebrow, color = HeroHomeColors.Gold, fontSize = 11.sp, letterSpacing = 1.1.sp, fontWeight = FontWeight.Bold)
        Text(title, color = HeroHomeColors.Text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun HomeModeCard(title: String, genre: String, detail: String, image: Int, accent: Color, modifier: Modifier, onClick: () -> Unit) {
    val c = HeroHomeColors
    Box(modifier.heightIn(min = 220.dp).clip(RoundedCornerShape(20.dp)).clickable(onClick = onClick)) {
        Image(painterResource(image), null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color(0x33101525), Color(0xFA101525)))))
        Column(Modifier.padding(15.dp)) {
            Text(genre, color = accent, fontSize = 11.sp, letterSpacing = 1.1.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(52.dp))
            Text(title, color = c.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(detail, color = c.Muted, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 5.dp).heightIn(min = 46.dp))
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
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(10.dp)).toggleable(value = checked, role = Role.Checkbox, onValueChange = {
                            selectedNames = if (checked) selectedNames - exercise.name else if (selectedNames.size < DailyChallengeRules.REQUIRED_EXERCISES) selectedNames + exercise.name else selectedNames
                        }), verticalAlignment = Alignment.CenterVertically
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
    Surface(color = HeroHomeColors.Panel.copy(alpha = .92f), shape = RoundedCornerShape(22.dp), border = BorderStroke(1.dp, HeroHomeColors.Border)) {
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
