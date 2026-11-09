package com.example.activitypet.phone

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.activitypet.engine.HavenResidentMotion
import com.example.activitypet.engine.HavenResidentPlan
import com.example.activitypet.engine.HavenResidentWaypoint
import com.example.activitypet.engine.MoonHavenLayout
import com.example.activitypet.engine.VillageNavigation
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** Mutable presentation records are allocated once, never rebuilt into a per-frame list. */
internal class MoonHavenResident(
    val id: String,
    val atlasRow: Int,
    val titleRu: String,
    val titleEn: String,
    val speechRu: String,
    val speechEn: String,
    val height: Float,
    initialX: Float,
    initialY: Float,
) {
    var x: Float = initialX
        internal set
    var y: Float = initialY
        internal set
    var frame: Int = 0
        internal set
    var flipX: Boolean = false
        internal set
    var isMoving: Boolean = false
        internal set
    internal var stride: Float = 0f
    fun title(ru: Boolean): String = if (ru) titleRu else titleEn
    fun speech(ru: Boolean): String = if (ru) speechRu else speechEn
}

/** Four friendly residents, with safe preplanned job routes on their own river bank. */
internal class MoonHavenResidents {
    private var focusedId: String? = null
    private var lastHeroX = MoonHavenLayout.spawn.x
    private var lastHeroY = MoonHavenLayout.spawn.y
    private val plans: List<HavenResidentPlan> = MoonHavenLayout.residentPatrols.mapIndexed { index, patrol ->
        val outward = VillageNavigation.route(patrol.start, patrol.end, MoonHavenLayout.obstacles)
        val returning = VillageNavigation.route(patrol.end, patrol.start, MoonHavenLayout.obstacles)
        val jobPause = when (index) { 0 -> 3.2f; 1 -> 2.6f; 2 -> 4.1f; else -> 3.7f }
        val points = if (outward.isEmpty() || returning.isEmpty()) {
            // A future scenery edit must not make an unavailable patrol crash the hub.
            listOf(HavenResidentWaypoint(patrol.start, jobPause))
        } else buildList {
            add(HavenResidentWaypoint(patrol.start, jobPause + .6f))
            outward.forEachIndexed { i, point ->
                add(HavenResidentWaypoint(point, if (i == outward.lastIndex) jobPause else 0f))
            }
            returning.dropLast(1).forEach { add(HavenResidentWaypoint(it)) }
        }
        HavenResidentPlan(patrol.id, points,
            speed = when (index) { 0 -> 31f; 1 -> 36f; 2 -> 28f; else -> 34f },
            initialPause = when (index) { 0 -> .8f; 1 -> 0f; 2 -> 2.8f; else -> 1.6f })
    }
    private val motion = HavenResidentMotion(plans)
    val actors: List<MoonHavenResident> = listOf(
        resident(0, "Мира · садовница", "Mira · gardener",
            "У моста прохладнее. Я ухаживаю за лунными травами — загляни в сад, когда вернёшься.",
            "It is cooler by the bridge. I tend the moon herbs — stop by the garden when you return.", 98f),
        resident(1, "Брам · кузнец", "Bram · smith",
            "Слышишь стук? Готовлю заготовки. В кузнице можно проверить, на что хватит твоих материалов.",
            "Hear that tapping? I am preparing blanks. Check the forge to see what your materials can make.", 110f),
        resident(2, "Ори · хранительница", "Ori · keeper",
            "Я храню записи убежища. Даже небольшой шаг каждый день оставляет след.",
            "I keep the sanctuary records. Even a small step each day leaves a trace.", 102f),
        resident(3, "Рин · торговец", "Rin · merchant",
            "Путники собираются у гильдии. Сначала проверь припасы, потом отправляйся в путь.",
            "Travellers are gathering by the guild. Check your supplies before you set out.", 103f),
    )

    private fun resident(index: Int, ru: String, en: String, speechRu: String, speechEn: String, height: Float) =
        MoonHavenResident(plans[index].id, index, ru, en, speechRu, speechEn, height,
            motion.x(index), motion.y(index))

    fun focus(id: String?) {
        focusedId = id?.takeIf { requested -> actors.any { it.id == requested } }
        // A conversation can freeze the caller's clock immediately, before another tick.
        actors.firstOrNull { it.id == focusedId }?.let {
            it.isMoving = false
            it.frame = 0
            if (abs(lastHeroX - it.x) > 6f) it.flipX = lastHeroX < it.x
        }
    }

    @Suppress("UNUSED_PARAMETER") // Shared scene clock is part of the explicit foreground API.
    fun update(dt: Float, clock: Float, heroX: Float, heroY: Float) {
        lastHeroX = heroX; lastHeroY = heroY
        motion.advance(dt, heroX, heroY, focusedId = focusedId)
        for (index in actors.indices) {
            val actor = actors[index]
            actor.x = motion.x(index); actor.y = motion.y(index)
            actor.frame = motion.walkFrame(index)
            actor.flipX = motion.facesLeft(index)
            actor.isMoving = motion.isMoving(index)
            actor.stride = motion.travelled(index)
        }
    }
}

private val HavenWarmLight = Color(0xFFFFCF8B)
private val HavenMoonLight = Color(0xFFB6E0E5)
private val HavenSmoke = Color(0xFFC7BEDD)
private val HavenFootShadow = Color(0xFF080C19)
private val HavenLamps = floatArrayOf(
    278f, 264f, 603f, 290f, 249f, 436f, 864f, 466f,
    280f, 693f, 840f, 691f, 192f, 1054f, 853f, 1125f,
    367f, 1202f, 610f, 1278f, 421f, 802f, 580f, 950f,
)
private val HavenMotes = floatArrayOf(
    98f, 325f, 132f, 575f, 170f, 990f, 240f, 1170f,
    350f, 285f, 420f, 700f, 645f, 245f, 835f, 300f,
    920f, 480f, 892f, 1005f, 660f, 1080f, 620f, 1245f,
    280f, 570f, 730f, 660f, 360f, 1020f, 909f, 1190f,
)

/** Low, translucent light belongs below props and actors, never on top of action labels. */
internal fun DrawScope.drawMoonHavenAmbientBelow(
    time: Float,
    project: (Float, Float) -> Offset,
    unit: Float,
) {
    if (!time.isFinite() || !unit.isFinite() || unit <= 0f) return
    for (i in 0 until HavenLamps.size / 2) {
        val phase = time * (1.45f + (i % 3) * .17f) + i * 1.9f
        val flicker = sin(phase) * .009f + sin(phase * 2.13f) * .004f
        val p = project(HavenLamps[i * 2], HavenLamps[i * 2 + 1])
        drawCircle(HavenWarmLight.copy(alpha = .026f + flicker), (49f + sin(phase) * 2f) * unit, p)
        drawCircle(HavenWarmLight.copy(alpha = .035f + flicker), 24f * unit, p)
    }
    val plaza = MoonHavenLayout.plazaCenter
    drawCircle(HavenMoonLight.copy(alpha = .024f + sin(time * .55f) * .006f),
        72f * unit, project(plaza.x, plaza.y))

    // The river's bridge gap is left completely clear. Positions match shared water bounds.
    val rippleStroke = Stroke((unit * .85f).coerceAtLeast(.45f))
    for (i in 0 until 12) {
        val west = i < 6
        val index = i % 6
        val x = if (west) 112f + index * 48f else 605f + index * 48f
        val y = MoonHavenLayout.riverTop + 18f + (index * 31 % 82)
        val phase = time * .85f + i * 1.73f
        val p = project(x + sin(phase * .43f) * 4f, y + sin(phase) * 1.8f)
        val alpha = .055f + (sin(phase) + 1f) * .036f
        drawArc(HavenMoonLight.copy(alpha = alpha), 204f, 115f, false,
            topLeft = p - Offset(16f * unit, 3f * unit), size = Size(32f * unit, 6f * unit), style = rippleStroke)
    }
}

/** The very same cached eight-frame atlas is shared by all four residents. */
internal fun DrawScope.drawMoonHavenResident(
    actor: MoonHavenResident,
    atlas: ImageBitmap,
    screenFoot: Offset,
    unit: Float,
    time: Float,
) {
    if (!unit.isFinite() || unit <= 0f || !time.isFinite()) return
    val h = actor.height * unit
    val breath = sin(time * 2f + actor.atlasRow * 1.7f)
    val cycle = actor.stride / 96f * (2f * PI.toFloat())
    val lift = if (actor.isMoving) abs(sin(cycle)) * 2.1f else 0f
    val shadowWidth = (actor.height * .42f - lift) * unit
    drawOval(HavenFootShadow.copy(alpha = .29f),
        topLeft = screenFoot - Offset(shadowWidth / 2f, 5f * unit),
        size = Size(shadowWidth, 11f * unit))
    drawMoonEnemy(atlas,
        center = Offset(screenFoot.x, screenFoot.y - h * .42f - (lift + breath * .35f) * unit),
        height = h, kind = actor.atlasRow, frame = actor.frame,
        columns = 8, flipX = actor.flipX,
        scaleX = 1f - breath * .0025f, scaleY = 1f + breath * .005f,
        rotationDegrees = if (actor.isMoving) { if (actor.flipX) -1.1f else 1.1f } else 0f)
}

/** Fixed-size smoke and firefly loops; no random emitter can grow without a bound. */
internal fun DrawScope.drawMoonHavenAmbientAbove(
    time: Float,
    project: (Float, Float) -> Offset,
    unit: Float,
) {
    if (!time.isFinite() || !unit.isFinite() || unit <= 0f) return
    val forge = MoonHavenLayout.place("forge")
    if (forge != null) {
        for (i in 0 until 6) {
            val age = ((time * .17f + i / 6f) % 1f + 1f) % 1f
            val p = project(forge.x - 66f + sin(time * .55f + i) * 6f + age * 8f,
                forge.foot - forge.height * .73f - age * 56f)
            drawCircle(HavenSmoke.copy(alpha = sin(age * PI.toFloat()) * .105f),
                (5f + age * 8f) * unit, p)
        }
        // Brief embers stay near the forge and do not suggest combat damage.
        for (i in 0 until 3) {
            val age = ((time * .45f + i / 3f) % 1f + 1f) % 1f
            val p = project(forge.x - 26f + i * 8f + sin(time + i) * 3f,
                forge.foot - 35f - age * 23f)
            drawCircle(HavenWarmLight.copy(alpha = (1f - age) * .28f), 1.35f * unit, p)
        }
    }
    for (i in 0 until HavenMotes.size / 2) {
        val phase = time * .72f + i * 1.91f
        val p = project(HavenMotes[i * 2] + sin(time * .24f + i) * 13f,
            HavenMotes[i * 2 + 1] + sin(time * .38f + i * .7f) * 6f)
        val glow = .12f + (sin(phase) + 1f) * .17f
        val color = if (i % 4 == 0) HavenMoonLight else HavenWarmLight
        drawCircle(color.copy(alpha = glow * .13f), 8f * unit, p)
        drawCircle(color.copy(alpha = glow), (1.4f + sin(phase * .8f) * .35f) * unit, p)
    }
}
