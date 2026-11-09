package com.example.activitypet.engine

/** Loot belongs to defeated creatures, rather than the board tile or a menu action. */
object WorkshopMonsterLoot {
    private val drops = mapOf(
        "GOBLIN" to mapOf("wood" to 2, "ironScrap" to 1),
        "WOLF" to mapOf("graveBone" to 1, "wood" to 1),
        "SLIME" to mapOf("slime" to 2, "stone" to 1),
        "ANT" to mapOf("stone" to 2, "toxicSpores" to 1),
        "RAT_LORD" to mapOf("slime" to 3, "toxicSpores" to 2, "swampHeart" to 1),
        "ZOMBIE" to mapOf("graveBone" to 2, "toxicSpores" to 1),
        "SKELETON" to mapOf("graveBone" to 2, "ironScrap" to 1),
        "BANSHI" to mapOf("runeDust" to 2, "spiritShard" to 1),
        "WARDEN" to mapOf("stone" to 3, "ironScrap" to 3, "wardenSeal" to 1),
        "LICH" to mapOf("runeDust" to 3, "spiritShard" to 2, "lichSigil" to 1),
    )
    private val trophies = setOf("wardenSeal", "swampHeart", "lichSigil")

    fun isKnownEnemy(id: String): Boolean = id in drops

    /** Each supplied id is one actual corpse from a completed encounter. */
    fun forEnemies(enemyIds: List<String>, rare: Boolean): Map<String, Int> {
        val result = linkedMapOf<String, Int>()
        enemyIds.take(32).forEach { enemy ->
            drops[enemy]?.forEach { (material, amount) ->
                val rankBonus = if (rare && material !in trophies) 1 else 0
                result[material] = (result[material] ?: 0) + amount + rankBonus
            }
        }
        return result
    }

    /** Small seed parcels from a completed run with real kills bootstrap the garden. */
    fun seedCounts(kills: Int, previousTotalKills: Int): Map<String, Int> {
        if (kills <= 0) return emptyMap()
        val amount = (1 + kills.coerceAtMost(1_000_000) / 12).coerceAtMost(12)
        val start = previousTotalKills.coerceAtLeast(0) % 3
        val seedIds = listOf("moonSeeds", "bloodSeeds", "frostSeeds")
        val result = linkedMapOf<String, Int>()
        repeat(amount) { index ->
            val id = seedIds[(start + index) % 3]
            result[id] = (result[id] ?: 0) + 1
        }
        return result
    }
}
