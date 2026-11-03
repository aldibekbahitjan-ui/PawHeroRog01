package com.example.activitypet.phone

enum class RpgMapSelection { AUTO, BALANCED, NIGHTMARE, DESERT, DEAD_LAKE, SWAMP, HOLLOW }

data class ResourceBundle(
    val wood: Int = 0,
    val slime: Int = 0,
    val stone: Int = 0,
    val ironScrap: Int = 0,
    val runeDust: Int = 0,
    val spiritShard: Int = 0,
    val toxicSpores: Int = 0,
    val graveBone: Int = 0,
    val wardenSeal: Int = 0,
    val swampHeart: Int = 0,
    val lichSigil: Int = 0,
) {
    operator fun plus(other: ResourceBundle): ResourceBundle = ResourceBundle(
        wood = wood + other.wood,
        slime = slime + other.slime,
        stone = stone + other.stone,
        ironScrap = ironScrap + other.ironScrap,
        runeDust = runeDust + other.runeDust,
        spiritShard = spiritShard + other.spiritShard,
        toxicSpores = toxicSpores + other.toxicSpores,
        graveBone = graveBone + other.graveBone,
        wardenSeal = wardenSeal + other.wardenSeal,
        swampHeart = swampHeart + other.swampHeart,
        lichSigil = lichSigil + other.lichSigil,
    )

    fun capped(capacity: Int): ResourceBundle = copy(
        wood = wood.coerceIn(0, capacity),
        slime = slime.coerceIn(0, capacity),
        stone = stone.coerceIn(0, capacity),
        ironScrap = ironScrap.coerceIn(0, capacity),
        runeDust = runeDust.coerceIn(0, capacity),
        spiritShard = spiritShard.coerceIn(0, capacity),
        toxicSpores = toxicSpores.coerceIn(0, capacity),
        graveBone = graveBone.coerceIn(0, capacity),
        wardenSeal = wardenSeal.coerceIn(0, capacity),
        swampHeart = swampHeart.coerceIn(0, capacity),
        lichSigil = lichSigil.coerceIn(0, capacity),
    )

    fun summary(): String = listOf(
        "wood" to wood,
        "slime" to slime,
        "stone" to stone,
        "iron" to ironScrap,
        "rune" to runeDust,
        "shard" to spiritShard,
        "spores" to toxicSpores,
        "bone" to graveBone,
        "seal" to wardenSeal,
        "heart" to swampHeart,
        "sigil" to lichSigil,
    ).filter { it.second > 0 }
        .joinToString(" • ") { "+${it.second} ${it.first}" }
        .ifBlank { "no materials" }
}
