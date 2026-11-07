package com.example.activitypet.phone

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.min

/** Runtime sprite atlases, not a flattened picture of an interface.
 * Rows: hero front/right/back/left; enemies bandit/warden/hunter/bell witch.
 * Legacy sheets have four columns; motion sheets have eight. No per-frame bitmaps.
 */
@Composable
fun rememberMoonAtlas(resource: Int): ImageBitmap {
    val resources = LocalContext.current.resources
    // Keep both movement and action sheets when the same actor switches its pose.
    val sheets = remember(resources) { mutableMapOf<Int, ImageBitmap>() }
    return sheets.getOrPut(resource) { ImageBitmap.imageResource(resources, resource) }
}

private val EchoFilter = ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
    .32f, .12f, .15f, 0f, 28f,
    .12f, .25f, .16f, 0f, 16f,
    .33f, .25f, .40f, 0f, 35f,
    0f, 0f, 0f, 1f, 0f,
)))
private val ContactFlashFilter = ColorFilter.tint(Color(0xFFFFF4DF), BlendMode.SrcAtop)

private fun DrawScope.drawMoonCell(
    atlas: ImageBitmap, center: Offset, height: Float, row: Int, frame: Int,
    alpha: Float, filter: ColorFilter? = null,
    columns: Int = 4, flipX: Boolean = false,
    scaleX: Float = 1f, scaleY: Float = 1f, rotationDegrees: Float = 0f, flash: Float = 0f,
) {
    if (!height.isFinite() || height <= 0 || !center.x.isFinite() || !center.y.isFinite()) return
    val count = columns.coerceIn(1, 32)
    val col = ((frame % count) + count) % count
    val safeRow = row.coerceIn(0, 3)
    // Use both division endpoints: generated atlas sizes need not be divisible by four.
    val left = col * atlas.width / count
    val top = safeRow * atlas.height / 4
    val width = (col + 1) * atlas.width / count - left
    val sourceHeight = (safeRow + 1) * atlas.height / 4 - top
    val drawHeight = height.toInt().coerceIn(1, 4096)
    val drawWidth = (height * width / sourceHeight).toInt().coerceIn(1, 4096)
    if (width <= 0 || sourceHeight <= 0) return
    val opacity = if (alpha.isFinite()) alpha.coerceIn(0f, 1f) else 1f
    val contactFlash = if (flash.isFinite()) flash.coerceIn(0f, 1f) else 0f
    val sx = if (scaleX.isFinite()) scaleX.coerceIn(.05f, 2f) else 1f
    val sy = if (scaleY.isFinite()) scaleY.coerceIn(.05f, 2f) else 1f
    val angle = if (rotationDegrees.isFinite()) rotationDegrees.coerceIn(-180f, 180f) else 0f
    // Foot pivot keeps the ground contact stable during anticipation, recoil and mirroring.
    val feet = Offset(center.x, center.y + drawHeight * .42f)
    val destination = IntOffset((center.x - drawWidth / 2f).toInt(), (center.y - drawHeight / 2f).toInt())
    withTransform({
        // Screen-space lean must keep its sign when a right-facing sheet is mirrored.
        rotate(angle, pivot = feet)
        scale(if (flipX) -sx else sx, sy, pivot = feet)
    }) {
        drawImage(
            image = atlas,
            srcOffset = IntOffset(left, top), srcSize = IntSize(width, sourceHeight),
            dstOffset = destination, dstSize = IntSize(drawWidth, drawHeight),
            alpha = opacity, colorFilter = filter, filterQuality = FilterQuality.Medium,
        )
        if (contactFlash > 0f) drawImage(
            image = atlas,
            srcOffset = IntOffset(left, top), srcSize = IntSize(width, sourceHeight),
            dstOffset = destination, dstSize = IntSize(drawWidth, drawHeight),
            alpha = opacity * contactFlash,
            colorFilter = ContactFlashFilter,
            filterQuality = FilterQuality.Medium,
        )
    }
}

fun DrawScope.drawMoonHero(
    atlas: ImageBitmap, center: Offset, height: Float, direction: Int = 0,
    frame: Int = 0, echo: Boolean = false, alpha: Float = 1f,
    columns: Int = 4, flipX: Boolean = false,
    scaleX: Float = 1f, scaleY: Float = 1f, rotationDegrees: Float = 0f, flash: Float = 0f,
) {
    drawMoonCell(atlas, center, height, direction, frame, alpha, if (echo) EchoFilter else null,
        columns, flipX, scaleX, scaleY, rotationDegrees, flash)
}

fun DrawScope.drawMoonEnemy(
    atlas: ImageBitmap, center: Offset, height: Float, kind: Int,
    frame: Int = 0, alpha: Float = 1f,
    columns: Int = 4, flipX: Boolean = false,
    scaleX: Float = 1f, scaleY: Float = 1f, rotationDegrees: Float = 0f, flash: Float = 0f,
) {
    drawMoonCell(atlas, center, height, kind, frame, alpha, columns = columns,
        flipX = flipX, scaleX = scaleX, scaleY = scaleY, rotationDegrees = rotationDegrees, flash = flash)
}

@Composable
fun MoonFoxArt(modifier: Modifier = Modifier, echo: Boolean = false, animated: Boolean = true) {
    val portrait = rememberMoonAtlas(R.drawable.moon_hero_portrait)
    val transition = rememberInfiniteTransition(label = "spiritBreath")
    val breath by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2100), RepeatMode.Reverse), label = "breath",
    )
    Canvas(modifier.semantics { contentDescription = if (echo) "Прежний герой — эхо лиса" else "Лис-дух PawHero" }) {
        val diameter = min(size.width, size.height)
        val movement = if (animated) breath else .5f
        val center = Offset(size.width / 2f, size.height / 2f - movement * diameter * .012f)
        drawOval(Color(0xFF070B16).copy(alpha = .32f),
            topLeft = Offset(center.x - diameter * .27f, center.y + diameter * .32f),
            size = Size(diameter * .54f, diameter * .07f))
        val side = diameter.toInt().coerceAtLeast(1)
        drawImage(portrait,
            dstOffset = IntOffset((center.x - side / 2f).toInt(), (center.y - side / 2f).toInt()),
            dstSize = IntSize(side, side), colorFilter = if (echo) EchoFilter else null,
            filterQuality = FilterQuality.Medium)

    }
}

/** Rows: melee, spell, hit recovery, defeat. The event owner selects and holds the final frame. */
fun DrawScope.drawMoonHeroAction(
    atlas: ImageBitmap, center: Offset, height: Float, action: Int,
    frame: Int = 0, echo: Boolean = false, alpha: Float = 1f,
    columns: Int = 4, flipX: Boolean = false,
    scaleX: Float = 1f, scaleY: Float = 1f, rotationDegrees: Float = 0f, flash: Float = 0f,
) {
    drawMoonCell(atlas, center, height, action, frame, alpha, if (echo) EchoFilter else null,
        columns, flipX, scaleX, scaleY, rotationDegrees, flash)
}
