package com.example.activitypet.phone

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.activitypet.engine.*
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

internal enum class ExpeditionPhase { OVERWORLD, ROOM, BOSS }
internal enum class ExpeditionAction { ENTER_ZONE, NEXT_ROOM, LEAVE_ROOM, BOSS, RETURN }
internal data class ExpeditionInteraction(val action: ExpeditionAction, val title: String, val enabled: Boolean, val zoneId: Int? = null)

/** The disposable in-memory map. Only its final result is delivered to the settlement repository. */
internal class ExpeditionSession(levelId: Int, val seed: Long, previousEcho: ExpeditionEcho?) {
    val definition = ExpeditionRules.level(levelId)
    val layout = ExpeditionRules.layout(definition.id, seed)
    val echo = previousEcho?.takeIf { it.levelId == definition.id }?.let(ExpeditionRules::normalizeEcho)?.let { shadow ->
        val arena = layout.bossArena
        // A save from before the ruins were rebuilt may have an outdoor shadow behind the new walls.
        if (shadow.zoneId == null && !shadow.bossDeath &&
            shadow.x in (arena.left - 65f)..(arena.right + 65f) &&
            shadow.y in (arena.top - 65f)..(arena.bottom + 65f)
        ) shadow.copy(x = layout.bossEntrance.x, y = layout.bossEntrance.y) else shadow
    }
    var objectives by mutableStateOf(ExpeditionRules.newRun(definition.id, seed, echo))
    var phase by mutableStateOf(ExpeditionPhase.OVERWORLD)
    var pursued by mutableStateOf(false)
    var initialized = false
    var waveSpawned = false
    var waveDelay = .8f
    var waveRemaining = -1
    var bossSpawned = false
    var echoSpawned = false
    var respawnDelay = 14f
    var collectedResources by mutableStateOf(setOf<Int>())
    var collectedSecrets by mutableStateOf(setOf<Int>())
    var exitAnimation by mutableStateOf(0f)
    val center get() = ExpeditionPoint(layout.worldWidth / 2f, layout.worldHeight / 2f)
    val currentZone get() = layout.zones.firstOrNull { it.id == objectives.currentZoneId }
    val currentRoom get() = currentZone?.rooms?.getOrNull(objectives.currentZone?.roomIndex ?: 0)
    val roomReady get() = currentRoom?.let { room ->
        val shadowInRoom = echo != null && echo.zoneId == objectives.currentZoneId && echo.roomIndex == objectives.currentZone?.roomIndex && !objectives.echoDefeated
        (!canFight || (objectives.currentZone?.waveIndex ?: 0) >= room.waveCount) && !shadowInRoom
    } ?: false
    val wavesComplete get() = currentRoom?.let { !canFight || (objectives.currentZone?.waveIndex ?: 0) >= it.waveCount } ?: false
    val canFight get() = objectives.currentZone?.clears?.let { it < ExpeditionRules.MAX_ZONE_CLEARS } ?: false
    val roomDoor get() = ExpeditionPoint(center.x, center.y - (currentRoom?.height ?: 800f) / 2f + 92f)
    val roomArrival get() = ExpeditionPoint(center.x, center.y + (currentRoom?.height ?: 800f) / 2f - 112f)
    val gateOpen get() = ExpeditionRules.bossGateOpen(objectives)

    fun solidObjects(): List<SurvivorSolidObject> {
        val blocks = if (phase == ExpeditionPhase.ROOM) {
            val room = currentRoom ?: return emptyList()
            val left = center.x - room.width / 2f; val right = center.x + room.width / 2f
            val top = center.y - room.height / 2f; val bottom = center.y + room.height / 2f
            buildList {
                var x = left
                while (x <= right + 50f) {
                    add(ExpeditionObstacle("wall-t-$x", x, top, 55f, 38f, "ROOM_WALL"))
                    add(ExpeditionObstacle("wall-b-$x", x, bottom, 55f, 38f, "ROOM_WALL")); x += 85f
                }
                var y = top
                while (y <= bottom + 50f) {
                    add(ExpeditionObstacle("wall-l-$y", left, y, 38f, 55f, "ROOM_WALL"))
                    add(ExpeditionObstacle("wall-r-$y", right, y, 38f, 55f, "ROOM_WALL")); y += 85f
                }
                // The same central broken columns are visible in the room and remove walkable area.
                if (room.blockedArea > 0f) {
                    add(ExpeditionObstacle("room-rock-l", center.x - room.width * .27f, center.y - 55f, 50f, 44f, "ROCK"))
                    add(ExpeditionObstacle("room-rock-r", center.x + room.width * .27f, center.y + 55f, 50f, 44f, "ROCK"))
                }
            }
        } else buildList {
            addAll(layout.occluders)
            addAll(layout.bossArena.walls)
            if (!objectives.bossDefeated) addAll(layout.bossArena.gate)
        }
        return blocks.map { block -> SurvivorSolidObject(block.kind, SurvivorObjectGeometry(
            block.x - block.radiusX, block.y - block.radiusY, block.radiusX * 2, block.radiusY * 2,
            block.x, block.y, block.radiusX, block.radiusY, block.kind == "WATER")) }
    }

    fun discover(point: ExpeditionPoint) { if (phase != ExpeditionPhase.ROOM) objectives = ExpeditionRules.discover(objectives, point, layout) }

    fun interaction(point: ExpeditionPoint): ExpeditionInteraction? {
        if (exitAnimation > 0f) return null
        if (phase == ExpeditionPhase.ROOM) {
            if (point.distanceTo(roomDoor) < 180f && roomReady) return ExpeditionInteraction(ExpeditionAction.NEXT_ROOM,
                if ((objectives.currentZone?.roomIndex ?: 0) + 1 < (currentZone?.roomCount ?: 1)) "Следующая комната" else "Вернуться на карту", true)
            if (!canFight && point.distanceTo(roomArrival) < 140f) return ExpeditionInteraction(ExpeditionAction.LEAVE_ROOM, "Вернуться на карту", true)
            return null
        }
        if (phase == ExpeditionPhase.BOSS) return null
        if (objectives.returnPortalOpen && point.distanceTo(layout.returnPortal) < 200f)
            return ExpeditionInteraction(ExpeditionAction.RETURN, if (pursued) "Сначала оторвись от врагов" else "Войти в портал · в убежище", !pursued)
        if (!objectives.bossDefeated && point.distanceTo(layout.bossEntrance) < 220f) {
            val title = when { pursued -> "Сначала оторвись от врагов"; !objectives.echoDefeated -> "Победи прежнего себя"; !gateOpen -> "Нужно печатей: ${objectives.seals}/${definition.sealQuota}"; else -> "Войти на арену босса" }
            return ExpeditionInteraction(ExpeditionAction.BOSS, title, gateOpen && !pursued)
        }
        val zone = layout.zones.filter { zone -> objectives.zones.any { it.id == zone.id && it.discovered } }
            .minByOrNull { it.entry.distanceTo(point) } ?: return null
        if (zone.entry.distanceTo(point) > 205f) return null
        val progress = objectives.zones.first { it.id == zone.id }
        val suffix = when (progress.clears) { 0 -> ""; 1 -> " · повтор 1/1"; else -> " · исследовать" }
        return ExpeditionInteraction(ExpeditionAction.ENTER_ZONE,
            if (pursued) "Вход закрыт: идёт преследование" else zone.titleRu + suffix, !pursued && phase == ExpeditionPhase.OVERWORLD, zone.id)
    }

    /** Called only by an actual proximity interaction, never an elapsed timer. */
    fun activate(interaction: ExpeditionInteraction): ExpeditionPoint? {
        // The UI may deliver a second click before it recomposes after the first transition.
        // Recheck live phase/objectives so stale controls cannot reset waves or delete a boss.
        if (!interaction.enabled || exitAnimation > 0f || objectives.returnedToSettlement) return null
        when (interaction.action) {
            ExpeditionAction.ENTER_ZONE -> {
                if (phase != ExpeditionPhase.OVERWORLD || objectives.currentZoneId != null) return null
                val next = ExpeditionRules.enterZone(objectives, interaction.zoneId ?: return null, pursued, layout)
                if (next.currentZoneId != interaction.zoneId || next == objectives) return null
                objectives = next; phase = ExpeditionPhase.ROOM; resetWave(); return roomArrival
            }
            ExpeditionAction.NEXT_ROOM -> {
                if (phase != ExpeditionPhase.ROOM || objectives.currentZoneId == null || !roomReady) return null
                val entry = currentZone?.entry ?: layout.start
                objectives = ExpeditionRules.finishRoom(objectives, layout)
                resetWave()
                if (objectives.currentZoneId == null) { phase = ExpeditionPhase.OVERWORLD; return ExpeditionPoint(entry.x, entry.y + 135f) }
                return roomArrival
            }
            ExpeditionAction.LEAVE_ROOM -> {
                if (phase != ExpeditionPhase.ROOM || objectives.currentZoneId == null || canFight) return null
                val entry = currentZone?.entry ?: layout.start
                objectives = ExpeditionRules.leaveZone(objectives); phase = ExpeditionPhase.OVERWORLD; resetWave()
                return ExpeditionPoint(entry.x, entry.y + 135f)
            }
            ExpeditionAction.BOSS -> {
                if (phase != ExpeditionPhase.OVERWORLD || bossSpawned || objectives.bossDefeated || !gateOpen || pursued) return null
                phase = ExpeditionPhase.BOSS
                return layout.bossArena.arrival
            }
            ExpeditionAction.RETURN -> {
                if (phase != ExpeditionPhase.OVERWORLD) return null
                val next = ExpeditionRules.enterReturnPortal(objectives, pursued)
                if (!next.returnedToSettlement) return null
                objectives = next; exitAnimation = .01f
            }
        }
        return null
    }

    fun resetWave() { waveSpawned = false; waveDelay = .8f; waveRemaining = -1 }
    fun waveDefeated() { objectives = ExpeditionRules.finishWave(objectives, layout); resetWave() }
    fun defeatBoss() { objectives = ExpeditionRules.defeatBoss(objectives); phase = ExpeditionPhase.OVERWORLD }
    fun defeatEcho() { objectives = ExpeditionRules.defeatEcho(objectives) }
    fun shouldSpawnEcho(point: ExpeditionPoint): Boolean {
        val shadow = echo ?: return false
        if (echoSpawned || objectives.echoDefeated || shadow.zoneId != objectives.currentZoneId) return false
        if (shadow.zoneId != null && shadow.roomIndex != objectives.currentZone?.roomIndex) return false
        return point.distanceTo(ExpeditionPoint(shadow.x, shadow.y)) < 720f
    }
    fun wavePositions(random: Random): List<ExpeditionPoint> {
        val room = currentRoom ?: return emptyList()
        if (waveRemaining < 0) waveRemaining = 4 + definition.id / 2 + (objectives.currentZone?.waveIndex ?: 0) * 2
        val count = minOf(room.activeEnemyLimit, waveRemaining)
        waveRemaining -= count
        waveDelay = .8f
        val solids = solidObjects()
        fun free(point: ExpeditionPoint): Boolean = SurvivorCollisionRules.firstBlocking(
            point.x, point.y, 32f, solids, emptySet()) == null
        val fallback by lazy {
            buildList {
                var y = center.y - room.height / 2f + 100f
                while (y < center.y + room.height / 2f - 90f) {
                    var x = center.x - room.width / 2f + 100f
                    while (x < center.x + room.width / 2f - 90f) {
                        val point = ExpeditionPoint(x, y)
                        if (free(point)) add(point)
                        x += 90f
                    }
                    y += 90f
                }
            }.also { check(it.isNotEmpty()) { "Expedition room needs a clear spawn floor" } }
        }
        return List(count) { index ->
            var chosen: ExpeditionPoint? = null
            for (attempt in 0 until 24) {
                val angle = (index.toFloat() / count) * 6.283185f + random.nextFloat() * .7f + attempt * .37f
                val candidate = ExpeditionPoint(center.x + cos(angle) * room.width * .30f, center.y + sin(angle) * room.height * .28f)
                if (free(candidate)) {
                    chosen = candidate; break
                }
            }
            chosen ?: fallback[index % fallback.size]
        }
    }
    fun metadata(point: ExpeditionPoint, hp: Float, paused: Boolean, elapsed: Float, wave: Int, upgrades: Int): String {
        val base = "expedition_state:level=${definition.id};phase=${phase.name};paused=$paused;seals=${objectives.seals};quota=${definition.sealQuota};discovered=${objectives.zones.count { it.discovered }};zones=${layout.zones.size};pursued=$pursued;bossDefeated=${objectives.bossDefeated};portalOpen=${objectives.returnPortalOpen};upgradeChoices=$upgrades"
        if (!paused) return base
        val nearest = layout.zones.filter { zone -> objectives.zones.none { it.id == zone.id && it.discovered } }.minByOrNull { it.entry.distanceTo(point) }
        val nearby = interaction(point)
        return base + ";entryInRange=${nearby != null};entryAllowed=${nearby?.enabled == true};entryAction=${nearby?.action?.name.orEmpty()};heroX=${point.x};heroY=${point.y};hp=$hp;clock=${(elapsed * 1000).toLong()};wave=$wave;room=${objectives.currentZone?.roomIndex ?: -1};zone=${objectives.currentZoneId ?: -1};discoveredIds=${objectives.zones.filter { it.discovered }.joinToString(",") { it.id.toString() }};nearZoneX=${nearest?.entry?.x ?: point.x};nearZoneY=${nearest?.entry?.y ?: point.y};entries=" + layout.zones.joinToString("|") { zone -> "${zone.id},${zone.entry.x},${zone.entry.y},${objectives.zones.first { it.id == zone.id }.discovered}" }
    }
}
