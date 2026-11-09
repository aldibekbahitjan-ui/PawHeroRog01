package com.example.activitypet.phone

import android.content.res.Resources
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.min

private val WorkshopIconCells = listOf(
    "iron_sword", "warden_breaker", "scout_armor", "guardian_plate", "ember_staff", "lunar_wand",
    "astral_robe", "frostweave_mantle", "moonstep_potion", "bloodroot_tonic", "frostguard_elixir", "hunters_brew",
    "focus_potion", "wood", "slime", "stone", "ironScrap", "runeDust",
    "spiritShard", "toxicSpores", "graveBone", "wardenSeal", "swampHeart", "lichSigil",
).withIndex().associate { it.value to it.index }

/** All inventory cells share one decoded nodpi bitmap, including across building screens. */
private object WorkshopAtlasCache {
    private var bitmap: ImageBitmap? = null
    @Synchronized fun load(resources: Resources): ImageBitmap = bitmap
        ?: ImageBitmap.imageResource(resources, R.drawable.moon_workshop_items).also { bitmap = it }
}

@Composable
fun WorkshopItemIcon(id: String, modifier: Modifier = Modifier) {
    val resources = LocalContext.current.resources
    val atlas = remember(resources) { WorkshopAtlasCache.load(resources) }
    val index = WorkshopIconCells[id]
    // Names and quantities are spoken by the containing inventory card.
    Canvas(modifier) {
        val side = min(size.width, size.height)
        if (side <= 0f) return@Canvas
        if (index != null) {
            val left = index % 6 * atlas.width / 6
            val top = index / 6 * atlas.height / 4
            val right = (index % 6 + 1) * atlas.width / 6
            val bottom = (index / 6 + 1) * atlas.height / 4
            drawImage(atlas, srcOffset = IntOffset(left, top), srcSize = IntSize(right - left, bottom - top),
                dstOffset = IntOffset(((size.width - side) / 2f).toInt(), ((size.height - side) / 2f).toInt()),
                dstSize = IntSize(side.toInt().coerceAtLeast(1), side.toInt().coerceAtLeast(1)),
                filterQuality = FilterQuality.Medium)
        } else {
            val color = when {
                id.startsWith("blood") -> Color(0xFFDF8494)
                id.startsWith("frost") -> Color(0xFF8CD1DB)
                else -> Color(0xFFBEA1E8)
            }
            val center = Offset(size.width / 2f, size.height / 2f)
            if (id.endsWith("Seeds") || (id == "moon" || id == "blood" || id == "frost")) {
                drawOval(color, center - Offset(side * .16f, side * .23f), Size(side * .32f, side * .46f))
                drawLine(Color(0xFFE8D9B9), center + Offset(0f, side * .12f), center - Offset(0f, side * .12f), side * .025f)
            } else {
                drawLine(color, center + Offset(0f, side * .30f), center - Offset(0f, side * .18f), side * .045f)
                drawOval(color, center - Offset(side * .31f, side * .20f), Size(side * .30f, side * .23f))
                drawOval(color.copy(alpha = .8f), center + Offset(0f, -side * .08f), Size(side * .30f, side * .23f))
            }
        }
    }
}
