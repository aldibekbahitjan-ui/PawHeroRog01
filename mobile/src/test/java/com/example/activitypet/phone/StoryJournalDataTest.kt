package com.example.activitypet.phone

import com.example.activitypet.engine.DailyStats
import com.example.activitypet.engine.MealDiaryEntry
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class StoryJournalDataTest {
    private val today = LocalDate.of(2026, 11, 10)

    @Test fun missingDayIsDifferentFromObservedZeroSteps() {
        val missing = storyJournalDay(today.minusDays(1), today, DailyStats(date = today.toString()), emptyList(), emptyList())
        val recorded = storyJournalDay(today.minusDays(1), today, DailyStats(date = today.toString()),
            listOf(DailyStats(date = today.minusDays(1).toString(), steps = 0)), emptyList())
        assertNull(missing.stats)
        assertFalse(missing.hasRecord)
        assertEquals(0, recorded.stats?.steps)
        assertTrue(recorded.hasRecord)
    }

    @Test fun currentSnapshotOverridesArchivedDuplicateOnlyOnItsOwnDate() {
        val live = DailyStats(date = today.toString(), waterMl = 750)
        val history = listOf(DailyStats(date = today.toString(), waterMl = 250),
            DailyStats(date = today.minusDays(1).toString(), waterMl = 500))
        assertEquals(750, storyJournalDay(today, today, live, history, emptyList()).stats?.waterMl)
        assertEquals(500, storyJournalDay(today.minusDays(1), today, live, history, emptyList()).stats?.waterMl)
    }

    @Test fun staleCurrentStatsAreNeverPresentedAsToday() {
        val stale = DailyStats(date = today.minusDays(2).toString(), steps = 9000)
        assertNull(storyJournalDay(today, today, stale, emptyList(), emptyList()).stats)
        assertEquals(9000, storyJournalDay(today.minusDays(2), today, stale, emptyList(), emptyList()).stats?.steps)
        assertEquals(123, storyJournalDay(today, today, DailyStats(steps = 123), emptyList(), emptyList()).stats?.steps)
    }

    @Test fun futureRecordsAreNotShownEvenIfTheyExistInAnImportedBackup() {
        val future = today.plusDays(1)
        val day = storyJournalDay(future, today, DailyStats(date = future.toString(), steps = 5000), emptyList(),
            listOf(MealDiaryEntry(id = "future", date = future.toString(), savedAt = 1, calories = 200)))
        assertTrue(day.isFuture)
        assertNull(day.stats)
        assertTrue(day.meals.isEmpty())
        assertFalse(day.hasRecord)
    }

    @Test fun dedicatedMealDateAndSavedTimeControlTheActualDiary() {
        val date = today.minusDays(1)
        val meals = listOf(
            MealDiaryEntry(id = "later", date = date.toString(), savedAt = 20, calories = 300),
            MealDiaryEntry(id = "other", date = today.toString(), savedAt = 10, calories = 1000),
            MealDiaryEntry(id = "earlier", date = date.toString(), savedAt = 5, calories = 200),
        )
        val day = storyJournalDay(date, today, DailyStats(date = today.toString()), emptyList(), meals)
        assertEquals(listOf("earlier", "later"), day.meals.map { it.id })
        assertEquals(500, day.calories)
        assertTrue(day.hasRecord)
        assertNull(day.stats)
    }

    @Test fun weekCrossesYearBoundaryAndInvalidDatesStayAbsent() {
        assertEquals(listOf("2025-12-29", "2025-12-30", "2025-12-31", "2026-01-01", "2026-01-02", "2026-01-03", "2026-01-04"),
            storyJournalWeek(LocalDate.of(2026, 1, 1)).map { it.toString() })
        assertNull(storyJournalDate("2026-02-29"))
        assertNull(storyJournalDate(""))
        assertEquals(LocalDate.of(2024, 2, 29), storyJournalDate("2024-02-29"))
    }
}
