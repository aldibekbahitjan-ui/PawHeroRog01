package com.example.activitypet.phone

import android.content.res.Resources
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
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
import com.example.activitypet.engine.AppLanguage
import kotlin.math.min
import kotlin.math.roundToInt

/** Atlas order is part of the asset contract in docs/art-direction/assets-0.14.json. */
internal val SurvivorBossArtIds = listOf(
    "BANSHI", "GRAVE_WARDEN", "SWAMP_MATRIARCH", "RAT_LORD", "RUNE_LICH", "MOONFANG_HUNTER",
)

private val SurvivorPropArtIds = listOf(
    "CRYPT", "RUINS", "STAKE", "DEAD_TREE_LANTERN", "DEATH_STATUE", "ANGEL_STATUE",
    "DEAD_LAKE_1", "DEAD_LAKE_2", "DEAD_LAKE_3", "CRYSTAL_CLUSTER", "HERB_PATCH", "SUPPLY_CRATE",
)

internal data class SurvivorWorldArt(val bosses: ImageBitmap, val props: ImageBitmap)

/** One decoded copy for the arena and all six roster portraits; no per-frame decoding. */
private object SurvivorWorldArtCache {
    private var art: SurvivorWorldArt? = null
    @Synchronized fun load(resources: Resources): SurvivorWorldArt = art ?: SurvivorWorldArt(
        ImageBitmap.imageResource(resources, R.drawable.survivor_bosses_014),
        ImageBitmap.imageResource(resources, R.drawable.survivor_props_014),
    ).also { art = it }
}

@Composable
internal fun rememberSurvivorWorldArt(): SurvivorWorldArt {
    val resources = LocalContext.current.resources
    return remember(resources) { SurvivorWorldArtCache.load(resources) }
}

internal fun survivorBossTitle(id: String, ru: Boolean = true): String = when (id) {
    "BANSHI" -> if (ru) "Банши — хранительница душ" else "Banshee, Soul Keeper"
    "GRAVE_WARDEN" -> if (ru) "Могильный страж" else "Grave Warden"
    "SWAMP_MATRIARCH" -> if (ru) "Болотная матриархиня" else "Swamp Matriarch"
    "RAT_LORD" -> if (ru) "Крысиный король" else "Rat King"
    "RUNE_LICH" -> if (ru) "Рунический лич" else "Rune Lich"
    "MOONFANG_HUNTER" -> if (ru) "Лунный охотник" else "Moonfang Hunter"
    else -> if (ru) "Страж портала" else "Portal Guardian"
}

internal fun survivorBossHint(id: String, ru: Boolean = true): String = when (id) {
    "BANSHI" -> if (ru) "Расходящиеся волны и крик. Следи за дугами на земле." else "Expanding waves and a soul wail. Watch the ground arcs."
    "GRAVE_WARDEN" -> if (ru) "Тяжёлый молот, цепи и рывок. Выходи из отмеченной линии." else "A heavy hammer, chains and a charge. Leave the marked line."
    "SWAMP_MATRIARCH" -> if (ru) "Ядовитые лужи и корни. Сохраняй свободный путь для отхода." else "Poison pools and roots. Keep an escape route open."
    "RAT_LORD" -> if (ru) "Стая и токсичные кольца. Ищи проход между опасными зонами." else "A swarm and toxic rings. Find the gap between danger zones."
    "RUNE_LICH" -> if (ru) "Рунные взрывы и телепортация. Следи за новыми метками." else "Rune blasts and teleportation. Watch for fresh marks."
    "MOONFANG_HUNTER" -> if (ru) "Прыжок и рассекающий выстрел. Двигайся поперёк прицела." else "A leap and a cutting shot. Move across the aiming line."
    else -> if (ru) "Коралловая разметка предупреждает об атаке." else "Coral markings warn of an incoming attack."
}

private val SurvivorArtFlash = ColorFilter.tint(Color(0xFFFFF3DB), BlendMode.SrcAtop)

internal fun DrawScope.drawSurvivorBossArt(
    art: SurvivorWorldArt, bossId: String, center: Offset, height: Float, frame: Int,
    flipX: Boolean = false, scaleX: Float = 1f, scaleY: Float = 1f,
    rotationDegrees: Float = 0f, flash: Float = 0f, alpha: Float = 1f,
) {
    val row = SurvivorBossArtIds.indexOf(bossId)
    if (row < 0 || !height.isFinite() || height <= 0f || !center.x.isFinite() || !center.y.isFinite()) return
    val atlas = art.bosses
    val column = frame.coerceIn(0, 3)
    val left = column * atlas.width / 4
    val right = (column + 1) * atlas.width / 4
    val top = row * atlas.height / 6
    val bottom = (row + 1) * atlas.height / 6
    val src = IntSize(right - left, bottom - top)
    if (src.width <= 0 || src.height <= 0) return
    val h = height.roundToInt().coerceIn(1, 4096)
    val w = (height * src.width / src.height).roundToInt().coerceIn(1, 4096)
    val feet = center + Offset(0f, height * .42f)
    val sx = if (scaleX.isFinite()) scaleX.coerceIn(.05f, 2f) else 1f
    val sy = if (scaleY.isFinite()) scaleY.coerceIn(.05f, 2f) else 1f
    val rotation = if (rotationDegrees.isFinite()) rotationDegrees.coerceIn(-180f, 180f) else 0f
    val opacity = if (alpha.isFinite()) alpha.coerceIn(0f, 1f) else 1f
    val highlight = if (flash.isFinite()) flash.coerceIn(0f, 1f) else 0f
    val destination = IntOffset((center.x - w / 2f).roundToInt(), (center.y - h / 2f).roundToInt())
    withTransform({ rotate(rotation, feet); scale(if (flipX) -sx else sx, sy, feet) }) {
        drawImage(atlas, IntOffset(left, top), src, destination, IntSize(w, h),
            alpha = opacity, filterQuality = FilterQuality.Medium)
        if (highlight > .01f) drawImage(atlas, IntOffset(left, top), src, destination, IntSize(w, h),
            alpha = opacity * highlight, colorFilter = SurvivorArtFlash, filterQuality = FilterQuality.Medium)
    }
}

/** Visual rectangle is supplied by the arena's shared drawing/footprint rules. */
internal fun DrawScope.drawSurvivorPropArt(
    art: SurvivorWorldArt, kind: String, rect: Rect, alpha: Float = 1f,
) {
    val index = SurvivorPropArtIds.indexOf(kind)
    if (index < 0 || !rect.width.isFinite() || !rect.height.isFinite() ||
        !rect.left.isFinite() || !rect.top.isFinite() || rect.width <= 0f || rect.height <= 0f) return
    val atlas = art.props
    val col = index % 4
    val row = index / 4
    val left = col * atlas.width / 4
    val top = row * atlas.height / 3
    val right = (col + 1) * atlas.width / 4
    val bottom = (row + 1) * atlas.height / 3
    drawImage(atlas, IntOffset(left, top), IntSize(right - left, bottom - top),
        IntOffset(rect.left.roundToInt(), rect.top.roundToInt()),
        IntSize(rect.width.roundToInt().coerceIn(1, 4096), rect.height.roundToInt().coerceIn(1, 4096)),
        alpha = if (alpha.isFinite()) alpha.coerceIn(0f, 1f) else 1f, filterQuality = FilterQuality.Medium)
}

@Composable
internal fun SurvivorBossPortrait(bossId: String, modifier: Modifier = Modifier) {
    val art = rememberSurvivorWorldArt()
    val ru = LocalAppLanguage.current == AppLanguage.RU
    Canvas(modifier.semantics { contentDescription = survivorBossTitle(bossId, ru) }) {
        val h = min(size.width, size.height)
        drawSurvivorBossArt(art, bossId, Offset(size.width / 2f, size.height / 2f), h, 0)
    }
}
