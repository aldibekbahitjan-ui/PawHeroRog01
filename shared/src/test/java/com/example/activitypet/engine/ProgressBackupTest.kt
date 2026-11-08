package com.example.activitypet.engine

import org.junit.Assert.*
import org.junit.Test

class ProgressBackupTest {
    private fun sample() = PhoneAppState(
        profile = UserProfile(name = "Луми", manualWaterMl = 2250, manualStepGoal = 9000, manualSleepHours = 8.5f),
        stats = DailyStats(date = "2026-11-08", waterMl = 750, steps = 4500, sleepHours = 7f),
        history = listOf(DayRecord("2026-11-07", 78)),
        statHistory = listOf(DailyStats(date = "2026-11-07", steps = 8500)),
        rpgMeta = RpgMetaState(totalRuns = 18, totalKills = 250, crystals = 1200, forgeBuilt = true, forgeLevel = 2, wood = 35),
        mealDiary = listOf(MealDiaryEntry("meal_1", date = "2026-11-08", savedAt = 1, dishName = "Каша", calories = 350, photoFileName = "meal_1.jpg")),
        chatHistory = listOf(ChatMessagePayload("Обед", true, imageDataBase64 = "private-photo", timestamp = 1)),
        avatarCloud = PawAvatarCloudState(pawId = "private-user", avatarId = "private-cloud"),
        lastLat = 45.0, lastLng = 65.0, territories = listOf(TerritoryCell(1, 2, "owner", "owner")),
        fallenHero = FallenHeroSnapshot("run-a", "Луми", 8, 120f, 16f, 160f, 2, 3, 1, 90),
        defeatedEchoId = "older-echo",
        onboardingCompleted = true,
    )

    @Test fun roundTripPreservesHabitsInventoryAndGoals() {
        val expected = ProgressBackupCodec.portableState(sample())
        val bytes = ProgressBackupCodec.encode(sample(), 42)
        val restored = ProgressBackupCodec.decode(bytes)
        assertEquals(expected, restored.state)
        assertEquals(42, restored.exportedAtEpochMillis)
        assertEquals(2250, restored.state.profile.manualWaterMl)
        assertEquals(18, restored.state.rpgMeta.totalRuns)
        assertEquals("run-a", restored.state.fallenHero?.id)
        assertEquals("older-echo", restored.state.defeatedEchoId)
        assertEquals(350, restored.state.mealDiary.single().calories)
        assertEquals(ProgressBackupPreview("Луми", 42, 1), ProgressBackupCodec.preview(bytes))
    }

    @Test fun portableCopyDoesNotCarryImagesCloudIdentityOrLocation() {
        val bytes = ProgressBackupCodec.encode(sample(), 1)
        val text = bytes.toString(Charsets.UTF_8)
        assertFalse(text.contains("private-photo"))
        assertFalse(text.contains("private-user"))
        assertFalse(text.contains("private-cloud"))
        assertFalse(text.contains("meal_1.jpg"))
        val restored = ProgressBackupCodec.decode(bytes).state
        assertTrue(restored.territories.isEmpty())
        assertEquals(0.0, restored.lastLat, 0.0)
        assertNull(restored.mealDiary.single().photoFileName)
    }

    @Test fun rejectFutureVersionUnknownFieldsAndUnknownEnums() {
        val text = ProgressBackupCodec.encode(sample(), 1).toString(Charsets.UTF_8)
        reject(text.replace("\"version\":1", "\"version\":99").toByteArray())
        reject(text.replaceFirst("{", "{\"futureFeature\":true,").toByteArray())
        reject(text.replace("\"language\":\"RU\"", "\"language\":\"UNKNOWN\"").toByteArray())
    }

    @Test fun rejectOversizedMalformedUtf8AndDeepJsonBeforeDeserialization() {
        reject(ByteArray(ProgressBackupCodec.MAX_BYTES + 1) { ' '.code.toByte() })
        reject(byteArrayOf(0xC3.toByte(), 0x28))
        reject(("[".repeat(45) + "0" + "]".repeat(45)).toByteArray())
        reject("{\"version\":1".toByteArray())
    }

    @Test fun rejectNegativeCountersInvalidDatesAndNonFiniteMetrics() {
        val text = ProgressBackupCodec.encode(sample(), 1).toString(Charsets.UTF_8)
        reject(text.replace("\"waterMl\":750", "\"waterMl\":-1").toByteArray())
        reject(text.replace("2026-11-08", "2026-02-31").toByteArray())
        reject(text.replaceFirst("\"sleepHours\":7.0", "\"sleepHours\":NaN").toByteArray())
    }

    @Test fun invalidEchoCannotInjectBrokenPhysicsIntoTheNextRun() {
        val hero = sample().fallenHero!!
        assertThrows(IllegalArgumentException::class.java) { ProgressBackupCodec.encode(sample().copy(fallenHero = hero.copy(maxHp = Float.NaN)), 1) }
        assertThrows(IllegalArgumentException::class.java) { ProgressBackupCodec.encode(sample().copy(fallenHero = hero.copy(id = "")), 1) }
        assertThrows(IllegalArgumentException::class.java) { ProgressBackupCodec.encode(sample().copy(defeatedEchoId = "x".repeat(129)), 1) }
    }

    @Test fun invalidManualGoalsAreRejectedInsteadOfChangingStoredGoals() {
        assertThrows(IllegalArgumentException::class.java) { ProgressBackupCodec.encode(sample().copy(profile = sample().profile.copy(manualWaterMl = -100)), 1) }
        assertThrows(IllegalArgumentException::class.java) { ProgressBackupCodec.encode(sample().copy(profile = sample().profile.copy(manualSleepHours = Float.POSITIVE_INFINITY)), 1) }
    }

    private fun reject(bytes: ByteArray) {
        assertThrows(Exception::class.java) { ProgressBackupCodec.decode(bytes) }
    }
}
