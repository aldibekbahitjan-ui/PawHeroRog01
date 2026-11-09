package com.example.activitypet.phone

import com.example.activitypet.engine.CombatKit
import com.example.activitypet.engine.RpgMetaState
import com.example.activitypet.engine.WorkshopBonuses
import com.example.activitypet.engine.WorkshopClass
import com.example.activitypet.engine.WorkshopRules
import com.example.activitypet.engine.WorkshopRunPreparation

/** Shared workshop numbers translated once into the real-time simulation's units. */
internal data class SurvivorWorkshopModifiers(
    val attackBonus: Float,
    val maxHpBonus: Float,
    val incomingDamageMultiplier: Float,
    val dodgeChance: Float,
    val critChanceBonus: Float,
    val moveSpeedMultiplier: Float,
    val cooldownMultiplier: Float,
) {
    companion object {
        fun from(bonuses: WorkshopBonuses) = SurvivorWorkshopModifiers(
            attackBonus = bonuses.attackBonus.coerceIn(0, 500).toFloat(),
            maxHpBonus = bonuses.maxHpBonus.coerceIn(0, 2000).toFloat(),
            incomingDamageMultiplier = 1f - bonuses.damageReductionPercent.coerceIn(0, 65) / 100f,
            dodgeChance = bonuses.dodgePercent.coerceIn(0, 40) / 100f,
            critChanceBonus = bonuses.critPercent.coerceIn(0, 40) / 100f,
            moveSpeedMultiplier = 1f + bonuses.moveSpeedPercent.coerceIn(0, 60) / 100f,
            // Rog's ultimate charge becomes quicker ability recovery in real time.
            cooldownMultiplier = (1f - bonuses.ultimateGainBonus.coerceIn(0, 20) * .025f).coerceAtLeast(.5f),
        )
    }
}

internal fun survivorWorkshopSummary(preparation: WorkshopRunPreparation?, meta: RpgMetaState): String {
    val combatKit = preparation?.combatKit ?: meta.activeCombatKit
    val expectedClass = if (combatKit == CombatKit.MAGE_CASTER) WorkshopClass.MAGE else WorkshopClass.WARRIOR
    val equipped = (preparation?.gearIds ?: WorkshopRules.normalize(meta).equippedForgeItemIds)
        .filter { id -> WorkshopRules.gear.any { it.id == id && it.heroClass == expectedClass } }
    val className = if (combatKit == CombatKit.MAGE_CASTER) "Маг" else "Воин"
    val items = equipped.mapNotNull { id -> WorkshopRules.gear.firstOrNull { it.id == id }?.titleRu }
    val potion = WorkshopRules.potions.firstOrNull { it.id == preparation?.potionId }?.titleRu
    return listOf(
        className,
        items.joinToString(" · ").ifEmpty { "Без снаряжения" },
        potion?.let { "Зелье: $it · действует весь забег" } ?: "Без зелья",
    ).joinToString("\n")
}

internal fun survivorWorkshopPreview(meta: RpgMetaState): String {
    val normalized = WorkshopRules.normalize(meta)
    val preview = WorkshopRunPreparation(
        runId = "preview", potionId = normalized.selectedPotionId,
        combatKit = normalized.activeCombatKit, gearIds = normalized.equippedForgeItemIds,
    )
    return survivorWorkshopSummary(preview, normalized)
        .replace(" · действует весь забег", " · на следующий забег")
}

/** Called only for a defeated monster. Every kill leaves a useful typed pickup. */
internal fun survivorMonsterLoot(
    kind: String,
    bossId: String?,
    biome: String,
    roll: Int,
    rareChanceMultiplier: Float = 1f,
    hunterLevel: Int = 0,
): ResourceBundle {
    val safeRoll = roll.coerceIn(0, 999)
    val chanceMultiplier = rareChanceMultiplier.takeIf { it.isFinite() }?.coerceIn(.1f, 6f) ?: 1f
    fun rare(percent: Int) = safeRoll < (percent * 10 * chanceMultiplier).coerceAtMost(850f)
    val bossBonus = if (hunterLevel >= 3) 1 else 0
    val natureBonus = if (hunterLevel >= 4) 1 else 0
    val shardBonus = if (hunterLevel >= 5) 1 else 0
    return when (kind) {
        "SCOUT" -> ResourceBundle(
            wood = if (safeRoll % 2 == 0) 1 else 0,
            slime = if (safeRoll % 2 != 0) 1 else 0,
            toxicSpores = if (biome == "SWAMP" && rare(18)) 1 + natureBonus else 0,
        )
        "CASTER" -> ResourceBundle(runeDust = 1, spiritShard = if (rare(12)) 1 + shardBonus else 0)
        "TANK" -> ResourceBundle(
            stone = 1,
            ironScrap = if (rare(25)) 1 else 0,
            graveBone = if (biome == "DEAD_LAKE" && rare(22)) 1 else 0,
        )
        "ELITE" -> ResourceBundle(ironScrap = 1, runeDust = if (rare(30)) 1 else 0, spiritShard = if (rare(12)) 1 + shardBonus else 0)
        "CHAMPION" -> ResourceBundle(stone = 2, ironScrap = 1, spiritShard = if (rare(25)) 1 + shardBonus else 0)
        "BOSS" -> when (bossId) {
            "BANSHI" -> ResourceBundle(runeDust = 3 + bossBonus, spiritShard = 3 + bossBonus)
            "GRAVE_WARDEN" -> ResourceBundle(graveBone = 3 + bossBonus, wardenSeal = 1)
            "SWAMP_MATRIARCH" -> ResourceBundle(toxicSpores = 4 + natureBonus, swampHeart = 1)
            "RAT_LORD" -> ResourceBundle(slime = 3, toxicSpores = 3 + natureBonus, runeDust = 4 + bossBonus, spiritShard = 1 + shardBonus)
            "RUNE_LICH" -> ResourceBundle(runeDust = 8 + bossBonus, lichSigil = 1)
            "MOONFANG_HUNTER" -> ResourceBundle(ironScrap = 8 + bossBonus, spiritShard = 4 + shardBonus)
            else -> ResourceBundle(spiritShard = 1)
        }
        else -> ResourceBundle(wood = 1)
    }
}
