package com.example.activitypet.phone

import com.example.activitypet.engine.ExpeditionEcho

/** Exact resolved values are captured at death; rank derivation supports earlier/imported snapshots. */
internal data class ExpeditionEchoSkills(
    val projectileRadius: Float, val fireballDamage: Float, val twinDamage: Float,
    val fireballRadius: Float, val fireballCooldown: Float,
    val riftDamage: Float, val riftDistance: Float, val riftCooldown: Float,
    val afterimageDamage: Float, val riftGuard: Float,
    val pulseDamage: Float, val pulseRadius: Float, val pulseCooldown: Float,
    val shieldCooldown: Float, val shieldDuration: Float,
    val burnDamage: Float, val spinDamage: Float,
)
internal fun expeditionEchoSkills(echo: ExpeditionEcho): ExpeditionEchoSkills {
    val ranks = echo.abilityLevels
    val fire = ranks["fireball"] ?: 1; val rift = ranks["rift"] ?: 1; val pulse = ranks["pulse"] ?: 1
    val doubleDash = (ranks["foxDoubleDash"] ?: 0) > 0
    val fireMul = (if (fire >= 3) 1.25f else 1f) * (if (fire >= 6) 1.30f else 1f)
    val riftMul = (if (rift >= 4) 1.45f else 1f) * (if (rift >= 6) 1.35f else 1f) * (if (doubleDash) 1.15f else 1f)
    val pulseMul = (if (pulse >= 3) .8f else 0f) * (if (pulse >= 5) 1.55f else 1f)
    fun value(key: String, fallback: Float) = echo.skillStats[key] ?: fallback
    return ExpeditionEchoSkills(
        value("projectileRadius", 8f),
        value("fireballDamage", echo.damage * 1.85f * fireMul), value("twinFireballDamage", echo.damage * 1.35f * fireMul),
        value("fireballRadius", 145f * if (fire >= 4) 1.22f else 1f),
        value("fireballCooldown", (7f - (if (fire >= 2) .65f else 0f) - (if (fire >= 6) .55f else 0f)).coerceAtLeast(3.4f) * echo.cooldownFactor),
        value("riftDamage", if (rift >= 2) echo.damage * 1.2f * riftMul else 0f),
        value("riftDistance", (if (doubleDash) 300f else 220f) * (if (rift >= 3) 1.18f else 1f) * (if (doubleDash) 1.10f else 1f)),
        value("riftCooldown", ((if (doubleDash) 4f else 4.6f) - (if (rift >= 6) .45f else 0f)).coerceAtLeast(2f) * echo.cooldownFactor),
        value("afterimageDamage", if ((ranks["foxAfterimage"] ?: 0) > 0) echo.damage * .95f * riftMul else 0f),
        value("riftGuard", if (rift >= 5) 1.4f else 0f),
        value("pulseDamage", echo.damage * pulseMul),
        value("pulseRadius", 170f * (if (pulse >= 2) 1.18f else 1f) * (if (pulse >= 5) 1.10f else 1f)),
        value("pulseCooldown", (8f - (if (pulse >= 4) 1f else 0f)).coerceAtLeast(4.8f) * echo.cooldownFactor),
        value("shieldCooldown", 12f * echo.cooldownFactor), value("shieldDuration", 1.6f),
        value("burnDamage", if ((ranks["dragonBurn"] ?: 0) > 0) echo.damage * .22f else 0f),
        value("spinDamage", if ((ranks["wukongSpin"] ?: 0) > 0) echo.damage * .22f else 0f),
    )
}
