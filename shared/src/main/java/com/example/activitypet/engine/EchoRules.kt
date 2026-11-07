package com.example.activitypet.engine

import kotlinx.serialization.Serializable

/** The build that actually fell, rather than a pre-authored biome boss. */
@Serializable
data class FallenHeroSnapshot(
    val id: String,
    val name: String,
    val level: Int,
    val maxHp: Float,
    val damage: Float,
    val moveSpeed: Float,
    val bladeLevel: Int,
    val fireballLevel: Int,
    val riftLevel: Int,
    val survivedSeconds: Int,
)

data class EchoCombatStats(
    val maxHp: Float,
    val speed: Float,
    val meleeRadius: Float,
    val meleeDamage: Float,
    val projectileDamage: Float,
    val projectileInterval: Float,
    val dashInterval: Float,
    val contactDamagePerSecond: Float,
)

object EchoRules {
    const val SPAWN_AFTER_SECONDS = 18f

    /** Imported state cannot inject non-finite numbers into physics or JSON. */
    fun normalize(hero: FallenHeroSnapshot): FallenHeroSnapshot = hero.copy(
        id = hero.id.take(128), name = hero.name.take(80), level = hero.level.coerceIn(1, 1_000),
        maxHp = hero.maxHp.finiteOr(100f).coerceIn(1f, 10_000f),
        damage = hero.damage.finiteOr(10f).coerceIn(1f, 1_000f),
        moveSpeed = hero.moveSpeed.finiteOr(160f).coerceIn(1f, 1_000f),
        bladeLevel = hero.bladeLevel.coerceIn(1, 10),
        fireballLevel = hero.fireballLevel.coerceIn(1, 10),
        riftLevel = hero.riftLevel.coerceIn(1, 10),
        survivedSeconds = hero.survivedSeconds.coerceIn(0, 86_400),
    )

    /** Keep a recognisable previous build while maintaining dodgeable attacks. */
    fun combatFor(hero: FallenHeroSnapshot): EchoCombatStats {
        val safe = normalize(hero)
        return EchoCombatStats(
            maxHp = safe.maxHp.coerceIn(90f, 650f) * 1.4f,
            speed = (safe.moveSpeed * 0.52f).coerceIn(65f, 135f),
            meleeRadius = 70f + safe.bladeLevel * 4f,
            meleeDamage = (safe.damage * 0.40f).coerceIn(6f, 24f),
            projectileDamage = (safe.damage * 0.30f).coerceIn(5f, 20f),
            projectileInterval = (4.2f - safe.fireballLevel * 0.15f).coerceAtLeast(2f),
            dashInterval = (7.5f - safe.riftLevel * 0.15f).coerceAtLeast(5.5f),
            contactDamagePerSecond = (safe.damage * 0.28f).coerceIn(6f, 18f),
        )
    }

    fun shouldSpawn(elapsedSeconds: Float, spawned: Boolean, otherBossActive: Boolean): Boolean =
        elapsedSeconds.isFinite() && elapsedSeconds >= SPAWN_AFTER_SECONDS && !spawned && !otherBossActive

    private fun Float.finiteOr(fallback: Float): Float = if (isFinite()) this else fallback
}

/** In-memory transaction gate; the Android adapter persists [snapshot] after successful delivery. */
class RunRewardGate(receipts: Set<String> = emptySet()) {
    private val delivered = receipts.toMutableSet()

    @Synchronized
    fun deliverOnce(id: String, deliver: () -> Unit): Boolean {
        if (id.isBlank() || id in delivered) return false
        deliver() // An exception leaves this run eligible for a retry.
        delivered += id
        return true
    }

    @Synchronized
    fun snapshot(): Set<String> = delivered.toList().takeLast(100).toSet()
}
