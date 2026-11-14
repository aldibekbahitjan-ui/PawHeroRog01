package com.example.activitypet.phone

import com.example.activitypet.engine.ExpeditionEcho
import com.example.activitypet.engine.ExpeditionRules
import org.junit.Assert.*
import org.junit.Test

class ExpeditionEchoSkillsTest {
    @Test fun unupgradedShadowDoesNotInventDamageOrUnchosenSpiritPerks() {
        val skills = expeditionEchoSkills(ExpeditionEcho(damage = 80f, cooldownFactor = .8f))
        assertEquals(0f, skills.pulseDamage, 0f)
        assertEquals(0f, skills.riftDamage, 0f)
        assertEquals(0f, skills.afterimageDamage, 0f)
        assertEquals(0f, skills.riftGuard, 0f)
        assertEquals(0f, skills.burnDamage, 0f)
        assertEquals(0f, skills.spinDamage, 0f)
        assertEquals(5.6f, skills.fireballCooldown, .0001f)
        assertEquals(1.6f, skills.shieldDuration, 0f)
    }

    @Test fun exactCapturedValuesOverrideMaxRanksWithoutReapplyingDamageOrCooldownBonuses() {
        val echo = ExpeditionRules.normalizeEcho(ExpeditionEcho(id = "resolved", damage = 900f,
            cooldownFactor = .25f, abilityLevels = mapOf("fireball" to 6, "rift" to 6, "pulse" to 5,
                "foxDoubleDash" to 1, "foxAfterimage" to 1, "dragonBurn" to 1, "wukongSpin" to 1),
            skillStats = mapOf("fireballDamage" to 157.375f, "twinFireballDamage" to 91.625f,
                "fireballCooldown" to 5.375f, "riftDistance" to 411.25f,
                "riftCooldown" to 3.125f, "riftDamage" to 0f, "afterimageDamage" to 0f,
                "pulseDamage" to 0f, "pulseRadius" to 233.5f,
                "shieldDuration" to 2.125f, "burnDamage" to 0f, "spinDamage" to 0f)))
        val skills = expeditionEchoSkills(echo)
        assertEquals(157.375f, skills.fireballDamage, 0f)
        assertEquals(91.625f, skills.twinDamage, 0f)
        assertEquals(5.375f, skills.fireballCooldown, 0f)
        assertEquals(411.25f, skills.riftDistance, 0f)
        assertEquals(3.125f, skills.riftCooldown, 0f)
        assertEquals(0f, skills.riftDamage, 0f)
        assertEquals(0f, skills.afterimageDamage, 0f)
        assertEquals(0f, skills.pulseDamage, 0f)
        assertEquals(233.5f, skills.pulseRadius, 0f)
        assertEquals(2.125f, skills.shieldDuration, 0f)
        assertEquals(0f, skills.burnDamage, 0f)
        assertEquals(0f, skills.spinDamage, 0f)
        assertEquals(echo.skillStats, ExpeditionRules.echoCombat(echo).skillStats)
    }

    @Test fun legacyRankFallbackIncludesOnlyActuallyChosenDashAndAfterimageUpgrades() {
        val ranked = ExpeditionEcho(damage = 40f, cooldownFactor = .7f,
            abilityLevels = mapOf("rift" to 6, "pulse" to 2))
        val ordinary = expeditionEchoSkills(ranked)
        val doubleDash = expeditionEchoSkills(ranked.copy(abilityLevels = ranked.abilityLevels +
            mapOf("foxDoubleDash" to 1, "foxAfterimage" to 1)))
        assertEquals(0f, ordinary.afterimageDamage, 0f)
        assertEquals(0f, ordinary.pulseDamage, 0f)
        assertTrue(doubleDash.afterimageDamage > 0f)
        assertEquals(2.905f, ordinary.riftCooldown, .0001f)
        assertEquals(2.485f, doubleDash.riftCooldown, .0001f)
        assertEquals(259.6f, ordinary.riftDistance, .001f)
        assertEquals(389.4f, doubleDash.riftDistance, .001f)
        assertEquals(ordinary.riftDamage * 1.15f, doubleDash.riftDamage, .001f)
    }

    @Test fun partialLegacySnapshotsRetainDamageBonusesAndFillOnlyMissingResolvedValues() {
        val echo = ExpeditionEcho(damage = 25f, cooldownFactor = .9f,
            abilityLevels = mapOf("fireball" to 3, "rift" to 4, "pulse" to 3,
                "dragonBurn" to 1, "wukongSpin" to 1),
            skillStats = mapOf("pulseDamage" to 37.125f, "fireballCooldown" to 6.125f))
        val first = expeditionEchoSkills(echo)
        val stronger = expeditionEchoSkills(echo.copy(damage = 50f))
        assertEquals(first.fireballDamage * 2f, stronger.fireballDamage, .001f)
        assertEquals(first.riftDamage * 2f, stronger.riftDamage, .001f)
        assertEquals(first.burnDamage * 2f, stronger.burnDamage, .001f)
        assertEquals(first.spinDamage * 2f, stronger.spinDamage, .001f)
        assertEquals(37.125f, first.pulseDamage, 0f)
        assertEquals(first.pulseDamage, stronger.pulseDamage, 0f)
        assertEquals(6.125f, stronger.fireballCooldown, 0f)
        assertEquals(first.fireballRadius, stronger.fireballRadius, 0f)
    }
}
