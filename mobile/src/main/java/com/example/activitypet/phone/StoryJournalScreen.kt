package com.example.activitypet.phone

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.activitypet.engine.*
import java.time.LocalDate
import java.time.YearMonth
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

/** The artwork frames native controls. Every number comes from a persisted record. */
@Composable
@OptIn(ExperimentalComposeUiApi::class)
internal fun StoryJournalScreen(
    currentStreak: Int,
    history: List<DayRecord>,
    statHistory: List<DailyStats>,
    stats: DailyStats,
    meals: List<MealDiaryEntry>,
    progress: ProgressState,
    targets: Targets,
    language: AppLanguage,
    onWater: () -> Unit,
    onAddRecord: () -> Unit,
    onShowProfile: () -> Unit,
    onDateDetails: (String) -> Unit,
) {
    val ru = language == AppLanguage.RU
    val locale = Locale.forLanguageTag(when (language) {
        AppLanguage.RU -> "ru"
        AppLanguage.EN -> "en"
        AppLanguage.KK -> "kk"
        AppLanguage.ZH -> "zh"
        AppLanguage.ES -> "es"
        AppLanguage.JA -> "ja"
        AppLanguage.FR -> "fr"
    })
    val today = LocalDate.now()
    var selectedKey by rememberSaveable { mutableStateOf(today.toString()) }
    var calendarExpanded by rememberSaveable { mutableStateOf(false) }
    val selected = storyJournalDate(selectedKey)?.coerceAtMost(today) ?: today
    val dates = storyJournalWeek(selected)
    val days = dates.map { storyJournalDay(it, today, stats, statHistory, meals) }
    val selectedDay = storyJournalDay(selected, today, stats, statHistory, meals)
    val records = (history.map { it.date } + statHistory.map { it.date } + meals.map { it.date } + stats.date)
        .mapNotNull(::storyJournalDate).filter { it <= today }.toSet()
    val months = (records + today).map { YearMonth.from(it) }.distinct().sortedDescending()
    val weekLabel = dates.first().format(DateTimeFormatter.ofPattern("d MMM", locale)) + " — " +
        dates.last().format(DateTimeFormatter.ofPattern("d MMM", locale))
    Box(Modifier.fillMaxSize().semantics { testTagsAsResourceId = true }
        .background(Brush.verticalGradient(listOf(Color(0xFF171221), Color(0xFF28182F), Color(0xFF15111F))))) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("journal_page"),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "title") {
                StoryTitle(if (ru) "Дневник" else "Journal", if (ru) "Твой путь становится историей" else "Your journey becomes a story") {
                    OutlinedButton(onClick = onShowProfile, contentPadding = PaddingValues(horizontal = 11.dp),
                        border = BorderStroke(1.dp, StoryPalette.Gold.copy(alpha = .55f))) {
                        Text(if (ru) "Профиль" else "Profile", color = StoryPalette.Cream, fontSize = 12.sp)
                    }
                }
            }
            item(key = "week") {
                StoryPanel(Modifier.fillMaxWidth().testTag("journal_week"), contentPadding = PaddingValues(10.dp)) {
                    Row(Modifier.fillMaxWidth().semantics { contentDescription = "journal_selected_date:$selected" }, verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { selectedKey = selected.minusWeeks(1).toString() }, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("journal_previous_week")) {
                            Text("‹", fontSize = 28.sp, color = StoryPalette.Gold, modifier = Modifier.semantics { contentDescription = if (ru) "Предыдущая неделя" else "Previous week" })
                        }
                        Text(weekLabel, color = StoryPalette.Cream, fontFamily = FontFamily.Serif,
                            modifier = Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 13.sp)
                        TextButton(onClick = { selectedKey = selected.plusWeeks(1).coerceAtMost(today).toString() },
                            enabled = dates.last() < today,
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("journal_next_week")) {
                            Text("›", fontSize = 28.sp, color = if (dates.last() < today) StoryPalette.Gold else StoryPalette.Muted.copy(alpha = .35f),
                                modifier = Modifier.semantics { contentDescription = if (ru) "Следующая неделя" else "Next week" })
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        days.forEach { day ->
                            val active = day.date == selected
                            Column(Modifier.weight(1f).heightIn(min = 62.dp).storyFrame(highlighted = active)
                                .selectable(active, enabled = !day.isFuture, role = Role.Tab, onClick = { selectedKey = day.date.toString() })
                                .testTag("journal_date_${day.date}").padding(vertical = 7.dp, horizontal = 1.dp),
                                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                val ink = if (day.isFuture) StoryPalette.Muted.copy(alpha = .35f) else if (active) StoryPalette.Gold else StoryPalette.Cream
                                Text(day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale).replace(".", ""), fontSize = 10.sp, color = ink)
                                Text(day.date.dayOfMonth.toString(), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = ink)
                                Text(if (day.date == today) "◆" else if (day.hasRecord) "·" else " ", color = ink, fontSize = 9.sp)
                            }
                        }
                    }
                    if (selected != today) TextButton(onClick = { selectedKey = today.toString() }, modifier = Modifier.align(Alignment.CenterHorizontally).testTag("journal_today")) {
                        Text(if (ru) "Вернуться к сегодня" else "Back to today", color = StoryPalette.Gold)
                    } else Text(if (ru) "Сегодня" else "Today", color = StoryPalette.Gold, fontSize = 11.sp,
                        modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 7.dp).testTag("journal_today"))
                }
            }
            item(key = "journey") {
                StoryPanel(contentPadding = PaddingValues(7.dp)) {
                    StoryBanner(StoryBannerKind.JOURNAL)
                    Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        StoryIcon(StoryIconKind.FLAME, Modifier.size(32.dp))
                        Column(Modifier.weight(1f).padding(start = 7.dp)) {
                            Text(if (ru) "Маленькие шаги — большая сила" else "Small steps, growing strength", color = StoryPalette.Cream,
                                fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(if (ru) "Уровень ${progress.level} · серия $currentStreak дн." else "Level ${progress.level} · $currentStreak day streak",
                                color = StoryPalette.Gold, fontSize = 11.sp)
                        }
                    }
                }
            }
            item(key = "metrics") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        JournalMetric(StoryIconKind.STEPS, if (ru) "Шаги" else "Steps", selectedDay.stats?.steps?.toString() ?: "—",
                            if (ru) "Цель ${targets.stepGoal}" else "Goal ${targets.stepGoal}", "journal_steps_value", Modifier.weight(1f))
                        JournalMetric(StoryIconKind.WATER, if (ru) "Вода" else "Water", selectedDay.stats?.waterMl?.let { if (ru) "$it мл" else "$it ml" } ?: "—",
                            if (ru) "Цель ${targets.waterMl} мл" else "Goal ${targets.waterMl} ml", "journal_water_value", Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val sleep = selectedDay.stats?.sleepHours?.takeIf { it > 0 }?.let { hours ->
                            val minutes = (hours * 60).roundToInt(); if (ru) "${minutes / 60} ч ${minutes % 60} мин" else "${minutes / 60} h ${minutes % 60} min"
                        } ?: "—"
                        JournalMetric(StoryIconKind.SLEEP, if (ru) "Сон" else "Sleep", sleep,
                            if (ru) "За выбранный день" else "Selected day", "journal_sleep_value", Modifier.weight(1f))
                        JournalMetric(StoryIconKind.FOOD, if (ru) "Питание" else "Nutrition", selectedDay.calories?.let { if (ru) "$it ккал" else "$it kcal" } ?: "—",
                            if (ru) "Записано за день" else "Recorded today", "journal_calories_value", Modifier.weight(1f))
                    }
                }
            }
            item(key = "actions") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StoryActionButton(if (ru) "+ Добавить запись" else "+ Add record", onAddRecord,
                        modifier = Modifier.weight(1.5f).testTag("journal_add_record"), enabled = selected == today)
                    StoryActionButton(if (ru) "+250 мл" else "+250 ml", onWater,
                        modifier = Modifier.weight(1f).testTag("journal_water"), enabled = selected == today)
                }
                if (selected != today) Text(if (ru) "Новые записи добавляются за сегодня" else "New records are added to today", color = StoryPalette.Muted,
                    fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
            }
            item(key = "chart") { JournalWeekChart(days, selected, targets.stepGoal, ru, locale) { selectedKey = it.toString() } }
            item(key = "records") { JournalDayRecords(selectedDay, ru, locale, onDateDetails) }
            item(key = "calendar_toggle") {
                OutlinedButton(onClick = { calendarExpanded = !calendarExpanded }, modifier = Modifier.fillMaxWidth().testTag("journal_calendar"),
                    border = BorderStroke(1.dp, StoryPalette.Gold.copy(alpha = .55f))) {
                    StoryIcon(StoryIconKind.JOURNAL, Modifier.size(30.dp))
                    Text(if (ru) (if (calendarExpanded) "Скрыть календарь" else "Календарь · все дни") else (if (calendarExpanded) "Hide calendar" else "Calendar · all days"),
                        color = StoryPalette.Cream, modifier = Modifier.padding(start = 10.dp))
                }
            }
            if (calendarExpanded) items(months, key = { "month_$it" }) { month ->
                JournalMonth(month, records, today, locale, selected) { date ->
                    selectedKey = date.toString()
                    onDateDetails(date.toString())
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun JournalMetric(icon: StoryIconKind, label: String, value: String, detail: String, tag: String, modifier: Modifier) {
    StoryPanel(modifier, contentPadding = PaddingValues(11.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StoryIcon(icon, Modifier.size(40.dp))
            Column(Modifier.weight(1f)) {
                Text(label, color = StoryPalette.Muted, fontSize = 11.sp)
                Text(value, color = StoryPalette.Cream, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.testTag(tag))
            }
        }
        Text(detail, color = StoryPalette.Gold, fontSize = 10.sp, modifier = Modifier.padding(top = 5.dp))
    }
}

@Composable
private fun JournalWeekChart(days: List<StoryJournalDay>, selected: LocalDate, goal: Int, ru: Boolean, locale: Locale, onDate: (LocalDate) -> Unit) {
    val top = max(goal.coerceAtLeast(1), days.maxOfOrNull { it.stats?.steps ?: 0 } ?: 0)
    StoryPanel(Modifier.fillMaxWidth().testTag("journal_chart")) {
        Text(if (ru) "Активность за неделю" else "Weekly activity", color = StoryPalette.Cream, fontFamily = FontFamily.Serif, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(if (ru) "Шаги · шкала до $top" else "Steps · scale to $top", color = StoryPalette.Muted, fontSize = 11.sp)
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
            days.forEach { day ->
                val steps = day.stats?.steps
                val active = selected == day.date
                Column(Modifier.weight(1f).clickable(enabled = !day.isFuture) { onDate(day.date) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(steps?.toString() ?: "—", color = if (active) StoryPalette.Gold else StoryPalette.Muted, fontSize = 9.sp)
                    Box(Modifier.fillMaxWidth().height(100.dp).padding(horizontal = 4.dp), contentAlignment = Alignment.BottomCenter) {
                        if (steps != null) Box(Modifier.fillMaxWidth().height(max(3f, steps.toFloat() / top * 96f).dp)
                            .background(Brush.verticalGradient(if (active) listOf(Color(0xFFFFD88F), Color(0xFFB47736)) else listOf(Color(0xFFBD87D6), Color(0xFF664475))), RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)))
                        else Box(Modifier.fillMaxWidth().height(1.dp).background(StoryPalette.Muted.copy(alpha = .20f)))
                    }
                    Text(day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale).replace(".", ""), color = if (active) StoryPalette.Gold else StoryPalette.Muted, fontSize = 10.sp,
                        modifier = Modifier.padding(top = 5.dp))
                }
            }
        }
        Text(if (ru) "Всего ${days.sumOf { it.stats?.steps ?: 0 }} шагов · «—» нет данных" else "Total ${days.sumOf { it.stats?.steps ?: 0 }} steps · ‘—’ no data",
            color = StoryPalette.Muted, fontSize = 10.sp, modifier = Modifier.padding(top = 10.dp))
    }
}

@Composable
private fun JournalDayRecords(day: StoryJournalDay, ru: Boolean, locale: Locale, onDetails: (String) -> Unit) {
    val brown = StoryPalette.Brown
    val timeFormat = remember(locale) { DateTimeFormatter.ofPattern("HH:mm", locale).withZone(ZoneId.systemDefault()) }
    StoryPanel(Modifier.fillMaxWidth().testTag("journal_meals"), parchment = true) {
        Text(if (ru) "Записи дня" else "Daily records", color = brown, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 21.sp)
        Text(day.date.format(DateTimeFormatter.ofPattern("d MMMM", locale)), color = brown.copy(alpha = .7f), fontSize = 12.sp)
        val s = day.stats
        val hasSummary = s != null && (s.waterMl > 0 || s.activeMinutes > 0 || s.exerciseReps > 0 || s.yogaHoldSeconds > 0)
        if (day.meals.isEmpty() && !hasSummary) {
            Text(if (ru) "Пока нет записей" else "No entries yet", color = brown, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 16.dp).testTag("journal_empty"))
            Text(if (ru) "Добавь питание или воду. Здесь появятся сохранённые записи и итоги активности." else "Add a meal or water. Saved records and activity totals will appear here.",
                color = brown.copy(alpha = .8f), fontSize = 12.sp, modifier = Modifier.padding(top = 5.dp))
        }
        if ((s?.waterMl ?: 0) > 0) JournalRecordRow(StoryIconKind.WATER, if (ru) "Вода за день" else "Daily water", "${s!!.waterMl} ${if (ru) "мл" else "ml"}", "journal_water_record")
        if ((s?.activeMinutes ?: 0) > 0 || (s?.exerciseReps ?: 0) > 0) JournalRecordRow(StoryIconKind.TRAINER,
            if (ru) "Активность за день" else "Daily activity", if (ru) "${s!!.activeMinutes} мин · ${s.exerciseReps} повт." else "${s!!.activeMinutes} min · ${s.exerciseReps} reps", "journal_training_record")
        if ((s?.yogaHoldSeconds ?: 0) > 0) JournalRecordRow(StoryIconKind.SLEEP, if (ru) "Йога за день" else "Daily yoga", "${s!!.yogaHoldSeconds} ${if (ru) "сек" else "sec"}", "journal_yoga_record")
        day.meals.forEach { meal ->
            val time = if (meal.savedAt > 0) timeFormat.format(Instant.ofEpochMilli(meal.savedAt)) + " · " else ""
            JournalRecordRow(StoryIconKind.FOOD, time + meal.dishName,
                "${meal.calories} ${if (ru) "ккал" else "kcal"}", "journal_meal_${meal.id}")
        }
        if (day.hasRecord) TextButton(onClick = { onDetails(day.date.toString()) }, modifier = Modifier.align(Alignment.End).testTag("journal_details")) {
            Text(if (ru) "Подробнее о дне →" else "Day details →", color = brown, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun JournalRecordRow(icon: StoryIconKind, title: String, value: String, tag: String) {
    HorizontalDivider(color = StoryPalette.Brown.copy(alpha = .15f), modifier = Modifier.padding(top = 10.dp))
    Row(Modifier.fillMaxWidth().testTag(tag).padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        StoryIcon(icon, Modifier.size(30.dp))
        Text(title, modifier = Modifier.weight(1f), color = StoryPalette.Brown, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Text(value, color = StoryPalette.Brown, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
    }
}

@Composable
private fun JournalMonth(month: YearMonth, records: Set<LocalDate>, today: LocalDate, locale: Locale, selected: LocalDate, onDate: (LocalDate) -> Unit) {
    StoryPanel(Modifier.fillMaxWidth()) {
        Text(month.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale)), color = StoryPalette.Cream, fontSize = 18.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
        val firstOffset = month.atDay(1).dayOfWeek.value - 1
        val cells = List(firstOffset) { null } + (1..month.lengthOfMonth()).map(month::atDay)
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                (week + List(7 - week.size) { null }).forEach { date ->
                    Box(Modifier.weight(1f).heightIn(min = 47.dp).padding(vertical = 3.dp), contentAlignment = Alignment.Center) {
                        if (date != null) Surface(color = if (date == selected) StoryPalette.Gold.copy(alpha = .18f) else Color.Transparent,
                            shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, if (date in records) StoryPalette.Gold.copy(alpha = .65f) else Color.Transparent),
                            modifier = Modifier.fillMaxSize().clickable(enabled = date <= today && date in records) { onDate(date) }) {
                            Box(contentAlignment = Alignment.Center) { Text(date.dayOfMonth.toString(), color = if (date > today || date !in records) StoryPalette.Muted.copy(alpha = .35f) else StoryPalette.Cream, fontSize = 13.sp) }
                        }
                    }
                }
            }
        }
    }
}
