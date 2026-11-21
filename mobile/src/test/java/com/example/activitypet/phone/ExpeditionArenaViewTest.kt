package com.example.activitypet.phone

import com.example.activitypet.engine.ExpeditionRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpeditionArenaViewTest {
    private val arena = ExpeditionRules.layout(1, 41L).bossArena

    @Test fun arenaAndTallBossFitBetweenHudAndJoystickThroughoutEntryZoom() {
        val viewports = listOf(320f to 512f, 576f to 1196f, 1080f to 1800f, 1600f to 1200f)
        for ((width, height) in viewports) {
            val hud = height * .22f
            val controls = height * .20f
            for (progress in listOf(0f, .5f, 1f)) {
                val view = ExpeditionArenaView.fit(arena, width, height, hud, controls, progress)
                fun screenX(x: Float) = (x - view.center.x) * view.zoom + width / 2f
                fun screenY(y: Float) = (y - view.center.y) * view.zoom + height / 2f
                assertTrue(screenX(arena.left - 60f) > 0f)
                assertTrue(screenX(arena.right + 60f) < width)
                assertTrue(screenY(arena.top - 140f) >= hud)
                assertTrue(screenY(arena.bottom + 65f) <= height - controls)
            }
        }
    }

    @Test fun arenaBoundsStopMovementAndTruncateWarningsAtTheFirstWall() {
        val corner = arena.clampActor(-200f, 4000f, 28f)
        assertEquals(arena.left + 28f, corner.x, 0f)
        assertEquals(arena.bottom - 28f, corner.y, 0f)
        assertEquals(70f, arena.clipAttackLength(arena.left + 100f, arena.bottom - 70f, 0f, 1f, 900f), 0f)
        assertEquals(100f, arena.clipAttackLength(arena.left + 100f, arena.bottom - 70f, -.8f, .6f, 100f), 0f)
    }
}
