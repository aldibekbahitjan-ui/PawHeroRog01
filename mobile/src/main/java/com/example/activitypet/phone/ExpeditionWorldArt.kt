package com.example.activitypet.phone

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.activitypet.engine.ExpeditionLayout
import com.example.activitypet.engine.ExpeditionLevel
import com.example.activitypet.engine.ExpeditionMechanic
import com.example.activitypet.engine.ExpeditionPoint
import com.example.activitypet.engine.ExpeditionZoneKind
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** Production atlas contract: docs/art-direction/assets-0.15.json. All art has independent alpha. */
internal data class ExpeditionWorldArt(
    val enemies: ImageBitmap,
    val props: ImageBitmap,
    val ground: ImageBitmap,
) {
    // The last layout is immutable. Paths are compiled once rather than allocated every frame.
    private var cachedLayout: ExpeditionLayout? = null
    private var cachedGeometry: ExpeditionArtGeometry? = null

    internal fun geometry(layout: ExpeditionLayout): ExpeditionArtGeometry {
        if (cachedLayout === layout) return checkNotNull(cachedGeometry)
        return ExpeditionArtGeometry(
            layout.paths.map(::expeditionPath), expeditionPath(layout.river),
        ).also { cachedLayout = layout; cachedGeometry = it }
    }
}

internal data class ExpeditionArtGeometry(val paths: List<Path>, val river: Path)

private object ExpeditionWorldArtCache {
    private var art: ExpeditionWorldArt? = null
    @Synchronized fun load(resources: Resources): ExpeditionWorldArt = art ?: ExpeditionWorldArt(
        ImageBitmap.imageResource(resources, R.drawable.ph_exp_enemies_015),
        ImageBitmap.imageResource(resources, R.drawable.ph_exp_props_015),
        ImageBitmap.imageResource(resources, R.drawable.ph_exp_ground_015),
    ).also { art = it }
}

@Composable
internal fun rememberExpeditionWorldArt(): ExpeditionWorldArt {
    val resources = LocalContext.current.resources
    return remember(resources) { ExpeditionWorldArtCache.load(resources) }
}

private val ExpeditionEnemyRows = listOf("MOSS_IMP", "MUSHROOM", "GARGOYLE", "SLIME", "HEXER", "GOBLIN")
private val ExpeditionPropCells = listOf(
    "TREE", "PINE", "ROCK", "BUSH", "CAVE", "ROOT_DEN", "CRYPT", "PORTAL",
    "BOSS_GATE", "CHEST", "CRYSTAL", "ORE", "BRIDGE", "CART", "HEALING_SHRINE", "MUSHROOMS",
)
private val ExpeditionArtFlash = ColorFilter.tint(Color(0xFFFFEED1), BlendMode.SrcAtop)
private val ExpeditionStone = Color(0xFF666178)
private val ExpeditionGold = Color(0xFFE9B465)
private val ExpeditionCyan = Color(0xFF81E0D2)

private fun expeditionPath(points: List<ExpeditionPoint>): Path = Path().apply {
    if (points.isNotEmpty()) {
        moveTo(points.first().x, points.first().y)
        for (index in 1 until points.size) lineTo(points[index].x, points[index].y)
    }
}

/** Sprite feet are packed at 88% of the cell. Match the established actor-center convention. */
internal fun DrawScope.drawExpeditionEnemyArt(
    art: ExpeditionWorldArt, family: String, center: Offset, height: Float, frame: Int,
    flipX: Boolean = false, flash: Float = 0f, alpha: Float = 1f,
) {
    val row = ExpeditionEnemyRows.indexOf(family)
    if (row < 0 || !height.isFinite() || height <= 0f || !center.isFinite()) return
    val extent = height.coerceIn(1f, 4096f)
    val rect = Rect(center.x - extent / 2f, center.y - extent / 2f,
        center.x + extent / 2f, center.y + extent / 2f)
    val foot = center + Offset(0f, extent * .38f)
    withTransform({ scale(if (flipX) -1f else 1f, 1f, foot) }) {
        drawExpeditionCell(art.enemies, frame.coerceIn(0, 3), row, 4, 6, rect, alpha)
        if (flash.isFinite() && flash > .01f) {
            drawExpeditionCell(art.enemies, frame.coerceIn(0, 3), row, 4, 6, rect,
                safeAlpha(alpha) * flash.coerceIn(0f, 1f), ExpeditionArtFlash)
        }
    }
}

/** foot is a screen-space ground anchor; transparent padding is part of the atlas contract. */
internal fun DrawScope.drawExpeditionPropArt(
    art: ExpeditionWorldArt, kind: String, foot: Offset, width: Float, alpha: Float = 1f,
) {
    val cell = ExpeditionPropCells.indexOf(kind)
    if (cell < 0 || !width.isFinite() || width <= 0f || !foot.isFinite()) return
    val extent = width.coerceIn(1f, 4096f)
    val rect = Rect(foot.x - extent / 2f, foot.y - extent * .88f,
        foot.x + extent / 2f, foot.y + extent * .12f)
    if (!rect.overlaps(Rect(-12f, -12f, size.width + 12f, size.height + 12f))) return
    drawExpeditionCell(art.props, cell % 4, cell / 4, 4, 4, rect, alpha)
}

private fun Offset.isFinite(): Boolean = x.isFinite() && y.isFinite()
private fun safeAlpha(alpha: Float): Float = if (alpha.isFinite()) alpha.coerceIn(0f, 1f) else 1f

private fun DrawScope.drawExpeditionCell(
    atlas: ImageBitmap, column: Int, row: Int, columns: Int, rows: Int,
    rect: Rect, alpha: Float = 1f, filter: ColorFilter? = null,
) {
    val left = column * atlas.width / columns
    val top = row * atlas.height / rows
    val right = (column + 1) * atlas.width / columns
    val bottom = (row + 1) * atlas.height / rows
    if (right <= left || bottom <= top || rect.width <= 0f || rect.height <= 0f) return
    drawImage(atlas, IntOffset(left, top), IntSize(right - left, bottom - top),
        IntOffset(rect.left.roundToInt(), rect.top.roundToInt()),
        IntSize(rect.width.roundToInt().coerceIn(1, 4096), rect.height.roundToInt().coerceIn(1, 4096)),
        alpha = safeAlpha(alpha), colorFilter = filter, filterQuality = FilterQuality.Medium)
}

private fun expeditionGroundCell(level: ExpeditionLevel, room: Boolean = false): Int = when {
    ExpeditionMechanic.FROST in level.mechanics -> 3
    room || ExpeditionMechanic.TRAPS in level.mechanics || ExpeditionMechanic.TOWER in level.mechanics -> 2
    ExpeditionMechanic.POISON in level.mechanics || level.biomeId == "DEAD_LAKE" -> 1
    else -> 0
}

private fun DrawScope.drawExpeditionTiles(
    art: ExpeditionWorldArt, cell: Int, camera: Offset, bounds: Rect,
) {
    val origin = Offset(size.width / 2f, size.height / 2f) - camera
    val visible = Rect(-origin.x, -origin.y, size.width - origin.x, size.height - origin.y)
    val tileSize = 256f
    val startX = floor(max(visible.left, bounds.left) / tileSize).toInt()
    val endX = ceil(min(visible.right, bounds.right) / tileSize).toInt()
    val startY = floor(max(visible.top, bounds.top) / tileSize).toInt()
    val endY = ceil(min(visible.bottom, bounds.bottom) / tileSize).toInt()
    if (startX > endX || startY > endY) return
    clipRect(bounds.left + origin.x, bounds.top + origin.y, bounds.right + origin.x, bounds.bottom + origin.y) {
        for (y in startY..endY) for (x in startX..endX) {
            val left = x * tileSize + origin.x
            val top = y * tileSize + origin.y
            // One-pixel overlap prevents texture seams from camera fractional rounding.
            drawExpeditionCell(art.ground, cell % 2, cell / 2, 2, 2,
                Rect(left, top, left + tileSize + 1f, top + tileSize + 1f))
        }
    }
}

/** Roads, river and bridges share exactly the immutable layout used by collisions and navigation. */
internal fun DrawScope.drawExpeditionGround(
    art: ExpeditionWorldArt, level: ExpeditionLevel, layout: ExpeditionLayout, camera: Offset,
) {
    if (!camera.isFinite()) return
    drawRect(Color(0xFF111725))
    drawExpeditionTiles(art, expeditionGroundCell(level), camera,
        Rect(0f, 0f, layout.worldWidth, layout.worldHeight))
    drawRect(Color(0xFF14152B).copy(alpha = .33f))
    val origin = Offset(size.width / 2f, size.height / 2f) - camera
    val geometry = art.geometry(layout)
    withTransform({ translate(origin.x, origin.y) }) {
        for (path in geometry.paths) {
            drawPath(path, Color(0xFF282A3B), style = Stroke(196f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(path, ExpeditionStone.copy(alpha = .6f),
                style = Stroke(170f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(path, Color(0xFF8A7A91).copy(alpha = .16f),
                style = Stroke(133f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        if (layout.river.isNotEmpty()) {
            drawPath(geometry.river, Color(0xFF172A31), style = Stroke(153f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(geometry.river, Color(0xFF28494E), style = Stroke(127f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(geometry.river, Color(0xFF294B6A), style = Stroke(99f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(geometry.river, Color(0xFF6D9BAB).copy(alpha = .25f),
                style = Stroke(16f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        val boss = layout.bossCenter
        drawOval(Color(0xFF22243A), Offset(boss.x - 440f, boss.y - 290f), Size(880f, 580f))
        drawOval(ExpeditionStone.copy(alpha = .45f), Offset(boss.x - 416f, boss.y - 270f), Size(832f, 540f),
            style = Stroke(12f))
        drawCircle(ExpeditionGold.copy(alpha = .13f), 162f, Offset(boss.x, boss.y), style = Stroke(7f))
        drawCircle(ExpeditionGold.copy(alpha = .12f), 184f, Offset(boss.x, boss.y), style = Stroke(2f))
    }
    for (bridge in layout.bridges) {
        drawExpeditionPropArt(art, "BRIDGE", Offset(bridge.x, bridge.y + 72f) + origin, 330f)
    }
    // Low, walkable vegetation uses only ground detail; solid scenery is exclusively layout.occluders.
    val startX = floor((camera.x - size.width / 2f) / 280f).toInt().coerceAtLeast(0)
    val endX = ceil((camera.x + size.width / 2f) / 280f).toInt().coerceAtMost(12)
    val startY = floor((camera.y - size.height / 2f) / 280f).toInt().coerceAtLeast(0)
    val endY = ceil((camera.y + size.height / 2f) / 280f).toInt().coerceAtMost(17)
    for (gy in startY..endY) for (gx in startX..endX) {
        val hash = gx * 7349 + gy * 3253 + level.id * 71
        if (Math.floorMod(hash, 4) != 0) continue
        val point = Offset(gx * 280f + 85f, gy * 280f + 135f)
        val onRoad = layout.paths.any { path -> com.example.activitypet.engine.ExpeditionLayouts.distanceToPath(
            ExpeditionPoint(point.x, point.y), path) < 125f }
        if (onRoad || com.example.activitypet.engine.ExpeditionLayouts.distanceToPath(
                ExpeditionPoint(point.x, point.y), layout.river) < 115f) continue
        drawExpeditionPropArt(art, "MUSHROOMS", point + origin, 50f, .52f)
    }
}

/** Discoverable doorways are intentionally absent until explored. Pickups belong to the session. */
internal fun DrawScope.drawExpeditionScenery(
    art: ExpeditionWorldArt, level: ExpeditionLevel, layout: ExpeditionLayout, camera: Offset,
    discovered: Set<Int>, cleared: Set<Int>, bossGateOpen: Boolean, returnPortalOpen: Boolean,
    elapsed: Float,
) {
    if (!camera.isFinite()) return
    val origin = Offset(size.width / 2f, size.height / 2f) - camera
    val seconds = if (elapsed.isFinite()) elapsed else 0f
    for (obstacle in layout.occluders) {
        if (obstacle.kind == "WATER") continue
        val width = if (obstacle.kind == "TREE") max(obstacle.radiusX * 4.1f, obstacle.radiusY * 3.3f)
            else max(obstacle.radiusX * 2.65f, obstacle.radiusY * 2.8f)
        val point = Offset(obstacle.x, obstacle.y) + origin
        if (point.x < -width || point.x > size.width + width || point.y < -width || point.y > size.height + width) continue
        drawOval(Color(0xFF0B1420).copy(alpha = .35f),
            point - Offset(obstacle.radiusX * 1.18f, obstacle.radiusY * .8f),
            Size(obstacle.radiusX * 2.36f, obstacle.radiusY * 1.6f))
        val treeKind = if (ExpeditionMechanic.FROST in level.mechanics || Math.floorMod(obstacle.id.hashCode(), 3) == 0) "PINE" else "TREE"
        drawExpeditionPropArt(art, if (obstacle.kind == "TREE") treeKind else "ROCK", point, width)
    }
    // Session uses a continuous rock boundary at y=610 until the guardian dies.
    // The visible bases follow those exact collision anchors; the central arch
    // remains a proximity interaction rather than an invisible wall in a road.
    if (!returnPortalOpen) {
        var x = 20f
        while (x < layout.worldWidth) {
            val foot = Offset(x, 610f) + origin
            if (foot.x in -175f..(size.width + 175f) && foot.y in -60f..(size.height + 175f)) {
                drawOval(Color(0xFF0B1420).copy(alpha = .4f),
                    foot - Offset(60f, 34f), Size(120f, 68f))
                drawExpeditionPropArt(art, "ROCK", foot, 175f)
            }
            x += 90f
        }
    }
    for (zone in layout.zones) {
        if (zone.id !in discovered) continue
        val foot = Offset(zone.entry.x, zone.entry.y + 28f) + origin
        val kind = when (zone.kind) {
            ExpeditionZoneKind.CAVE -> "CAVE"
            ExpeditionZoneKind.ROOT_DEN -> "ROOT_DEN"
            ExpeditionZoneKind.PORTAL -> "PORTAL"
            ExpeditionZoneKind.CRYPT, ExpeditionZoneKind.TOWER -> "CRYPT"
        }
        if (foot.x < -210f || foot.x > size.width + 210f || foot.y < -60f || foot.y > size.height + 240f) continue
        val clearedZone = zone.id in cleared
        drawOval((if (clearedZone) ExpeditionCyan else ExpeditionGold).copy(alpha = .08f),
            foot - Offset(99f, 44f), Size(198f, 82f))
        drawExpeditionPropArt(art, kind, foot, if (zone.kind == ExpeditionZoneKind.TOWER) 242f else 216f)
        if (clearedZone) {
            drawCircle(ExpeditionCyan.copy(alpha = .85f), 9f, foot + Offset(0f, -105f))
            drawCircle(ExpeditionCyan.copy(alpha = .22f), 15f, foot + Offset(0f, -105f), style = Stroke(2f))
        }
    }
    val gate = Offset(layout.bossEntrance.x, layout.bossEntrance.y + 35f) + origin
    if (bossGateOpen) {
        drawCircle(ExpeditionGold.copy(alpha = .1f), 105f, gate - Offset(0f, 55f))
        drawExpeditionPropArt(art, "PORTAL", gate, 286f)
    } else drawExpeditionPropArt(art, "BOSS_GATE", gate, 296f)
    if (returnPortalOpen) {
        val portal = Offset(layout.returnPortal.x, layout.returnPortal.y + 32f) + origin
        drawCircle(ExpeditionCyan.copy(alpha = .07f + .025f * sin(seconds * 2f)), 125f, portal - Offset(0f, 65f))
        drawExpeditionPropArt(art, "PORTAL", portal, 250f)
    }
    // Sparse drifting motes are an atmosphere layer with no collision or gameplay significance.
    for (i in 0 until 12) {
        val wx = Math.floorMod(i * 941 + level.id * 131, 3480).toFloat() + 60f
        val wy = Math.floorMod(i * 1153 + level.id * 217, 4660).toFloat() + 70f
        val point = Offset(wx + sin(seconds * .45f + i) * 20f,
            wy + cos(seconds * .32f + i * 2f) * 14f) + origin
        if (point.x !in -8f..(size.width + 8f) || point.y !in -8f..(size.height + 8f)) continue
        drawCircle(ExpeditionGold.copy(alpha = .08f), 9f, point)
        drawCircle(ExpeditionGold.copy(alpha = .45f + .2f * sin(seconds + i)), 2f, point)
    }
}

/** Interiors retain the same world center as room collision and actor arrival coordinates. */
internal fun DrawScope.drawExpeditionRoom(
    art: ExpeditionWorldArt, level: ExpeditionLevel, roomWidth: Float, roomHeight: Float, camera: Offset,
    blockedArea: Float = roomWidth * roomHeight * .18f,
) {
    if (!camera.isFinite() || !roomWidth.isFinite() || !roomHeight.isFinite() || roomWidth <= 0f || roomHeight <= 0f) return
    val origin = Offset(size.width / 2f, size.height / 2f) - camera
    val bounds = Rect(1800f - roomWidth / 2f, 2400f - roomHeight / 2f,
        1800f + roomWidth / 2f, 2400f + roomHeight / 2f)
    drawRect(Color(0xFF0B101C))
    drawExpeditionTiles(art, expeditionGroundCell(level, room = true), camera, bounds)
    drawRect(Color(0xFF111329).copy(alpha = .23f),
        Offset(bounds.left, bounds.top) + origin, Size(bounds.width, bounds.height))
    withTransform({ translate(origin.x, origin.y) }) {
        drawRect(Color(0xFF242537), Offset(bounds.left, bounds.top), Size(bounds.width, bounds.height), style = Stroke(42f))
        drawRect(Color(0xFF646078), Offset(bounds.left + 16f, bounds.top + 16f),
            Size(bounds.width - 32f, bounds.height - 32f), style = Stroke(7f))
        drawRect(ExpeditionGold.copy(alpha = .12f), Offset(bounds.left + 51f, bounds.top + 51f),
            Size(max(1f, bounds.width - 102f), max(1f, bounds.height - 102f)), style = Stroke(2f))
        drawCircle(ExpeditionStone.copy(alpha = .2f), min(roomWidth, roomHeight) * .23f,
            Offset(1800f, 2400f), style = Stroke(4f))
    }
    drawExpeditionPropArt(art, "CRYPT", Offset(1800f, bounds.top + 110f) + origin, 178f)
    if (blockedArea > 0f) {
        for (point in listOf(Offset(1800f - roomWidth * .27f, 2345f),
            Offset(1800f + roomWidth * .27f, 2455f))) {
            val foot = point + origin
            drawOval(Color(0xFF0B1420).copy(alpha = .4f),
                foot - Offset(50f, 36f), Size(100f, 72f))
            drawExpeditionPropArt(art, "ROCK", foot, 146f)
        }
    }
    // Small ornamental sconces sit against the walls, outside the walkable floor.
    for (x in listOf(bounds.left + 28f, bounds.right - 28f)) {
        for (y in listOf(bounds.top + 125f, bounds.bottom - 125f)) {
            val p = Offset(x, y) + origin
            drawCircle(ExpeditionGold.copy(alpha = .08f), 48f, p)
            drawCircle(ExpeditionGold.copy(alpha = .65f), 5f, p)
        }
    }
}
