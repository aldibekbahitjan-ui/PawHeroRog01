package com.example.activitypet.phone

import com.example.activitypet.engine.DailyStats
import com.example.activitypet.engine.MealDiaryEntry
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** Missing and future snapshots stay absent; a gap is not an observed zero-step day. */
internal data class StoryJournalDay(
    val date: LocalDate,
    val stats: DailyStats?,
    val meals: List<MealDiaryEntry>,
    val isFuture: Boolean,
) {
    val hasRecord: Boolean get() = stats != null || meals.isNotEmpty()
    val calories: Int? get() = stats?.caloriesEaten?.takeIf { it > 0 }
        ?: meals.takeIf { it.isNotEmpty() }?.sumOf { it.calories }
        ?: stats?.caloriesEaten
}

internal fun storyJournalDate(value: String): LocalDate? = runCatching { LocalDate.parse(value) }.getOrNull()

internal fun storyJournalDay(
    date: LocalDate,
    today: LocalDate,
    current: DailyStats,
    history: List<DailyStats>,
    meals: List<MealDiaryEntry>,
): StoryJournalDay {
    if (date > today) return StoryJournalDay(date, null, emptyList(), true)
    val currentDate = storyJournalDate(current.date.ifBlank { today.toString() })
    val snapshot = if (currentDate == date) current else history.lastOrNull { storyJournalDate(it.date) == date }
    return StoryJournalDay(date, snapshot, meals.filter { storyJournalDate(it.date) == date }.sortedBy { it.savedAt }, false)
}

internal fun storyJournalWeek(date: LocalDate): List<LocalDate> {
    val monday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    return (0L..6L).map(monday::plusDays)
}
