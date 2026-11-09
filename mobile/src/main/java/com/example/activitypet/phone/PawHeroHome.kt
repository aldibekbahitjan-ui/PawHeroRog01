package com.example.activitypet.phone

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.activitypet.engine.*
import java.util.Locale

private object HeroHomeColors {
    val Background = Color(0xFF171323)
    val Panel = Color(0xFF2B2036)
    val Text = Color(0xFFF4E6C9)
    val Muted = Color(0xFFC6B5CE)
    val Green = Color(0xFFA3C5B3)
    val Gold = Color(0xFFE9B75F)
    val Blue = Color(0xFFA6C6E5)
    val Purple = Color(0xFFDAB6D2)
    val Border = Color(0xFF856443)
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
        modifier = Modifier.fillMaxSize().testTag("storybook_home").semantics { testTagsAsResourceId = true }.background(Brush.verticalGradient(listOf(c.Background, Color(0xFF201B32), c.Background))),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                StoryIcon(StoryIconKind.FLAME, Modifier.size(40.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("PAWHERO", color = c.Gold, fontSize = 25.sp, letterSpacing = 1.4.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
                    Text(if (ru) "Твоё святилище" else "Your sanctuary", color = c.Muted, fontSize = 12.sp)
                }
                IconButton(onClick = onSettings, modifier = Modifier.testTag("product_settings_open")) {
                    Icon(Icons.Outlined.Settings, if (ru) "Настройки профиля" else "Profile settings", tint = c.Text)
                }
            }
        }
        item { HomeFoxSanctuary(state, result, ru) }
        item {
            StoryTitle(
                title = if (ru) "Свет твоего дня" else "The light of your day",
                subtitle = if (ru) "Маленькие привычки питают твоего духа" else "Small habits nourish your spirit",
                trailing = {
                    IconButton(onClick = onStats, modifier = Modifier.size(48.dp)) {
                        StoryIcon(StoryIconKind.JOURNAL, Modifier.size(34.dp), if (ru) "История прогресса" else "Progress history")
                    }
                }
            )
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HomeHabitCard(
                    if (ru) "Шаги" else "Steps", "${number(state.stats.steps)} / ${number(result.targets.stepGoal)}",
                    state.stats.steps.toFloat() / result.targets.stepGoal.coerceAtLeast(1),
                    StoryIconKind.STEPS, c.Green, onHealth, Modifier.weight(1f),
                    actionLabel = if (ru) "Синхронизация" else "Health data"
                )
                HomeHabitCard(
                    if (ru) "Вода" else "Water", "${state.stats.waterMl} / ${result.targets.waterMl} ${if (ru) "мл" else "ml"}",
                    state.stats.waterMl.toFloat() / result.targets.waterMl.coerceAtLeast(1),
                    StoryIconKind.WATER, c.Blue, onWater, Modifier.weight(1f),
                    actionLabel = if (ru) "+250 мл" else "+250 ml", valueTag = "product_water_value", actionTag = "product_water_add_250"
                )
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HomeHabitCard(
                    if (ru) "Питание" else "Nutrition", "${number(state.stats.caloriesEaten)} / ${number(result.targets.calories)} ${if (ru) "ккал" else "kcal"}",
                    state.stats.caloriesEaten.toFloat() / result.targets.calories.coerceAtLeast(1),
                    StoryIconKind.FOOD, c.Gold, onFood, Modifier.weight(1f), actionLabel = if (ru) "Добавить еду" else "Add meal"
                )
                HomeHabitCard(
                    if (ru) "Сон" else "Sleep", String.format(Locale.getDefault(), "%.1f / %.1f %s", state.stats.sleepHours, result.targets.sleepGoalHours, if (ru) "ч" else "h"),
                    state.stats.sleepHours / result.targets.sleepGoalHours.coerceAtLeast(.1f),
                    StoryIconKind.SLEEP, c.Purple, onSleep, Modifier.weight(1f), actionLabel = if (ru) "Восстановление" else "Recovery"
                )
            }
        }
        item {
            StoryActionButton(
                text = if (ru) "Продолжить путь" else "Continue your journey",
                onClick = onRog,
                modifier = Modifier.fillMaxWidth().testTag("storybook_home_journey")
            )
        }
        if (!hasHealthPermission) item {
            HomePanel(onClick = onHealth) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.FavoriteBorder, null, tint = c.Blue, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Health Connect", color = c.Text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text(if (ru) "Подключи шаги и сон" else "Connect your steps and sleep", color = c.Muted, fontSize = 12.sp)
                    }
                    Icon(Icons.Outlined.ChevronRight, null, tint = c.Blue)
                }
            }
        }
        item { HomeDailyChallenge(state, ru, onChallenge, onExercise, onTraining) }
        item { HomeSectionHeading(if (ru) "Два пути одного героя" else "Two paths. One hero.", if (ru) "ТВОЯ ИСТОРИЯ ПРОДОЛЖАЕТСЯ" else "YOUR STORY CONTINUES") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HomeModeCard(if (ru) "Лунный поход" else "Moonlit journey", "ROGUELIKE", if (ru) "Бросай D6. Исследуй. Создавай сборку." else "Roll D6. Explore. Build your power.", R.drawable.moon_world, c.Gold, Modifier.weight(1f), onRog)
                HomeModeCard(if (ru) "Разлом эха" else "Echo rift", "SURVIVOR", if (ru) "Волны врагов. Порталы. Прежний ты." else "Enemy waves. Portals. Your former self.", R.drawable.moon_arena, c.Purple, Modifier.weight(1f), onSurvivor)
            }
        }
        item {
            HomePanel(onClick = onTraining) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = c.Purple.copy(alpha = .12f), shape = CircleShape) { StoryIcon(StoryIconKind.CAMERA, Modifier.size(46.dp)) }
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
    StoryPanel(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
        Box(Modifier.fillMaxWidth().height(292.dp).clip(RoundedCornerShape(18.dp))) {
            Image(painterResource(R.drawable.moon_sanctuary), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = Alignment.TopCenter)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xA51A1427), Color(0x131A1427), Color(0xF51A1427)))))
            Column(Modifier.fillMaxSize().padding(16.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text(if (ru) "ХРАНИТЕЛЬ ТВОЕГО СВЕТА" else "KEEPER OF YOUR LIGHT", color = c.Purple, fontSize = 10.sp, letterSpacing = .8.sp, fontWeight = FontWeight.Bold)
                        Text(state.appearance.name.ifBlank { if (ru) "Твой хранитель" else "Your guardian" }, color = c.Text, fontSize = 25.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Surface(shape = RoundedCornerShape(10.dp), color = c.Background.copy(alpha = .84f), border = BorderStroke(1.dp, c.Gold.copy(alpha = .6f))) {
                        Text("${if (ru) "УР." else "LV"} ${state.progress.level}", color = c.Gold, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp))
                    }
                }
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    MoonFoxArt(modifier = Modifier.size(182.dp), animated = true)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    HomeSpiritValue(if (ru) "Настрой" else "Mood", result.petState.mood, c.Green)
                    HomeSpiritValue(if (ru) "Вода" else "Hydration", result.petState.hydration, c.Blue)
                    HomeSpiritValue(if (ru) "Энергия" else "Energy", result.petState.energy, c.Gold)
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StoryIcon(StoryIconKind.FLAME, Modifier.size(20.dp))
                        Text(if (ru) "${state.progress.streak} дн. подряд" else "${state.progress.streak} day streak", color = c.Text, fontSize = 11.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StoryIcon(StoryIconKind.CRYSTAL, Modifier.size(20.dp))
                        Text(number(state.rpgMeta.crystals), color = c.Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeSpiritValue(label: String, value: Int, color: Color) {
    Column {
        Text(label, color = HeroHomeColors.Muted, fontSize = 11.sp, letterSpacing = .15.sp)
        Text("${value.coerceIn(0, 100)}%", color = color, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun HomeHabitCard(
    title: String,
    value: String,
    progress: Float,
    icon: StoryIconKind,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier,
    actionLabel: String,
    valueTag: String? = null,
    actionTag: String? = null,
) {
    val c = HeroHomeColors
    StoryPanel(modifier = modifier, contentPadding = PaddingValues(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            StoryIcon(icon, Modifier.size(42.dp))
            Spacer(Modifier.width(6.dp))
            Text(title, color = c.Text, fontSize = 14.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(5.dp))
        Text(value, color = accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.heightIn(min = 32.dp).then(if (valueTag != null) Modifier.testTag(valueTag) else Modifier))
        LinearProgressIndicator(progress = { progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape), color = accent, trackColor = accent.copy(alpha = .15f))
        TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).then(if (actionTag != null) Modifier.testTag(actionTag) else Modifier), contentPadding = PaddingValues(horizontal = 0.dp, vertical = 6.dp)) {
            Text(actionLabel, color = c.Gold, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun HomeSectionHeading(title: String, eyebrow: String) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(eyebrow, color = HeroHomeColors.Gold, fontSize = 11.sp, letterSpacing = 1.1.sp, fontWeight = FontWeight.Bold)
        StoryTitle(title = title)
    }
}

@Composable
private fun HomeModeCard(title: String, genre: String, detail: String, image: Int, accent: Color, modifier: Modifier, onClick: () -> Unit) {
    val c = HeroHomeColors
    StoryPanel(modifier = modifier.clickable(onClick = onClick), contentPadding = PaddingValues(0.dp)) {
        Box(Modifier.fillMaxWidth().heightIn(min = 220.dp).clip(RoundedCornerShape(18.dp))) {
            Image(painterResource(image), null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color(0x331A1427), Color(0xFA1A1427)))))
            Column(Modifier.padding(14.dp)) {
                Text(genre, color = accent, fontSize = 10.sp, letterSpacing = .7.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(48.dp))
                Text(title, color = c.Text, fontSize = 20.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
                Text(detail, color = c.Muted, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 5.dp).heightIn(min = 46.dp))
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (genre == "ROGUELIKE") "D6" else "∞", color = accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    Icon(Icons.Outlined.ArrowForward, null, tint = accent, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun HomeDailyChallenge(state: PhoneAppState, ru: Boolean, onAccept: (List<DailyChallengeExercise>) -> Unit, onExercise: (DailyChallengeExercise) -> Unit, onTraining: () -> Unit) {
    val c = HeroHomeColors
    val ink = Color(0xFF422B24)
    val muted = Color(0xFF725848)
    var selectedNames by rememberSaveable(state.stats.date) { mutableStateOf(listOf<String>()) }
    val challenge = state.dailyChallenge
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HomeSectionHeading(if (ru) "Задания дня" else "Daily quests", if (ru) "РЕАЛЬНЫЕ УСИЛИЯ → ИГРОВАЯ СИЛА" else "REAL EFFORT → IN-GAME POWER")
        HomePanel(parchment = true) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StoryIcon(StoryIconKind.SCROLL, Modifier.size(34.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (ru) "Доска приключений" else "Adventure board", color = ink, fontSize = 18.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
            if (!challenge.accepted) {
                Text(if (ru) "Выбери 3 из 5 упражнений" else "Choose 3 of 5 exercises", color = ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text(if (ru) "Выполняй в своём темпе. Перерывы разрешены." else "Go at your pace. Take breaks when needed.", color = muted, fontSize = 12.sp, modifier = Modifier.padding(top = 5.dp, bottom = 10.dp))
                DailyChallengeRules.selectableExercises.forEach { exercise ->
                    val checked = exercise.name in selectedNames
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(10.dp)).toggleable(value = checked, role = Role.Checkbox, onValueChange = {
                            selectedNames = if (checked) selectedNames - exercise.name else if (selectedNames.size < DailyChallengeRules.REQUIRED_EXERCISES) selectedNames + exercise.name else selectedNames
                        }), verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = checked, onCheckedChange = null, colors = CheckboxDefaults.colors(checkedColor = Color(0xFF657A4D), uncheckedColor = muted, checkmarkColor = Color(0xFFF4E6C9)))
                        Spacer(Modifier.width(8.dp))
                        Text(homeExerciseTitle(exercise, ru), color = ink, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Text("${DailyChallengeRules.targetFor(exercise, state.progress.level)}", color = muted, fontSize = 13.sp)
                        Spacer(Modifier.width(5.dp))
                    }
                }
                Spacer(Modifier.height(10.dp))
                StoryActionButton(
                    text = if (ru) "Принять квест · ${selectedNames.size}/3" else "Accept quest · ${selectedNames.size}/3",
                    onClick = { onAccept(selectedNames.map { DailyChallengeExercise.valueOf(it) }) },
                    enabled = selectedNames.size == DailyChallengeRules.REQUIRED_EXERCISES,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (challenge.completed) { if (ru) "Квест выполнен" else "Quest complete" } else { if (ru) "Квест принят" else "Quest accepted" }, color = ink, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Icon(if (challenge.completed) Icons.Outlined.CheckCircle else Icons.Outlined.LocalFireDepartment, null, tint = c.Gold)
                }
                Spacer(Modifier.height(10.dp))
                challenge.exercises.forEach { exercise ->
                    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(10.dp)).clickable { onExercise(exercise.exercise) }, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(homeExerciseTitle(exercise.exercise, ru), color = ink, fontSize = 13.sp)
                            Spacer(Modifier.height(5.dp))
                            LinearProgressIndicator(progress = (exercise.completedReps.toFloat() / exercise.target.coerceAtLeast(1)).coerceIn(0f, 1f), color = Color(0xFF657A4D), trackColor = Color(0xFF657A4D).copy(alpha = .12f), modifier = Modifier.fillMaxWidth(.85f).height(3.dp))
                        }
                        Text("${exercise.completedReps.coerceAtMost(exercise.target)}/${exercise.target}", color = muted, fontSize = 12.sp)
                        Icon(Icons.Outlined.ChevronRight, null, tint = Color(0xFF657A4D), modifier = Modifier.size(20.dp))
                    }
                }
                if (!challenge.completed) TextButton(onClick = onTraining, modifier = Modifier.fillMaxWidth()) { Text(if (ru) "Открыть тренировку" else "Open workout", color = Color(0xFF657A4D)) }
                else Text(if (ru) "Награда зачислена. Хорошая работа!" else "Reward added. Well done!", color = Color(0xFF657A4D), fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
}

@Composable
private fun HomePanel(onClick: (() -> Unit)? = null, parchment: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    StoryPanel(
        modifier = Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        parchment = parchment,
        contentPadding = PaddingValues(16.dp),
        content = content,
    )
}

private fun homeExerciseTitle(exercise: DailyChallengeExercise, ru: Boolean): String = when (exercise) {
    DailyChallengeExercise.PUSH_UP -> if (ru) "Отжимания" else "Push-ups"
    DailyChallengeExercise.SQUAT -> if (ru) "Приседания" else "Squats"
    DailyChallengeExercise.PULL_UP -> if (ru) "Подтягивания" else "Pull-ups"
    DailyChallengeExercise.ABS -> if (ru) "Скручивания" else "Crunches"
    DailyChallengeExercise.DUMBBELL -> if (ru) "Сгибания с гантелями" else "Dumbbell curls"
}

private fun number(value: Int): String = String.format(Locale.getDefault(), "%,d", value).replace(',', ' ')
