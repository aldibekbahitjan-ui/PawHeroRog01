package com.example.activitypet.engine

import kotlin.math.floor

/** Objectives depend on exploration and cleared encounters, never a global survival timer. */
object ExpeditionRules {
    const val WORLD_WIDTH = 3600f
    const val WORLD_HEIGHT = 4800f
    const val MAX_ZONE_CLEARS = 2
    const val DISCOVERY_RADIUS = 340f
    const val AGGRO_DISTANCE = 620f
    const val ESCAPE_DISTANCE = 820f
    const val ESCAPE_HIDDEN_SECONDS = 2f
    const val RESOURCE_COUNT = 11
    private const val MAX_RECEIPTS = 512

    val levels: List<ExpeditionLevel> = listOf(
        definition(1, "Лес шёпотов", "Whispering Woods", "BALANCED", "GRAVE_WARDEN", listOf(ExpeditionEnemyFamily.MOSS_IMP, ExpeditionEnemyFamily.MUSHROOM, ExpeditionEnemyFamily.SLIME), listOf(ExpeditionMechanic.WOODLAND)),
        definition(2, "Туманные топи", "Misty Marsh", "SWAMP", "SWAMP_MATRIARCH", listOf(ExpeditionEnemyFamily.SLIME, ExpeditionEnemyFamily.MUSHROOM, ExpeditionEnemyFamily.GOBLIN), listOf(ExpeditionMechanic.POISON)),
        definition(3, "Забытые руины", "Forgotten Ruins", "HOLLOW", "RAT_LORD", listOf(ExpeditionEnemyFamily.GARGOYLE, ExpeditionEnemyFamily.GOBLIN, ExpeditionEnemyFamily.HEXER), listOf(ExpeditionMechanic.TRAPS)),
        definition(4, "Лунный некрополь", "Moon Necropolis", "DEAD_LAKE", "BANSHI", listOf(ExpeditionEnemyFamily.HEXER, ExpeditionEnemyFamily.GARGOYLE), listOf(ExpeditionMechanic.DARKNESS)),
        definition(5, "Хрустальные пещеры", "Crystal Caverns", "DEAD_LAKE", "MOONFANG_HUNTER", listOf(ExpeditionEnemyFamily.GARGOYLE, ExpeditionEnemyFamily.SLIME), listOf(ExpeditionMechanic.FROST)),
        definition(6, "Пепельная роща", "Ashen Grove", "NIGHTMARE", "GRAVE_WARDEN", listOf(ExpeditionEnemyFamily.MOSS_IMP, ExpeditionEnemyFamily.HEXER, ExpeditionEnemyFamily.GOBLIN), listOf(ExpeditionMechanic.RUNES, ExpeditionMechanic.TRAPS)),
        definition(7, "Затонувшие святилища", "Sunken Sanctuaries", "SWAMP", "SWAMP_MATRIARCH", listOf(ExpeditionEnemyFamily.SLIME, ExpeditionEnemyFamily.HEXER), listOf(ExpeditionMechanic.POISON, ExpeditionMechanic.RUNES)),
        definition(8, "Крепость сумерек", "Twilight Keep", "HOLLOW", "RAT_LORD", listOf(ExpeditionEnemyFamily.GOBLIN, ExpeditionEnemyFamily.GARGOYLE, ExpeditionEnemyFamily.HEXER), listOf(ExpeditionMechanic.TRAPS, ExpeditionMechanic.TOWER)),
        definition(9, "Ледяной разлом", "Frozen Rift", "DEAD_LAKE", "MOONFANG_HUNTER", listOf(ExpeditionEnemyFamily.GARGOYLE, ExpeditionEnemyFamily.SLIME, ExpeditionEnemyFamily.HEXER), listOf(ExpeditionMechanic.FROST, ExpeditionMechanic.DARKNESS)),
        definition(10, "Башня разлома", "Rift Tower", "NIGHTMARE", "RUNE_LICH", listOf(ExpeditionEnemyFamily.HEXER, ExpeditionEnemyFamily.GARGOYLE, ExpeditionEnemyFamily.MOSS_IMP), listOf(ExpeditionMechanic.TOWER, ExpeditionMechanic.RUNES)),
    )

    private fun definition(id: Int, ru: String, en: String, biome: String, boss: String,
        families: List<ExpeditionEnemyFamily>, mechanics: List<ExpeditionMechanic>) =
        ExpeditionLevel(id, ru, en, biome, boss, 3, families, mechanics,
            enemyHealthMultiplier = 1f + (id - 1) * .19f,
            enemyDamageMultiplier = 1f + (id - 1) * .105f)

    fun level(id: Int): ExpeditionLevel = levels.getOrNull(id - 1) ?: levels.first()

    fun normalizeCampaign(state: ExpeditionCampaignState): ExpeditionCampaignState {
        val completed = state.completedLevelIds.filter { it in 1..levels.size }.distinct().sorted()
        var sequential = 1
        while (sequential < levels.size && sequential in completed) sequential++
        val unlocked = maxOf(state.unlockedLevelId.coerceIn(1, levels.size), sequential)
        return state.copy(unlockedLevelId = unlocked,
            selectedLevelId = state.selectedLevelId.coerceIn(1, unlocked),
            completedLevelIds = completed,
            latestEcho = state.latestEcho?.let(::normalizeEcho)?.takeIf { it.id.isNotBlank() },
            appliedResultIds = state.appliedResultIds.filter(::validRunId).distinct().takeLast(MAX_RECEIPTS))
    }

    fun normalizeEcho(echo: ExpeditionEcho): ExpeditionEcho {
        val id = echo.levelId.coerceIn(1, levels.size)
        val zone = echo.zoneId?.takeIf { it in 0..5 }
        val bossPoint = bossEntrance(id)
        val rooms = zone?.let { ExpeditionLayouts.roomCount(id, it) } ?: 1
        val roomIndex = echo.roomIndex.coerceIn(0, rooms - 1)
        val room = zone?.let { ExpeditionLayouts.room(id, it, roomIndex) }
        // Valid room deaths keep their exact point. Imported coordinates cannot strand a mandatory
        // shadow outside the room walls after a new attempt regenerates its entrance on the map.
        val roomCenter = ExpeditionPoint(WORLD_WIDTH / 2f, WORLD_HEIGHT / 2f)
        val rawPoint = if (room == null) ExpeditionPoint(
            finite(echo.x, 1800f).coerceIn(40f, WORLD_WIDTH - 40f),
            finite(echo.y, 4100f).coerceIn(40f, WORLD_HEIGHT - 40f)) else ExpeditionPoint(
            finite(echo.x, roomCenter.x).coerceIn(roomCenter.x - room.width / 2f + 52f, roomCenter.x + room.width / 2f - 52f),
            finite(echo.y, roomCenter.y).coerceIn(roomCenter.y - room.height / 2f + 52f, roomCenter.y + room.height / 2f - 52f))
        val insideColumn = room != null && listOf(
            ExpeditionObstacle("left", roomCenter.x - room.width * .27f, roomCenter.y - 55f, 50f, 44f),
            ExpeditionObstacle("right", roomCenter.x + room.width * .27f, roomCenter.y + 55f, 50f, 44f),
        ).any { it.contains(rawPoint, 14f) }
        val point = if (insideColumn) rawPoint.copy(x = roomCenter.x) else rawPoint
        return echo.copy(id = echo.id.take(128), levelId = id,
            zoneId = if (echo.bossDeath) null else zone,
            roomIndex = if (echo.bossDeath) 0 else roomIndex,
            x = if (echo.bossDeath) bossPoint.x else point.x,
            y = if (echo.bossDeath) bossPoint.y else point.y,
            name = echo.name.take(80).ifBlank { "Прежний герой" }, heroLevel = echo.heroLevel.coerceIn(1, 1000),
            maxHp = finite(echo.maxHp, 100f).coerceIn(1f, 1_000_000f),
            damage = finite(echo.damage, 10f).coerceIn(.01f, 1_000_000f),
            moveSpeed = finite(echo.moveSpeed, 160f).coerceIn(1f, 2000f),
            attackInterval = finite(echo.attackInterval, .7f).coerceIn(.03f, 60f),
            critChance = finite(echo.critChance, 0f).coerceIn(0f, 1f),
            regenPerSecond = finite(echo.regenPerSecond, 0f).coerceIn(0f, 10000f),
            cooldownFactor = finite(echo.cooldownFactor, 1f).coerceIn(.01f, 100f),
            defense = finite(echo.defense, 0f).coerceIn(0f, .99f),
            abilityLevels = echo.abilityLevels.entries.take(48).filter { it.key.matches(Regex("[a-zA-Z0-9_]{1,48}")) }
                .associate { it.key to it.value.coerceIn(0, 100) },
            combatKit = echo.combatKit.take(64), createdAt = echo.createdAt.coerceAtLeast(0L),
            skillStats = echo.skillStats.entries.take(64).filter {
                it.key.matches(Regex("[a-zA-Z0-9_]{1,48}")) && it.value.isFinite()
            }.associate { it.key to it.value.coerceIn(0f, 1_000_000f) })
    }

    fun echoCombat(echo: ExpeditionEcho): ExpeditionEchoCombat {
        val safe = normalizeEcho(echo)
        return ExpeditionEchoCombat(safe.maxHp * .5f, safe.damage, safe.moveSpeed, safe.attackInterval,
            safe.critChance, safe.regenPerSecond, safe.cooldownFactor, safe.defense,
            safe.abilityLevels, safe.combatKit, safe.skillStats)
    }

    fun validResult(result: ExpeditionResult): Boolean = validRunId(result.runId) && result.generation >= 0 &&
        result.levelId in 1..levels.size && result.resources.size == RESOURCE_COUNT &&
        result.resources.all { it in 0..1_000_000 } && result.crystals in 0..1_000_000 &&
        result.kills in 0..1_000_000 && result.elapsedSeconds in 0..604800 &&
        result.highestWave in 0..1_000_000 &&
        (result.defeatedEchoId == null || result.defeatedEchoId.length in 1..128) &&
        (result.latestEcho == null || validSavedEcho(result.latestEcho) &&
            result.latestEcho.id.isNotBlank() && result.latestEcho.levelId == result.levelId) &&
        (result.outcome != ExpeditionOutcome.DEATH || result.latestEcho != null)

    /** Inventory delivery is a separate atomic repository transformation, never a second run award. */
    fun applyResult(campaign: ExpeditionCampaignState, result: ExpeditionResult): ExpeditionCampaignState {
        val safe = normalizeCampaign(campaign)
        if (!result.valid() || result.levelId > safe.unlockedLevelId || result.runId in safe.appliedResultIds) return safe
        val clearedBoss = result.outcome == ExpeditionOutcome.VICTORY ||
            result.outcome == ExpeditionOutcome.DEATH && result.bossDefeated
        val completed = if (clearedBoss)
            (safe.completedLevelIds + result.levelId).distinct().sorted() else safe.completedLevelIds
        val unlocked = if (clearedBoss)
            maxOf(safe.unlockedLevelId, (result.levelId + 1).coerceAtMost(levels.size)) else safe.unlockedLevelId
        var echo = safe.latestEcho?.takeUnless { it.levelId == result.levelId && it.id == result.defeatedEchoId }
        if (result.outcome == ExpeditionOutcome.DEATH) echo = result.latestEcho?.let(::normalizeEcho)
        return normalizeCampaign(safe.copy(unlockedLevelId = unlocked,
            selectedLevelId = if (result.outcome == ExpeditionOutcome.VICTORY) (result.levelId + 1).coerceAtMost(levels.size) else result.levelId,
            completedLevelIds = completed, latestEcho = echo,
            appliedResultIds = (safe.appliedResultIds + result.runId).takeLast(MAX_RECEIPTS)))
    }

    fun layout(levelId: Int, seed: Long): ExpeditionLayout = ExpeditionLayouts.create(level(levelId), seed)
    fun bossEntrance(levelId: Int): ExpeditionPoint = ExpeditionPoint(1800f, 1120f)

    private fun validSavedEcho(echo: ExpeditionEcho): Boolean {
        val normalized = normalizeEcho(echo)
        // 0.15.0 may already have journaled a boss death at the former entrance.
        return normalized == echo ||
            echo.bossDeath && echo.y == 700f && normalized == echo.copy(y = normalized.y)
    }

    fun newRun(levelId: Int, seed: Long, echo: ExpeditionEcho? = null): ExpeditionRunState {
        val selected = level(levelId)
        return ExpeditionRunState(selected.id, seed, List(6) { ExpeditionZoneProgress(it) },
            echoDefeated = echo == null || echo.levelId != selected.id)
    }

    fun discover(run: ExpeditionRunState, player: ExpeditionPoint,
        layout: ExpeditionLayout = layout(run.levelId, run.seed), radius: Float = DISCOVERY_RADIUS): ExpeditionRunState {
        if (!player.x.isFinite() || !player.y.isFinite() || !radius.isFinite() || radius < 0f) return run
        val found = layout.zones.filter { it.entry.distanceTo(player) <= radius }.map { it.id }.toSet()
        return run.copy(zones = run.zones.map { if (it.id in found) it.copy(discovered = true) else it })
    }

    fun enterZone(run: ExpeditionRunState, zoneId: Int, pursued: Boolean,
        layout: ExpeditionLayout = layout(run.levelId, run.seed)): ExpeditionRunState {
        val progress = run.zones.firstOrNull { it.id == zoneId } ?: return run
        if (pursued || run.returnedToSettlement || run.currentZoneId != null || !progress.discovered ||
            layout.zones.none { it.id == zoneId }) return run
        return run.copy(currentZoneId = zoneId,
            zones = run.zones.map { if (it.id == zoneId) it.copy(roomIndex = 0, waveIndex = 0) else it })
    }

    /** Completed locations remain explorable, but cannot provide a third set of enemies or rewards. */
    fun canFightZone(run: ExpeditionRunState, zoneId: Int): Boolean =
        run.zones.firstOrNull { it.id == zoneId }?.clears?.let { it < MAX_ZONE_CLEARS } == true

    fun finishWave(run: ExpeditionRunState,
        layout: ExpeditionLayout = layout(run.levelId, run.seed)): ExpeditionRunState {
        val current = run.currentZone ?: return run
        val zone = layout.zones.firstOrNull { it.id == current.id } ?: return run
        val room = zone.rooms.getOrNull(current.roomIndex) ?: return run
        if (!canFightZone(run, current.id) || current.waveIndex >= room.waveCount) return run
        return run.copy(zones = run.zones.map {
            if (it.id == current.id) it.copy(waveIndex = (it.waveIndex + 1).coerceAtMost(room.waveCount)) else it
        })
    }

    fun finishRoom(run: ExpeditionRunState,
        layout: ExpeditionLayout = layout(run.levelId, run.seed)): ExpeditionRunState {
        val current = run.currentZone ?: return run
        val zone = layout.zones.firstOrNull { it.id == current.id } ?: return run
        val room = zone.rooms.getOrNull(current.roomIndex) ?: return run
        if (canFightZone(run, current.id) && current.waveIndex < room.waveCount) return run
        val last = current.roomIndex + 1 >= zone.roomCount
        return run.copy(currentZoneId = if (last) null else current.id,
            zones = run.zones.map { if (it.id != current.id) it else if (last)
                it.copy(clears = (it.clears + 1).coerceAtMost(MAX_ZONE_CLEARS), roomIndex = 0, waveIndex = 0)
                else it.copy(roomIndex = it.roomIndex + 1, waveIndex = 0) })
    }

    /** Voluntary early exit is not a completed encounter and grants no seal or repeat completion. */
    fun leaveZone(run: ExpeditionRunState): ExpeditionRunState = run.copy(currentZoneId = null,
        zones = run.zones.map { if (it.id == run.currentZoneId) it.copy(roomIndex = 0, waveIndex = 0) else it })

    fun bossGateOpen(run: ExpeditionRunState): Boolean = !run.returnedToSettlement &&
        run.currentZoneId == null && run.seals >= level(run.levelId).sealQuota && run.echoDefeated

    fun bossGateOpen(run: ExpeditionRunState, campaign: ExpeditionCampaignState): Boolean =
        bossGateOpen(run) && (campaign.latestEcho?.levelId != run.levelId || run.echoDefeated)

    fun defeatEcho(run: ExpeditionRunState): ExpeditionRunState = run.copy(echoDefeated = true)
    fun defeatBoss(run: ExpeditionRunState): ExpeditionRunState = if (bossGateOpen(run))
        run.copy(bossDefeated = true, returnPortalOpen = true) else run

    fun enterReturnPortal(run: ExpeditionRunState, pursued: Boolean): ExpeditionRunState =
        if (run.returnPortalOpen && run.bossDefeated && !pursued && run.currentZoneId == null)
            run.copy(returnedToSettlement = true) else run

    /** A visible or nearby pursuer never disappears solely because a clock elapsed. */
    fun updatePursuit(previous: ExpeditionPursuitState, distance: Float, hasLineOfSight: Boolean,
        deltaSeconds: Float): ExpeditionPursuitState {
        if (!distance.isFinite() || distance < 0f || !deltaSeconds.isFinite() || deltaSeconds < 0f) return previous
        if (!previous.pursuing) return if (hasLineOfSight && distance <= AGGRO_DISTANCE)
            ExpeditionPursuitState(true, 0f) else ExpeditionPursuitState()
        if (distance <= ESCAPE_DISTANCE || hasLineOfSight) return ExpeditionPursuitState(true, 0f)
        val hidden = previous.hiddenSeconds + deltaSeconds.coerceAtMost(.25f)
        return if (hidden >= ESCAPE_HIDDEN_SECONDS) ExpeditionPursuitState() else ExpeditionPursuitState(true, hidden)
    }

    fun enemyCapacity(walkableArea: Float, bodySpacing: Float = 190f): Int {
        if (!walkableArea.isFinite() || walkableArea <= 0f || !bodySpacing.isFinite() || bodySpacing <= 0f) return 1
        return floor(walkableArea / (bodySpacing * bodySpacing)).toInt().coerceIn(2, 16)
    }

    fun waveBatches(totalEnemies: Int, activeLimit: Int): List<Int> {
        var remaining = totalEnemies.coerceIn(0, 10000)
        val limit = activeLimit.coerceIn(1, 16)
        val result = mutableListOf<Int>()
        while (remaining > 0) { val next = minOf(remaining, limit); result += next; remaining -= next }
        return result
    }

    fun canRespawnOverworld(distanceToHero: Float, visible: Boolean, activeCount: Int,
        sinceLastSpawnSeconds: Float): Boolean = distanceToHero.isFinite() && distanceToHero > 900f &&
        !visible && activeCount in 0..7 && sinceLastSpawnSeconds.isFinite() && sinceLastSpawnSeconds >= 14f

    /** Analytic segment/ellipse test makes the same scenery conceal and physically obstruct. */
    fun hasLineOfSight(from: ExpeditionPoint, to: ExpeditionPoint, occluders: List<ExpeditionObstacle>): Boolean {
        if (!from.x.isFinite() || !from.y.isFinite() || !to.x.isFinite() || !to.y.isFinite()) return false
        return occluders.none { obstacle ->
            if (!obstacle.blocksVision || obstacle.radiusX <= 0f || obstacle.radiusY <= 0f) false else {
                val sx = (from.x - obstacle.x) / obstacle.radiusX
                val sy = (from.y - obstacle.y) / obstacle.radiusY
                val dx = (to.x - from.x) / obstacle.radiusX
                val dy = (to.y - from.y) / obstacle.radiusY
                val squared = dx * dx + dy * dy
                val t = if (squared <= .000001f) 0f else (-(sx * dx + sy * dy) / squared).coerceIn(0f, 1f)
                val x = sx + dx * t
                val y = sy + dy * t
                x * x + y * y <= 1f
            }
        }
    }

    private fun validRunId(id: String): Boolean = id.matches(Regex("[A-Za-z0-9_-]{1,100}"))
    private fun finite(value: Float, fallback: Float): Float = if (value.isFinite()) value else fallback
}
