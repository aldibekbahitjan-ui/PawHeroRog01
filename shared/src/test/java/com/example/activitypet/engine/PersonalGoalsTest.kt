package com.example.activitypet.engine

import org.junit.Assert.*
import org.junit.Test
import kotlinx.serialization.json.Json

class PersonalGoalsTest {
    @Test fun `default profile keeps calculated goals`() {
        val profile = UserProfile(age = 32, weightKg = 70f)
        val targets = PetGameEngine.buildTargets(profile)
        assertEquals(2200, targets.waterMl)
        assertEquals(8500, targets.stepGoal)
        assertEquals(8f, targets.sleepGoalHours, .001f)
    }

    @Test fun `old saved profiles without goal fields still decode as automatic`() {
        val profile = Json.decodeFromString<UserProfile>("""{"age":32,"weightKg":70.0}""")
        assertNull(profile.manualWaterMl)
        assertNull(profile.manualStepGoal)
        assertNull(profile.manualSleepHours)
        assertEquals(2200, PetGameEngine.buildTargets(profile).waterMl)
    }

    @Test fun `personal goals replace only chosen habits`() {
        val profile = UserProfile(age = 30)
        val auto = PetGameEngine.buildTargets(profile)
        val targets = PetGameEngine.buildTargets(profile.copy(manualWaterMl = 2250))
        assertEquals(2250, targets.waterMl)
        assertEquals(auto.stepGoal, targets.stepGoal)
        assertEquals(auto.sleepGoalHours, targets.sleepGoalHours, .001f)
        assertEquals(auto.calories, targets.calories)
        assertEquals(auto.proteinG, targets.proteinG)
    }

    @Test fun `valid personal boundaries are preserved`() {
        val low = PetGameEngine.buildTargets(UserProfile(manualWaterMl = 500, manualStepGoal = 500, manualSleepHours = 4f))
        val high = PetGameEngine.buildTargets(UserProfile(manualWaterMl = 6000, manualStepGoal = 50000, manualSleepHours = 12f))
        assertEquals(500, low.waterMl); assertEquals(500, low.stepGoal); assertEquals(4f, low.sleepGoalHours, .001f)
        assertEquals(6000, high.waterMl); assertEquals(50000, high.stepGoal); assertEquals(12f, high.sleepGoalHours, .001f)
    }

    @Test fun `invalid and non finite values fall back to automatic goals`() {
        val base = UserProfile(age = 16)
        val auto = PetGameEngine.buildTargets(base)
        for (sleep in listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, 3.9f, 12.1f)) {
            val result = PetGameEngine.buildTargets(base.copy(manualWaterMl = -1, manualStepGoal = Int.MAX_VALUE, manualSleepHours = sleep))
            assertEquals(auto, result)
        }
    }

    @Test fun `scores and hydration use personal targets consistently`() {
        val profile = UserProfile(manualWaterMl = 2250, manualStepGoal = 5000, manualSleepHours = 9f)
        val result = PetGameEngine.evaluateDay(profile, DailyStats(waterMl = 2250, steps = 5000, sleepHours = 9f), ProgressState())
        assertEquals(2250, result.targets.waterMl)
        assertEquals(5000, result.targets.stepGoal)
        assertEquals(9f, result.targets.sleepGoalHours, .001f)
        assertEquals(100, result.scores.hydrationScore)
        // Sleep supplies at most 50 energy points; tasks supply the other 50.
        assertEquals(50, result.scores.sleepScore)
    }

    @Test fun `clearing custom goals recalculates from current profile`() {
        val custom = UserProfile(weightKg = 95f, manualWaterMl = 2250, manualStepGoal = 6000, manualSleepHours = 9f)
        val reset = custom.copy(manualWaterMl = null, manualStepGoal = null, manualSleepHours = null)
        assertEquals(PetGameEngine.buildTargets(UserProfile(weightKg = 95f)), PetGameEngine.buildTargets(reset))
    }
}
