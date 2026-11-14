package com.example.activitypet.engine

/** Warehouse limits still govern legacy inventory until the first expedition result.
 * Protected stacks remain visible and spendable; health/day normalization cannot destroy them.
 */
object MaterialRetentionRules {
    const val MAX_RETAINED = 1_000_000_000
    val ids = listOf("wood", "slime", "stone", "ironScrap", "runeDust", "spiritShard",
        "toxicSpores", "graveBone", "wardenSeal", "swampHeart", "lichSigil")

    fun limit(meta: RpgMetaState): Int =
        if (meta.expeditionMaterialsProtected) MAX_RETAINED else WorkshopRules.capacity(meta)

    fun counts(meta: RpgMetaState): List<Int> = listOf(meta.wood, meta.slime, meta.stone, meta.ironScrap,
        meta.runeDust, meta.spiritShard, meta.toxicSpores, meta.graveBone, meta.wardenSeal, meta.swampHeart, meta.lichSigil)

    fun withCounts(meta: RpgMetaState, values: List<Int>): RpgMetaState {
        require(values.size == ids.size && values.all { it in 0..MAX_RETAINED })
        return meta.copy(wood = values[0], slime = values[1], stone = values[2], ironScrap = values[3],
            runeDust = values[4], spiritShard = values[5], toxicSpores = values[6], graveBone = values[7],
            wardenSeal = values[8], swampHeart = values[9], lichSigil = values[10])
    }

    fun normalize(meta: RpgMetaState): RpgMetaState =
        withCounts(meta, counts(meta).map { it.coerceIn(0, limit(meta)) })

    /** Refuse overflow instead of acknowledging a truncated result. Caller keeps its journal. */
    fun addAll(meta: RpgMetaState, resources: List<Int>): RpgMetaState {
        require(resources.size == ids.size && resources.all { it >= 0 })
        val values = counts(meta).zip(resources).map { (old, delta) ->
            val sum = old.toLong().coerceAtLeast(0) + delta.toLong()
            require(sum <= MAX_RETAINED) { "Material inventory is full" }
            sum.toInt()
        }
        return withCounts(meta.copy(expeditionMaterialsProtected = true), values)
    }
}
