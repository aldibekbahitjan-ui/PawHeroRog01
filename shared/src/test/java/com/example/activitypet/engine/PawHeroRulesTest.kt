package com.example.activitypet.engine

import org.junit.Assert.*
import org.junit.Test

class PawHeroRulesTest {
    @Test fun `daily targets grow gradually and are capped for invalid saved levels`() {
        val beginnerCaps = mapOf(
            DailyChallengeExercise.PUSH_UP to 6,
            DailyChallengeExercise.SQUAT to 10,
            DailyChallengeExercise.PULL_UP to 1,
            DailyChallengeExercise.ABS to 8,
            DailyChallengeExercise.DUMBBELL to 8,
        )
        for (exercise in DailyChallengeExercise.entries) {
            val targets = (1..PetGameEngine.PET_MAX_LEVEL).map { DailyChallengeRules.targetFor(exercise, it) }
            assertEquals(beginnerCaps.getValue(exercise), targets.first())
            assertTrue(targets.zipWithNext().all { (a, b) -> b >= a && b - a <= 3 })
            assertEquals(targets.first(), DailyChallengeRules.targetFor(exercise, Int.MIN_VALUE))
            assertEquals(targets.last(), DailyChallengeRules.targetFor(exercise, Int.MAX_VALUE))
        }
    }

    private fun challenge() = DailyChallengeState(
        date = "2026-11-07", accepted = true, curseActiveDate = "2026-11-07",
        exercises = listOf(
            DailyChallengeExerciseProgress(DailyChallengeExercise.SQUAT, 2),
            DailyChallengeExerciseProgress(DailyChallengeExercise.ABS, 1),
            DailyChallengeExerciseProgress(DailyChallengeExercise.PUSH_UP, 1),
        ),
    )

    @Test fun `only chosen exercises advance and all three are needed for one reward`() {
        var state = challenge()
        assertEquals(state, DailyChallengeRules.recordRep(state, DailyChallengeExercise.PULL_UP))
        state = DailyChallengeRules.recordRep(state, DailyChallengeExercise.SQUAT)
        state = DailyChallengeRules.recordRep(state, DailyChallengeExercise.ABS)
        state = DailyChallengeRules.recordRep(state, DailyChallengeExercise.PUSH_UP)
        assertFalse(state.completed)
        assertFalse(state.rewardClaimed)
        state = DailyChallengeRules.recordRep(state, DailyChallengeExercise.SQUAT)
        assertTrue(state.completed)
        assertTrue(state.rewardClaimed)
        assertEquals("", state.curseActiveDate)
        repeat(100) { assertEquals(state, DailyChallengeRules.recordRep(state, DailyChallengeExercise.SQUAT)) }
    }

    @Test fun `unaccepted or corrupt imported challenge cannot mint a reward`() {
        assertEquals(challenge().copy(accepted = false), DailyChallengeRules.recordRep(challenge().copy(accepted = false), DailyChallengeExercise.SQUAT))
        val duplicate = challenge().copy(exercises = List(3) { DailyChallengeExerciseProgress(DailyChallengeExercise.SQUAT, 1) })
        assertEquals(duplicate, DailyChallengeRules.recordRep(duplicate, DailyChallengeExercise.SQUAT))
        val zeroTarget = challenge().copy(exercises = challenge().exercises.map { it.copy(target = 0) })
        assertEquals(zeroTarget, DailyChallengeRules.recordRep(zeroTarget, DailyChallengeExercise.SQUAT))
    }

    @Test fun `water input rejects invalid entries and cannot overflow`() {
        assertEquals(450, HabitInputRules.addWater(200, 250))
        assertEquals(200, HabitInputRules.addWater(200, -250))
        assertEquals(200, HabitInputRules.addWater(200, Int.MAX_VALUE))
        assertEquals(HabitInputRules.MAX_DAILY_WATER_ML, HabitInputRules.addWater(Int.MAX_VALUE, 200))
        assertEquals(200, HabitInputRules.addWater(-10, 200))
    }

    @Test fun `saturated repetition counter does not repeatedly award crystals`() {
        assertEquals(1, HabitInputRules.exerciseCrystalReward(9, 10))
        assertEquals(0, HabitInputRules.exerciseCrystalReward(10, 11))
        assertEquals(1, HabitInputRules.exerciseCrystalReward(999, 1000))
        assertEquals(0, HabitInputRules.exerciseCrystalReward(1000, 1000))
        assertEquals(0, HabitInputRules.exerciseCrystalReward(1000, 0))
    }

    @Test fun `re-evaluating same successful day cannot increase streak twice`() {
        val profile = UserProfile()
        val targets = PetGameEngine.buildTargets(profile)
        val stats = DailyStats(
            date = "2026-11-07", steps = targets.stepGoal,
            activeMinutes = targets.activityMinutesGoal,
            waterMl = targets.waterMl, caloriesEaten = targets.calories,
            sleepHours = targets.sleepGoalHours, taskEnergy = 50,
        )
        val first = PetGameEngine.evaluateDay(profile, stats, ProgressState())
        val second = PetGameEngine.evaluateDay(profile, stats, first.progress)
        assertEquals(1, first.progress.streak)
        assertEquals(first.progress.streak, second.progress.streak)
        assertEquals(first.progress.lastCompletedDate, second.progress.lastCompletedDate)
    }

    @Test fun `rollover resets choices and applies failed challenge only the following day`() {
        val partial = DailyChallengeRules.recordRep(challenge(), DailyChallengeExercise.SQUAT)
        val tomorrow = DailyChallengeRules.forDate(partial, "2026-11-08")
        assertFalse(tomorrow.accepted)
        assertFalse(tomorrow.rewardClaimed)
        assertTrue(tomorrow.exercises.isEmpty())
        assertEquals("2026-11-08", tomorrow.curseActiveDate)
        assertEquals(tomorrow, DailyChallengeRules.forDate(tomorrow, "2026-11-08"))
        assertEquals("", DailyChallengeRules.forDate(tomorrow, "2026-11-09").curseActiveDate)
        assertEquals("", DailyChallengeRules.forDate(partial, "2026-11-10").curseActiveDate)
    }

    @Test fun `finalizing the same inactive day cannot consume protection twice`() {
        val progress = ProgressState(streak = 7, restDaysRemaining = 2)
        val first = PetGameEngine.finalizeInactiveDay(progress, "2026-11-07")
        assertEquals(1, first.restDaysRemaining)
        assertEquals(7, first.streak)
        assertEquals(first, PetGameEngine.finalizeInactiveDay(first, "2026-11-07"))
        val tomorrow = PetGameEngine.finalizeInactiveDay(first, "2026-11-08")
        assertEquals(0, tomorrow.restDaysRemaining)
        assertEquals(7, tomorrow.streak)
    }

    @Test fun `large imported activity and streak counters do not overflow`() {
        val profile = UserProfile()
        val target = PetGameEngine.buildTargets(profile)
        val stats = DailyStats(date = "2026-11-07", steps = Int.MAX_VALUE, bonusActivitySteps = 2000,
            activeMinutes = target.activityMinutesGoal, waterMl = target.waterMl,
            caloriesEaten = target.calories, taskEnergy = 50)
        val result = PetGameEngine.evaluateDay(profile, stats, ProgressState(streak = Int.MAX_VALUE))
        assertEquals(100, result.scores.activityScore)
        assertEquals(Int.MAX_VALUE, result.progress.streak)
    }

    @Test fun `new install is Russian and fox themed without replacing saved choice`() {
        assertEquals(AppLanguage.RU, PhoneAppState().language)
        assertEquals("🦊", PetAppearance().emoji)
        assertEquals(AppLanguage.EN, PhoneAppState(language = AppLanguage.EN).language)
    }
}
