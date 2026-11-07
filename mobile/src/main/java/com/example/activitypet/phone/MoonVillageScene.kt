package com.example.activitypet.phone

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.Text as MaterialText
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.activitypet.engine.AppLanguage
import com.example.activitypet.engine.VillageNavigation
import com.example.activitypet.engine.VillageObstacle
import com.example.activitypet.engine.VillagePoint
import kotlinx.coroutines.isActive
import kotlin.math.*

internal data class MoonVillageDestination(
    val id: String,
    val title: String,
    val status: String,
    val onEnter: () -> Unit,
)

/** Lets pinned navigation interrupt a walk before it opens another Compose overlay. */
internal class MoonVillageWalkController {
    var cancelWalking: (() -> Unit)? = null

    fun cancel() {
        cancelWalking?.invoke()
    }
}

private data class VillagePlace(
    val id: String, val tile: Int, val x: Float, val foot: Float,
    val height: Float = 280f,
) {
    val entrance get() = when (id) {
        "gate" -> VillagePoint(500f, 1205f)
        "druid" -> VillagePoint(500f, 235f)
        else -> VillagePoint(x, foot + 55f)
    }
    val obstacle get() = VillageObstacle(x - 103f, foot - 85f, x + 103f, foot - 8f)
}

private val VillagePlaces = listOf(
    VillagePlace("guild", 4, 170f, 360f), VillagePlace("recruit", 5, 830f, 360f),
    VillagePlace("forge", 0, 170f, 610f), VillagePlace("alchemy", 1, 830f, 610f),
    VillagePlace("storage", 2, 170f, 860f), VillagePlace("enchanter", 3, 830f, 860f),
    VillagePlace("hunter", 6, 170f, 1110f), VillagePlace("garden", 7, 830f, 1110f),
    VillagePlace("druid", 8, 500f, 180f, 215f), VillagePlace("gate", 9, 500f, 1320f, 265f),
)
private val VillageFootprints = VillagePlaces.map { it.obstacle }
private val VillagePlacesByDepth = VillagePlaces.sortedBy { it.foot }
private val VillagePlacesHitOrder = VillagePlacesByDepth.asReversed()
private val VillageInk = Color(0xFFE8E3D4)
private val VillageAmber = Color(0xFFE7A05A)
private val VillagePanel = Color(0xFF1C2035)

/** Reused foot contacts: no bitmap or particle-list creation in the frame loop. */
private class VillageFootContacts {
    val x = FloatArray(10)
    val y = FloatArray(10)
    val born = FloatArray(10) { -10f }
    val side = IntArray(10)
    private var next = 0

    fun land(footX: Float, footY: Float, headingX: Float, headingY: Float, time: Float, foot: Int) {
        val offset = if (foot == 0) -8f else 8f
        x[next] = footX - headingY * offset - headingX * 6f
        y[next] = footY + headingX * offset - headingY * 6f
        born[next] = time
        side[next] = foot
        next = (next + 1) % x.size
    }
}

/** Movement recomposition must not repeat the legacy phrase/regex translation pass. */
@Composable
private fun VillageText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    val language = LocalAppLanguage.current
    val translated = remember(language, text) { uiTranslate(language, text) }
    MaterialText(translated, modifier, color = color, fontSize = fontSize,
        fontWeight = fontWeight, maxLines = maxLines, overflow = overflow)
}

/** A live courtyard: world-space navigation, independent depth-sorted props and arrival actions. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
internal fun LivingMoonVillage(
    destinations: List<MoonVillageDestination>,
    walkController: MoonVillageWalkController,
) {
    val ru = LocalAppLanguage.current == AppLanguage.RU
    val ground = rememberMoonAtlas(R.drawable.moon_village_ground)
    val buildings = rememberMoonAtlas(R.drawable.moon_village_buildings)
    val fox = rememberMoonAtlas(R.drawable.moon_hero_motion)
    val footContacts = remember { VillageFootContacts() }
    val routeInk = remember { Path() }
    val currentDestinations by rememberUpdatedState(destinations)
    var heroX by rememberSaveable { mutableFloatStateOf(500f) }
    var heroY by rememberSaveable { mutableFloatStateOf(1030f) }
    var direction by rememberSaveable { mutableIntStateOf(0) }
    var zoom by rememberSaveable { mutableFloatStateOf(1f) }
    var cameraX by rememberSaveable { mutableFloatStateOf(500f) }
    var cameraY by rememberSaveable { mutableFloatStateOf(900f) }
    var visibleWorldWidth by remember { mutableFloatStateOf(1000f) }
    var visibleWorldHeight by remember { mutableFloatStateOf(800f) }
    var followHero by remember { mutableStateOf(false) }
    var route by remember { mutableStateOf(emptyList<VillagePoint>()) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var pendingId by remember { mutableStateOf<String?>(null) }
    var showDestinations by remember { mutableStateOf(false) }
    var noRoute by remember { mutableStateOf(false) }
    var clock by remember { mutableFloatStateOf(0f) }
    var stride by remember { mutableFloatStateOf(0f) }
    var walkSpeed by remember { mutableFloatStateOf(0f) }
    var visualWalkWeight by remember { mutableFloatStateOf(0f) }
    var visualLean by remember { mutableFloatStateOf(0f) }
    var headingX by remember { mutableFloatStateOf(0f) }
    var headingY by remember { mutableFloatStateOf(1f) }
    var nextFootContact by remember { mutableFloatStateOf(66f) }
    var arrivalAge by remember { mutableFloatStateOf(1f) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var active by remember(lifecycle) { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    val moving = route.isNotEmpty()
    val selected = destinations.firstOrNull { it.id == selectedId }

    fun constrainCamera() {
        val halfW = (visibleWorldWidth / 2f).coerceAtMost(500f)
        val halfH = (visibleWorldHeight / 2f).coerceAtMost(700f)
        cameraX = cameraX.coerceIn(halfW, 1000f - halfW)
        cameraY = cameraY.coerceIn(halfH, 1400f - halfH)
    }

    fun walkTo(point: VillagePoint, destination: String? = null) {
        val wasWalking = route.isNotEmpty()
        val planned = VillageNavigation.route(VillagePoint(heroX, heroY), point, VillageFootprints)
        route = planned
        selectedId = destination
        pendingId = destination.takeIf { planned.isNotEmpty() }
        noRoute = planned.isEmpty()
        if (!wasWalking) {
            stride = 0f
            nextFootContact = 66f
            walkSpeed = 0f
        }
        if (planned.isEmpty()) walkSpeed = 0f
        arrivalAge = 1f
        followHero = planned.isNotEmpty()
    }
    fun visit(destination: MoonVillageDestination) {
        showDestinations = false
        VillagePlaces.firstOrNull { it.id == destination.id }?.let { walkTo(it.entrance, it.id) }
    }

    DisposableEffect(walkController) {
        val cancelWalking: () -> Unit = {
            route = emptyList()
            pendingId = null
            selectedId = null
            noRoute = false
            followHero = false
            if (walkSpeed > 24f) arrivalAge = 0f
            walkSpeed = 0f
        }
        walkController.cancelWalking = cancelWalking
        onDispose {
            if (walkController.cancelWalking === cancelWalking) walkController.cancelWalking = null
        }
    }
    DisposableEffect(lifecycle, walkController) {
        val observer = LifecycleEventObserver { _, _ ->
            active = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
            if (!active) walkController.cancel()
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(active, showDestinations) {
        if (!active || showDestinations) return@LaunchedEffect
        var previous = 0L
        var ambientBudget = 0f
        while (isActive) {
            withFrameNanos { now ->
                val dt = if (previous == 0L) 0f else ((now - previous) / 1_000_000_000f).coerceIn(0f, .05f)
                previous = now
                ambientBudget += dt
                // Idle atmosphere needs thirty frames, while walking keeps display cadence.
                if (route.isEmpty() && ambientBudget < 1f / 30f) return@withFrameNanos
                val visualDt = ambientBudget
                ambientBudget = 0f
                clock += visualDt
                if (arrivalAge < .28f) arrivalAge += visualDt
                val weightGoal = (walkSpeed / 240f).coerceIn(0f, 1f)
                visualWalkWeight += (weightGoal - visualWalkWeight) * (1f - exp(-visualDt * 12f))
                val leanGoal = headingX * visualWalkWeight * 2.6f
                visualLean += (leanGoal - visualLean) * (1f - exp(-visualDt * 13f))
                if (route.isNotEmpty()) {
                    var position = VillagePoint(heroX, heroY)
                    val old = position
                    var remaining = route
                    var remainingDistance = 0f
                    for (index in remaining.indices) {
                        val from = if (index == 0) position else remaining[index - 1]
                        remainingDistance += hypot(remaining[index].x - from.x, remaining[index].y - from.y)
                    }
                    val desiredSpeed = minOf(240f, sqrt(2f * 1050f * remainingDistance).coerceAtLeast(24f))
                    val acceleration = if (desiredSpeed < walkSpeed) 1400f else 1000f
                    walkSpeed = if (walkSpeed < desiredSpeed) minOf(desiredSpeed, walkSpeed + acceleration * dt)
                        else maxOf(desiredSpeed, walkSpeed - acceleration * dt)
                    var budget = walkSpeed * dt
                    var travelled = 0f
                    // Spend the whole distance budget, including short waypoints around corners.
                    while (budget > 0f && remaining.isNotEmpty()) {
                        val target = remaining.first()
                        val distance = hypot(target.x - position.x, target.y - position.y)
                        val next = VillageNavigation.moveTowards(position, target, budget)
                        travelled += hypot(next.x - position.x, next.y - position.y)
                        budget = (budget - distance).coerceAtLeast(0f)
                        position = next
                        if (hypot(next.x - target.x, next.y - target.y) < .01f) {
                            remaining = remaining.drop(1)
                        } else break
                    }
                    val dx = position.x - old.x
                    val dy = position.y - old.y
                    if (abs(dx) + abs(dy) > .01f) {
                        val distance = hypot(dx, dy)
                        headingX = dx / distance; headingY = dy / distance
                        // Preserve a diagonal's chosen row until the other axis clearly wins.
                        val horizontal = if (direction == 1 || direction == 3) abs(dx) * 1.18f >= abs(dy)
                            else abs(dx) > abs(dy) * 1.18f
                        direction = if (horizontal) { if (dx > 0) 1 else 3 } else { if (dy > 0) 0 else 2 }
                        stride += travelled
                        while (stride >= nextFootContact) {
                            val foot = (nextFootContact / 66f).toInt() and 1
                            footContacts.land(position.x, position.y, headingX, headingY, clock, foot)
                            nextFootContact += 66f
                        }
                    }
                    heroX = position.x; heroY = position.y
                    route = remaining
                    if (followHero) {
                        val easing = (dt * 5f).coerceAtMost(1f)
                        cameraX += (heroX - cameraX) * easing
                        cameraY += (heroY - cameraY) * easing
                        constrainCamera()
                    }
                    if (remaining.isEmpty()) {
                        val arrived = pendingId
                        pendingId = null
                        walkSpeed = 0f
                        arrivalAge = 0f
                        // Clear the pending action before opening any external dialog.
                        currentDestinations.firstOrNull { it.id == arrived }?.onEnter?.invoke()
                    }
                }
            }
        }
    }

    Column(Modifier.fillMaxSize().padding(top = 94.dp, bottom = 96.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                VillageText(if (ru) "Лунное убежище" else "Moonlit sanctuary", color = VillageInk, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                val hint = when {
                    noRoute -> if (ru) "Здесь не пройти. Выбери мостовую." else "Choose a point on the courtyard."
                    moving && selected != null -> if (ru) "Идём: ${selected.title}" else "Walking to ${selected.title}"
                    moving -> if (ru) "По лунной мостовой…" else "Along the moonlit path…"
                    selected != null -> "${selected.title} · ${selected.status}"
                    else -> if (ru) "Коснись для ходьбы · потяни карту" else "Tap to walk · drag to explore"
                }
                VillageText(hint, color = VillageInk.copy(alpha = .65f), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = { walkController.cancel(); showDestinations = true }) {
                Icon(Icons.Outlined.Apps, contentDescription = if (ru) "Все места деревни" else "Village destinations", tint = VillageAmber)
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            val width = maxWidth
            val height = maxHeight
            val density = LocalDensity.current
            val widthPx = with(density) { width.toPx() }
            val heightPx = with(density) { height.toPx() }
            val scale = (widthPx / 1000f).coerceAtLeast(.001f)
            val overviewZoom = (heightPx / (1400f * scale)).coerceIn(.15f, 1f)
            fun screen(point: VillagePoint) = Offset(
                (point.x - cameraX) * scale * zoom + widthPx / 2,
                (point.y - cameraY) * scale * zoom + heightPx / 2,
            )
            fun world(point: Offset) = VillagePoint(
                (point.x - widthPx / 2) / (scale * zoom) + cameraX,
                (point.y - heightPx / 2) / (scale * zoom) + cameraY,
            )
            fun updateCameraBounds() {
                visibleWorldWidth = widthPx / (scale * zoom)
                visibleWorldHeight = heightPx / (scale * zoom)
                constrainCamera()
            }
            LaunchedEffect(widthPx, heightPx, zoom) {
                zoom = zoom.coerceIn(overviewZoom, 1.8f)
                updateCameraBounds()
            }
            Box(Modifier.size(width, height).clipToBounds().testTag("pawhero_village_scene").semantics {
                testTagsAsResourceId = true
                contentDescription = if (ru) "Интерактивная деревня" else "Interactive village"
            }) {
                Canvas(Modifier.fillMaxSize()
                    .pointerInput(widthPx, heightPx) {
                        detectTapGestures { tap ->
                            val point = world(tap)
                            val place = VillagePlacesHitOrder.firstOrNull {
                                abs(point.x - it.x) < it.height * .46f && point.y in (it.foot - it.height * .88f)..(it.foot + 12f)
                            }
                            val destination = currentDestinations.firstOrNull { it.id == place?.id }
                            if (destination != null) visit(destination) else walkTo(point)
                        }
                    }
                    .pointerInput(widthPx, heightPx) {
                        detectTransformGestures { _, pan, change, _ ->
                            followHero = false
                            zoom = (zoom * change).coerceIn(overviewZoom, 1.8f)
                            cameraX -= pan.x / (scale * zoom)
                            cameraY -= pan.y / (scale * zoom)
                            updateCameraBounds()
                        }
                    }
                ) {
                    val origin = screen(VillagePoint(0f, -50f))
                    val unit = scale * zoom
                    drawImage(ground, dstOffset = IntOffset(origin.x.roundToInt(), origin.y.roundToInt()),
                        dstSize = IntSize((1000 * unit).roundToInt(), (1500 * unit).roundToInt()), filterQuality = FilterQuality.Medium)
                    if (route.isNotEmpty()) {
                        val path = routeInk.apply {
                            reset()
                            val start = screen(VillagePoint(heroX, heroY)); moveTo(start.x, start.y)
                            route.forEach { val p = screen(it); lineTo(p.x, p.y) }
                        }
                        drawPath(path, VillageAmber.copy(alpha = .38f), style = Stroke(2.dp.toPx()))
                        val destination = screen(route.last())
                        drawCircle(VillageAmber.copy(alpha = .75f), 10f * unit, destination, style = Stroke(1.5.dp.toPx()))
                    }
                    for (index in footContacts.x.indices) {
                        val age = clock - footContacts.born[index]
                        if (age !in 0f..1.1f) continue
                        val contact = screen(VillagePoint(footContacts.x[index], footContacts.y[index]))
                        val printAlpha = (1f - age / 1.1f) * .13f
                        drawOval(Color(0xFF070A16).copy(alpha = printAlpha),
                            topLeft = contact - Offset(2.3f * unit, 3.6f * unit), size = Size(4.6f * unit, 7.2f * unit))
                        if (age < .34f) {
                            val life = age / .34f
                            val spread = 5f + life * 11f
                            repeat(3) { mote ->
                                val side = if (footContacts.side[index] == 0) -1f else 1f
                                val drift = Offset((mote - 1) * spread * unit + side * life * 4f * unit,
                                    -life * (8f + mote * 2f) * unit)
                                drawCircle(VillageInk.copy(alpha = (1f - life) * .09f),
                                    (2.1f - life) * unit, contact + drift)
                            }
                        }
                    }
                    fun drawProp(place: VillagePlace) {
                        val p = screen(VillagePoint(place.x, place.foot))
                        val tile = place.tile
                        val col = tile % 4; val row = tile / 4
                        val left = col * buildings.width / 4; val top = row * buildings.height / 3
                        val tileWidth = (col + 1) * buildings.width / 4 - left
                        val tileHeight = (row + 1) * buildings.height / 3 - top
                        val side = place.height * unit
                        drawOval(Color(0xFF070A16).copy(alpha = .30f),
                            topLeft = Offset(p.x - side * .38f, p.y - side * .10f), size = Size(side * .76f, side * .16f))
                        if (place.id == selectedId) {
                            drawOval(VillageAmber.copy(alpha = .18f + sin(clock * 3f) * .04f),
                                topLeft = Offset(p.x - side * .43f, p.y - side * .13f), size = Size(side * .86f, side * .22f))
                        }
                        drawImage(buildings, srcOffset = IntOffset(left, top), srcSize = IntSize(tileWidth, tileHeight),
                            dstOffset = IntOffset((p.x - side / 2).roundToInt(), (p.y - side * .88f).roundToInt()),
                            dstSize = IntSize(side.roundToInt(), side.roundToInt()), filterQuality = FilterQuality.Medium)
                        val light = screen(VillagePoint(place.x + 64f, place.foot - 78f))
                        drawCircle(VillageAmber.copy(alpha = .045f + sin(clock * 2.1f + tile) * .012f), 54f * unit, light)
                    }
                    fun drawFox() {
                        val p = screen(VillagePoint(heroX, heroY))
                        val h = 126f * unit
                        val cycle = stride / 132f * (2f * PI.toFloat())
                        val footLift = abs(sin(cycle)) * 3.4f * visualWalkWeight
                        val breath = sin(clock * 2.15f)
                        val landing = if (arrivalAge < .22f) sin((arrivalAge / .22f) * PI.toFloat()) * .016f else 0f
                        val breathScale = breath * .006f * (1f - visualWalkWeight)
                        val shadowWidth = (52f - footLift * .7f) * unit
                        drawOval(Color(0xFF050915).copy(alpha = .32f - footLift * .012f),
                            topLeft = p - Offset(shadowWidth / 2f, 8f * unit), size = Size(shadowWidth, 15f * unit))
                        val frame = if (moving) (stride / 16.5f).toInt() % 8 else 0
                        drawMoonHero(fox, Offset(p.x, p.y - h * .42f - (footLift + breath * .55f) * unit),
                            h, direction, frame, columns = 8,
                            scaleX = 1f - breathScale * .35f + landing * .4f,
                            scaleY = 1f + breathScale - landing,
                            rotationDegrees = visualLean)
                    }
                    var heroDrawn = false
                    VillagePlacesByDepth.forEach { place ->
                        if (!heroDrawn && heroY < place.foot) { drawFox(); heroDrawn = true }
                        drawProp(place)
                    }
                    if (!heroDrawn) drawFox()
                    // Small world-space lights; never opaque particles over a building action.
                    repeat(14) { i ->
                        val p = screen(VillagePoint(90f + (i * 137 % 820), 165f + (i * 173 % 1090)))
                        drawCircle(VillageAmber.copy(alpha = .25f + .20f * sin(clock * 1.3f + i)), (2.6f + sin(clock + i)) * unit, p + Offset(sin(clock * .4f + i) * 9f * unit, 0f))
                    }
                }
                // Independent native targets keep TalkBack and the destinations list usable.
                val markerWidth = with(density) { (245f * scale * zoom).toDp() }.coerceIn(52.dp, 104.dp)
                val markerWidthPx = with(density) { markerWidth.toPx() }
                val markerHeightPx = with(density) { 48.dp.toPx() }
                destinations.forEach { destination ->
                    val place = VillagePlaces.first { it.id == destination.id }
                    val p = screen(VillagePoint(place.x, place.foot + 28f))
                    if (destination.id != selectedId && p.x in 0f..widthPx && p.y in (markerHeightPx / 2)..(heightPx - markerHeightPx / 2)) {
                        Box(Modifier.offset { IntOffset((p.x - markerWidthPx / 2).coerceIn(0f, (widthPx - markerWidthPx).coerceAtLeast(0f)).roundToInt(), (p.y - markerHeightPx / 2).roundToInt()) }
                            .size(markerWidth, 48.dp)
                            .testTag("village_destination:${destination.id}")
                            .semantics { contentDescription = "${destination.title}. ${destination.status}" }
                            .clickable { visit(destination) }, contentAlignment = Alignment.Center) {
                            Surface(
                                modifier = Modifier.fillMaxWidth().heightIn(min = 30.dp),
                                shape = RoundedCornerShape(12.dp), color = VillagePanel.copy(alpha = .91f),
                                border = BorderStroke(1.dp, VillageInk.copy(alpha = .16f))) {
                                VillageText(destination.title, color = VillageInk, fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 7.dp, vertical = 7.dp))
                            }
                        }
                    }
                }
                val hp = screen(VillagePoint(heroX, heroY))
                Box(Modifier.offset { IntOffset(hp.x.roundToInt() - 24, hp.y.roundToInt() - 24) }.size(1.dp)
                    .testTag("village_hero:x=${heroX.roundToInt()};y=${heroY.roundToInt()};state=${if (moving) "moving" else "idle"};direction=$direction")
                    .semantics {
                        contentDescription = when {
                            moving && selected != null -> if (ru) "Лис идёт: ${selected.title}" else "Fox walking to ${selected.title}"
                            moving -> if (ru) "Лис идёт по мостовой" else "Fox walking in the courtyard"
                            else -> if (ru) "Лис отдыхает в деревне" else "Fox resting in the village"
                        }
                    })
            }
            Row(Modifier.align(Alignment.BottomStart).padding(start = 12.dp, bottom = 2.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(onClick = { zoom = (zoom + .25f).coerceAtMost(1.8f) }, shape = CircleShape, color = VillagePanel.copy(alpha = .92f)) {
                    Icon(Icons.Outlined.ZoomIn, contentDescription = if (ru) "Приблизить деревню" else "Zoom in", tint = VillageInk, modifier = Modifier.size(42.dp).padding(10.dp))
                }
                Surface(onClick = { followHero = false; zoom = overviewZoom; cameraX = 500f; cameraY = 700f; updateCameraBounds() }, shape = CircleShape, color = VillagePanel.copy(alpha = .92f)) {
                    Icon(Icons.Outlined.CenterFocusWeak, contentDescription = if (ru) "Показать всю деревню" else "Show village", tint = VillageInk, modifier = Modifier.size(42.dp).padding(10.dp))
                }
            }
        }
    }
    if (showDestinations) {
        ModalBottomSheet(onDismissRequest = { showDestinations = false }, containerColor = VillagePanel) {
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 480.dp).padding(horizontal = 20.dp, vertical = 4.dp)) {
                item { VillageText(if (ru) "Места убежища" else "Village destinations", color = VillageInk, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 14.dp)) }
                items(destinations.size) { index ->
                    val destination = destinations[index]
                    Surface(onClick = { visit(destination) }, color = Color.Transparent, modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                VillageText(destination.title, color = VillageInk, fontWeight = FontWeight.Bold)
                                VillageText(destination.status, color = VillageInk.copy(alpha = .62f), fontSize = 12.sp)
                            }
                            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = VillageAmber)
                        }
                    }
                }
                item { Spacer(Modifier.height(28.dp)) }
            }
        }
    }
}
