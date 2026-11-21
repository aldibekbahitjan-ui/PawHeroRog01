package com.example.activitypet.engine

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class ExpeditionRulesTest {
    private fun clear(start: ExpeditionRunState, id: Int): ExpeditionRunState {
        val layout = ExpeditionRules.layout(start.levelId, start.seed)
        var run = ExpeditionRules.discover(start, layout.zones[id].entry, layout)
        run = ExpeditionRules.enterZone(run, id, false, layout)
        layout.zones[id].rooms.forEach { room ->
            repeat(room.waveCount) { run = ExpeditionRules.finishWave(run, layout) }
            run = ExpeditionRules.finishRoom(run, layout)
        }
        return run
    }

    @Test fun levelsProgressThroughDistinctMechanicsAndKeepAConfigurableSealQuota() {
        assertEquals((1..10).toList(), ExpeditionRules.levels.map { it.id })
        assertTrue(ExpeditionRules.levels.all { it.sealQuota == 3 && it.enemyFamilies.isNotEmpty() })
        assertTrue(ExpeditionRules.levels.flatMap { it.mechanics }.distinct().size >= 6)
        assertFalse(ExpeditionMechanic.TOWER in ExpeditionRules.level(1).mechanics)
        assertTrue(ExpeditionMechanic.TOWER in ExpeditionRules.level(10).mechanics)
    }

    @Test fun undiscoveredOrPursuedEntrancesCannotBeUsed() {
        val map = ExpeditionRules.layout(1, 123)
        val initial = ExpeditionRules.newRun(1, 123)
        assertEquals(initial, ExpeditionRules.enterZone(initial, 0, false))
        val found = ExpeditionRules.discover(initial, map.zones[0].entry, map)
        assertTrue(found.zones[0].discovered)
        assertEquals(found, ExpeditionRules.enterZone(found, 0, true, map))
        assertEquals(0, ExpeditionRules.enterZone(found, 0, false, map).currentZoneId)
    }

    @Test fun arrivalDoesNotRevealEveryEntrance() {
        val map = ExpeditionRules.layout(1, 72)
        val run = ExpeditionRules.discover(ExpeditionRules.newRun(1, 72), map.start, map)
        assertEquals(0, run.zones.count { it.discovered })
        assertEquals(6, map.zones.size)
        assertEquals(run, ExpeditionRules.discover(run, ExpeditionPoint(Float.NaN, 100f), map))
    }

    @Test fun roomDoorRequiresAllWavesAndWaitsForAnExplicitExit() {
        val map = ExpeditionRules.layout(1, 11)
        var run = ExpeditionRules.discover(ExpeditionRules.newRun(1, 11), map.zones[1].entry, map)
        run = ExpeditionRules.enterZone(run, 1, false, map)
        assertEquals(run, ExpeditionRules.finishRoom(run, map))
        val waves = map.zones[1].rooms.first().waveCount
        repeat(waves - 1) { run = ExpeditionRules.finishWave(run, map) }
        assertEquals(run, ExpeditionRules.finishRoom(run, map))
        run = ExpeditionRules.finishWave(run, map)
        assertEquals(0, run.currentZone!!.roomIndex)
        assertEquals(waves, run.currentZone!!.waveIndex)
        assertEquals(run, ExpeditionRules.finishWave(run, map))
        run = ExpeditionRules.finishRoom(run, map)
        assertEquals(1, run.currentZone!!.roomIndex)
        assertEquals(0, run.currentZone!!.waveIndex)
        assertEquals(0, run.seals)
    }

    @Test fun threeRoomDungeonAwardsOnlyOneSealAfterItsFinalDoor() {
        assertEquals(3, ExpeditionRules.layout(1, 98).zones[3].roomCount)
        val done = clear(ExpeditionRules.newRun(1, 98), 3)
        assertEquals(1, done.seals)
        assertNull(done.currentZoneId)
        assertEquals(1, done.zones[3].clears)
    }

    @Test fun repeatLimitAllowsSecretExplorationButNoThirdCombatClearOrSeal() {
        var run = clear(clear(ExpeditionRules.newRun(1, 87), 0), 0)
        assertEquals(1, run.seals)
        assertEquals(2, run.zones[0].clears)
        assertFalse(ExpeditionRules.canFightZone(run, 0))
        run = ExpeditionRules.enterZone(run, 0, false)
        assertEquals(0, run.currentZoneId)
        assertEquals(run, ExpeditionRules.finishWave(run))
        run = ExpeditionRules.finishRoom(run)
        assertNull(run.currentZoneId)
        assertEquals(2, run.zones[0].clears)
        assertEquals(1, run.seals)
    }

    @Test fun threeDistinctSealsAndTheLatestShadowAreBothRequiredForTheGate() {
        var run = ExpeditionRules.newRun(1, 31, ExpeditionEcho(id = "one", levelId = 1))
        run = clear(clear(run, 0), 1)
        assertFalse(ExpeditionRules.bossGateOpen(run))
        run = clear(run, 2)
        assertEquals(3, run.seals)
        assertFalse(ExpeditionRules.bossGateOpen(run))
        assertTrue(ExpeditionRules.bossGateOpen(ExpeditionRules.defeatEcho(run)))
        val duplicate = ExpeditionRules.newRun(1, 31).copy(zones = List(3) { ExpeditionZoneProgress(0, true, 1) })
        assertEquals(1, duplicate.seals)
        assertFalse(ExpeditionRules.bossGateOpen(duplicate))
    }

    @Test fun aShadowOnAnotherLevelDoesNotLockThisMap() {
        var run = ExpeditionRules.newRun(2, 41, ExpeditionEcho(id = "other", levelId = 3))
        for (id in 0..2) run = clear(run, id)
        assertTrue(ExpeditionRules.bossGateOpen(run))
        assertTrue(ExpeditionRules.bossGateOpen(run,
            ExpeditionCampaignState(3, 2, listOf(1, 2), ExpeditionEcho(id = "other", levelId = 3))))
    }

    @Test fun victoryOpensPortalButDoesNotAutomaticallyReturnOrIgnorePursuit() {
        var run = ExpeditionRules.newRun(1, 58)
        assertEquals(run, ExpeditionRules.defeatBoss(run))
        for (id in 0..2) run = clear(run, id)
        run = ExpeditionRules.defeatBoss(run)
        assertTrue(run.bossDefeated)
        assertTrue(run.returnPortalOpen)
        assertFalse(run.returnedToSettlement)
        assertEquals(run, ExpeditionRules.enterReturnPortal(run, true))
        assertTrue(ExpeditionRules.enterReturnPortal(run, false).returnedToSettlement)
    }

    @Test fun deathRetainsEarlierUnlocksRestartsCurrentMapAndReplacesOnlyLatestShadow() {
        val old = ExpeditionEcho(id = "old", levelId = 2)
        val state = ExpeditionCampaignState(3, 3, listOf(1, 2), old)
        val echo = ExpeditionEcho(id = "new", levelId = 3, x = 1200f, y = 2200f)
        val result = ExpeditionResult("death_3", 7, 3, ExpeditionOutcome.DEATH, latestEcho = echo)
        val next = ExpeditionRules.applyResult(state, result)
        assertEquals(3, next.unlockedLevelId)
        assertEquals(3, next.selectedLevelId)
        assertEquals(listOf(1, 2), next.completedLevelIds)
        assertEquals(echo, next.latestEcho)
        assertEquals(next, ExpeditionRules.applyResult(next, result))
        val fresh = ExpeditionRules.newRun(3, 999, next.latestEcho)
        assertEquals(0, fresh.seals)
        assertTrue(fresh.zones.all { it.clears == 0 && !it.discovered })
    }

    @Test fun victoryUnlocksOnlyNextLevelAndRetriesAreIdempotent() {
        val result = ExpeditionResult("victory_1", 3, 1, ExpeditionOutcome.VICTORY)
        val next = ExpeditionRules.applyResult(ExpeditionCampaignState(), result)
        assertEquals(2, next.unlockedLevelId)
        assertEquals(2, next.selectedLevelId)
        assertEquals(listOf(1), next.completedLevelIds)
        assertEquals(next, ExpeditionRules.applyResult(next, result))
        assertEquals(next, ExpeditionRules.applyResult(next, result.copy(runId = "locked", levelId = 4)))
    }

    @Test fun replayDoesNotRelockLaterMaps() {
        val state = ExpeditionCampaignState(5, 1, listOf(1, 2, 3, 4))
        val next = ExpeditionRules.applyResult(state, ExpeditionResult("replay", 1, 1, ExpeditionOutcome.VICTORY))
        assertEquals(5, next.unlockedLevelId)
        assertEquals(listOf(1, 2, 3, 4), next.completedLevelIds)
    }

    @Test fun deathAfterActualBossVictoryUnlocksNextMapButKeepsTheDeathMapSelected() {
        val state = ExpeditionCampaignState(3, 3, listOf(1, 2))
        val shadow = ExpeditionEcho(id = "after_boss", levelId = 3)
        val result = ExpeditionResult("boss_then_death", 0, 3, ExpeditionOutcome.DEATH,
            latestEcho = shadow, bossDefeated = true, highestWave = 5, ratLordDefeated = true)
        val next = ExpeditionRules.applyResult(state, result)
        assertEquals(4, next.unlockedLevelId)
        assertEquals(3, next.selectedLevelId)
        assertEquals(listOf(1, 2, 3), next.completedLevelIds)
        assertEquals(shadow, next.latestEcho)
        assertEquals(next, ExpeditionRules.applyResult(next, result))
        val abandoned = ExpeditionRules.applyResult(state,
            result.copy(runId = "boss_then_abandon", outcome = ExpeditionOutcome.ABANDON, latestEcho = null))
        assertEquals(3, abandoned.unlockedLevelId)
        assertEquals(listOf(1, 2), abandoned.completedLevelIds)
    }

    @Test fun onlyMatchingEchoIsRetiredAndActualDeathCreatesANewOne() {
        val echo = ExpeditionEcho(id = "real", levelId = 1)
        val state = ExpeditionCampaignState(latestEcho = echo)
        val wrong = ExpeditionRules.applyResult(state, ExpeditionResult("wrong", 0, 1,
            ExpeditionOutcome.VICTORY, defeatedEchoId = "other"))
        assertEquals(echo, wrong.latestEcho)
        val right = ExpeditionRules.applyResult(state, ExpeditionResult("right", 0, 1,
            ExpeditionOutcome.VICTORY, defeatedEchoId = "real"))
        assertNull(right.latestEcho)
        val replacement = echo.copy(id = "replacement")
        val dead = ExpeditionRules.applyResult(state, ExpeditionResult("dead", 0, 1,
            ExpeditionOutcome.DEATH, latestEcho = replacement, defeatedEchoId = "real"))
        assertEquals(replacement, dead.latestEcho)
    }

    @Test fun resultFromAnotherLevelCannotRetireTheLatestShadow() {
        val echo = ExpeditionEcho(id = "real", levelId = 3)
        val state = ExpeditionCampaignState(3, 1, listOf(1, 2), echo)
        val next = ExpeditionRules.applyResult(state, ExpeditionResult("earlier_level", 0, 1,
            ExpeditionOutcome.VICTORY, defeatedEchoId = echo.id))
        assertEquals(echo, next.latestEcho)
    }

    @Test fun abandonDoesNotUnlockMapsOrCreateADeathShadow() {
        val echo = ExpeditionEcho(id = "previous", levelId = 2)
        val state = ExpeditionCampaignState(3, 3, listOf(1, 2), echo)
        val next = ExpeditionRules.applyResult(state, ExpeditionResult("abandon", 0, 3, ExpeditionOutcome.ABANDON))
        assertEquals(state.completedLevelIds, next.completedLevelIds)
        assertEquals(3, next.selectedLevelId)
        assertEquals(echo, next.latestEcho)
    }

    @Test fun echoHalvesOnlyHealthAndRetainsFullDamageSpeedAndAbilities() {
        val echo = ExpeditionEcho(id = "build", maxHp = 240f, damage = 43f, moveSpeed = 182f,
            attackInterval = .42f, critChance = .34f, regenPerSecond = 2f, cooldownFactor = .8f,
            defense = .3f, abilityLevels = mapOf("blade" to 4, "fireball" to 3), combatKit = "MAGE_CASTER")
            .copy(skillStats = mapOf("fireballDamage" to 124.75f, "pulseDamage" to 0f,
                "riftCooldown" to 2.75f, "shieldDuration" to 1.6f))
        val value = ExpeditionRules.echoCombat(echo)
        assertEquals(120f, value.maxHp, 0f)
        assertEquals(echo.damage, value.damage, 0f)
        assertEquals(echo.moveSpeed, value.moveSpeed, 0f)
        assertEquals(echo.attackInterval, value.attackInterval, 0f)
        assertEquals(echo.critChance, value.critChance, 0f)
        assertEquals(echo.regenPerSecond, value.regenPerSecond, 0f)
        assertEquals(echo.cooldownFactor, value.cooldownFactor, 0f)
        assertEquals(echo.defense, value.defense, 0f)
        assertEquals(echo.abilityLevels, value.abilityLevels)
        assertEquals(echo.combatKit, value.combatKit)
        assertEquals(echo.skillStats, value.skillStats)
    }

    @Test fun ordinaryDeathPointIsRetainedAndBossDeathMovesOutsideItsArena() {
        val field = ExpeditionEcho(id = "field", levelId = 3, x = 1032f, y = 2740f)
        assertEquals(field, ExpeditionRules.normalizeEcho(field))
        val boss = ExpeditionRules.normalizeEcho(field.copy(bossDeath = true, zoneId = 3, roomIndex = 2))
        assertEquals(ExpeditionRules.bossEntrance(3).x, boss.x, 0f)
        assertEquals(ExpeditionRules.bossEntrance(3).y, boss.y, 0f)
        assertNull(boss.zoneId)
        assertEquals(0, boss.roomIndex)
    }

    @Test fun roomShadowKeepsItsExactPositionAndRoomWhenEntrancesRegenerate() {
        for (id in 1..10) {
            val first = ExpeditionRules.layout(id, 11)
            val retry = ExpeditionRules.layout(id, 22)
            for (zone in first.zones) for ((index, room) in zone.rooms.withIndex()) {
                val shadow = ExpeditionEcho(id = "room_${id}_${zone.id}_$index", levelId = id,
                    zoneId = zone.id, roomIndex = index,
                    x = 1800f, y = 2400f + room.height / 2f - 120f)
                assertEquals(shadow, ExpeditionRules.normalizeEcho(shadow))
                assertEquals(room, retry.zones[zone.id].rooms[index])
                assertFalse(ExpeditionRules.newRun(id, 22, shadow).echoDefeated)
            }
        }
    }

    @Test fun importedRoomShadowCannotRemainOutsideItsRoomOrInsideAColumn() {
        val outside = ExpeditionRules.normalizeEcho(ExpeditionEcho(id = "outside", levelId = 1,
            zoneId = 0, roomIndex = 500, x = Float.POSITIVE_INFINITY, y = -400f))
        val room = ExpeditionRules.layout(1, 1).zones[0].rooms[0]
        assertEquals(0, outside.roomIndex)
        assertTrue(outside.x in (1800f - room.width / 2f + 52f)..(1800f + room.width / 2f - 52f))
        assertTrue(outside.y in (2400f - room.height / 2f + 52f)..(2400f + room.height / 2f - 52f))
        val column = ExpeditionRules.normalizeEcho(outside.copy(x = 1800f - room.width * .27f, y = 2345f))
        assertEquals(1800f, column.x, 0f)
        assertEquals(column, ExpeditionRules.normalizeEcho(column))
    }

    @Test fun pursuitRequiresBothDistanceAndHiddenTime() {
        var chase = ExpeditionRules.updatePursuit(ExpeditionPursuitState(), 300f, true, .1f)
        assertTrue(chase.pursuing)
        repeat(20) { chase = ExpeditionRules.updatePursuit(chase, 1600f, true, .25f) }
        assertTrue(chase.pursuing)
        repeat(20) { chase = ExpeditionRules.updatePursuit(chase, 700f, false, .25f) }
        assertTrue(chase.pursuing)
        repeat(7) { chase = ExpeditionRules.updatePursuit(chase, 1600f, false, .25f) }
        assertTrue(chase.pursuing)
        chase = ExpeditionRules.updatePursuit(chase, 1600f, false, .25f)
        assertFalse(chase.pursuing)
    }

    @Test fun terrainCanHideHeroButWaterDoesNotBlockVision() {
        val a = ExpeditionPoint(100f, 100f); val b = ExpeditionPoint(700f, 100f)
        val rock = ExpeditionObstacle("rock", 400f, 100f, 30f, 20f)
        assertFalse(ExpeditionRules.hasLineOfSight(a, b, listOf(rock)))
        assertTrue(ExpeditionRules.hasLineOfSight(a, b, listOf(rock.copy(blocksVision = false, kind = "WATER"))))
        assertTrue(ExpeditionRules.hasLineOfSight(a, b, listOf(rock.copy(y = 200f))))
    }

    @Test fun respawnsStaySmallOutsideSightWithoutTimeBasedStrengthGrowth() {
        assertTrue(ExpeditionRules.canRespawnOverworld(1500f, false, 3, 20f))
        assertFalse(ExpeditionRules.canRespawnOverworld(600f, false, 3, 20f))
        assertFalse(ExpeditionRules.canRespawnOverworld(1500f, true, 3, 20f))
        assertFalse(ExpeditionRules.canRespawnOverworld(1500f, false, 8, 20f))
        assertFalse(ExpeditionRules.canRespawnOverworld(1500f, false, 3, 2f))
        assertTrue(ExpeditionRules.canRespawnOverworld(1500f, false, 3, 100000f))
    }

    @Test fun crampedRoomsUseBoundedBatchesWithoutLosingQueuedEnemies() {
        val tight = ExpeditionRoom(350f, 420f, 40000f)
        val open = ExpeditionRoom(1000f, 1100f, 120000f)
        assertTrue(tight.activeEnemyLimit < open.activeEnemyLimit)
        assertTrue(open.activeEnemyLimit <= 16)
        val batches = ExpeditionRules.waveBatches(37, tight.activeEnemyLimit)
        assertEquals(37, batches.sum())
        assertTrue(batches.all { it <= tight.activeEnemyLimit })
        assertEquals(emptyList<Int>(), ExpeditionRules.waveBatches(0, 5))
    }

    @Test fun landscapeIsStableButEntrancesAndResourcesVaryAcrossAttempts() {
        for (id in 1..10) {
            val a = ExpeditionRules.layout(id, 11); val b = ExpeditionRules.layout(id, 22)
            assertEquals(a.paths, b.paths); assertEquals(a.occluders, b.occluders)
            assertEquals(a.river, b.river); assertEquals(a.bridges, b.bridges)
            assertEquals(a.start, b.start)
            assertFalse(a.zones.map { it.entry } == b.zones.map { it.entry })
            assertFalse(a.resources == b.resources)
            assertEquals(a.zones.map { it.roomCount }, b.zones.map { it.roomCount })
            assertTrue(a.zones.any { it.roomCount == 1 }); assertTrue(a.zones.any { it.roomCount in 2..3 })
            assertEquals(a, ExpeditionRules.layout(id, 11))
        }
    }

    @Test fun priorVersionBossDeathJournalKeepsRewardsAndMovesEchoOutsideTheNewGate() {
        val echo = ExpeditionRules.normalizeEcho(ExpeditionEcho(id = "old_boss", bossDeath = true))
        val legacyEcho = echo.copy(y = 700f)
        val result = ExpeditionResult("legacy_run", 0, 1, ExpeditionOutcome.DEATH,
            latestEcho = legacyEcho, crystals = 17)
        val pending = ExpeditionStoredResult(activeRunId = "legacy_run", pending = result)
        val decoded = ExpeditionResultCodec.decode(ExpeditionResultCodec.encode(pending))
        val campaign = ExpeditionRules.applyResult(ExpeditionCampaignState(), requireNotNull(decoded.pending))
        val map = ExpeditionRules.layout(1, 11)
        assertEquals(echo, campaign.latestEcho)
        assertEquals(17, decoded.pending?.crystals)
        assertTrue(echo.y > map.bossArena.bottom)
        assertEquals(map.bossEntrance, ExpeditionPoint(echo.x, echo.y))
    }

    @Test fun everyEntranceAndGatheringSiteHasAClearReachableFootprint() {
        for (id in 1..10) {
            val reached = reachable(ExpeditionRules.layout(id, 11))
            for (seed in listOf(11L, 99L, 68271L)) {
                val map = ExpeditionRules.layout(id, seed)
                assertEquals(6, map.zones.size)
                assertTrue(map.resources.size >= 35); assertTrue(map.secrets.size >= 2)
                for (point in listOf(map.start, map.bossEntrance, map.returnPortal) + map.zones.map { it.entry } + map.resources + map.secrets) {
                    assertFalse("level$id seed$seed blocked $point", map.occluders.any { it.contains(point, 18f) })
                    assertTrue("level$id seed$seed unreachable $point", reached.any { (x, y) ->
                        abs(40f + x * 80f - point.x) <= 100f && abs(40f + y * 80f - point.y) <= 100f
                    })
                }
            }
        }
    }

    @Test fun malformedResultsAreRejectedAndNonfiniteBuildsNormalized() {
        assertFalse(ExpeditionResult("bad id", 0, 1, ExpeditionOutcome.VICTORY).valid())
        assertFalse(ExpeditionResult("missing_echo", 0, 1, ExpeditionOutcome.DEATH).valid())
        assertFalse(ExpeditionResult("short", 0, 1, ExpeditionOutcome.VICTORY, resources = listOf(1)).valid())
        val echo = ExpeditionRules.normalizeEcho(ExpeditionEcho(id = "x", damage = Float.NaN, maxHp = Float.POSITIVE_INFINITY))
        assertTrue(echo.damage.isFinite() && echo.maxHp.isFinite())
        assertTrue(ExpeditionResult("safe", 0, 1, ExpeditionOutcome.DEATH, latestEcho = echo).valid())
        val skills = ExpeditionRules.normalizeEcho(echo.copy(skillStats = mapOf(
            "badKey!" to 5f, "NaN" to Float.NaN, "infinite" to Float.POSITIVE_INFINITY,
            "negative" to -1f, "large" to Float.MAX_VALUE, "exact" to 1.625f)))
        assertEquals(mapOf("negative" to 0f, "large" to 1_000_000f, "exact" to 1.625f), skills.skillStats)
        assertFalse(ExpeditionResult("bad_wave", 0, 1, ExpeditionOutcome.VICTORY, highestWave = -1).valid())
    }

    private fun reachable(map: ExpeditionLayout): Set<Pair<Int, Int>> {
        fun free(x: Int, y: Int) = x in 0 until 45 && y in 0 until 60 && map.occluders.none {
            it.contains(ExpeditionPoint(40f + x * 80f, 40f + y * 80f), 18f)
        }
        val first = ((map.start.x - 40f) / 80f).toInt() to ((map.start.y - 40f) / 80f).toInt()
        val visited = mutableSetOf(first); val queue = java.util.ArrayDeque<Pair<Int, Int>>(); queue.add(first)
        while (queue.isNotEmpty()) {
            val (x, y) = queue.removeFirst()
            for (next in listOf(x - 1 to y, x + 1 to y, x to y - 1, x to y + 1))
                if (free(next.first, next.second) && visited.add(next)) queue.add(next)
        }
        return visited
    }
}
