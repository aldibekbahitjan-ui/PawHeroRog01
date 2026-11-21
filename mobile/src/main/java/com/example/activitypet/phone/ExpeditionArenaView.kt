package com.example.activitypet.phone

import com.example.activitypet.engine.ExpeditionBossArena
import com.example.activitypet.engine.ExpeditionPoint

internal fun ExpeditionBossArena.containsActor(x: Float, y: Float): Boolean =
    x in left..right && y in top..bottom

internal fun ExpeditionBossArena.clampActor(x: Float, y: Float, radius: Float = 0f): ExpeditionPoint {
    val margin = radius.coerceIn(0f, minOf(right - left, bottom - top) / 2f)
    return ExpeditionPoint(
        x.coerceIn(left + margin, right - margin),
        y.coerceIn(top + margin, bottom - margin),
    )
}

/** Preserve the direction of a line attack while ending it at the first arena edge. */
internal fun ExpeditionBossArena.clipAttackLength(
    x: Float, y: Float, directionX: Float, directionY: Float, length: Float,
): Float {
    val xDistance = when {
        directionX > .0001f -> (right - x) / directionX
        directionX < -.0001f -> (left - x) / directionX
        else -> Float.POSITIVE_INFINITY
    }
    val yDistance = when {
        directionY > .0001f -> (bottom - y) / directionY
        directionY < -.0001f -> (top - y) / directionY
        else -> Float.POSITIVE_INFINITY
    }
    return minOf(length, xDistance, yDistance).coerceAtLeast(0f)
}

internal data class ExpeditionArenaView(val center: ExpeditionPoint, val zoom: Float) {
    companion object {
        fun fit(
            arena: ExpeditionBossArena,
            screenWidth: Float,
            screenHeight: Float,
            hudHeight: Float,
            controlsHeight: Float,
            entryProgress: Float = 1f,
        ): ExpeditionArenaView {
            val top = hudHeight.coerceIn(0f, screenHeight * .38f)
            val bottom = screenHeight - controlsHeight.coerceIn(0f, screenHeight * .36f)
            // Leave room for tall sprites, the stone rim and small camera shake.
            val horizontalPadding = 90f
            val marginAbove = 150f
            val marginBelow = 90f
            val zoom = minOf(
                1f,
                screenWidth / (arena.right - arena.left + horizontalPadding * 2f),
                (bottom - top) / (arena.bottom - arena.top + marginAbove + marginBelow),
            ) * (1f - .06f * entryProgress.coerceIn(0f, 1f))
            val safeCenterY = (top + bottom) / 2f
            val framedCenterY = (arena.top - marginAbove + arena.bottom + marginBelow) / 2f
            return ExpeditionArenaView(
                ExpeditionPoint(
                    (arena.left + arena.right) / 2f,
                    framedCenterY + (screenHeight / 2f - safeCenterY) / zoom,
                ),
                zoom,
            )
        }
    }
}
