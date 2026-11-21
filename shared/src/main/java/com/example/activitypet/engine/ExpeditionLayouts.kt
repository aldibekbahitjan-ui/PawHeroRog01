package com.example.activitypet.engine

import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.random.Random

/** Hand-authored route skeleton; only encounter entrances and gathering sites vary by attempt. */
object ExpeditionLayouts {
    private val pockets = listOf(
        ExpeditionPoint(760f, 3480f), ExpeditionPoint(2850f, 3450f),
        ExpeditionPoint(720f, 2290f), ExpeditionPoint(2860f, 2180f),
        ExpeditionPoint(950f, 1240f), ExpeditionPoint(2850f, 1040f),
    )

    /** Stable room identity lets a fallen hero remain in the same room on a later attempt. */
    fun roomCount(levelId: Int, zoneId: Int): Int =
        listOf(1, 2, 1, 3, 1, 2)[Math.floorMod(zoneId + (levelId - 1).coerceAtLeast(0), 6)]

    /** Room dimensions depend on level/location identity, never the current attempt seed. */
    fun room(levelId: Int, zoneId: Int, roomIndex: Int): ExpeditionRoom {
        val compact = roomCount(levelId, zoneId) == 1
        val index = roomIndex.coerceIn(0, roomCount(levelId, zoneId) - 1)
        val width = if (compact) 650f else 760f + index * 50f
        val height = if (compact) 730f else 840f + index * 45f
        return ExpeditionRoom(width, height, blockedArea = width * height * .18f,
            waveCount = 3 + if (levelId >= 7 && index == 0) 1 else 0)
    }

    fun create(level: ExpeditionLevel, seed: Long): ExpeditionLayout {
        val start = ExpeditionPoint(1800f, 4330f)
        val bossEntrance = ExpeditionRules.bossEntrance(level.id)
        val arena = bossArena()
        val bossCenter = ExpeditionPoint(1800f, 555f)
        val returnPortal = ExpeditionPoint(1800f, 1330f)
        val bridges = listOf(ExpeditionPoint(1620f, 3110f), ExpeditionPoint(2520f, 2110f))
        val river = listOf(
            ExpeditionPoint(3600f, 1580f), ExpeditionPoint(3180f, 1780f), ExpeditionPoint(2860f, 1930f),
            bridges[1], ExpeditionPoint(2250f, 2390f), ExpeditionPoint(1980f, 2760f), bridges[0],
            ExpeditionPoint(1330f, 3440f), ExpeditionPoint(980f, 3680f), ExpeditionPoint(500f, 3940f),
            ExpeditionPoint(0f, 4140f),
        )
        val paths = listOf(
            listOf(start, ExpeditionPoint(2940f, 4050f), ExpeditionPoint(2940f, 3000f),
                ExpeditionPoint(2460f, 2600f), bridges[1], ExpeditionPoint(1800f, 2200f),
                ExpeditionPoint(1120f, 2760f), bridges[0], ExpeditionPoint(2150f, 3500f), start),
            listOf(bridges[0], ExpeditionPoint(760f, 3300f), ExpeditionPoint(720f, 2260f),
                ExpeditionPoint(1080f, 1260f), returnPortal, ExpeditionPoint(2850f, 1050f),
                ExpeditionPoint(3000f, 1480f), bridges[1], ExpeditionPoint(1800f, 2200f),
                ExpeditionPoint(1120f, 2760f), bridges[0]),
            listOf(returnPortal, bossEntrance, ExpeditionPoint(1800f, arena.bottom)),
        )
        val landscapeRandom = Random(level.id * 7349)
        val obstacles = mutableListOf<ExpeditionObstacle>()
        fun reserved(point: ExpeditionPoint, radius: Float): Boolean =
            pockets.any { it.distanceTo(point) < 350f + radius } ||
                start.distanceTo(point) < 310f + radius ||
                bossEntrance.distanceTo(point) < 420f + radius ||
                (point.y < arena.bottom + radius && point.x in arena.left - radius..arena.right + radius) ||
                paths.any { path -> distanceToPath(point, path) < 130f + radius } ||
                bridges.any { it.distanceTo(point) < 170f + radius }

        // Small solid islands leave the majority of the map open for pursuit and dodging.
        val candidates = buildList {
            for (y in 1080..4140 step 180) for (x in 300..3300 step 180)
                add(ExpeditionPoint(x + landscapeRandom.nextFloat() * 80f - 40f,
                    y + landscapeRandom.nextFloat() * 80f - 40f))
        }.shuffled(landscapeRandom)
        for (point in candidates) {
            if (obstacles.size >= 40) break
            if (reserved(point, 56f) || distanceToPath(point, river) < 110f ||
                obstacles.any { hypot(it.x - point.x, it.y - point.y) < 180f }) continue
            val tree = obstacles.size % 3 != 0
            obstacles += ExpeditionObstacle("island_${obstacles.size}", point.x, point.y,
                if (tree) 52f else 44f, if (tree) 34f else 31f,
                if (tree) "TREE" else "ROCK", true)
        }
        // Boundary trunks are real obstacles too; their crowns are merely artwork above the base.
        for (i in 0..16) {
            val x = 180f + i * 200f
            obstacles += ExpeditionObstacle("north_$i", x, 80f, 58f, 28f, "TREE")
            obstacles += ExpeditionObstacle("south_$i", x, 4700f, 58f, 32f, "TREE")
        }
        for (i in 0..17) {
            val y = 350f + i * 245f
            obstacles += ExpeditionObstacle("west_$i", 85f, y, 40f, 53f, "TREE")
            obstacles += ExpeditionObstacle("east_$i", 3515f, y, 40f, 53f, "TREE")
        }
        var waterIndex = 0
        river.zipWithNext().forEach { (a, b) ->
            val steps = ceil(a.distanceTo(b) / 62f).toInt().coerceAtLeast(1)
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                val point = ExpeditionPoint(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
                if (bridges.any { it.distanceTo(point) < 145f }) continue
                obstacles += ExpeditionObstacle("water_${waterIndex++}", point.x, point.y,
                    48f, 43f, "WATER", false)
            }
        }

        val encounterRandom = Random(seed xor (level.id.toLong() * 104729L))
        val zones = pockets.mapIndexed { id, pocket ->
            val entry = ExpeditionPoint(pocket.x + encounterRandom.nextFloat() * 150f - 75f,
                pocket.y + encounterRandom.nextFloat() * 180f - 90f)
            val kind = zoneKind(level, id)
            val rooms = List(roomCount(level.id, id)) { index ->
                // Capacity follows actual floor area; compact caves cannot receive an outdoor horde.
                room(level.id, id, index)
            }
            ExpeditionZone(id, kind, entry, rooms, title(kind, id, true), title(kind, id, false))
        }

        fun clear(point: ExpeditionPoint): Boolean = point.x in 180f..3420f && point.y in 950f..4480f &&
            obstacles.none { it.contains(point, 44f) } && zones.none { it.entry.distanceTo(point) < 155f } &&
            (point.y > arena.bottom + 100f || point.x !in arena.left - 100f..arena.right + 100f) &&
            point.distanceTo(returnPortal) > 145f &&
            point.distanceTo(start) > 180f
        val resources = mutableListOf<ExpeditionPoint>()
        repeat(1400) {
            if (resources.size < 42) {
                val point = ExpeditionPoint(240f + encounterRandom.nextFloat() * 3120f,
                    1000f + encounterRandom.nextFloat() * 3400f)
                if (clear(point) && resources.all { it.distanceTo(point) > 110f }) resources += point
            }
        }
        val secrets = mutableListOf<ExpeditionPoint>()
        val secretCandidates = listOf(ExpeditionPoint(420f, 1450f), ExpeditionPoint(3200f, 1220f),
            ExpeditionPoint(470f, 2980f), ExpeditionPoint(3210f, 3820f), ExpeditionPoint(1190f, 4130f),
            ExpeditionPoint(2900f, 2620f), ExpeditionPoint(2100f, 1320f), ExpeditionPoint(1140f, 1870f))
            .shuffled(encounterRandom)
        for (candidate in secretCandidates) {
            val alternatives = listOf(candidate, ExpeditionPoint(candidate.x + 110f, candidate.y),
                ExpeditionPoint(candidate.x, candidate.y + 110f), ExpeditionPoint(candidate.x - 110f, candidate.y))
            val point = alternatives.firstOrNull(::clear) ?: continue
            if (secrets.size < 4 && secrets.all { it.distanceTo(point) > 250f }) secrets += point
        }
        return ExpeditionLayout(level.id, ExpeditionRules.WORLD_WIDTH, ExpeditionRules.WORLD_HEIGHT,
            start, bossEntrance, bossCenter, returnPortal, paths,
            obstacles, zones, resources, secrets, arena, river, bridges)
    }

    private fun bossArena(): ExpeditionBossArena {
        val left = 1160f
        val right = 2440f
        val top = 260f
        val bottom = 1010f
        val walls = buildList {
            for (index in 0..16) {
                val x = left + index * 80f
                add(ExpeditionObstacle("arena_north_$index", x, top, 56f, 38f, "ARENA_WALL"))
                if (index !in 7..9) {
                    add(ExpeditionObstacle("arena_south_$index", x, bottom, 56f, 38f, "ARENA_WALL"))
                }
            }
            for (index in 1..9) {
                val y = top + index * (bottom - top) / 10f
                add(ExpeditionObstacle("arena_west_$index", left, y, 38f, 52f, "ARENA_WALL"))
                add(ExpeditionObstacle("arena_east_$index", right, y, 38f, 52f, "ARENA_WALL"))
            }
        }
        val gate = (7..9).map { index ->
            ExpeditionObstacle("arena_gate_$index", left + index * 80f, bottom, 56f, 38f, "BOSS_GATE")
        }
        return ExpeditionBossArena(left, top, right, bottom, ExpeditionPoint(1800f, 840f),
            walls.sortedBy { it.y }, gate)
    }

    private fun zoneKind(level: ExpeditionLevel, zone: Int): ExpeditionZoneKind {
        if (ExpeditionMechanic.TOWER in level.mechanics && zone in listOf(2, 5)) return ExpeditionZoneKind.TOWER
        return when ((zone + level.id - 1) % 6) {
            0, 5 -> ExpeditionZoneKind.CAVE
            1, 4 -> ExpeditionZoneKind.ROOT_DEN
            2 -> ExpeditionZoneKind.CRYPT
            else -> ExpeditionZoneKind.PORTAL
        }
    }

    private fun title(kind: ExpeditionZoneKind, id: Int, ru: Boolean): String {
        val name = when (kind) {
            ExpeditionZoneKind.CAVE -> if (ru) "Гулкая пещера" else "Echoing Cave"
            ExpeditionZoneKind.ROOT_DEN -> if (ru) "Корневое логово" else "Root Den"
            ExpeditionZoneKind.PORTAL -> if (ru) "Лунный разлом" else "Moon Rift"
            ExpeditionZoneKind.CRYPT -> if (ru) "Забытое святилище" else "Forgotten Shrine"
            ExpeditionZoneKind.TOWER -> if (ru) "Башня испытаний" else "Trial Tower"
        }
        return "$name ${id + 1}"
    }

    fun distanceToPath(point: ExpeditionPoint, path: List<ExpeditionPoint>): Float =
        path.zipWithNext().minOfOrNull { (a, b) ->
            val dx = b.x - a.x
            val dy = b.y - a.y
            val squared = dx * dx + dy * dy
            val t = if (squared <= .00001f) 0f else (((point.x - a.x) * dx + (point.y - a.y) * dy) / squared).coerceIn(0f, 1f)
            hypot(point.x - a.x - dx * t, point.y - a.y - dy * t)
        } ?: Float.POSITIVE_INFINITY
}
