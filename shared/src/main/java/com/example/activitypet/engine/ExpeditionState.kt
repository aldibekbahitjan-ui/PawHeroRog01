package com.example.activitypet.engine

import kotlinx.serialization.Serializable

/** Only settlement progression is durable. A live map and its build are intentionally not resumable. */
@Serializable
data class ExpeditionCampaignState(
    val unlockedLevelId: Int = 1,
    val selectedLevelId: Int = 1,
    val completedLevelIds: List<Int> = emptyList(),
    val latestEcho: ExpeditionEcho? = null,
    val appliedResultIds: List<String> = emptyList(),
)

@Serializable
enum class ExpeditionOutcome { VICTORY, DEATH, ABANDON }

/** Captures the actual fallen build; the combat projection halves HP and nothing else. */
@Serializable
data class ExpeditionEcho(
    val id: String = "",
    val levelId: Int = 1,
    val zoneId: Int? = null,
    val roomIndex: Int = 0,
    val x: Float = 1800f,
    val y: Float = 4100f,
    val bossDeath: Boolean = false,
    val name: String = "Прежний герой",
    val heroLevel: Int = 1,
    val maxHp: Float = 100f,
    val damage: Float = 10f,
    val moveSpeed: Float = 160f,
    val attackInterval: Float = .7f,
    val critChance: Float = 0f,
    val regenPerSecond: Float = 0f,
    val cooldownFactor: Float = 1f,
    val defense: Float = 0f,
    val abilityLevels: Map<String, Int> = emptyMap(),
    val combatKit: String = "SPIRIT_DEFAULT",
    val createdAt: Long = 0L,
    /** Resolved run skill values include equipment, enchantments and evolved skill multipliers. */
    val skillStats: Map<String, Float> = emptyMap(),
)

@Serializable
data class ExpeditionResult(
    val runId: String,
    val generation: Long,
    val levelId: Int,
    val outcome: ExpeditionOutcome,
    // Existing inventory order: wood, slime, stone, iron, rune, shard, spores, bone, seal, heart, sigil.
    val resources: List<Int> = List(11) { 0 },
    val crystals: Int = 0,
    val kills: Int = 0,
    val elapsedSeconds: Int = 0,
    val latestEcho: ExpeditionEcho? = null,
    val defeatedEchoId: String? = null,
    val highestWave: Int = 0,
    val ratLordDefeated: Boolean = false,
    val moonfangHunterDefeated: Boolean = false,
    val bossDefeated: Boolean = false,
) {
    fun valid(): Boolean = ExpeditionRules.validResult(this)
}

data class ExpeditionPoint(val x: Float, val y: Float) {
    fun distanceTo(other: ExpeditionPoint): Float = kotlin.math.hypot(x - other.x, y - other.y)
}

/** Ground footprints, not the tall crown/roof of painted props. */
data class ExpeditionObstacle(val id: String, val x: Float, val y: Float, val radiusX: Float, val radiusY: Float,
    val kind: String = "ROCK", val blocksVision: Boolean = true) {
    fun contains(point: ExpeditionPoint, padding: Float = 0f): Boolean {
        val rx = radiusX + padding
        val ry = radiusY + padding
        if (rx <= 0f || ry <= 0f) return false
        val dx = (point.x - x) / rx
        val dy = (point.y - y) / ry
        return dx * dx + dy * dy <= 1f
    }
}

enum class ExpeditionZoneKind { CAVE, ROOT_DEN, PORTAL, CRYPT, TOWER }
enum class ExpeditionEnemyFamily { MOSS_IMP, MUSHROOM, GARGOYLE, SLIME, HEXER, GOBLIN }
enum class ExpeditionMechanic { WOODLAND, POISON, TRAPS, FROST, RUNES, DARKNESS, TOWER }

data class ExpeditionRoom(
    val width: Float,
    val height: Float,
    val blockedArea: Float = 0f,
    val waveCount: Int = 3,
) {
    val walkableArea: Float get() = (width * height - blockedArea).coerceAtLeast(0f)
    val activeEnemyLimit: Int get() = ExpeditionRules.enemyCapacity(walkableArea)
}

data class ExpeditionZone(
    val id: Int,
    val kind: ExpeditionZoneKind,
    val entry: ExpeditionPoint,
    val rooms: List<ExpeditionRoom>,
    val titleRu: String,
    val titleEn: String,
) {
    val roomCount: Int get() = rooms.size
}

data class ExpeditionLevel(
    val id: Int,
    val titleRu: String,
    val titleEn: String,
    val biomeId: String,
    val bossId: String,
    val sealQuota: Int = 3,
    val enemyFamilies: List<ExpeditionEnemyFamily>,
    val mechanics: List<ExpeditionMechanic>,
    val enemyHealthMultiplier: Float,
    val enemyDamageMultiplier: Float,
)

/** Floor and perimeter anchors shared by rendering and the live battle. */
data class ExpeditionBossArena(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val arrival: ExpeditionPoint,
    val walls: List<ExpeditionObstacle>,
    val gate: List<ExpeditionObstacle>,
) {
    val center get() = ExpeditionPoint((left + right) / 2f, (top + bottom) / 2f)
    val width get() = right - left
    val height get() = bottom - top
}

data class ExpeditionLayout(
    val levelId: Int,
    val worldWidth: Float,
    val worldHeight: Float,
    val start: ExpeditionPoint,
    val bossEntrance: ExpeditionPoint,
    val bossCenter: ExpeditionPoint,
    val returnPortal: ExpeditionPoint,
    val paths: List<List<ExpeditionPoint>>,
    val occluders: List<ExpeditionObstacle>,
    val zones: List<ExpeditionZone>,
    val resources: List<ExpeditionPoint>,
    val secrets: List<ExpeditionPoint>,
    val bossArena: ExpeditionBossArena,
    /** The renderer and water footprints use the same stream and crossings. */
    val river: List<ExpeditionPoint> = emptyList(),
    val bridges: List<ExpeditionPoint> = emptyList(),
)

data class ExpeditionZoneProgress(
    val id: Int,
    val discovered: Boolean = false,
    val clears: Int = 0,
    val roomIndex: Int = 0,
    val waveIndex: Int = 0,
)

/** Local, immutable objectives. The battle actors/HP/projectiles stay in the live simulation. */
data class ExpeditionRunState(
    val levelId: Int,
    val seed: Long,
    val zones: List<ExpeditionZoneProgress>,
    val currentZoneId: Int? = null,
    val bossDefeated: Boolean = false,
    val echoDefeated: Boolean = false,
    val returnPortalOpen: Boolean = false,
    val returnedToSettlement: Boolean = false,
) {
    val seals: Int get() = zones.filter { it.clears > 0 }.map { it.id }.distinct().size
    val currentZone: ExpeditionZoneProgress? get() = zones.firstOrNull { it.id == currentZoneId }
}

data class ExpeditionEchoCombat(
    val maxHp: Float, val damage: Float, val moveSpeed: Float, val attackInterval: Float,
    val critChance: Float, val regenPerSecond: Float, val cooldownFactor: Float, val defense: Float,
    val abilityLevels: Map<String, Int>, val combatKit: String,
    val skillStats: Map<String, Float> = emptyMap(),
)

data class ExpeditionPursuitState(val pursuing: Boolean = false, val hiddenSeconds: Float = 0f)
