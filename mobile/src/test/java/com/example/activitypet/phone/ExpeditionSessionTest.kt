package com.example.activitypet.phone

import com.example.activitypet.engine.*
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

/** Exercises the session used by the screen, including physical doors and bounded spawn queues. */
class ExpeditionSessionTest {
    private fun enter(session: ExpeditionSession, zoneId: Int) {
        val entry = session.layout.zones[zoneId].entry
        session.discover(entry)
        val interaction = session.interaction(entry)!!
        assertEquals(ExpeditionAction.ENTER_ZONE, interaction.action)
        assertNotNull(session.activate(interaction))
        assertEquals(ExpeditionPhase.ROOM, session.phase)
    }

    /** Each returned spawn group represents real enemies which have all subsequently died. */
    private fun defeatRoomWaves(session: ExpeditionSession) {
        while (!session.wavesComplete) {
            do {
                assertTrue(session.wavePositions(Random(91)).isNotEmpty())
            } while (session.waveRemaining > 0)
            session.waveDefeated()
        }
    }

    private fun clearZone(session: ExpeditionSession, zoneId: Int) {
        enter(session, zoneId)
        while (session.phase == ExpeditionPhase.ROOM) {
            defeatRoomWaves(session)
            val door = session.interaction(session.roomDoor)!!
            assertEquals(ExpeditionAction.NEXT_ROOM, door.action)
            assertNotNull(session.activate(door))
        }
    }

    @Test fun firstAndRepeatCombatCannotBeAbandonedToResetEnemiesForMoreLoot() {
        val session = ExpeditionSession(1, 12, null)
        val forgedRetreat = ExpeditionInteraction(ExpeditionAction.LEAVE_ROOM, "retreat", true)
        repeat(2) {
            enter(session, 0)
            assertNull(session.interaction(session.roomArrival))
            assertNull(session.activate(forgedRetreat))
            assertEquals(ExpeditionPhase.ROOM, session.phase)
            assertEquals(it, session.objectives.currentZone!!.clears)
            defeatRoomWaves(session)
            assertNotNull(session.activate(session.interaction(session.roomDoor)!!))
        }
        assertEquals(2, session.objectives.zones[0].clears)
        assertEquals(1, session.objectives.seals)
        enter(session, 0)
        assertFalse(session.canFight)
        assertTrue(session.wavesComplete)
        val retreat = session.interaction(session.roomArrival)!!
        assertEquals(ExpeditionAction.LEAVE_ROOM, retreat.action)
        assertNotNull(session.activate(retreat))
        assertEquals(ExpeditionPhase.OVERWORLD, session.phase)
        assertEquals(2, session.objectives.zones[0].clears)
    }

    @Test fun narrowLateRoomsQueueEveryEnemyInsteadOfDroppingTheCapacityOverflow() {
        val session = ExpeditionSession(10, 23, null)
        val compact = session.layout.zones.first { it.roomCount == 1 }
        enter(session, compact.id)
        val room = session.currentRoom!!
        assertTrue(room.activeEnemyLimit < 15)
        var total = 0
        var queuedOverflow = false
        repeat(room.waveCount) { waveIndex ->
            val intended = 4 + session.definition.id / 2 + waveIndex * 2
            var spawned = 0
            do {
                val batch = session.wavePositions(Random(32))
                assertTrue(batch.isNotEmpty())
                assertTrue(batch.size <= room.activeEnemyLimit)
                spawned += batch.size
                queuedOverflow = queuedOverflow || session.waveRemaining > 0
                for (point in batch) assertNull(SurvivorCollisionRules.firstBlocking(
                    point.x, point.y, 32f, session.solidObjects(), emptySet()))
            } while (session.waveRemaining > 0)
            assertEquals(intended, spawned)
            assertEquals(emptyList<ExpeditionPoint>(), session.wavePositions(Random(33)))
            total += spawned
            session.waveDefeated()
        }
        assertTrue(queuedOverflow)
        assertEquals((0 until room.waveCount).sumOf { 4 + session.definition.id / 2 + it * 2 }, total)
        assertTrue(session.wavesComplete)
        assertTrue(session.roomReady)
        assertEquals(0, session.objectives.seals)
    }

    @Test fun clearingWavesDoesNotTeleportUntilThePhysicalDoorIsUsed() {
        val session = ExpeditionSession(1, 34, null)
        val dungeon = session.layout.zones.first { it.roomCount == 3 }
        enter(session, dungeon.id)
        for (index in dungeon.rooms.indices) {
            defeatRoomWaves(session)
            assertEquals(index, session.objectives.currentZone!!.roomIndex)
            assertEquals(0, session.objectives.seals)
            val destination = session.activate(session.interaction(session.roomDoor)!!)
            assertNotNull(destination)
            if (index < dungeon.roomCount - 1) {
                assertEquals(index + 1, session.objectives.currentZone!!.roomIndex)
                assertEquals(session.roomArrival, destination)
                assertFalse(session.wavesComplete)
            }
        }
        assertEquals(ExpeditionPhase.OVERWORLD, session.phase)
        assertNull(session.objectives.currentZoneId)
        assertEquals(1, session.objectives.seals)
    }

    @Test fun mandatoryShadowKeepsItsRoomExitClosedAfterAllNormalWaves() {
        val shadow = ExpeditionEcho(id = "room_shadow", zoneId = 0, x = 1800f, y = 2400f)
        val session = ExpeditionSession(1, 45, shadow)
        assertFalse(session.shouldSpawnEcho(ExpeditionPoint(shadow.x, shadow.y)))
        enter(session, 0)
        assertTrue(session.shouldSpawnEcho(session.roomArrival))
        session.echoSpawned = true
        defeatRoomWaves(session)
        assertTrue(session.wavesComplete)
        assertFalse(session.roomReady)
        assertNull(session.interaction(session.roomDoor))
        session.defeatEcho()
        assertTrue(session.roomReady)
        assertNotNull(session.activate(session.interaction(session.roomDoor)!!))
        assertEquals(1, session.objectives.seals)
    }

    @Test fun gateStaysPhysicallyClosedThenBossEntryLandsInsideAndReturnRemainsManual() {
        val shadow = ExpeditionEcho(id = "field_shadow", x = 1400f, y = 1700f)
        val session = ExpeditionSession(1, 56, shadow)
        for (id in 0..2) clearZone(session, id)
        assertFalse(session.gateOpen)
        val gate = session.layout.bossEntrance
        val arena = session.layout.bossArena
        assertFalse(session.interaction(gate)!!.enabled)
        val movement = SurvivorCollisionRules.move(gate.x, gate.y, arena.arrival.x, arena.arrival.y,
            session.layout.worldWidth, session.layout.worldHeight, session.solidObjects(), emptySet())
        assertEquals("BOSS_GATE", movement.blockedKind)
        assertTrue(movement.y > arena.bottom)
        session.defeatEcho()
        assertTrue(session.gateOpen)
        val destination = session.activate(session.interaction(gate)!!)!!
        assertEquals(ExpeditionPhase.BOSS, session.phase)
        assertEquals(arena.arrival, destination)
        assertTrue(arena.containsActor(destination.x, destination.y))
        assertNull(session.interaction(gate))
        assertNull(SurvivorCollisionRules.firstBlocking(destination.x, destination.y, 14f,
            session.solidObjects(), emptySet()))
        val retreat = SurvivorCollisionRules.move(destination.x, destination.y, gate.x, gate.y,
            session.layout.worldWidth, session.layout.worldHeight, session.solidObjects())
        assertEquals("BOSS_GATE", retreat.blockedKind)
        assertTrue(retreat.y < arena.bottom)
        session.defeatBoss()
        val clearedGate = SurvivorCollisionRules.move(destination.x, destination.y, gate.x, gate.y,
            session.layout.worldWidth, session.layout.worldHeight, session.solidObjects())
        assertNull(clearedGate.blockedKind)
        assertEquals(gate.y, clearedGate.y, .05f)
        assertTrue(session.objectives.returnPortalOpen)
        assertFalse(session.objectives.returnedToSettlement)
        session.pursued = true
        assertFalse(session.interaction(session.layout.returnPortal)!!.enabled)
        session.pursued = false
        session.activate(session.interaction(session.layout.returnPortal)!!)
        assertTrue(session.objectives.returnedToSettlement)
        assertTrue(session.exitAnimation > 0f)
    }

    @Test fun staleDoubleTapCannotResetAnEnteredRoomOrDeleteAnAlreadyEnteredBoss() {
        val session = ExpeditionSession(1, 67, null)
        val entry = session.layout.zones[0].entry
        session.discover(entry)
        val staleEntry = session.interaction(entry)!!
        assertNotNull(session.activate(staleEntry))
        session.wavePositions(Random(7))
        val queued = session.waveRemaining
        val objectives = session.objectives
        assertNull(session.activate(staleEntry))
        assertEquals(queued, session.waveRemaining)
        assertEquals(objectives, session.objectives)
        session.waveDefeated()
        defeatRoomWaves(session)
        session.activate(session.interaction(session.roomDoor)!!)
        for (id in 1..2) clearZone(session, id)
        val staleBoss = session.interaction(session.layout.bossEntrance)!!
        assertNotNull(session.activate(staleBoss))
        session.bossSpawned = true
        assertNull(session.activate(staleBoss))
        assertEquals(ExpeditionPhase.BOSS, session.phase)
        assertTrue(session.bossSpawned)
    }

    @Test fun everyRoomSpawnAcrossLevelsAndSeedsIsClearForLargeEnemiesWithoutDroppingItsQueue() {
        for (level in 1..10) for (seed in 0L..40L) {
            val session = ExpeditionSession(level, seed, null)
            val random = Random(seed)
            for (zone in session.layout.zones) {
                enter(session, zone.id)
                for (room in zone.rooms) {
                    repeat(room.waveCount) { waveIndex ->
                        var spawned = 0
                        do {
                            val batch = session.wavePositions(random)
                            spawned += batch.size
                            assertTrue(batch.size <= room.activeEnemyLimit)
                            val solids = session.solidObjects()
                            for (point in batch) assertNull("level$level seed$seed zone${zone.id} wave$waveIndex $point",
                                SurvivorCollisionRules.firstBlocking(point.x, point.y, 32f, solids, emptySet()))
                        } while (session.waveRemaining > 0)
                        assertEquals(4 + level / 2 + waveIndex * 2, spawned)
                        session.waveDefeated()
                    }
                    assertNotNull(session.activate(session.interaction(session.roomDoor)!!))
                }
                assertEquals(ExpeditionPhase.OVERWORLD, session.phase)
            }
        }
    }
}
