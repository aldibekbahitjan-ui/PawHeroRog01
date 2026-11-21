package com.example.activitypet.phone

import android.graphics.Paint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.zIndex
import com.example.activitypet.engine.ExpeditionMechanic
import com.example.activitypet.engine.ExpeditionEcho
import com.example.activitypet.engine.ExpeditionResult
import com.example.activitypet.engine.ExpeditionOutcome
import com.example.activitypet.engine.ExpeditionRules
import com.example.activitypet.engine.ExpeditionPoint
import com.example.activitypet.engine.ExpeditionPursuitState
import com.example.activitypet.engine.EngineResult
import com.example.activitypet.engine.PresentationMotion
import com.example.activitypet.engine.SurvivorStepClock
import com.example.activitypet.engine.FallenHeroSnapshot
import com.example.activitypet.engine.EchoRules
import com.example.activitypet.engine.CombatKit
import com.example.activitypet.engine.WorkshopBonuses
import com.example.activitypet.engine.WorkshopRules
import com.example.activitypet.engine.WorkshopRunPreparation
import com.example.activitypet.engine.RpgMetaState
import com.example.activitypet.engine.SpiritType
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.delay
import kotlinx.coroutines.CancellationException
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private val MoonInk = Color(0xFFE8E3D4)
private val MoonPanel = Color(0xFF171B30)
private val MoonAmber = Color(0xFFE7A05A)
private val MoonCoral = Color(0xFFE98883)

private enum class FoxWalkDirection {
    DOWN,
    DOWN_LEFT,
    DOWN_RIGHT,
    LEFT,
    RIGHT,
    UP,
    UP_LEFT,
    UP_RIGHT
}

private data class FoxWalkSprites(
    val down: ImageBitmap,
    val downLeft: ImageBitmap,
    val downRight: ImageBitmap,
    val left: ImageBitmap,
    val right: ImageBitmap,
    val up: ImageBitmap,
    val upLeft: ImageBitmap,
    val upRight: ImageBitmap,
) {
    fun imageFor(direction: FoxWalkDirection): ImageBitmap = when (direction) {
        FoxWalkDirection.DOWN -> down
        FoxWalkDirection.DOWN_LEFT -> downLeft
        FoxWalkDirection.DOWN_RIGHT -> downRight
        FoxWalkDirection.LEFT -> left
        FoxWalkDirection.RIGHT -> right
        FoxWalkDirection.UP -> up
        FoxWalkDirection.UP_LEFT -> upLeft
        FoxWalkDirection.UP_RIGHT -> upRight
    }
}

@Composable
private fun rememberFoxWalkSprites(
    down: Int,
    downLeft: Int,
    downRight: Int,
    left: Int,
    right: Int,
    up: Int,
    upLeft: Int,
    upRight: Int,
): FoxWalkSprites {
    val resources = LocalContext.current.resources
    return remember(down, downLeft, downRight, left, right, up, upLeft, upRight) {
        FoxWalkSprites(
            down = ImageBitmap.imageResource(resources, down),
            downLeft = ImageBitmap.imageResource(resources, downLeft),
            downRight = ImageBitmap.imageResource(resources, downRight),
            left = ImageBitmap.imageResource(resources, left),
            right = ImageBitmap.imageResource(resources, right),
            up = ImageBitmap.imageResource(resources, up),
            upLeft = ImageBitmap.imageResource(resources, upLeft),
            upRight = ImageBitmap.imageResource(resources, upRight),
        )
    }
}

private data class ActiveRunPotion(
    val id: String,
    val icon: String,
    val title: String,
    val hudLabel: String,
    val runEffect: String,
)

private fun activeRunPotionsFrom(potionId: String): List<ActiveRunPotion> =
    WorkshopRules.potions.filter { it.id == potionId }.map { potion ->
        ActiveRunPotion(potion.id, "✦", potion.titleRu, potion.titleRu, potion.descriptionRu)
    }

private fun hasActivePotion(activePotions: List<ActiveRunPotion>, id: String): Boolean =
    activePotions.any { it.id == id }

private fun activePotionHudText(activePotions: List<ActiveRunPotion>, healingFlaskAvailable: Boolean): String? {
    if (activePotions.isEmpty()) return null
    return activePotions.joinToString(" • ") { potion ->
        if (potion.id == "minor_healing_flask" && !healingFlaskAvailable) "${potion.hudLabel} used" else potion.hudLabel
    }
}

private fun hasSkillEnchant(activeEnchantments: Set<String>, id: String): Boolean = id in activeEnchantments

private fun activeEnchantHudText(activeEnchantments: Set<String>): String? {
    if (activeEnchantments.isEmpty()) return null
    val labels = listOfNotNull(
        "spirit_skill_echo".takeIf { it in activeEnchantments }?.let { "Echo" },
        "flame_rune_amplifier".takeIf { it in activeEnchantments }?.let { "Flame+" },
        "frost_rune_binding".takeIf { it in activeEnchantments }?.let { "Frost+" },
        "focus_channel".takeIf { it in activeEnchantments }?.let { "Focus+" },
        "arcane_overload".takeIf { it in activeEnchantments }?.let { "Overload" },
    )
    return if (labels.isEmpty()) null else "Runes: ${labels.joinToString(" • ")}"
}


private fun druidPactHudText(id: String): String? = when (id) {
    "pact_of_swarms" -> "Druid Pact: Swarms"
    "pact_of_venom" -> "Druid Pact: Venom"
    "hunter_mark" -> "Druid Pact: Hunter"
    "wild_roots" -> "Druid Pact: Roots"
    else -> null
}

private fun druidPactRunLabel(id: String): String? = when (id) {
    "pact_of_swarms" -> "Swarms pact"
    "pact_of_venom" -> "Venom pact"
    "hunter_mark" -> "Hunter mark"
    "wild_roots" -> "Wild roots"
    else -> null
}

private fun druidPactSpawnMultiplier(id: String): Float = when (id) {
    "pact_of_swarms" -> 1.22f
    "pact_of_venom" -> 1.08f
    "hunter_mark" -> 1.06f
    "wild_roots" -> 0.92f
    else -> 1f
}

private fun druidPactLootMultiplier(id: String): Float = when (id) {
    "pact_of_swarms" -> 1.25f
    "pact_of_venom" -> 1.35f
    "hunter_mark" -> 1.18f
    "wild_roots" -> 0.92f
    else -> 1f
}

private fun druidPactHazardDamageMultiplier(id: String): Float = when (id) {
    "pact_of_venom" -> 1.12f
    "wild_roots" -> 0.88f
    else -> 1f
}

private fun druidPactMoveSpeedMultiplier(id: String): Float = when (id) {
    "wild_roots" -> 1.06f
    else -> 1f
}

private fun druidPactDamageTakenMultiplier(id: String): Float = when (id) {
    "hunter_mark" -> 1.10f
    "wild_roots" -> 0.96f
    else -> 1f
}

private data class TmxGroundMap(
    val width: Int,
    val height: Int,
    val tileWidth: Float,
    val tileHeight: Float,
    val gids: IntArray,
)

private data class GroundTexture(
    val bitmap: ImageBitmap,
)


private val foxSpriteFrameCache = mutableMapOf<String, List<IntRange>>()

private fun detectFoxFrameRanges(image: ImageBitmap, expectedFrames: Int = 8): List<IntRange> {
    val cacheKey = "${image.width}x${image.height}_${image.hashCode()}"
    foxSpriteFrameCache[cacheKey]?.let { return it }

    val pixelMap = image.toPixelMap()
    val opaqueColumns = ArrayList<IntRange>()
    var frameStart = -1

    for (x in 0 until image.width) {
        var hasVisiblePixel = false
        for (y in 0 until image.height) {
            if (pixelMap[x, y].alpha > 0.03f) {
                hasVisiblePixel = true
                break
            }
        }
        if (hasVisiblePixel) {
            if (frameStart == -1) frameStart = x
        } else if (frameStart != -1) {
            opaqueColumns += frameStart..(x - 1)
            frameStart = -1
        }
    }
    if (frameStart != -1) {
        opaqueColumns += frameStart..(image.width - 1)
    }

    val result = if (opaqueColumns.size in 2..expectedFrames) {
        // Use the real visible sprite islands when the sheet contains fewer than 8 frames.
        // The ice caster walk strips currently contain 7 frames, so equal-width slicing
        // makes the source crop slide across the sheet instead of switching frames.
        opaqueColumns.map { range ->
            val paddedStart = (range.first - 4).coerceAtLeast(0)
            val paddedEnd = (range.last + 4).coerceAtMost(image.width - 1)
            paddedStart..paddedEnd
        }
    } else {
        val fallbackFrameWidth = (image.width / expectedFrames).coerceAtLeast(1)
        (0 until expectedFrames).map { index ->
            val start = index * fallbackFrameWidth
            val end = if (index == expectedFrames - 1) image.width - 1 else ((index + 1) * fallbackFrameWidth - 1)
            start..end
        }
    }

    foxSpriteFrameCache[cacheKey] = result
    return result
}

private data class Vec2(val x: Float, val y: Float) {
    operator fun plus(other: Vec2): Vec2 = Vec2(x + other.x, y + other.y)
    operator fun minus(other: Vec2): Vec2 = Vec2(x - other.x, y - other.y)
    operator fun times(scale: Float): Vec2 = Vec2(x * scale, y * scale)
    fun length(): Float = sqrt(x * x + y * y)
    fun normalized(): Vec2 {
        val len = length()
        return if (len < 0.0001f) Zero else Vec2(x / len, y / len)
    }

    companion object {
        val Zero: Vec2 = Vec2(0f, 0f)
    }
}

private fun distanceToSegment(point: Vec2, start: Vec2, end: Vec2): Float {
    val segment = end - start
    val lengthSquared = segment.x * segment.x + segment.y * segment.y
    if (lengthSquared < 0.0001f) return (point - start).length()
    val relative = point - start
    val projection = ((relative.x * segment.x + relative.y * segment.y) / lengthSquared).coerceIn(0f, 1f)
    val closest = start + segment * projection
    return (point - closest).length()
}

private data class HeroStats(
    val maxHp: Float,
    val damage: Float,
    val moveSpeed: Float,
    val attackInterval: Float,
    val critChance: Float,
    val regenPerSecond: Float,
    val cooldownFactor: Float,
    val defense: Float,
    val bondName: String,
    val bondScore: Int,
    val bondTagline: String,
    val sanctuaryHealMultiplier: Float,
    val swampMoveFactor: Float,
    val thornMoveFactor: Float,
    val thornDamageMultiplier: Float,
    val hazardDamageMultiplier: Float,
    val enemyChallengeSpeedMultiplier: Float,
)

private data class SpiritKit(
    val title: String,
    val emoji: String,
    val blurb: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val bulletColor: Color,
    val activeLabel: String,
)

private enum class BiomeType { BALANCED, DESERT, NIGHTMARE, SWAMP, HOLLOW, DEAD_LAKE }


private data class BiomeTheme(
    val type: BiomeType,
    val title: String,
    val subtitle: String,
    val skyTop: Color,
    val skyBottom: Color,
    val groundA: Color,
    val groundB: Color,
    val accent: Color,
    val haze: Color,
    val heroMoveFactor: Float,
    val enemyHpFactor: Float,
    val enemySpeedFactor: Float,
    val hazardDamageFactor: Float,
    val shrineHealFactor: Float,
    val description: String,
    val mutators: List<String>,
)

private enum class ObstacleKind { CRYPT, RUINS, STAKE, DEAD_TREE_LANTERN, DEATH_STATUE, ANGEL_STATUE, DEAD_LAKE_1, DEAD_LAKE_2, DEAD_LAKE_3 }

private enum class TerrainKind { SWAMP, THORNS }

private data class CollisionMask(
    val width: Int,
    val height: Int,
    val solid: BooleanArray,
) {
    fun containsPixel(x: Int, y: Int): Boolean {
        if (x !in 0 until width || y !in 0 until height) return false
        return solid[y * width + x]
    }
}

private data class ObstacleSprite(
    val bitmap: ImageBitmap,
    val pixelWidth: Int,
    val pixelHeight: Int,
    val mask: CollisionMask,
)

private data class TerrainSprite(
    val bitmap: ImageBitmap,
    val pixelWidth: Int,
    val pixelHeight: Int,
    val mask: CollisionMask,
)

private data class ObstacleRect(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val kind: ObstacleKind = ObstacleKind.STAKE,
)

private data class TerrainZone(
    val center: Vec2,
    val radius: Float,
    val kind: TerrainKind,
    val rotationSeed: Float,
)

private data class HazardZone(
    val center: Vec2,
    val radius: Float,
    val damagePerSecond: Float,
)

private data class SanctuarySprite(
    val bitmap: ImageBitmap,
    val pixelWidth: Int,
    val pixelHeight: Int,
)

private data class ShrineZone(
    val center: Vec2,
    val radius: Float,
    val spriteIndex: Int = 0,
)

private data class DecorSprite(
    val assetName: String,
    val bitmap: ImageBitmap,
    val pixelWidth: Int,
    val pixelHeight: Int,
    val baseWorldHeight: Float,
)

private data class DecorPlacement(
    val anchor: Vec2,
    val spriteIndex: Int,
    val worldWidth: Float,
    val worldHeight: Float,
    val alpha: Float,
    val shadowAlpha: Float,
)

private enum class EnemyKind { SCOUT, CASTER, TANK, ELITE, CHAMPION, BOSS }

private enum class BossId { BANSHI, GRAVE_WARDEN, SWAMP_MATRIARCH, RAT_LORD, RUNE_LICH, MOONFANG_HUNTER }

private enum class MageRune { FLAME, FROST }

private data class Enemy(
    var position: Vec2,
    var hp: Float,
    var maxHp: Float,
    val radius: Float,
    val speed: Float,
    val color: Color,
    val kind: EnemyKind,
    val legacyHero: FallenHeroSnapshot? = null,
    val expeditionEcho: ExpeditionEcho? = null,
    val home: Vec2 = position,
    var pursuit: ExpeditionPursuitState = ExpeditionPursuitState(),
    var expeditionFamily: String = "",
    var expeditionShieldTimer: Float = 0f,
    var expeditionShieldCooldown: Float = 0f,
    var hitFlash: Float = 0f,
    var attackCooldown: Float = 0f,
    var dashCooldown: Float = 0f,
    var dashWarmup: Float = 0f,
    var dashTime: Float = 0f,
    var dashDir: Vec2 = Vec2.Zero,
    var facing: Vec2 = Vec2(0f, 1f),
    // Visual direction is intentionally separated from the raw movement vector.
    // Surrounding and local separation may adjust movement every frame; using that
    // vector directly makes the sprite rapidly switch between adjacent directions.
    var visualDirection: FoxWalkDirection = foxDirectionFrom(facing),
    var visualDirectionCandidate: FoxWalkDirection = visualDirection,
    var visualDirectionCandidateTimer: Float = 0f,
    // Presentation state never participates in steering, damage, cooldowns or loot.
    var visualTravel: Float = 0f,
    var visualSpeed: Float = 0f,
    var visualAttackAge: Float = 10f,
    var visualHitAge: Float = 10f,
    var visualLastHp: Float = hp,
    var visualFacingLeft: Boolean = false,
    val bossId: BossId? = null,
    var skillACooldown: Float = 0f,
    var skillBCooldown: Float = 0f,
    var skillCCooldown: Float = 0f,
    var skillDCooldown: Float = 0f,
    var slowTimer: Float = 0f,
    var stunTimer: Float = 0f,
    var bleedTimer: Float = 0f,
    var bleedDamagePerSecond: Float = 0f,
    var temporaryResistanceZeroTimer: Float = 0f,
    val baseDamageResistance: Float = 0f,
    var moveSpeedBuffTimer: Float = 0f,
    var contactRootCooldown: Float = 0f,
    var bossCastCounterA: Int = 0,
    var visualSkillCasts: Int = 0,
    var basicAttackCounter: Int = 0,
    var summonOwnerBossId: BossId? = null,
    var specialScoutActive: Boolean = false,
    var specialScoutTimer: Float = 0f,
    var banshiSoulWailCastTimer: Float = 0f,
    var banshiSoulWailShotsRemaining: Int = 0,
    var banshiSoulWailShotTimer: Float = 0f,
    var banshiChaseTimer: Float = 0f,
    var banshiChokeTimer: Float = 0f,
    var graveSlamWavesRemaining: Int = 0,
    var graveSlamWaveTimer: Float = 0f,
    var graveCasterEnhanced: Boolean = false,
    // Hotfix 29: stable tactical role used by the surrounding AI.
    // 0 = direct pressure, 1 = left flank, 2 = right flank, 3 = interception.
    var surroundRole: Int = 0,
    var surroundOffsetScale: Float = 1f,
    var testLabMechanicUnit: Boolean = false,
)

/** Short-lived presentation snapshot; the actual enemy is removed/rewarded immediately. */
private data class DefeatedEnemyVisual(
    val position: Vec2,
    val kind: EnemyKind,
    val bossId: BossId?,
    val echo: Boolean,
    val facingLeft: Boolean,
    val expeditionFamily: String = "",
    var age: Float = 0f,
)

private data class Projectile(
    var position: Vec2,
    var velocity: Vec2,
    var damage: Float,
    val radius: Float,
    val color: Color,
    var life: Float,
    val slowDuration: Float = 0f,
    val isBasicAttack: Boolean = false,
    var bouncesRemaining: Int = 0,
    val hitEnemyTokens: MutableSet<Int> = mutableSetOf(),
)

private data class BossArcWave(
    val origin: Vec2,
    val direction: Vec2,
    var radius: Float,
    val speed: Float,
    val maxRadius: Float,
    val thickness: Float,
    val damage: Float,
    val color: Color,
    val sourceBossId: BossId,
    var hitPlayer: Boolean = false,
)

private data class BossHomingChain(
    var position: Vec2,
    val sourceBossId: BossId,
    var life: Float,
    var hitPlayer: Boolean = false,
)

private data class BossGroundWave(
    var position: Vec2,
    val direction: Vec2,
    val sourceBossId: BossId,
    val speed: Float,
    val halfWidth: Float,
    val damage: Float,
    var life: Float,
    var hitPlayer: Boolean = false,
)

private data class EnemySkillShot(
    var position: Vec2,
    var velocity: Vec2,
    val damage: Float,
    val radius: Float,
    val color: Color,
    var life: Float,
    val slowDuration: Float = 1.8f,
    val sourceBossId: BossId? = null,
    val poisonPercentPerSecond: Float = 0f,
    val poisonDuration: Float = 0f,
    val criticalHit: Boolean = false,
    val homing: Boolean = false,
    val homingSpeed: Float = 0f,
    var activationDelay: Float = 0f,
    val extraDamage: Float = 0f,
)

private data class Pickup(
    var position: Vec2,
    val xp: Int,
    val resources: ResourceBundle = ResourceBundle(),
)

private data class Particle(
    var position: Vec2,
    var velocity: Vec2,
    val color: Color,
    val size: Float,
    var life: Float,
    val maxLife: Float,
)

private data class FloatingDamageNumber(
    var position: Vec2,
    var velocity: Vec2,
    val text: String,
    val color: Color,
    val isBossHit: Boolean,
    var life: Float,
    val maxLife: Float,
)

private data class SkillAreaEffect(
    val center: Vec2,
    val maxRadius: Float,
    var life: Float,
    val maxLife: Float,
    val color: Color,
    val slowDurationOnTouch: Float = 0f,
    val damagePerSecond: Float = 0f,
    val stunDurationOnTouch: Float = 0f,
    val sourceBossId: BossId? = null,
    val persistentUntilBossDeath: Boolean = false,
    var triggered: Boolean = false,
)

private data class BossAoeTelegraph(
    val center: Vec2,
    val radius: Float,
    var delay: Float,
    val maxDelay: Float,
    val damage: Float,
    val color: Color = Color(0xFFF43F5E),
    val lingeringLife: Float = 0f,
    val lingeringSlowDuration: Float = 0f,
    val lingeringDamagePerSecond: Float = 0f,
    val lingeringStunDuration: Float = 0f,
    val sourceBossId: BossId? = null,
    val stunDurationOnHit: Float = 0f,
    val poisonPercentPerSecond: Float = 0f,
    val poisonDuration: Float = 0f,
    val criticalHit: Boolean = false,
    val applyHuntersMark: Boolean = false,
    val championCanHitSwampMatriarch: Boolean = false,
    val persistentUntilBossDeath: Boolean = false,
    val summonEliteCountOnHit: Int = 0,
)

private data class BossLineTelegraph(
    var origin: Vec2,
    var direction: Vec2,
    val length: Float,
    val halfWidth: Float,
    var trackingTime: Float,
    val maxTrackingTime: Float,
    var lockedDelay: Float,
    val maxLockedDelay: Float,
    val damage: Float,
    val sourceBossId: BossId,
    val color: Color,
    val bleedPercentPerSecond: Float = 0f,
    val bleedDuration: Float = 0f,
    val slowDuration: Float = 0f,
    val destroysSoul: Boolean = false,
    val bossDamagePercentOnSoul: Float = 0f,
    val bossStunOnSoul: Float = 0f,
)


private enum class PlayerCastEffectType {
    RIFT,
    FIREBALL,
    PUSH,
}

private data class PlayerCastEffect(
    val type: PlayerCastEffectType,
    val center: Vec2,
    val direction: Vec2 = Vec2.Zero,
    val target: Vec2? = null,
    val radius: Float = 0f,
    var life: Float,
    val maxLife: Float,
)

private data class RunSummary(
    val bestTimeSeconds: Int,
    val kills: Int,
    val crystals: Int,
    val wave: Int,
    val resources: ResourceBundle,
    val ratLordDefeated: Boolean = false,
    val moonfangHunterDefeated: Boolean = false,
    val label: String,
    val defeatedEchoId: String? = null,
)

private enum class UpgradeKind {
    BLADE_PATH,
    FIREBALL_PATH,
    RIFT_PATH,
    PULSE_PATH,
    GUARDIAN_PATH,
    BOSS_HUNTER_PATH,
    SPIRIT_BOND_PATH,
    FOX_AFTERIMAGE,
    FOX_DOUBLE_DASH,
    DRAGON_BURN,
    DRAGON_SIDE_WAVE,
    WUKONG_DOUBLE_STRIKE,
    WUKONG_SPIN
}

private data class UpgradeOption(
    val kind: UpgradeKind,
    val pathName: String,
    val level: Int,
    val title: String,
    val description: String,
) {
    val displayTitle: String
        get() = "$pathName • Lv.$level"
}

private fun maxUpgradeLevel(kind: UpgradeKind): Int = when (kind) {
    UpgradeKind.BLADE_PATH -> 6
    UpgradeKind.FIREBALL_PATH -> 6
    UpgradeKind.RIFT_PATH -> 6
    UpgradeKind.PULSE_PATH -> 5
    UpgradeKind.GUARDIAN_PATH -> 5
    UpgradeKind.BOSS_HUNTER_PATH -> 4
    UpgradeKind.SPIRIT_BOND_PATH -> 4
    else -> 1
}

private fun upgradeOption(kind: UpgradeKind, currentLevel: Int): UpgradeOption? {
    val nextLevel = currentLevel + 1
    if (nextLevel > maxUpgradeLevel(kind)) return null
    return when (kind) {
        UpgradeKind.BLADE_PATH -> when (nextLevel) {
            2 -> UpgradeOption(kind, "Moonblade Discipline", nextLevel, "Sharpened Edge", "Basic shots deal +16% damage.")
            3 -> UpgradeOption(kind, "Moonblade Discipline", nextLevel, "Ricochet Edge", "Basic shots bounce to 1 nearby enemy at reduced damage.")
            4 -> UpgradeOption(kind, "Moonblade Discipline", nextLevel, "Hunter's Focus", "Critical chance +7%.")
            5 -> UpgradeOption(kind, "Moonblade Discipline", nextLevel, "Chain Moonlight", "Basic shots can bounce through 2 nearby enemies.")
            6 -> UpgradeOption(kind, "Moonblade Discipline", nextLevel, "Lunar Execution", "Critical chance +8% and attack speed +10%.")
            else -> null
        }
        UpgradeKind.FIREBALL_PATH -> when (nextLevel) {
            2 -> UpgradeOption(kind, "Flame Sigil", nextLevel, "Quick Cast", "Fireball cooldown reduced.")
            3 -> UpgradeOption(kind, "Flame Sigil", nextLevel, "Burning Core", "Fireball damage +25%.")
            4 -> UpgradeOption(kind, "Flame Sigil", nextLevel, "Wide Explosion", "Fireball explosion radius +22%.")
            5 -> UpgradeOption(kind, "Flame Sigil", nextLevel, "Twin Fireball", "Fireball creates a second blast beside the target.")
            6 -> UpgradeOption(kind, "Flame Sigil", nextLevel, "Infernal Brand", "Fireball damage +30% and cooldown reduced again.")
            else -> null
        }
        UpgradeKind.RIFT_PATH -> when (nextLevel) {
            2 -> UpgradeOption(kind, "Rift Arts", nextLevel, "Rift Slash", "Rift damages every enemy crossed for 120% damage.")
            3 -> UpgradeOption(kind, "Rift Arts", nextLevel, "Long Step", "Rift distance +18%.")
            4 -> UpgradeOption(kind, "Rift Arts", nextLevel, "Rift Cut", "Rift damage +45%.")
            5 -> UpgradeOption(kind, "Rift Arts", nextLevel, "Phase Guard", "Rift grants short damage resistance.")
            6 -> UpgradeOption(kind, "Rift Arts", nextLevel, "Echo Rift", "Dash damage increases again and cooldown reduced.")
            else -> null
        }
        UpgradeKind.PULSE_PATH -> when (nextLevel) {
            2 -> UpgradeOption(kind, "Force Pulse", nextLevel, "Wider Circle", "Push radius +18%.")
            3 -> UpgradeOption(kind, "Force Pulse", nextLevel, "Crushing Wave", "Push now damages nearby enemies.")
            4 -> UpgradeOption(kind, "Force Pulse", nextLevel, "Rapid Pulse", "Push cooldown reduced.")
            5 -> UpgradeOption(kind, "Force Pulse", nextLevel, "Boss Interrupt", "Push deals more damage and strongly disrupts close enemies.")
            else -> null
        }
        UpgradeKind.GUARDIAN_PATH -> when (nextLevel) {
            1 -> UpgradeOption(kind, "Guardian Ward", nextLevel, "Vital Shell", "+24 max HP and instant heal.")
            2 -> UpgradeOption(kind, "Guardian Ward", nextLevel, "Iron Skin", "Incoming damage reduced by 8%.")
            3 -> UpgradeOption(kind, "Guardian Ward", nextLevel, "Recovery Rune", "Regeneration increased.")
            4 -> UpgradeOption(kind, "Guardian Ward", nextLevel, "Second Ward", "+28 max HP and more damage resistance.")
            5 -> UpgradeOption(kind, "Guardian Ward", nextLevel, "Last Bastion", "Incoming damage reduced again and HP restored.")
            else -> null
        }
        UpgradeKind.BOSS_HUNTER_PATH -> when (nextLevel) {
            1 -> UpgradeOption(kind, "Boss Hunter Oath", nextLevel, "Marked Prey", "+18% damage against bosses.")
            2 -> UpgradeOption(kind, "Boss Hunter Oath", nextLevel, "Breaker Sign", "Boss damage +20% more.")
            3 -> UpgradeOption(kind, "Boss Hunter Oath", nextLevel, "Execution Mark", "Boss damage +25% more.")
            4 -> UpgradeOption(kind, "Boss Hunter Oath", nextLevel, "Monster Slayer", "Huge boss damage boost.")
            else -> null
        }
        UpgradeKind.SPIRIT_BOND_PATH -> when (nextLevel) {
            1 -> UpgradeOption(kind, "Spirit Bond", nextLevel, "Shared Tempo", "Damage and attack speed slightly increase.")
            2 -> UpgradeOption(kind, "Spirit Bond", nextLevel, "Hydration Guard", "Gain max HP and damage resistance.")
            3 -> UpgradeOption(kind, "Spirit Bond", nextLevel, "Spirit Echo", "Damage, crit, and movement improve.")
            4 -> UpgradeOption(kind, "Spirit Bond", nextLevel, "Nine-Tail Resonance", "Strong all-round combat boost.")
            else -> null
        }
        UpgradeKind.FOX_AFTERIMAGE -> UpgradeOption(kind, "Fox Spirit Art", 1, "Afterimage Slash", "Rift leaves a damaging echo.")
        UpgradeKind.FOX_DOUBLE_DASH -> UpgradeOption(kind, "Fox Spirit Art", 1, "Phase Echo", "Rift travels farther and hits harder.")
        UpgradeKind.DRAGON_BURN -> UpgradeOption(kind, "Dragon Spirit Art", 1, "Scorch Core", "Spirit shots add burn damage.")
        UpgradeKind.DRAGON_SIDE_WAVE -> UpgradeOption(kind, "Dragon Spirit Art", 1, "Dragon Pulse", "Unlocks side-wave pressure.")
        UpgradeKind.WUKONG_DOUBLE_STRIKE -> UpgradeOption(kind, "Wukong Spirit Art", 1, "Monkey Fury", "Staff strike hits twice.")
        UpgradeKind.WUKONG_SPIN -> UpgradeOption(kind, "Wukong Spirit Art", 1, "Cyclone Staff", "Gain rotating close-range hits.")
    }
}

private fun buildUpgradeChoices(
    spirit: SpiritType,
    random: Random,
    bladeLevel: Int,
    fireballLevel: Int,
    riftLevel: Int,
    pulseLevel: Int,
    guardianLevel: Int,
    bossHunterLevel: Int,
    spiritBondLevel: Int,
    foxAfterimage: Boolean,
    foxDoubleDash: Boolean,
    dragonBurn: Boolean,
    dragonSideWave: Boolean,
    wukongDoubleStrike: Boolean,
    wukongSpin: Boolean,
    abilitiesOnly: Boolean = false,
): List<UpgradeOption> {
    val pool = mutableListOf<UpgradeOption>()
    listOf(
        UpgradeKind.BLADE_PATH to bladeLevel,
        UpgradeKind.FIREBALL_PATH to fireballLevel,
        UpgradeKind.RIFT_PATH to riftLevel,
        UpgradeKind.PULSE_PATH to pulseLevel,
        UpgradeKind.GUARDIAN_PATH to guardianLevel,
        UpgradeKind.BOSS_HUNTER_PATH to bossHunterLevel,
        UpgradeKind.SPIRIT_BOND_PATH to spiritBondLevel,
    ).forEach { (kind, level) -> upgradeOption(kind, level)?.let { pool += it } }

    when (spirit) {
        SpiritType.FOX -> {
            if (!foxAfterimage) upgradeOption(UpgradeKind.FOX_AFTERIMAGE, 0)?.let { pool += it }
            if (!foxDoubleDash) upgradeOption(UpgradeKind.FOX_DOUBLE_DASH, 0)?.let { pool += it }
        }
        SpiritType.DRAGON -> {
            if (!dragonBurn) upgradeOption(UpgradeKind.DRAGON_BURN, 0)?.let { pool += it }
            if (!dragonSideWave) upgradeOption(UpgradeKind.DRAGON_SIDE_WAVE, 0)?.let { pool += it }
        }
        SpiritType.WUKONG -> {
            if (!wukongDoubleStrike) upgradeOption(UpgradeKind.WUKONG_DOUBLE_STRIKE, 0)?.let { pool += it }
            if (!wukongSpin) upgradeOption(UpgradeKind.WUKONG_SPIN, 0)?.let { pool += it }
        }
    }

    return pool.filter { !abilitiesOnly || it.kind !in setOf(UpgradeKind.GUARDIAN_PATH, UpgradeKind.BOSS_HUNTER_PATH, UpgradeKind.SPIRIT_BOND_PATH) }.shuffled(random).take(3)
}

@Composable
private fun RunBackgroundMusic() {
    val context = LocalContext.current.applicationContext
    val lifecycleOwner = LocalLifecycleOwner.current
    val player = remember(context) {
        MediaPlayer.create(context, R.raw.rpg_run_theme)?.apply {
            isLooping = true
            setVolume(0.45f, 0.45f)
        }
    }

    DisposableEffect(player, lifecycleOwner) {
        fun startPlayback() {
            player ?: return
            runCatching {
                if (!player.isPlaying) player.start()
            }
        }

        fun pausePlayback() {
            player ?: return
            runCatching {
                if (player.isPlaying) player.pause()
            }
        }

        startPlayback()
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> startPlayback()
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> pausePlayback()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { player?.stop() }
            runCatching { player?.release() }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun SpiritSurvivorScreen(
    engineResult: EngineResult,
    meta: RpgMetaState,
    workshopPreparation: WorkshopRunPreparation? = null,
    onSelectSpirit: (SpiritType) -> Unit,
    onSaveRun: suspend (bestTimeSeconds: Int, kills: Int, crystals: Int, highestWave: Int, resources: ResourceBundle, ratLordDefeated: Boolean, moonfangHunterDefeated: Boolean, consumedPotionIds: List<String>, defeatedEchoId: String?, fallenHero: FallenHeroSnapshot) -> Boolean,
    onAbandonRun: () -> Unit = {},
    onRunActiveChange: (Boolean) -> Unit = {},
    startInRun: Boolean = false,
    selectedMap: RpgMapSelection = RpgMapSelection.AUTO,
    riftPactId: String = "druid_guidance",
    testLabMode: Boolean = false,
    practiceBossId: String? = null,
    expeditionLevel: Int? = null,
    expeditionEcho: ExpeditionEcho? = null,
    expeditionRunId: String = "",
    expeditionGeneration: Long = 0L,
    onExpeditionFinished: suspend (ExpeditionResult) -> Boolean = { false },
    onReturnToSettlement: () -> Unit = {},
) {
    val practiceBoss = BossId.entries.firstOrNull { it.name == practiceBossId }
    if (practiceBossId != null && practiceBoss == null) {
        StoryPanel(Modifier.fillMaxSize().padding(24.dp)) {
            Text("Неизвестный страж", color = StoryPalette.Cream)
            StoryActionButton("К стражам", { onRunActiveChange(false) })
        }
        return
    }
    // The persisted preparation is immutable for this run, even if inventory changes.
    val workshopBonuses = workshopPreparation?.bonuses ?: WorkshopRules.equipmentBonuses(meta)
    val workshopModifiers = remember(workshopBonuses) { SurvivorWorkshopModifiers.from(workshopBonuses) }
    val heroStats: HeroStats = remember(engineResult, workshopModifiers) {
        mapHeroStats(engineResult).let { base ->
            base.copy(
                maxHp = base.maxHp + workshopModifiers.maxHpBonus,
                damage = base.damage + workshopModifiers.attackBonus,
                moveSpeed = base.moveSpeed * workshopModifiers.moveSpeedMultiplier,
                critChance = (base.critChance + workshopModifiers.critChanceBonus).coerceAtMost(.55f),
                defense = 1f - (1f - base.defense) * workshopModifiers.incomingDamageMultiplier,
                cooldownFactor = base.cooldownFactor * workshopModifiers.cooldownMultiplier,
            )
        }
    }
    val workshopSummary = if (practiceBoss != null) "Тренировка · экипировка героя · без зелий" else survivorWorkshopSummary(workshopPreparation, meta)
    var seed by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var inRun by remember { mutableStateOf(startInRun) }
    var lastSummary by remember { mutableStateOf<String?>(null) }

    // Tribe MVP: experimental equipment system.
    // For now equipment affects only damage dealt to bosses.
    var tribeForgeBuilt by remember { mutableStateOf(false) }
    var bossHunterCharmEquipped by remember { mutableStateOf(false) }
    var localTribeCrystalsSpent by remember { mutableIntStateOf(0) }
    val tribeForgeCost = 120
    val availableTribeCrystals = (meta.crystals - localTribeCrystalsSpent).coerceAtLeast(0)
    val craftedForgeItemSet = remember(meta.craftedForgeItemIds) { meta.craftedForgeItemIds.toSet() }
    val craftedBossHunterCharmActive = "boss_hunter_charm" in craftedForgeItemSet
    val bossEquipmentDamageMultiplier = if (bossHunterCharmEquipped || craftedBossHunterCharmActive) 1.25f else 1f
    val activeRunPotions = remember(workshopPreparation?.potionId) {
        activeRunPotionsFrom(workshopPreparation?.potionId.orEmpty())
    }
    // Exactly one selected potion was already charged by beginWorkshopRun.
    val consumedPotionIds = emptyList<String>()

    val theme: BiomeTheme = remember(engineResult, seed, selectedMap) { chooseBiome(engineResult, seed, selectedMap) }
    val mapBackground: ImageBitmap = ImageBitmap.imageResource(id = rpgRunBackgroundRes(selectedMap))

    LaunchedEffect(inRun) {
        onRunActiveChange(inRun)
    }
    DisposableEffect(Unit) {
        onDispose { onRunActiveChange(false) }
    }

    if (inRun) {
        RunBackgroundMusic()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF050A12))
            .semantics { testTagsAsResourceId = true }
    ) {
        if (!inRun) {
            SpiritLobby(
                engineResult = engineResult,
                meta = meta,
                heroStats = heroStats,
                theme = theme,
                onSelectSpirit = onSelectSpirit,
                tribeForgeBuilt = tribeForgeBuilt,
                bossHunterCharmEquipped = bossHunterCharmEquipped,
                availableTribeCrystals = availableTribeCrystals,
                tribeForgeCost = tribeForgeCost,
                bossEquipmentDamageMultiplier = bossEquipmentDamageMultiplier,
                onBuildForge = {
                    if (!tribeForgeBuilt && availableTribeCrystals >= tribeForgeCost) {
                        localTribeCrystalsSpent += tribeForgeCost
                        tribeForgeBuilt = true
                        bossHunterCharmEquipped = true
                        lastSummary = "Tribe Forge built • Boss Hunter Charm equipped"
                    } else if (!tribeForgeBuilt) {
                        lastSummary = "Need ${tribeForgeCost - availableTribeCrystals} more crystals for Tribe Forge"
                    }
                },
                onToggleBossHunterCharm = {
                    if (tribeForgeBuilt) {
                        bossHunterCharmEquipped = !bossHunterCharmEquipped
                        lastSummary = if (bossHunterCharmEquipped) "Boss Hunter Charm equipped" else "Boss Hunter Charm unequipped"
                    }
                },
                onStart = {
                    lastSummary = null
                    seed = System.currentTimeMillis()
                    inRun = true
                },
                onReroll = { seed = System.currentTimeMillis() },
            )
        } else {
            SpiritRunView(
                spirit = meta.selectedSpirit,
                stats = heroStats,
                theme = theme,
                mapBackground = mapBackground,
                seed = seed,
                bossDamageMultiplier = bossEquipmentDamageMultiplier,
                runMaterialCapacity = if (expeditionLevel != null) 1_000_000_000 else when ((if (meta.storageBuilt) meta.storageLevel else 0).coerceIn(0, 7)) { 0 -> 25; 1 -> 100; 2 -> 250; 3 -> 500; 4 -> 1000; 5 -> 2000; 6 -> 4000; else -> 7500 },
                activeCombatKit = workshopPreparation?.combatKit ?: meta.activeCombatKit,
                activeRunPotions = activeRunPotions,
                workshopBonuses = workshopBonuses,
                workshopSummary = workshopSummary,
                enchantedSkillIds = meta.enchantedSkillIds,
                riftPactId = riftPactId,
                hunterTrainingLevel = meta.hunterTrainingLevel,
                hunterScoutBuffActive = meta.hunterScoutBuffActive,
                craftedForgeItemIds = meta.craftedForgeItemIds.filterNot { id -> WorkshopRules.gear.any { it.id == id } },
                testLabMode = testLabMode && practiceBoss == null,
                practiceBossId = practiceBoss,
                expeditionLevel = expeditionLevel, expeditionEcho = expeditionEcho,
                expeditionRunId = expeditionRunId, expeditionGeneration = expeditionGeneration,
                onExpeditionFinished = onExpeditionFinished, onReturnToSettlement = onReturnToSettlement,
                onCompleted = { summary, fallenHero ->
                    if (SurvivorWorldRules.rewardsAllowed(practiceBossId)) {
                        onSaveRun(summary.bestTimeSeconds, summary.kills, summary.crystals, summary.wave, summary.resources,
                            summary.ratLordDefeated, summary.moonfangHunterDefeated, consumedPotionIds, summary.defeatedEchoId, fallenHero)
                    } else true
                },
                onExit = { summary: RunSummary ->
                    if (startInRun) {
                        // Runs opened from the Rift Gate return directly to the parent Tribe screen.
                        // Do not reveal the legacy Spirit Survival lobby after a completed run.
                        onRunActiveChange(false)
                    } else {
                        lastSummary = summary.label
                        inRun = false
                    }
                },
                onBackToLobby = {
                    if (practiceBoss == null) onAbandonRun()
                    if (startInRun) onRunActiveChange(false) else inRun = false
                }
            )
        }
        if (!inRun) {
            lastSummary?.let { message: String ->
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp),
                    color = Color.Black.copy(alpha = 0.30f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = message,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        color = Color.White.copy(alpha = 0.86f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun SpiritLobby(
    engineResult: EngineResult,
    meta: RpgMetaState,
    heroStats: HeroStats,
    theme: BiomeTheme,
    onSelectSpirit: (SpiritType) -> Unit,
    tribeForgeBuilt: Boolean,
    bossHunterCharmEquipped: Boolean,
    availableTribeCrystals: Int,
    tribeForgeCost: Int,
    bossEquipmentDamageMultiplier: Float,
    onBuildForge: () -> Unit,
    onToggleBossHunterCharm: () -> Unit,
    onStart: () -> Unit,
    onReroll: () -> Unit,
) {
    val scroll = rememberScrollState()
    val spirit: SpiritType = meta.selectedSpirit
    val kit: SpiritKit = spirit.kit()
    val readiness = ((engineResult.scores.activityScore + engineResult.scores.hydrationScore + engineResult.scores.nutritionScore + engineResult.scores.sleepScore) / 4)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(scroll)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(34.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, kit.primaryColor.copy(alpha = 0.34f)),
            shadowElevation = 18.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                kit.primaryColor.copy(alpha = 0.24f),
                                Color(0xFF111A2D).copy(alpha = 0.98f),
                                Color(0xFF070A14).copy(alpha = 0.98f)
                            )
                        )
                    )
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("Spirit Survival", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Black)
                            Text(
                                "One-hand rift run powered by today's real activity loop.",
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = kit.primaryColor.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, kit.primaryColor.copy(alpha = 0.36f))
                        ) {
                            Text(
                                text = "READY $readiness%",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    SpiritHeroConsole(kit = kit, meta = meta, heroStats = heroStats, theme = theme)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        HudPill("Best ${meta.bestTimeSeconds}s")
                        HudPill("Wave ${meta.highestWave}")
                        HudPill("Runs ${meta.totalRuns}")
                    }
                }
            }
        }

        SpiritSelectorCard(
            selectedSpirit = spirit,
            onSelectSpirit = onSelectSpirit
        )

        BiomeIntelCard(
            theme = theme,
            onReroll = onReroll
        )

        TribeMvpCard(
            accent = kit.primaryColor,
            forgeBuilt = tribeForgeBuilt,
            bossHunterCharmEquipped = bossHunterCharmEquipped,
            availableCrystals = availableTribeCrystals,
            forgeCost = tribeForgeCost,
            bossDamageMultiplier = bossEquipmentDamageMultiplier,
            onBuildForge = onBuildForge,
            onToggleBossHunterCharm = onToggleBossHunterCharm
        )

        CombatMatrixCard(
            engineResult = engineResult,
            heroStats = heroStats,
            accent = kit.primaryColor
        )

        RiftButton(
            text = "Start Rift Run",
            modifier = Modifier.fillMaxWidth(),
            accent = kit.primaryColor,
            onClick = onStart
        )
        Spacer(Modifier.height(8.dp))
    }
}


@Composable
private fun TribeMvpCard(
    accent: Color,
    forgeBuilt: Boolean,
    bossHunterCharmEquipped: Boolean,
    availableCrystals: Int,
    forgeCost: Int,
    bossDamageMultiplier: Float,
    onBuildForge: () -> Unit,
    onToggleBossHunterCharm: () -> Unit,
) {
    val bonusPercent = ((bossDamageMultiplier - 1f) * 100f).toInt().coerceAtLeast(0)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = Color.Black.copy(alpha = 0.28f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.30f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Tribe Forge • MVP", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black)
                    Text(
                        "Experimental equipment. For now it affects only boss damage.",
                        color = Color.White.copy(alpha = 0.62f),
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }
                HudPill("Crystals $availableCrystals")
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = accent.copy(alpha = if (forgeBuilt) 0.16f else 0.10f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Boss Hunter Charm", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Black)
                        Text(
                            if (forgeBuilt) "+$bonusPercent% damage only against bosses" else "Build Tribe Forge to unlock boss-only equipment",
                            color = Color.White.copy(alpha = 0.62f),
                            fontSize = 11.sp
                        )
                    }
                    Surface(
                        modifier = Modifier.clickable(
                            enabled = forgeBuilt || availableCrystals >= forgeCost,
                            onClick = if (forgeBuilt) onToggleBossHunterCharm else onBuildForge
                        ),
                        shape = RoundedCornerShape(999.dp),
                        color = if (forgeBuilt && bossHunterCharmEquipped) accent.copy(alpha = 0.50f) else Color.White.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
                    ) {
                        Text(
                            text = when {
                                forgeBuilt && bossHunterCharmEquipped -> "Equipped"
                                forgeBuilt -> "Equip"
                                else -> "Build $forgeCost"
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }
    }
}


@Composable
private fun SpiritHeroConsole(
    kit: SpiritKit,
    meta: RpgMetaState,
    heroStats: HeroStats,
    theme: BiomeTheme,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = Color.Black.copy(alpha = 0.20f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                kit.primaryColor.copy(alpha = 0.42f),
                                kit.secondaryColor.copy(alpha = 0.16f),
                                Color.Transparent
                            )
                        ),
                        RoundedCornerShape(28.dp)
                    )
                    .border(1.dp, kit.primaryColor.copy(alpha = 0.35f), RoundedCornerShape(28.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(kit.emoji, fontSize = 44.sp)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(kit.title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black)
                Text(theme.title, color = theme.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = "${heroStats.bondName} • ${heroStats.bondScore}% bond",
                    color = Color(0xFFE0F2FE),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniStatChip("HP", heroStats.maxHp.toInt().toString(), ArcaneColors.Food)
                    MiniStatChip("DMG", heroStats.damage.toInt().toString(), kit.bulletColor)
                    MiniStatChip("SPD", heroStats.moveSpeed.toInt().toString(), ArcaneColors.Mood)
                }
                Text(
                    "Total kills ${meta.totalKills} • Crystals ${meta.crystals}",
                    color = Color.White.copy(alpha = 0.60f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun SpiritSelectorCard(
    selectedSpirit: SpiritType,
    onSelectSpirit: (SpiritType) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.Transparent,
        shape = RoundedCornerShape(30.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.11f)),
        shadowElevation = 10.dp
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF1A2442).copy(alpha = 0.98f),
                            Color(0xFF0D1324).copy(alpha = 0.98f)
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Choose Spirit", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black)
            SpiritType.values().toList().forEach { candidate: SpiritType ->
                val candidateKit: SpiritKit = candidate.kit()
                SpiritChoiceRow(
                    candidate = candidate,
                    kit = candidateKit,
                    selected = candidate == selectedSpirit,
                    onClick = { onSelectSpirit(candidate) }
                )
            }
        }
    }
}

@Composable
private fun SpiritChoiceRow(
    candidate: SpiritType,
    kit: SpiritKit,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = shape,
        color = if (selected) kit.primaryColor.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, if (selected) kit.primaryColor.copy(alpha = 0.58f) else Color.White.copy(alpha = 0.08f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(kit.primaryColor.copy(alpha = 0.16f), RoundedCornerShape(18.dp))
                    .border(1.dp, kit.primaryColor.copy(alpha = 0.28f), RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(kit.emoji, fontSize = 25.sp)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(kit.title, color = Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp)
                Text(kit.blurb, color = Color.White.copy(alpha = 0.66f), fontSize = 12.sp, lineHeight = 16.sp)
            }
            Text(
                text = if (selected) "ACTIVE" else "OPEN",
                color = if (selected) kit.primaryColor else Color.White.copy(alpha = 0.38f),
                fontWeight = FontWeight.Black,
                fontSize = 10.sp
            )
        }
    }
}

@Composable
private fun BiomeIntelCard(
    theme: BiomeTheme,
    onReroll: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.Transparent,
        shape = RoundedCornerShape(30.dp),
        border = BorderStroke(1.dp, theme.accent.copy(alpha = 0.32f)),
        shadowElevation = 10.dp
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(
                            theme.accent.copy(alpha = 0.16f),
                            Color(0xFF111A2D).copy(alpha = 0.98f),
                            Color(0xFF090E1C).copy(alpha = 0.98f)
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                    Text(theme.title, color = theme.accent, fontSize = 20.sp, fontWeight = FontWeight.Black)
                    Text(theme.subtitle, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
                Surface(
                    modifier = Modifier.clickable(onClick = onReroll),
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
                ) {
                    Text(
                        "Reroll",
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
            BiomePreview(theme = theme)
            Text(theme.description, color = Color.White.copy(alpha = 0.72f), fontSize = 13.sp, lineHeight = 18.sp)
            theme.mutators.forEach { line: String ->
                Text("• $line", color = Color.White.copy(alpha = 0.82f), fontSize = 13.sp, lineHeight = 18.sp)
            }
        }
    }
}

@Composable
private fun CombatMatrixCard(
    engineResult: EngineResult,
    heroStats: HeroStats,
    accent: Color,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.Transparent,
        shape = RoundedCornerShape(30.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.11f)),
        shadowElevation = 10.dp
    ) {
        Column(
            modifier = Modifier
                .background(Brush.verticalGradient(listOf(Color(0xFF17203A), Color(0xFF0B1020))))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Today → Combat Matrix", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black)
                    Text("Pet condition now directly changes combat feel", color = Color.White.copy(alpha = 0.58f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                Text("LIVE", color = accent, fontSize = 11.sp, fontWeight = FontWeight.Black)
            }
            StatRow("Mood → speed / crit", engineResult.scores.activityScore, ArcaneColors.Mood)
            StatRow("Hydration → regen / defense", engineResult.scores.hydrationScore, ArcaneColors.Hydration)
            StatRow("Food → HP / damage", engineResult.scores.nutritionScore, ArcaneColors.Food)
            StatRow("Energy → attack speed / cooldown", engineResult.scores.sleepScore, ArcaneColors.Energy)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = accent.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.22f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Pet Bond: ${heroStats.bondName} (${heroStats.bondScore}%)",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = heroStats.bondTagline,
                        color = Color.White.copy(alpha = 0.70f),
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                    Text(
                        text = "Enemy speed x${"%.2f".format(heroStats.enemyChallengeSpeedMultiplier)} • Sanctuary x${"%.2f".format(heroStats.sanctuaryHealMultiplier)} • Swamp ${"%.0f".format(heroStats.swampMoveFactor * 100f)}% speed",
                        color = Color.White.copy(alpha = 0.76f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = Color.White.copy(alpha = 0.06f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
            ) {
                Text(
                    text = "HP ${heroStats.maxHp.toInt()}  •  DMG ${heroStats.damage.toInt()}  •  SPD ${heroStats.moveSpeed.toInt()}  •  CDR x${"%.2f".format(heroStats.cooldownFactor)}",
                    modifier = Modifier.padding(14.dp),
                    color = Color.White.copy(alpha = 0.82f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

@Composable
private fun MiniStatChip(label: String, value: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.26f))
    ) {
        Text(
            text = "$label $value",
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
private fun BiomePreview(theme: BiomeTheme) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .background(Color.Black.copy(alpha = 0.12f), RoundedCornerShape(22.dp))
    ) {
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(theme.skyTop, theme.skyBottom)),
            size = size,
            cornerRadius = CornerRadius(40f, 40f)
        )
        val horizon = size.height * 0.62f
        var x = -80f
        while (x < size.width + 100f) {
            val bandHeight = 28f + ((x / 60f).toInt() % 3) * 10f
            drawRoundRect(
                color = if (((x / 60f).toInt() % 2) == 0) theme.groundA else theme.groundB,
                topLeft = Offset(x, horizon - bandHeight),
                size = Size(76f, size.height - horizon + bandHeight),
                cornerRadius = CornerRadius(18f, 18f)
            )
            x += 62f
        }
        repeat(5) { index ->
            val cx = 50f + index * (size.width - 100f) / 4f
            val h = 20f + (index % 3) * 18f
            drawCircle(theme.haze.copy(alpha = 0.22f), radius = 16f + h, center = Offset(cx, horizon - h))
            drawRoundRect(
                color = theme.accent.copy(alpha = 0.28f),
                topLeft = Offset(cx - 8f, horizon - h - 28f),
                size = Size(16f, 32f + h),
                cornerRadius = CornerRadius(12f, 12f)
            )
        }
        drawCircle(theme.accent.copy(alpha = 0.18f), radius = 54f, center = Offset(size.width * 0.84f, size.height * 0.24f))
        drawCircle(Color.White.copy(alpha = 0.10f), radius = 24f, center = Offset(size.width * 0.82f, size.height * 0.22f))
    }
}

@Composable
private fun StatRow(label: String, score: Int, accent: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
            Text("$score", color = accent, fontWeight = FontWeight.Black, fontSize = 12.sp)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .background(Color.White.copy(alpha = 0.10f), RoundedCornerShape(999.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((score / 100f).coerceIn(0f, 1f))
                    .height(10.dp)
                    .background(accent, RoundedCornerShape(999.dp))
            )
        }
    }
}

@Composable
private fun SpiritRunView(
    spirit: SpiritType,
    stats: HeroStats,
    theme: BiomeTheme,
    mapBackground: ImageBitmap,
    seed: Long,
    bossDamageMultiplier: Float,
    runMaterialCapacity: Int,
    activeCombatKit: CombatKit,
    activeRunPotions: List<ActiveRunPotion>,
    workshopBonuses: WorkshopBonuses,
    workshopSummary: String,
    enchantedSkillIds: List<String>,
    riftPactId: String,
    hunterTrainingLevel: Int,
    hunterScoutBuffActive: Boolean,
    craftedForgeItemIds: List<String>,
    testLabMode: Boolean,
    practiceBossId: BossId?,
    expeditionLevel: Int?,
    expeditionEcho: ExpeditionEcho?,
    expeditionRunId: String,
    expeditionGeneration: Long,
    onExpeditionFinished: suspend (ExpeditionResult) -> Boolean,
    onReturnToSettlement: () -> Unit,
    onCompleted: suspend (RunSummary, FallenHeroSnapshot) -> Boolean,
    onExit: (RunSummary) -> Unit,
    onBackToLobby: () -> Unit,
) {
    val legacyContext = LocalContext.current
    val legacyStore = remember { SurvivorLegacyStore(legacyContext) }
    val arenaFixture = if (BuildConfig.DEBUG && expeditionLevel != null) LocalExpeditionArenaFixture.current else null
    val expedition = remember(seed, expeditionLevel, arenaFixture) {
        arenaFixture?.session ?: expeditionLevel?.let { ExpeditionSession(it, seed, expeditionEcho) }
    }
    val expeditionArt = rememberExpeditionWorldArt()
    val previousHero = remember(seed, practiceBossId) { if (practiceBossId == null && expedition == null) legacyStore.load() else null }
    var previousHeroSpawned by remember(seed) { mutableStateOf(false) }
    val runLifecycle = LocalLifecycleOwner.current
    var lifecycleActive by remember { mutableStateOf(runLifecycle.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    val kit: SpiritKit = spirit.kit()
    val isMageCaster = activeCombatKit == CombatKit.MAGE_CASTER
    val hasHealingFlask = hasActivePotion(activeRunPotions, "minor_healing_flask")
    val hasSwampWalkerElixir = hasActivePotion(activeRunPotions, "swamp_walker_elixir")
    val hasThornGuardDraught = hasActivePotion(activeRunPotions, "thorn_guard_draught")
    val workshopDodgeChance = SurvivorWorkshopModifiers.from(workshopBonuses).dodgeChance
    val workshopPoisonDamageMultiplier = SurvivorWorkshopModifiers.from(workshopBonuses).incomingDamageMultiplier
    val activeSkillEnchantments = remember(enchantedSkillIds) { enchantedSkillIds.toSet() }
    val hasSpiritSkillEcho = hasSkillEnchant(activeSkillEnchantments, "spirit_skill_echo")
    val hasFlameRuneAmplifier = hasSkillEnchant(activeSkillEnchantments, "flame_rune_amplifier")
    val hasFrostRuneBinding = hasSkillEnchant(activeSkillEnchantments, "frost_rune_binding")
    val hasFocusChannel = hasSkillEnchant(activeSkillEnchantments, "focus_channel")
    val hasArcaneOverload = hasSkillEnchant(activeSkillEnchantments, "arcane_overload")
    val potionMoveSpeedMul = 1f // Workshop speed is part of the snapshotted HeroStats.
    val potionHazardDamageMul = if (hasThornGuardDraught) 0.72f else 1f
    val pactMoveSpeedMul = druidPactMoveSpeedMultiplier(riftPactId)
    val pactHazardDamageMul = druidPactHazardDamageMultiplier(riftPactId)
    val pactDamageTakenMul = druidPactDamageTakenMultiplier(riftPactId)
    val pactSpawnPressureMul = druidPactSpawnMultiplier(riftPactId)
    val pactLootChanceMul = druidPactLootMultiplier(riftPactId)
    val hunterLevel = hunterTrainingLevel.coerceIn(0, 5)
    val hunterScoutLootMul = if (hunterScoutBuffActive) 1.25f else 1f
    val hunterLootChanceMul = (1f + hunterLevel * 0.08f) * hunterScoutLootMul
    val hunterBossBonus = if (hunterLevel >= 3) 1 else 0
    val hunterNatureBonus = if (hunterLevel >= 4) 1 else 0
    val hunterRareBonus = if (hunterLevel >= 5) 1 else 0
    val activeForgeItems = remember(craftedForgeItemIds) { craftedForgeItemIds.toSet() }
    val forgeHeroDamageMultiplier = if ("iron_fang_ring" in activeForgeItems) 1.10f else 1f
    val forgeIncomingDamageMultiplier = 1f // Equipped armour is already applied to HeroStats.
    val forgeChampionDamageMultiplier = if ("champion_mark" in activeForgeItems) 1.15f else 1f
    val forgeWardenDamageMultiplier = 1f // Equipped weapons are already applied to HeroStats.
    val enchantCooldownMul = if (hasFocusChannel) 0.92f else 1f
    val effectiveCooldownFactor = stats.cooldownFactor * enchantCooldownMul
    val spiritSkillDamageMul = when {
        hasSpiritSkillEcho && hasArcaneOverload -> 1.18f
        hasSpiritSkillEcho -> 1.10f
        else -> 1f
    }
    val flameRuneDamageMul = when {
        hasFlameRuneAmplifier && hasArcaneOverload -> 1.22f
        hasFlameRuneAmplifier -> 1.14f
        else -> 1f
    }
    val frostRuneDamageMul = if (hasFrostRuneBinding) 1.08f else 1f
    val frostRuneControlMul = if (hasFrostRuneBinding) 1.28f else 1f
    val arcaneOverloadDamageMul = if (hasArcaneOverload) 1.12f else 1f
    val skill1Title = if (expedition != null) "Рывок" else if (isMageCaster) "Flame Rune" else "Rift"
    val skill2Title = if (expedition != null) "Щит" else if (isMageCaster) "Frost Rune" else "Fireball"
    val skill3Title = if (expedition != null) "Импульс" else if (isMageCaster) "Cast Spell" else "Push"
    val kitStatusText = if (isMageCaster) "Руны пламени и инея готовы" else null
    val worldWidth = expedition?.layout?.worldWidth ?: 2816f
    val worldHeight = expedition?.layout?.worldHeight ?: 4224f
    val random = remember(seed) { Random(seed) }
    val context = LocalContext.current
    val isDeadLake = theme.type == BiomeType.DEAD_LAKE
    // Decode the shared atlases once for the entire run, never per entity.
    val moonHeroAtlas = remember(context) { ImageBitmap.imageResource(context.resources, R.drawable.moon_hero_motion) }
    val moonEnemyAtlas = remember(context) { ImageBitmap.imageResource(context.resources, R.drawable.moon_enemy_atlas) }
    val moonHeroActions = remember(context) { ImageBitmap.imageResource(context.resources, R.drawable.moon_hero_action_motion) }
    val moonEnemyCombat = remember(context) { ImageBitmap.imageResource(context.resources, R.drawable.moon_enemy_combat_atlas) }
    val worldArt = rememberSurvivorWorldArt()
    val decorSprites = remember(theme.type) {
        loadDecorSprites(context, if (theme.type == BiomeType.DEAD_LAKE) "decor/dead_lake" else "decor/items")
    }
    val terrainSprites = remember { loadTerrainSprites(context) }
    val sanctuarySprites = remember { loadSanctuarySprites(context) }
    val obstacles = remember(seed, theme.type, practiceBossId) {
        if (expedition != null) emptyList() else if (practiceBossId == null) generateObstacles(seed, worldWidth, worldHeight, theme)
        else SurvivorWorldRules.practiceProps(worldWidth * .5f, worldHeight * .5f).map {
            ObstacleRect(it.x, it.y, it.width, it.height, ObstacleKind.valueOf(it.kind))
        }
    }
    val terrainZones = remember(seed, theme.type, practiceBossId) { if (practiceBossId == null && expedition == null) generateTerrainZones(seed, worldWidth, worldHeight, theme, obstacles) else emptyList() }
    val hazards = remember(seed, theme.type, practiceBossId) { if (practiceBossId == null && expedition == null) generateHazards(seed, worldWidth, worldHeight, theme) else emptyList() }
    val shrines = remember(seed, theme.type, sanctuarySprites.size, practiceBossId) { if (practiceBossId == null && expedition == null) generateShrines(seed, worldWidth, worldHeight, theme, sanctuarySprites.size, obstacles) else emptyList() }
    val decor = remember(seed, theme.type, decorSprites.size, practiceBossId) {
        if (expedition != null) emptyList() else generateDecor(seed, worldWidth, worldHeight, theme, decorSprites, obstacles, hazards, shrines)
    }

    // Cache the exact bases once. Healing shrines, loot and visual effects never enter this list.
    val solidObstacles = remember(obstacles) {
        obstacles.map { SurvivorSolidObject(it.kind.name,
            SurvivorWorldRules.objectGeometry(it.kind.name, it.x, it.y, it.width, it.height)) }
    }
    val solidDecor = remember(decor, decorSprites) {
        decor.mapIndexed { index, node ->
            decorSprites.getOrNull(node.spriteIndex)?.let { sprite ->
                val kind = SurvivorWorldRules.decorKind(index, sprite.assetName.contains("soul", ignoreCase = true))
                SurvivorSolidObject(kind, SurvivorWorldRules.decorGeometry(kind, node.anchor.x, node.anchor.y, node.worldHeight), index)
            }
        }
    }
    val expeditionSolids = remember(expedition?.phase, expedition?.objectives?.currentZoneId, expedition?.objectives?.currentZone?.roomIndex, expedition?.objectives?.bossDefeated) {
        expedition?.solidObjects().orEmpty()
    }
    val solidObjects = remember(solidObstacles, solidDecor, expeditionSolids) { solidObstacles + solidDecor.filterNotNull() + expeditionSolids }
    val latestSolidObjects by rememberUpdatedState(solidObjects)
    val mapFields = remember(expedition?.phase, expedition?.objectives?.currentZoneId, expedition?.objectives?.currentZone?.roomIndex) {
        expedition?.let(::expeditionFields).orEmpty()
    }
    val latestMapFields by rememberUpdatedState(mapFields)
    val healingAltar = remember(expedition) { expedition?.layout?.let { layout ->
        listOf(ExpeditionPoint(layout.start.x + 215f, layout.start.y - 155f),
            ExpeditionPoint(layout.start.x - 215f, layout.start.y - 155f),
            ExpeditionPoint(layout.start.x, layout.start.y - 240f), layout.start)
            .first { point -> layout.occluders.none { it.contains(point, 32f) } }
    } }
    var usedRunes by remember(seed) { mutableStateOf(setOf<String>()) }

    var player by remember {
        val start = arenaFixture?.start ?: expedition?.layout?.start
        mutableStateOf(start?.let { Vec2(it.x, it.y) } ?: Vec2(worldWidth / 2f, worldHeight / 2f))
    }
    var dragVector by remember { mutableStateOf(Vec2.Zero) }
    var hp by remember { mutableFloatStateOf(stats.maxHp) }
    var emergencyFlaskAvailable by remember(seed, hasHealingFlask) { mutableStateOf(hasHealingFlask) }
    var elapsed by remember { mutableFloatStateOf(0f) }
    var viewportSize by remember { mutableStateOf(Size(1080f, 1920f)) }
    var viewportCenter by remember { mutableStateOf(Vec2(1800f, 4330f)) }
    var wave by remember { mutableIntStateOf(1) }
    var banshiSpawned by remember { mutableStateOf(false) }
    var graveWardenSpawned by remember { mutableStateOf(false) }
    var swampMatriarchSpawned by remember { mutableStateOf(false) }
    var ratLordSpawned by remember { mutableStateOf(false) }
    var runeLichSpawned by remember { mutableStateOf(false) }
    var moonfangHunterSpawned by remember { mutableStateOf(false) }
    var banshiDefeatedAsBoss by remember { mutableStateOf(false) }
    var graveWardenDefeatedAsBoss by remember { mutableStateOf(false) }
    var swampMatriarchDefeatedAsBoss by remember { mutableStateOf(false) }
    var ratLordDefeatedAsBoss by remember { mutableStateOf(false) }
    var runeLichDefeatedAsBoss by remember { mutableStateOf(false) }
    var moonfangHunterDefeatedAsBoss by remember { mutableStateOf(false) }
    var lastChampionSpawnWave by remember { mutableIntStateOf(0) }
    var lastFallenBossSpawnWave by remember { mutableIntStateOf(0) }
    var bossBanner by remember { mutableStateOf<String?>(null) }
    var bossBannerTimer by remember { mutableFloatStateOf(0f) }
    var rpgToast by remember { mutableStateOf<String?>(null) }
    var rpgToastTimer by remember { mutableFloatStateOf(0f) }
    var level by remember { mutableIntStateOf(1) }
    var xp by remember { mutableIntStateOf(0) }
    var xpToNext by remember { mutableIntStateOf(20) }
    var kills by remember { mutableIntStateOf(0) }
    var defeatedEchoId by remember(seed) { mutableStateOf<String?>(null) }
    var crystals by remember { mutableIntStateOf(0) }
    var runResources by remember { mutableStateOf(ResourceBundle()) }
    var paused by remember { mutableStateOf(false) }
    LaunchedEffect(paused, lifecycleActive) {
        if (paused || !lifecycleActive) dragVector = Vec2.Zero
    }
    var showAbandonConfirmation by remember { mutableStateOf(false) }
    BackHandler { paused = true }
    DisposableEffect(runLifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            lifecycleActive = event == Lifecycle.Event.ON_RESUME ||
                (event != Lifecycle.Event.ON_PAUSE && event != Lifecycle.Event.ON_STOP && runLifecycle.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
            if (!lifecycleActive) paused = true
        }
        runLifecycle.lifecycle.addObserver(observer)
        onDispose { runLifecycle.lifecycle.removeObserver(observer) }
    }
    var runFinished by remember { mutableStateOf(false) }
    var practiceInitialized by remember { mutableStateOf(false) }
    var practiceVictory by remember { mutableStateOf(false) }
    var practiceOutcome by remember { mutableStateOf<String?>(null) }
    var exitSubmitted by remember { mutableStateOf(false) }
    var deathSummary by remember { mutableStateOf<RunSummary?>(null) }
    var fallenSnapshot by remember { mutableStateOf<FallenHeroSnapshot?>(null) }
    var expeditionResult by remember { mutableStateOf<ExpeditionResult?>(null) }
    val latestOnExpeditionFinished by rememberUpdatedState(onExpeditionFinished)
    var resultSaved by remember { mutableStateOf<Boolean?>(null) }
    var resultRetry by remember { mutableIntStateOf(0) }
    val latestOnCompleted by rememberUpdatedState(onCompleted)
    LaunchedEffect(deathSummary, expeditionResult, resultRetry) {
        if (expeditionResult != null) {
            resultSaved = try { latestOnExpeditionFinished(expeditionResult!!) } catch (cancelled: CancellationException) { throw cancelled } catch (_: Exception) { false }
            return@LaunchedEffect
        }
        if (practiceBossId != null) return@LaunchedEffect
        val summary = deathSummary ?: return@LaunchedEffect
        val fallen = fallenSnapshot ?: return@LaunchedEffect
        resultSaved = null
        resultSaved = try {
            latestOnCompleted(summary, fallen)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            false
        }
    }
    var riftCooldown by remember { mutableFloatStateOf(0f) }
    var shieldCooldown by remember { mutableFloatStateOf(0f) }
    val suspendedOverworld = remember(seed) { mutableListOf<Enemy>() }
    var fireballCooldown by remember { mutableFloatStateOf(0f) }
    var pulseCooldown by remember { mutableFloatStateOf(0f) }
    var riftCooldownBonus by remember { mutableFloatStateOf(0f) }
    var fireballCooldownBonus by remember { mutableFloatStateOf(0f) }
    var pulseCooldownBonus by remember { mutableFloatStateOf(0f) }
    var fireballDamageMul by remember { mutableFloatStateOf(1f) }
    var fireballRadiusMul by remember { mutableFloatStateOf(1f) }
    var twinFireball by remember { mutableStateOf(false) }
    var riftDamageMul by remember { mutableFloatStateOf(1f) }
    var riftDistanceMul by remember { mutableFloatStateOf(1f) }
    var pulseDamageMul by remember { mutableFloatStateOf(0f) }
    var pulseRadiusMul by remember { mutableFloatStateOf(1f) }
    var runRegenBonus by remember { mutableFloatStateOf(0f) }
    var damageTakenMul by remember(forgeIncomingDamageMultiplier) { mutableFloatStateOf(forgeIncomingDamageMultiplier) }
    var bossHunterDamageMul by remember { mutableFloatStateOf(1f) }
    var riftShieldTimer by remember { mutableFloatStateOf(0f) }
    var bladeLevel by remember { mutableIntStateOf(1) }
    var fireballLevel by remember { mutableIntStateOf(1) }
    var riftLevel by remember { mutableIntStateOf(1) }
    var pulseLevel by remember { mutableIntStateOf(1) }
    var guardianLevel by remember { mutableIntStateOf(0) }
    var bossHunterLevel by remember { mutableIntStateOf(0) }
    var spiritBondLevel by remember { mutableIntStateOf(0) }
    var fireballAimMode by remember { mutableStateOf(false) }
    var fireballRequest by remember { mutableStateOf<Vec2?>(null) }
    var mageRuneSequence by remember { mutableStateOf<List<MageRune>>(emptyList()) }
    var lastMoveDir by remember { mutableStateOf(Vec2(1f, 0f)) }
    var playerSlowTimer by remember { mutableFloatStateOf(0f) }
    var playerHeavySlowTimer by remember { mutableFloatStateOf(0f) }
    var playerBanshiSlowTimer by remember { mutableFloatStateOf(0f) }
    var banshiAutoFocusTimer by remember { mutableFloatStateOf(0f) }
    var playerStunTimer by remember { mutableFloatStateOf(0f) }
    var playerRootTimer by remember { mutableFloatStateOf(0f) }
    var playerRootDamageAccum by remember { mutableFloatStateOf(0f) }
    var playerRootBreakDamageThreshold by remember { mutableFloatStateOf(Float.POSITIVE_INFINITY) }
    var matriarchProximityTimer by remember { mutableFloatStateOf(0f) }
    var persistentPoisonActive by remember { mutableStateOf(false) }
    var timedPoisonTimer by remember { mutableFloatStateOf(0f) }
    var timedPoisonPercentPerSecond by remember { mutableFloatStateOf(0f) }
    var playerBleedTimer by remember { mutableFloatStateOf(0f) }
    var playerBleedPercentPerSecond by remember { mutableFloatStateOf(0f) }
    var huntersMarkTimer by remember { mutableFloatStateOf(0f) }
    var huntersMarkConsumed by remember { mutableStateOf(false) }
    val testBossChain = remember {
        listOf(
            BossId.SWAMP_MATRIARCH,
            BossId.RAT_LORD,
            BossId.MOONFANG_HUNTER,
            BossId.GRAVE_WARDEN,
            BossId.BANSHI,
            BossId.RUNE_LICH,
        )
    }
    var testBossChainIndex by remember(seed) { mutableIntStateOf(0) }
    var testGodMode by remember(seed) { mutableStateOf(false) }
    var testChainInitialized by remember(seed) { mutableStateOf(false) }
    var playerCastGlow by remember { mutableFloatStateOf(0f) }
    var playerHitVisualTimer by remember { mutableFloatStateOf(0f) }
    var playerVisualTravel by remember { mutableFloatStateOf(0f) }
    var playerVisualSpeed by remember { mutableFloatStateOf(0f) }
    var playerAttackVisualAge by remember { mutableFloatStateOf(10f) }
    var playerCastVisualAge by remember { mutableFloatStateOf(10f) }
    var playerActionDirection by remember { mutableStateOf(Vec2(1f, 0f)) }
    var playerVisualFacingLeft by remember { mutableStateOf(false) }
    var attackCooldown by remember { mutableFloatStateOf(0f) }
    var bonusHp by remember { mutableFloatStateOf(0f) }
    var damageMul by remember { mutableFloatStateOf(1f) }
    var attackSpeedMul by remember { mutableFloatStateOf(1f) }
    var moveSpeedMul by remember { mutableFloatStateOf(1f) }
    var critBonus by remember { mutableFloatStateOf(0f) }
    var foxAfterimage by remember { mutableStateOf(false) }
    var foxDoubleDash by remember { mutableStateOf(false) }
    var dragonBurn by remember { mutableStateOf(false) }
    var dragonSideWave by remember { mutableStateOf(false) }
    var wukongDoubleStrike by remember { mutableStateOf(false) }
    var wukongSpin by remember { mutableStateOf(false) }
    var levelUpChoices by remember { mutableStateOf<List<UpgradeOption>>(emptyList()) }
    var pendingLevelUps by remember { mutableIntStateOf(0) }
    var screenShake by remember { mutableFloatStateOf(0f) }
    val playerTrail = remember { mutableStateListOf<Pair<Vec2, Float>>() }
    val enemies = remember { mutableStateListOf<Enemy>() }
    val defeatedEnemyVisuals = remember { mutableStateListOf<DefeatedEnemyVisual>() }
    val pendingEnemySpawns = remember { mutableListOf<Enemy>() }
    val projectiles = remember { mutableStateListOf<Projectile>() }
    val enemySkillShots = remember { mutableStateListOf<EnemySkillShot>() }
    val pickups = remember { mutableStateListOf<Pickup>() }
    val particles = remember { mutableStateListOf<Particle>() }
    val damageNumbers = remember { mutableStateListOf<FloatingDamageNumber>() }
    val areaEffects = remember { mutableStateListOf<SkillAreaEffect>() }
    val bossTelegraphs = remember { mutableStateListOf<BossAoeTelegraph>() }
    val bossLineTelegraphs = remember { mutableStateListOf<BossLineTelegraph>() }
    val bossArcWaves = remember { mutableStateListOf<BossArcWave>() }
    val bossHomingChains = remember { mutableStateListOf<BossHomingChain>() }
    val bossGroundWaves = remember { mutableStateListOf<BossGroundWave>() }
    val destroyedSoulDecorIndices = remember(seed) { mutableStateListOf<Int>() }
    var walkCollisionBlocks by remember { mutableIntStateOf(0) }
    var dashCollisionBlocks by remember { mutableIntStateOf(0) }
    var lastCollisionKind by remember { mutableStateOf("NONE") }
    var lastCollisionFrom by remember { mutableStateOf(Vec2.Zero) }
    var lastCollisionDesired by remember { mutableStateOf(Vec2.Zero) }
    var lastCollisionResolved by remember { mutableStateOf(Vec2.Zero) }
    val playerCastEffects = remember { mutableStateListOf<PlayerCastEffect>() }

    // Performance guard: teleporting many enemies in one frame can create a main-thread spike.
    // This local budget is reset every simulation tick.
    var catchUpTeleportsThisFrame = 0

    fun isInsideObstacle(position: Vec2, radius: Float = 14f): Boolean {
        return SurvivorCollisionRules.firstBlocking(position.x, position.y, radius, latestSolidObjects, destroyedSoulDecorIndices) != null
    }

    fun combatArena() = expedition?.takeIf { it.phase == ExpeditionPhase.BOSS }?.layout?.bossArena

    fun clampCombatPoint(point: Vec2, radius: Float = 0f): Vec2 {
        val arena = combatArena() ?: return clampInsideWorld(point, worldWidth, worldHeight)
        val target = arena.clampActor(point.x, point.y, radius)
        return Vec2(target.x, target.y)
    }

    fun combatPointContains(point: Vec2): Boolean =
        combatArena()?.containsActor(point.x, point.y) ?: (point.x in 0f..worldWidth && point.y in 0f..worldHeight)

    fun lineAttackLength(line: BossLineTelegraph): Float {
        val arena = combatArena() ?: return line.length
        val direction = line.direction.normalized()
        return arena.clipAttackLength(line.origin.x, line.origin.y, direction.x, direction.y, line.length)
    }

    fun terrainAt(position: Vec2): TerrainKind? {
        return terrainZones.firstOrNull { zone ->
            isInsideTerrainByMask(position, zone, terrainSprites[zone.kind])
        }?.kind
    }

    fun terrainCircleIntersects(center: Vec2, radius: Float, kind: TerrainKind): Boolean {
        return terrainZones.any { zone ->
            zone.kind == kind && (zone.center - center).length() <= zone.radius + radius
        }
    }

    fun surroundTeleportPosition(enemyKind: EnemyKind): Vec2 {
        val forward = if (lastMoveDir.length() > 0.08f) lastMoveDir.normalized() else Vec2(0f, 1f)
        val side = Vec2(-forward.y, forward.x)
        repeat(14) {
            val roll = random.nextFloat()
            val sideSign = if (random.nextBoolean()) 1f else -1f
            val frontDistance: Float
            val sideOffset: Float
            when {
                roll < 0.56f -> {
                    // Front / front-diagonal spawn: farther away to preserve maneuvering space.
                    frontDistance = 1350f + random.nextFloat() * 320f
                    sideOffset = (random.nextFloat() * 2f - 1f) * 620f
                }
                roll < 0.88f -> {
                    // Side pressure with a forward bias, not directly behind the player.
                    frontDistance = 480f + random.nextFloat() * 520f
                    sideOffset = sideSign * (920f + random.nextFloat() * 380f)
                }
                else -> {
                    // Wider diagonal ring to create encirclement without unfair close spawns.
                    frontDistance = 1120f + random.nextFloat() * 360f
                    sideOffset = sideSign * (720f + random.nextFloat() * 520f)
                }
            }

            val candidate = clampInsideWorld(player + forward * frontDistance + side * sideOffset, worldWidth, worldHeight)
            val distanceFromPlayer = (candidate - player).length()
            if (distanceFromPlayer > 760f && !isInsideObstacle(candidate)) return candidate
        }

        val fallback = clampInsideWorld(player + forward * 1480f + side * ((random.nextFloat() * 2f - 1f) * 560f), worldWidth, worldHeight)
        return if (!isInsideObstacle(fallback)) fallback else clampInsideWorld(player + forward * 1380f, worldWidth, worldHeight)
    }

    fun burst(center: Vec2, color: Color, amount: Int, base: Float) {
        val maxParticles = 180
        val safeAmount = (maxParticles - particles.size).coerceIn(0, amount)
        repeat(safeAmount) {
            val angle = random.nextFloat() * 2f * PI.toFloat()
            val speed = base * (0.4f + random.nextFloat() * 0.8f)
            val life = 0.25f + random.nextFloat() * 0.35f
            particles += Particle(
                position = center,
                velocity = Vec2(cos(angle) * speed, sin(angle) * speed),
                color = color,
                size = 4f + random.nextFloat() * 8f,
                life = life,
                maxLife = life
            )
        }
    }

    fun facePlayerAction(direction: Vec2) {
        playerActionDirection = direction
        playerVisualFacingLeft = PresentationMotion.facingToward(0f, direction.x, playerVisualFacingLeft, .02f)
    }

    fun dealDamageToEnemy(enemy: Enemy, rawDamage: Float) {
        if (enemy.expeditionEcho != null && enemy.expeditionShieldTimer > 0f) return
        var equipmentAndUpgradeMultiplier = forgeHeroDamageMultiplier
        if (enemy.kind == EnemyKind.BOSS) {
            equipmentAndUpgradeMultiplier *= bossDamageMultiplier * bossHunterDamageMul
        }
        if (enemy.kind == EnemyKind.CHAMPION) {
            equipmentAndUpgradeMultiplier *= forgeChampionDamageMultiplier
        }
        if (enemy.bossId == BossId.GRAVE_WARDEN) {
            equipmentAndUpgradeMultiplier *= forgeWardenDamageMultiplier
        }
        val activeResistance = when {
            enemy.kind != EnemyKind.BOSS -> 0f
            enemy.temporaryResistanceZeroTimer > 0f -> 0f
            else -> enemy.baseDamageResistance.coerceIn(0f, 0.95f)
        }
        val finalDamage = rawDamage * equipmentAndUpgradeMultiplier * (1f - activeResistance)
        enemy.hp -= finalDamage
        if (finalDamage > 0f) enemy.visualHitAge = 0f
        if (damageNumbers.size < 70 && finalDamage >= 0.8f) {
            val jitter = Vec2((random.nextFloat() - 0.5f) * 26f, -enemy.radius * 0.82f)
            val color = when (enemy.kind) {
                EnemyKind.BOSS -> Color(0xFFFBBF24)
                EnemyKind.ELITE, EnemyKind.CHAMPION -> Color(0xFFFF8A3D)
                else -> Color.White
            }
            damageNumbers += FloatingDamageNumber(
                position = enemy.position + jitter,
                velocity = Vec2((random.nextFloat() - 0.5f) * 18f, -48f - random.nextFloat() * 18f),
                text = finalDamage.roundToInt().coerceAtLeast(1).toString(),
                color = color,
                isBossHit = enemy.kind == EnemyKind.BOSS,
                life = 0.74f,
                maxLife = 0.74f
            )
        }
    }

    fun catchUpTeleportIfNeeded(enemy: Enemy) {
        if (expedition != null) return
        if (catchUpTeleportsThisFrame >= 6) return

        val distanceFromPlayer = (enemy.position - player).length()
        val threshold = when (enemy.kind) {
            EnemyKind.BOSS -> 2300f
            EnemyKind.CHAMPION -> 2200f
            EnemyKind.ELITE -> 2050f
            else -> 1750f
        }
        if (distanceFromPlayer <= threshold) return

        enemy.position = surroundTeleportPosition(enemy.kind)
        enemy.facing = (player - enemy.position).normalized()
        enemy.dashWarmup = 0f
        enemy.dashTime = 0f
        enemy.dashDir = Vec2.Zero
        catchUpTeleportsThisFrame += 1
    }

    fun resolveTeleportDestination(position: Vec2): Vec2 {
        val arena = combatArena()
        val start = if (arena != null) clampCombatPoint(position, 64f) else position
        val resolved = SurvivorCollisionRules.move(start.x, start.y, start.x, start.y,
            worldWidth, worldHeight, latestSolidObjects, destroyedSoulDecorIndices)
        val end = Vec2(resolved.x, resolved.y)
        return if (arena != null) clampCombatPoint(end, 28f) else end
    }

    fun moveWithCollision(current: Vec2, desired: Vec2, dash: Boolean = false): Vec2 {
        val arena = combatArena()
        val target = if (arena != null) clampCombatPoint(desired, 14f) else desired
        val resolved = SurvivorCollisionRules.move(current.x, current.y, target.x, target.y,
            worldWidth, worldHeight, latestSolidObjects, destroyedSoulDecorIndices)
        val end = Vec2(resolved.x, resolved.y)
        val result = if (arena != null) clampCombatPoint(end, 14f) else end
        val blockedKind = resolved.blockedKind ?: if (target != desired) "ARENA_WALL" else null
        if (blockedKind != null && (desired - current).length() > .001f) {
            if (dash) dashCollisionBlocks++ else walkCollisionBlocks++
            lastCollisionKind = blockedKind
            lastCollisionFrom = current
            lastCollisionDesired = desired
            lastCollisionResolved = result
        }
        return result
    }


    fun bossDisplayName(bossId: BossId?): String = bossId?.let { survivorBossTitle(it.name) } ?: "Страж портала"


    fun offscreenSpawnPosition(distance: Float = 980f): Vec2 {
        val centerBias = player + Vec2(random.nextFloat() * 900f - 450f, random.nextFloat() * 900f - 450f)
        val side = random.nextInt(4)
        return when (side) {
            0 -> Vec2((centerBias.x).coerceIn(40f, worldWidth - 40f), (player.y - distance).coerceAtLeast(40f))
            1 -> Vec2((player.x + distance).coerceAtMost(worldWidth - 40f), (centerBias.y).coerceIn(40f, worldHeight - 40f))
            2 -> Vec2((centerBias.x).coerceIn(40f, worldWidth - 40f), (player.y + distance).coerceAtMost(worldHeight - 40f))
            else -> Vec2((player.x - distance).coerceAtLeast(40f), (centerBias.y).coerceIn(40f, worldHeight - 40f))
        }
    }

    fun scoutTargetSpeedForWave(currentWave: Int): Float {
        return when {
            currentWave <= 15 -> 120f + (currentWave - 1).coerceAtLeast(0) * (35f / 14f)
            currentWave <= 30 -> 155f + (currentWave - 15) * (45f / 15f)
            currentWave <= 50 -> 200f + (currentWave - 30) * (10f / 20f)
            else -> 210f
        }
    }

    fun createNormalEnemy(kind: EnemyKind, pos: Vec2): Enemy {
        val petChallengeSpeed = stats.enemyChallengeSpeedMultiplier
        val enemy = when (kind) {
            EnemyKind.SCOUT -> {
                val scoutHp = 16f * theme.enemyHpFactor + wave * 5f
                Enemy(pos, hp = scoutHp, maxHp = scoutHp, radius = 22f, speed = scoutTargetSpeedForWave(wave) * theme.enemySpeedFactor, color = Color(0xFF8B5CF6), kind = kind)
            }
            EnemyKind.CASTER -> Enemy(pos, hp = 24f * theme.enemyHpFactor + wave * 6f, maxHp = 24f * theme.enemyHpFactor + wave * 6f, radius = 24f, speed = ((64f + wave * 2f) * 1.4f) * theme.enemySpeedFactor * petChallengeSpeed, color = Color(0xFF22D3EE), kind = kind, attackCooldown = 1.2f + random.nextFloat() * 0.8f)
            EnemyKind.TANK -> Enemy(pos, hp = 40f * theme.enemyHpFactor + wave * 8f, maxHp = 40f * theme.enemyHpFactor + wave * 8f, radius = 32f, speed = ((45f + wave) * 1.4f) * theme.enemySpeedFactor * petChallengeSpeed, color = Color(0xFFF97316), kind = kind)
            EnemyKind.ELITE -> Enemy(pos, hp = 72f * theme.enemyHpFactor + wave * 12f, maxHp = 72f * theme.enemyHpFactor + wave * 12f, radius = 38f, speed = ((58f + wave * 1.5f) * 1.4f) * theme.enemySpeedFactor * petChallengeSpeed, color = theme.accent, kind = kind, dashCooldown = 1.2f + random.nextFloat() * 1.5f)
            EnemyKind.CHAMPION -> {
                val championHp = 115f * theme.enemyHpFactor + wave * 14f
                Enemy(pos, hp = championHp, maxHp = championHp, radius = 44f, speed = (78f + wave * 1.1f) * theme.enemySpeedFactor * petChallengeSpeed, color = Color(0xFFF43F5E), kind = kind, attackCooldown = 1.6f)
            }
            EnemyKind.BOSS -> Enemy(pos, hp = 160f * theme.enemyHpFactor + wave * 18f, maxHp = 160f * theme.enemyHpFactor + wave * 18f, radius = 48f, speed = ((42f + wave * 0.8f) * 1.15f) * theme.enemySpeedFactor * 3f, color = Color(0xFFF43F5E), kind = kind, attackCooldown = 1.6f)
        }

        if (kind != EnemyKind.BOSS) {
            val roll = random.nextFloat()
            enemy.surroundRole = when (kind) {
                EnemyKind.TANK -> when {
                    roll < 0.52f -> 0
                    roll < 0.68f -> 1
                    roll < 0.84f -> 2
                    else -> 3
                }
                EnemyKind.SCOUT -> when {
                    roll < 0.18f -> 0
                    roll < 0.48f -> 1
                    roll < 0.78f -> 2
                    else -> 3
                }
                EnemyKind.CASTER -> when {
                    roll < 0.20f -> 0
                    roll < 0.55f -> 1
                    roll < 0.90f -> 2
                    else -> 3
                }
                EnemyKind.ELITE, EnemyKind.CHAMPION -> when {
                    roll < 0.30f -> 0
                    roll < 0.55f -> 1
                    roll < 0.80f -> 2
                    else -> 3
                }
                EnemyKind.BOSS -> 0
            }
            enemy.surroundOffsetScale = 0.86f + random.nextFloat() * 0.28f
        }
        return enemy
    }

    fun createExpeditionMonster(pos: Vec2, index: Int = random.nextInt(1000)): Enemy {
        val definition = expedition!!.definition
        val family = definition.enemyFamilies[index.mod(definition.enemyFamilies.size)].name
        val kind = when (family) {
            "HEXER" -> EnemyKind.CASTER
            "GARGOYLE" -> EnemyKind.TANK
            "GOBLIN" -> if (index % 3 == 0) EnemyKind.ELITE else EnemyKind.SCOUT
            "MUSHROOM" -> EnemyKind.TANK
            else -> EnemyKind.SCOUT
        }
        val base = createNormalEnemy(kind, pos)
        val health = base.maxHp * definition.enemyHealthMultiplier
        return base.copy(hp = health, maxHp = health, visualLastHp = health, home = pos, expeditionFamily = family)
    }

    fun createBoss(bossId: BossId, pos: Vec2): Enemy {
        return when (bossId) {
            BossId.BANSHI -> {
                val hpValue = 980f * theme.enemyHpFactor + wave * 60f
                Enemy(
                    position = pos,
                    hp = hpValue,
                    maxHp = hpValue,
                    radius = 56f,
                    speed = (54f + wave * 0.52f) * theme.enemySpeedFactor * 3f,
                    color = Color(0xFF22D3EE),
                    kind = EnemyKind.BOSS,
                    bossId = bossId,
                    attackCooldown = 1.0f,
                    skillACooldown = 1.0f,
                    skillBCooldown = 2.8f,
                    skillCCooldown = 5.2f,
                    skillDCooldown = 6.6f
                )
            }
            BossId.GRAVE_WARDEN -> {
                val hpValue = 900f * theme.enemyHpFactor + wave * 55f
                Enemy(
                    position = pos,
                    hp = hpValue,
                    maxHp = hpValue,
                    radius = 58f,
                    speed = (44f + wave * 0.45f) * theme.enemySpeedFactor * 3f,
                    color = Color(0xFFB7A17A),
                    kind = EnemyKind.BOSS,
                    bossId = bossId,
                    attackCooldown = 1.0f,
                    skillACooldown = 1.2f,
                    skillBCooldown = 3.0f,
                    skillCCooldown = 5.0f,
                    skillDCooldown = 7.0f
                )
            }
            BossId.SWAMP_MATRIARCH -> {
                val hpValue = 1450f * theme.enemyHpFactor + wave * 70f
                Enemy(
                    position = pos,
                    hp = hpValue,
                    maxHp = hpValue,
                    radius = 66f,
                    speed = (38f + wave * 0.38f) * theme.enemySpeedFactor * 3f,
                    color = Color(0xFF22C55E),
                    kind = EnemyKind.BOSS,
                    bossId = bossId,
                    attackCooldown = 1.0f,
                    skillACooldown = 1.0f,
                    skillBCooldown = 3.2f,
                    skillCCooldown = 5.4f,
                    skillDCooldown = 8.0f
                )
            }
            BossId.RAT_LORD -> {
                val hpValue = 1320f * theme.enemyHpFactor + wave * 66f
                Enemy(
                    position = pos,
                    hp = hpValue,
                    maxHp = hpValue,
                    radius = 60f,
                    speed = (52f + wave * 0.52f) * theme.enemySpeedFactor * 3f,
                    color = Color(0xFFA3E635),
                    kind = EnemyKind.BOSS,
                    bossId = bossId,
                    attackCooldown = 1.0f,
                    skillACooldown = 1.0f,
                    skillBCooldown = 2.6f,
                    skillCCooldown = 4.8f,
                    skillDCooldown = 6.2f,
                    baseDamageResistance = 0.20f
                )
            }
            BossId.RUNE_LICH -> {
                val hpValue = 1780f * theme.enemyHpFactor + wave * 82f
                Enemy(
                    position = pos,
                    hp = hpValue,
                    maxHp = hpValue,
                    radius = 62f,
                    speed = (40f + wave * 0.40f) * theme.enemySpeedFactor * 3f,
                    color = Color(0xFF7C83FF),
                    kind = EnemyKind.BOSS,
                    bossId = bossId,
                    attackCooldown = 1.0f,
                    skillACooldown = 1.1f,
                    skillBCooldown = 2.8f,
                    skillCCooldown = 5.2f,
                    skillDCooldown = 7.4f
                )
            }
            BossId.MOONFANG_HUNTER -> {
                val hpValue = 2200f * theme.enemyHpFactor + wave * 92f
                Enemy(
                    position = pos,
                    hp = hpValue,
                    maxHp = hpValue,
                    radius = 58f,
                    speed = (68f + wave * 0.62f) * theme.enemySpeedFactor * 3f,
                    color = Color(0xFF9CA3AF),
                    kind = EnemyKind.BOSS,
                    bossId = bossId,
                    attackCooldown = 1.0f,
                    skillACooldown = 0.9f,
                    skillBCooldown = 2.4f,
                    skillCCooldown = 4.8f,
                    skillDCooldown = 6.4f
                )
            }
        }
    }

    fun activeBossExists(): Boolean = enemies.any { it.kind == EnemyKind.BOSS }

    fun clearBossEffects(bossId: BossId?) {
        if (bossId == null) return
        areaEffects.removeAll { it.sourceBossId == bossId }
        bossTelegraphs.removeAll { it.sourceBossId == bossId }
        bossLineTelegraphs.removeAll { it.sourceBossId == bossId }
        bossArcWaves.removeAll { it.sourceBossId == bossId }
        bossHomingChains.removeAll { it.sourceBossId == bossId }
        bossGroundWaves.removeAll { it.sourceBossId == bossId }
        enemySkillShots.removeAll { it.sourceBossId == bossId }
    }

    fun testBossSpawnPosition(): Vec2 {
        val candidates = listOf(
            player + Vec2(0f, -430f),
            player + Vec2(430f, 0f),
            player + Vec2(0f, 430f),
            player + Vec2(-430f, 0f),
        )
        return candidates
            .map { clampInsideWorld(it, worldWidth, worldHeight) }
            .firstOrNull { !isInsideObstacle(it) } ?: offscreenSpawnPosition(520f)
    }

    fun createTestMatriarchChampion(): Enemy {
        val candidates = listOf(
            player + Vec2(360f, 0f),
            player + Vec2(-360f, 0f),
            player + Vec2(0f, 360f),
            player + Vec2(0f, -360f),
        )
        val pos = candidates
            .map { clampInsideWorld(it, worldWidth, worldHeight) }
            .firstOrNull { !isInsideObstacle(it) } ?: offscreenSpawnPosition(520f)
        return createNormalEnemy(EnemyKind.CHAMPION, pos).also { champion ->
            champion.summonOwnerBossId = BossId.SWAMP_MATRIARCH
            champion.testLabMechanicUnit = true
            champion.attackCooldown = 1.2f
        }
    }

    fun switchTestBoss(targetIndex: Int, resetChain: Boolean = false) {
        if (!testLabMode || testBossChain.isEmpty()) return
        val normalizedIndex = ((targetIndex % testBossChain.size) + testBossChain.size) % testBossChain.size
        enemies.filter { it.kind == EnemyKind.BOSS }.mapNotNull { it.bossId }.distinct().forEach(::clearBossEffects)
        enemies.removeAll { it.kind == EnemyKind.BOSS || it.summonOwnerBossId != null || it.testLabMechanicUnit }
        pendingEnemySpawns.removeAll { it.kind == EnemyKind.BOSS || it.summonOwnerBossId != null || it.testLabMechanicUnit }
        playerSlowTimer = 0f
        playerHeavySlowTimer = 0f
        playerBanshiSlowTimer = 0f
        banshiAutoFocusTimer = 0f
        playerStunTimer = 0f
        playerRootTimer = 0f
        playerRootDamageAccum = 0f
        playerRootBreakDamageThreshold = Float.POSITIVE_INFINITY
        matriarchProximityTimer = 0f
        persistentPoisonActive = false
        timedPoisonTimer = 0f
        timedPoisonPercentPerSecond = 0f
        playerBleedTimer = 0f
        playerBleedPercentPerSecond = 0f
        huntersMarkTimer = 0f
        huntersMarkConsumed = false
        if (resetChain) {
            banshiDefeatedAsBoss = false
            graveWardenDefeatedAsBoss = false
            swampMatriarchDefeatedAsBoss = false
            ratLordDefeatedAsBoss = false
            runeLichDefeatedAsBoss = false
            moonfangHunterDefeatedAsBoss = false
        }
        testBossChainIndex = normalizedIndex
        val bossId = testBossChain[normalizedIndex]
        enemies += createBoss(bossId, testBossSpawnPosition())
        if (bossId == BossId.SWAMP_MATRIARCH) {
            enemies += createTestMatriarchChampion()
        }
        bossBanner = "TEST LAB • ${bossDisplayName(bossId)}"
        bossBannerTimer = 3f
        matriarchProximityTimer = 0f
        huntersMarkTimer = 0f
        huntersMarkConsumed = false
        testChainInitialized = true
    }

    fun createFallenBossMob(bossId: BossId, pos: Vec2): Enemy {
        val tankHpAtWave = 40f * theme.enemyHpFactor + wave * 8f
        val hpValue = tankHpAtWave * 3f
        val speedValue = when (bossId) {
            BossId.BANSHI -> (68f + wave * 0.78f) * theme.enemySpeedFactor * stats.enemyChallengeSpeedMultiplier
            BossId.GRAVE_WARDEN -> (58f + wave * 0.75f) * theme.enemySpeedFactor * stats.enemyChallengeSpeedMultiplier
            BossId.SWAMP_MATRIARCH -> (54f + wave * 0.70f) * theme.enemySpeedFactor * stats.enemyChallengeSpeedMultiplier
            BossId.RAT_LORD -> (66f + wave * 0.76f) * theme.enemySpeedFactor * stats.enemyChallengeSpeedMultiplier
            BossId.RUNE_LICH -> (56f + wave * 0.72f) * theme.enemySpeedFactor * stats.enemyChallengeSpeedMultiplier
            BossId.MOONFANG_HUNTER -> (78f + wave * 0.86f) * theme.enemySpeedFactor * stats.enemyChallengeSpeedMultiplier
        }
        val colorValue = when (bossId) {
            BossId.BANSHI -> Color(0xFF22D3EE)
            BossId.GRAVE_WARDEN -> Color(0xFFB7A17A)
            BossId.SWAMP_MATRIARCH -> Color(0xFF22C55E)
            BossId.RAT_LORD -> Color(0xFFA3E635)
            BossId.RUNE_LICH -> Color(0xFF7C83FF)
            BossId.MOONFANG_HUNTER -> Color(0xFF9CA3AF)
        }
        return Enemy(
            position = pos,
            hp = hpValue,
            maxHp = hpValue,
            radius = 48f,
            speed = speedValue,
            color = colorValue,
            kind = EnemyKind.CHAMPION,
            bossId = bossId,
            attackCooldown = 999f
        )
    }

    fun defeatedBossMobPool(): List<BossId> = buildList {
        if (banshiDefeatedAsBoss) add(BossId.BANSHI)
        if (swampMatriarchDefeatedAsBoss) add(BossId.SWAMP_MATRIARCH)
        if (ratLordDefeatedAsBoss) add(BossId.RAT_LORD)
        if (graveWardenDefeatedAsBoss) add(BossId.GRAVE_WARDEN)
        if (runeLichDefeatedAsBoss) add(BossId.RUNE_LICH)
        if (moonfangHunterDefeatedAsBoss) add(BossId.MOONFANG_HUNTER)
    }

    fun spawnFallenBossMob() {
        if (activeBossExists()) return
        val pool = defeatedBossMobPool()
        if (pool.isEmpty()) return
        val index = ((wave / 5).coerceAtLeast(0)) % pool.size
        val bossId = pool[index]
        val pos = offscreenSpawnPosition(distance = 1060f)
        val fallen = createFallenBossMob(bossId, pos)
        enemies += fallen
        bossBanner = "Fallen ${bossDisplayName(bossId)} returns"
        bossBannerTimer = 2.6f
        burst(pos, fallen.color.copy(alpha = 0.70f), 14, 105f)
    }

    fun nonBossEnemyCount(): Int = enemies.count { it.kind != EnemyKind.BOSS }

    fun trimNonBossEnemiesForBossFight(limit: Int = 24) {
        val extraEnemies = enemies
            .filter { it.kind != EnemyKind.BOSS }
            .sortedByDescending { (it.position - player).length() }
            .drop(limit)
        extraEnemies.forEach { enemies.remove(it) }
    }

    fun bossMinionBudget(): Int = when {
        wave >= 30 -> 44
        wave >= 20 -> 40
        else -> 36
    }

    fun spawnScheduledBoss(bossId: BossId): Boolean {
        // Only one boss should be active at a time. If a previous boss is still alive,
        // keep this boss pending instead of marking it as already spawned.
        if (activeBossExists()) return false
        trimNonBossEnemiesForBossFight(limit = 32)
        val boss = createBoss(bossId, offscreenSpawnPosition(distance = 1180f))
        enemies += boss
        bossBanner = "${bossDisplayName(bossId)} awakened"
        bossBannerTimer = 4.0f
        burst(boss.position, boss.color.copy(alpha = 0.95f), 24, 140f)
        screenShake = max(screenShake, 0.55f)
        return true
    }

    fun spawnWaveChampion() {
        if (wave <= 3 || activeBossExists()) return
        val pos = offscreenSpawnPosition(distance = 1040f)
        val champion = createNormalEnemy(EnemyKind.CHAMPION, pos).copy(attackCooldown = 1.2f)
        enemies += champion
        burst(pos, champion.color.copy(alpha = 0.75f), 10, 95f)
    }

    fun spawnEnemy() {
        val bossFight = activeBossExists()
        val enemyLimit = if (bossFight) {
            when {
                wave >= 30 -> 40
                wave >= 20 -> 36
                else -> 32
            }
        } else {
            when {
                wave >= 40 -> 150
                wave >= 20 -> 120
                else -> 78
            }
        }
        if (nonBossEnemyCount() > enemyLimit) return

        val pos = offscreenSpawnPosition()
        val eliteChance = min(18, 4 + wave)
        val roll = random.nextInt(100)
        val kind = when {
            roll < eliteChance -> EnemyKind.ELITE
            roll < 56 -> EnemyKind.SCOUT
            roll < 82 -> EnemyKind.CASTER
            else -> EnemyKind.TANK
        }
        val enemy = createNormalEnemy(kind, pos)
        enemies += enemy
        if (!bossFight) burst(pos, enemy.color.copy(alpha = 0.8f), 6, 75f)
    }



    fun castRift() {
        if (paused || levelUpChoices.isNotEmpty() || riftCooldown > 0f) return
        val dashDistance = (if (foxDoubleDash) 300f else 220f) * riftDistanceMul
        val dashDir = if (dragVector.length() > 0.1f) dragVector.normalized() else lastMoveDir
        facePlayerAction(dashDir)
        val startPosition = player
        playerTrail += player to 0.35f
        player = moveWithCollision(player, player + dashDir * dashDistance, dash = true)
        if (riftLevel >= 2) {
            enemies.forEach { enemy ->
                if (
                    enemy.hp > 0f &&
                    distanceToSegment(enemy.position, startPosition, player) <= enemy.radius + 26f
                ) {
                    dealDamageToEnemy(
                        enemy,
                        stats.damage * damageMul * 1.20f * riftDamageMul * spiritSkillDamageMul
                    )
                    enemy.hitFlash = max(enemy.hitFlash, 0.16f)
                    burst(enemy.position, Color(0xFF57B8FF), 6, 78f)
                }
            }
        }
        playerCastEffects += PlayerCastEffect(
            type = PlayerCastEffectType.RIFT,
            center = startPosition,
            direction = dashDir,
            radius = dashDistance,
            life = 0.15f,
            maxLife = 0.15f,
        )
        playerCastGlow = 0.15f
        playerCastVisualAge = 0f
        if (riftLevel >= 5) riftShieldTimer = max(riftShieldTimer, 1.4f)
        if (foxAfterimage) {
            enemies.forEach { enemy: Enemy ->
                if ((enemy.position - player).length() < 105f) {
                    dealDamageToEnemy(enemy, stats.damage * damageMul * 0.95f * riftDamageMul * spiritSkillDamageMul)
                    enemy.hitFlash = 0.16f
                }
            }
        }
        burst(player, Color(0xFF57B8FF), 18, 130f)
        screenShake = max(screenShake, 0.35f)
        val baseRiftCooldown = ((if (foxDoubleDash) 4.0f else 4.6f) - riftCooldownBonus).coerceAtLeast(2.0f)
        riftCooldown = baseRiftCooldown * effectiveCooldownFactor
    }

    fun castFireball(target: Vec2) {
        if (paused || levelUpChoices.isNotEmpty() || fireballCooldown > 0f) return
        facePlayerAction((target - player).normalized())
        val radius = 145f * fireballRadiusMul
        val blastTargets = if (twinFireball) {
            val side = Vec2(-lastMoveDir.y, lastMoveDir.x).normalized()
            listOf(target, clampInsideWorld(target + side * 92f, worldWidth, worldHeight))
        } else {
            listOf(target)
        }
        blastTargets.forEachIndexed { index, blastTarget ->
            val damageFactor = if (index == 0) 1.85f else 1.35f
            areaEffects += SkillAreaEffect(blastTarget, radius, 0.18f, 0.18f, Color(0xFF4FA8FF))
            playerCastEffects += PlayerCastEffect(
                type = PlayerCastEffectType.FIREBALL,
                center = player,
                target = blastTarget,
                radius = radius,
                life = 0.15f,
                maxLife = 0.15f,
            )
            enemies.forEach { enemy: Enemy ->
                if ((enemy.position - blastTarget).length() < radius) {
                    if (
                        enemy.kind == EnemyKind.BOSS &&
                        enemy.bossId == BossId.BANSHI &&
                        enemy.banshiSoulWailCastTimer > 0f
                    ) {
                        enemy.banshiSoulWailCastTimer = 0f
                        enemy.banshiSoulWailShotsRemaining = 0
                        enemy.banshiSoulWailShotTimer = 0f
                        enemy.skillACooldown = 10f
                        rpgToast = "SOUL WAIL INTERRUPTED • cooldown started"
                        rpgToastTimer = 2f
                        burst(enemy.position, Color(0xFFFFB020), 20, 135f)
                    }
                    dealDamageToEnemy(enemy, stats.damage * damageMul * damageFactor * fireballDamageMul * spiritSkillDamageMul)
                    enemy.hitFlash = 0.24f
                }
            }
            burst(blastTarget, Color(0xFF79C3FF), if (index == 0) 24 else 16, 180f)
        }
        playerCastGlow = 0.15f
        playerCastVisualAge = 0f
        screenShake = max(screenShake, 0.55f)
        val baseFireballCooldown = (7.0f - fireballCooldownBonus).coerceAtLeast(3.4f)
        fireballCooldown = baseFireballCooldown * effectiveCooldownFactor
    }

    fun castRepulse() {
        if (paused || levelUpChoices.isNotEmpty() || pulseCooldown > 0f) return
        val center = player
        val radius = 170f * pulseRadiusMul
        areaEffects += SkillAreaEffect(center, radius, 0.15f, 0.15f, Color(0xFF70D9FF))
        playerCastEffects += PlayerCastEffect(
            type = PlayerCastEffectType.PUSH,
            center = center,
            radius = radius,
            life = 0.15f,
            maxLife = 0.15f,
        )
        playerCastGlow = 0.15f
        playerCastVisualAge = 0f
        enemies.forEach { enemy: Enemy ->
            val delta = enemy.position - center
            val distance = delta.length()
            if (distance < radius) {
                val dir = if (distance < 0.001f) Vec2(1f, 0f) else delta.normalized()
                val push = 180f + (1f - distance / radius) * 120f
                val repelledIncorporealBanshi =
                    enemy.kind == EnemyKind.BOSS &&
                    enemy.bossId == BossId.BANSHI &&
                    (enemy.banshiChaseTimer > 0f || enemy.banshiChokeTimer > 0f)
                val bodyRadius = (enemy.radius * .6f).coerceIn(10f, 28f)
                val repelTarget = clampCombatPoint(enemy.position + dir * push, bodyRadius)
                val resolvedRepulse = SurvivorCollisionRules.move(
                    enemy.position.x, enemy.position.y, repelTarget.x, repelTarget.y,
                    worldWidth, worldHeight, latestSolidObjects, destroyedSoulDecorIndices, bodyRadius,
                )
                val repelled = Vec2(resolvedRepulse.x, resolvedRepulse.y)
                enemy.position = if (combatArena() != null) clampCombatPoint(repelled, bodyRadius) else repelled
                if (repelledIncorporealBanshi) {
                    enemy.banshiChaseTimer = 0f
                    enemy.banshiChokeTimer = 0f
                    enemy.stunTimer = max(enemy.stunTimer, 3f)
                    enemy.hp -= enemy.maxHp * 0.05f
                    enemy.hitFlash = 0.45f
                    banshiAutoFocusTimer = 3f
                    rpgToast = "BANSHI REPELLED • stunned 3s • -5% max HP"
                    rpgToastTimer = 2.2f
                    burst(enemy.position, Color(0xFFBAE6FD), 24, 160f)
                }
                if (pulseDamageMul > 0f) dealDamageToEnemy(enemy, stats.damage * damageMul * pulseDamageMul * spiritSkillDamageMul)
                enemy.hitFlash = max(enemy.hitFlash, 0.12f)
            }
        }
        burst(center, Color(0xFF8BE5FF), 18, 140f)
        screenShake = max(screenShake, 0.30f)
        pulseCooldown = (8.0f - pulseCooldownBonus).coerceAtLeast(4.8f) * effectiveCooldownFactor
    }


    fun mageComboName(sequence: List<MageRune>): String = when (sequence) {
        emptyList<MageRune>() -> "Arcane Spark"
        listOf(MageRune.FLAME) -> "Fire Bolt"
        listOf(MageRune.FROST) -> "Frost Bolt"
        listOf(MageRune.FLAME, MageRune.FLAME) -> "Flame Lance"
        listOf(MageRune.FROST, MageRune.FROST) -> "Ice Prison"
        listOf(MageRune.FLAME, MageRune.FROST) -> "Steam Burst"
        listOf(MageRune.FROST, MageRune.FLAME) -> "Shatter Bolt"
        else -> "Arcane Spark"
    }

    fun mageRuneText(sequence: List<MageRune>): String =
        sequence.joinToString(" + ") { if (it == MageRune.FLAME) "Flame" else "Frost" }.ifBlank { "No runes" }

    fun addMageRune(rune: MageRune) {
        if (!isMageCaster || paused || levelUpChoices.isNotEmpty()) return
        mageRuneSequence = (mageRuneSequence + rune).takeLast(2)
        playerCastGlow = 0.12f
        playerCastVisualAge = 0f
        val color = if (rune == MageRune.FLAME) Color(0xFFFF7A3D) else Color(0xFF67E8F9)
        burst(player, color, 8, 55f)
    }

    fun nearestMageTarget(): Vec2 {
        val nearest = enemies.minByOrNull { (it.position - player).length() }
        return nearest?.position ?: clampInsideWorld(player + lastMoveDir.normalized() * 420f, worldWidth, worldHeight)
    }

    fun castMageProjectile(target: Vec2, damageFactor: Float, speed: Float, radius: Float, color: Color, slowDuration: Float = 0f, life: Float = 1.35f) {
        val dir = (target - player).normalized()
        projectiles += Projectile(
            position = player,
            velocity = dir * speed,
            damage = stats.damage * damageMul * damageFactor,
            radius = radius,
            color = color,
            life = life,
            slowDuration = slowDuration,
        )
        playerCastEffects += PlayerCastEffect(
            type = PlayerCastEffectType.FIREBALL,
            center = player,
            target = target,
            radius = 80f,
            life = 0.12f,
            maxLife = 0.12f,
        )
        burst(player, color, 10, 72f)
    }

    fun castMageSpell() {
        if (!isMageCaster || paused || levelUpChoices.isNotEmpty() || fireballCooldown > 0f) return
        val sequence = mageRuneSequence
        val target = nearestMageTarget()
        facePlayerAction((target - player).normalized())
        val spellName = mageComboName(sequence)
        when (sequence) {
            emptyList<MageRune>() -> {
                castMageProjectile(target, damageFactor = 0.95f * arcaneOverloadDamageMul, speed = 650f, radius = 8f, color = Color(0xFFA78BFA), life = 1.15f)
                fireballCooldown = 1.15f * effectiveCooldownFactor
            }
            listOf(MageRune.FLAME) -> {
                castMageProjectile(target, damageFactor = 1.35f * flameRuneDamageMul, speed = 690f, radius = 9f, color = Color(0xFFFF7A3D))
                fireballCooldown = 1.65f * effectiveCooldownFactor
            }
            listOf(MageRune.FROST) -> {
                castMageProjectile(target, damageFactor = 1.05f * frostRuneDamageMul, speed = 620f, radius = 10f, color = Color(0xFF67E8F9), slowDuration = 1.5f * frostRuneControlMul)
                fireballCooldown = 1.75f * effectiveCooldownFactor
            }
            listOf(MageRune.FLAME, MageRune.FLAME) -> {
                castMageProjectile(target, damageFactor = 2.25f * flameRuneDamageMul * arcaneOverloadDamageMul, speed = 760f, radius = 13f, color = Color(0xFFFFB020), life = 1.45f)
                fireballCooldown = 2.65f * effectiveCooldownFactor
            }
            listOf(MageRune.FROST, MageRune.FROST) -> {
                val radius = 145f
                areaEffects += SkillAreaEffect(target, radius, 0.85f, 0.85f, Color(0xFF7DD3FC))
                enemies.forEach { enemy ->
                    if ((enemy.position - target).length() < radius) {
                        dealDamageToEnemy(enemy, stats.damage * damageMul * 1.15f * frostRuneDamageMul * arcaneOverloadDamageMul)
                        enemy.slowTimer = max(enemy.slowTimer, 2.25f * frostRuneControlMul)
                        enemy.hitFlash = 0.18f
                    }
                }
                burst(target, Color(0xFF7DD3FC), 22, 145f)
                screenShake = max(screenShake, 0.30f)
                fireballCooldown = 3.20f * effectiveCooldownFactor
            }
            listOf(MageRune.FLAME, MageRune.FROST) -> {
                val radius = 155f
                areaEffects += SkillAreaEffect(target, radius, 0.36f, 0.36f, Color(0xFFFFD166))
                enemies.forEach { enemy ->
                    if ((enemy.position - target).length() < radius) {
                        dealDamageToEnemy(enemy, stats.damage * damageMul * 1.65f * flameRuneDamageMul * arcaneOverloadDamageMul)
                        enemy.hitFlash = 0.22f
                    }
                }
                burst(target, Color(0xFFFFD166), 24, 175f)
                screenShake = max(screenShake, 0.45f)
                fireballCooldown = 2.85f * effectiveCooldownFactor
            }
            listOf(MageRune.FROST, MageRune.FLAME) -> {
                castMageProjectile(target, damageFactor = 1.75f * frostRuneDamageMul * flameRuneDamageMul, speed = 700f, radius = 12f, color = Color(0xFFBAE6FD), slowDuration = 1.8f * frostRuneControlMul, life = 1.35f)
                fireballCooldown = 2.35f * effectiveCooldownFactor
            }
            else -> {
                castMageProjectile(target, damageFactor = 0.95f * arcaneOverloadDamageMul, speed = 650f, radius = 8f, color = Color(0xFFA78BFA), life = 1.15f)
                fireballCooldown = 1.15f * effectiveCooldownFactor
            }
        }
        bossBanner = spellName
        bossBannerTimer = max(bossBannerTimer, 1.1f)
        mageRuneSequence = emptyList()
        playerCastGlow = 0.18f
        playerCastVisualAge = 0f
    }



    fun resourceDropForEnemy(enemy: Enemy): ResourceBundle = survivorMonsterLoot(
        kind = enemy.kind.name,
        bossId = enemy.bossId?.name,
        biome = theme.type.name,
        roll = random.nextInt(1000),
        rareChanceMultiplier = pactLootChanceMul * hunterLootChanceMul,
        hunterLevel = hunterLevel,
    )

    fun summonMinionNearBoss(boss: Enemy, kind: EnemyKind): Enemy? {
        val angle = random.nextFloat() * 2f * PI.toFloat()
        val distance = boss.radius + 70f + random.nextFloat() * 70f
        val radius = if (combatArena() != null) 28f else 14f
        val pos = clampCombatPoint(boss.position + Vec2(cos(angle) * distance, sin(angle) * distance), 64f)
        if (isInsideObstacle(pos, radius)) return null
        val summoned = createNormalEnemy(kind, pos).also { it.summonOwnerBossId = boss.bossId }
        pendingEnemySpawns += summoned
        return summoned
    }

    fun summonBanshiEliteAt(center: Vec2, owner: BossId): Enemy? {
        val angle = random.nextFloat() * 2f * PI.toFloat()
        val distance = 42f + random.nextFloat() * 54f
        val radius = if (combatArena() != null) 28f else 14f
        val pos = clampCombatPoint(center + Vec2(cos(angle), sin(angle)) * distance, 64f)
        if (isInsideObstacle(pos, radius)) return null
        val summoned = createNormalEnemy(EnemyKind.ELITE, pos).also { elite ->
            elite.summonOwnerBossId = owner
        }
        pendingEnemySpawns += summoned
        return summoned
    }

    fun summonEnhancedGraveCaster(boss: Enemy): Enemy? {
        val angle = random.nextFloat() * 2f * PI.toFloat()
        val distance = boss.radius + 90f + random.nextFloat() * 90f
        val radius = if (combatArena() != null) 28f else 14f
        val pos = clampCombatPoint(boss.position + Vec2(cos(angle), sin(angle)) * distance, 64f)
        if (isInsideObstacle(pos, radius)) return null
        val base = createNormalEnemy(EnemyKind.CASTER, pos)
        val summoned = base.copy(
            hp = base.maxHp * 2f,
            maxHp = base.maxHp * 2f,
            speed = base.speed * 1.30f,
            color = Color(0xFFD6C6A6),
            summonOwnerBossId = BossId.GRAVE_WARDEN,
            graveCasterEnhanced = true,
        )
        pendingEnemySpawns += summoned
        return summoned
    }

    fun clearCombatStateAfterRun() {
        enemies.clear()
        defeatedEnemyVisuals.clear()
        pendingEnemySpawns.clear()
        projectiles.clear()
        enemySkillShots.clear()
        pickups.clear()
        particles.clear()
        areaEffects.clear()
        bossTelegraphs.clear()
        bossLineTelegraphs.clear()
        bossArcWaves.clear()
        bossHomingChains.clear()
        bossGroundWaves.clear()
        playerTrail.clear()
        playerCastEffects.clear()
        levelUpChoices = emptyList()
        pendingLevelUps = 0
        fireballAimMode = false
        fireballRequest = null
        paused = true
        dragVector = Vec2.Zero
        screenShake = 0f
        playerSlowTimer = 0f
        playerHeavySlowTimer = 0f
        playerBanshiSlowTimer = 0f
        banshiAutoFocusTimer = 0f
        playerStunTimer = 0f
        playerRootTimer = 0f
        playerRootDamageAccum = 0f
        playerRootBreakDamageThreshold = Float.POSITIVE_INFINITY
        matriarchProximityTimer = 0f
        persistentPoisonActive = false
        timedPoisonTimer = 0f
        timedPoisonPercentPerSecond = 0f
        playerBleedTimer = 0f
        playerBleedPercentPerSecond = 0f
        huntersMarkTimer = 0f
        huntersMarkConsumed = false
        riftShieldTimer = 0f
    }

    fun runSummary(): RunSummary {
        val pactLabel = druidPactRunLabel(riftPactId)?.let { " • $it" } ?: ""
        val hunterScoutLabel = if (hunterScoutBuffActive) " • Hunter Scout +25%" else ""
        return RunSummary(
            bestTimeSeconds = elapsed.toInt(),
            kills = kills,
            crystals = if (expedition != null) crystals else 0,
            wave = wave,
            resources = runResources,
            defeatedEchoId = defeatedEchoId,
            ratLordDefeated = ratLordDefeatedAsBoss,
            moonfangHunterDefeated = moonfangHunterDefeatedAsBoss,
            label = "${theme.title}: ${elapsed.toInt()}s • kills $kills • ${runResources.summary()} • wave $wave$pactLabel$hunterScoutLabel"
        )
    }

    fun expeditionResources(): List<Int> = with(runResources) { listOf(wood, slime, stone, ironScrap, runeDust, spiritShard, toxicSpores, graveBone, wardenSeal, swampHeart, lichSigil) }

    fun expeditionSnapshot(): ExpeditionEcho = ExpeditionRules.normalizeEcho(ExpeditionEcho(
        id = "${expeditionRunId.ifBlank { seed.toString() }}-echo", levelId = expedition!!.definition.id,
        zoneId = expedition.objectives.currentZoneId, roomIndex = expedition.objectives.currentZone?.roomIndex ?: 0,
        x = player.x, y = player.y, bossDeath = expedition.phase == ExpeditionPhase.BOSS,
        name = "Прежний герой · ур. $level", heroLevel = level,
        maxHp = stats.maxHp + bonusHp, damage = stats.damage * damageMul * forgeHeroDamageMultiplier,
        moveSpeed = stats.moveSpeed * moveSpeedMul * potionMoveSpeedMul * pactMoveSpeedMul * theme.heroMoveFactor,
        attackInterval = (stats.attackInterval / attackSpeedMul).coerceAtLeast(.12f),
        critChance = (stats.critChance + critBonus).coerceIn(0f, .55f),
        regenPerSecond = stats.regenPerSecond + runRegenBonus, cooldownFactor = effectiveCooldownFactor,
        defense = (1f - (1f - stats.defense) * damageTakenMul).coerceIn(0f, .99f),
        abilityLevels = mapOf("blade" to bladeLevel, "fireball" to fireballLevel, "rift" to riftLevel,
            "pulse" to pulseLevel, "guardian" to guardianLevel, "bossHunter" to bossHunterLevel,
            "spiritBond" to spiritBondLevel, "foxAfterimage" to if (foxAfterimage) 1 else 0,
            "foxDoubleDash" to if (foxDoubleDash) 1 else 0, "dragonBurn" to if (dragonBurn) 1 else 0,
            "dragonSideWave" to if (dragonSideWave) 1 else 0, "wukongDoubleStrike" to if (wukongDoubleStrike) 1 else 0,
            "wukongSpin" to if (wukongSpin) 1 else 0),
        combatKit = activeCombatKit.name, createdAt = System.currentTimeMillis(),
        skillStats = mapOf(
            "baseDamage" to stats.damage, "projectileRadius" to (8f + (damageMul - 1f) * 2f),
            "fireballDamage" to (stats.damage * damageMul * 1.85f * fireballDamageMul * spiritSkillDamageMul * forgeHeroDamageMultiplier),
            "twinFireballDamage" to (stats.damage * damageMul * 1.35f * fireballDamageMul * spiritSkillDamageMul * forgeHeroDamageMultiplier),
            "fireballRadius" to (145f * fireballRadiusMul),
            "fireballCooldown" to ((7f - fireballCooldownBonus).coerceAtLeast(3.4f) * effectiveCooldownFactor),
            "riftDamage" to (if (riftLevel >= 2) stats.damage * damageMul * 1.2f * riftDamageMul * spiritSkillDamageMul * forgeHeroDamageMultiplier else 0f),
            "riftDistance" to ((if (foxDoubleDash) 300f else 220f) * riftDistanceMul),
            "riftCooldown" to (((if (foxDoubleDash) 4f else 4.6f) - riftCooldownBonus).coerceAtLeast(2f) * effectiveCooldownFactor),
            "afterimageDamage" to (if (foxAfterimage) stats.damage * damageMul * .95f * riftDamageMul * spiritSkillDamageMul * forgeHeroDamageMultiplier else 0f),
            "riftGuard" to (if (riftLevel >= 5) 1.4f else 0f),
            "pulseDamage" to (stats.damage * damageMul * pulseDamageMul * spiritSkillDamageMul * forgeHeroDamageMultiplier),
            "pulseRadius" to (170f * pulseRadiusMul),
            "pulseCooldown" to ((8f - pulseCooldownBonus).coerceAtLeast(4.8f) * effectiveCooldownFactor),
            "shieldCooldown" to (12f * effectiveCooldownFactor), "shieldDuration" to 1.6f,
            "burnDamage" to (if (dragonBurn && spirit == SpiritType.DRAGON) stats.damage * .22f * forgeHeroDamageMultiplier else 0f),
            "spinDamage" to (if (wukongSpin) stats.damage * damageMul * .22f * forgeHeroDamageMultiplier else 0f),
        ),
    ))

    fun finishExpedition(outcome: ExpeditionOutcome) {
        val session = expedition ?: return
        if (runFinished || expeditionResult != null) return
        val shadow = if (outcome == ExpeditionOutcome.DEATH) expeditionSnapshot() else null
        expeditionResult = ExpeditionResult(runId = expeditionRunId.ifBlank { "expedition-$seed" }, generation = expeditionGeneration,
            levelId = session.definition.id, outcome = outcome,
            resources = if (outcome == ExpeditionOutcome.ABANDON) List(11) { 0 } else expeditionResources(),
            crystals = crystals, kills = kills, elapsedSeconds = elapsed.toInt(), latestEcho = shadow, defeatedEchoId = defeatedEchoId,
            highestWave = wave, ratLordDefeated = ratLordDefeatedAsBoss, moonfangHunterDefeated = moonfangHunterDefeatedAsBoss,
            bossDefeated = session.objectives.bossDefeated)
        if (outcome == ExpeditionOutcome.DEATH) deathSummary = runSummary()
        runFinished = true
        clearCombatStateAfterRun()
    }

    fun activateExpedition(interaction: ExpeditionInteraction) {
        val session = expedition ?: return
        if (paused || runFinished || !interaction.enabled) return
        val before = session.phase
        val destination = session.activate(interaction)
        val after = session.phase
        if (destination != null) {
            if (before == ExpeditionPhase.OVERWORLD && after != ExpeditionPhase.OVERWORLD) {
                suspendedOverworld.clear(); suspendedOverworld.addAll(enemies.filter { it.hp > 0f })
            }
            if (before == ExpeditionPhase.ROOM && enemies.any { it.expeditionEcho != null && it.hp > 0f }) session.echoSpawned = false
            enemies.clear(); pendingEnemySpawns.clear(); projectiles.clear(); enemySkillShots.clear()
            bossTelegraphs.clear(); bossLineTelegraphs.clear(); bossArcWaves.clear(); bossGroundWaves.clear()
            bossHomingChains.clear()
            areaEffects.clear(); pickups.clear(); defeatedEnemyVisuals.clear()
            particles.clear(); playerTrail.clear(); damageNumbers.clear(); playerCastEffects.clear()
            if (after == ExpeditionPhase.OVERWORLD) { enemies.addAll(suspendedOverworld.filter { it.hp > 0f }); suspendedOverworld.clear() }
            player = Vec2(destination.x, destination.y); dragVector = Vec2.Zero
            playerRootTimer = 0f; playerStunTimer = 0f; persistentPoisonActive = false
            timedPoisonTimer = 0f; playerBleedTimer = 0f; huntersMarkTimer = 0f
        }
    }

    fun finishRunOnce() {
        if (runFinished || deathSummary != null) return
        if (practiceBossId != null) {
            runFinished = true
            practiceOutcome = "Поражение"
            clearCombatStateAfterRun()
            return
        }
        if (expedition != null) { hp = 0f; finishExpedition(ExpeditionOutcome.DEATH); return }
        val summary = runSummary()
        fallenSnapshot = EchoRules.normalize(FallenHeroSnapshot(
            id = seed.toString(), name = "Эхо героя · ур. $level", level = level,
            maxHp = stats.maxHp + bonusHp, damage = stats.damage * damageMul,
            moveSpeed = stats.moveSpeed * moveSpeedMul,
            bladeLevel = bladeLevel, fireballLevel = fireballLevel, riftLevel = riftLevel,
            survivedSeconds = elapsed.toInt(),
        ))
        hp = 0f
        runFinished = true
        clearCombatStateAfterRun()
        deathSummary = summary
    }

    fun triggerWolfHowl() {
        enemies.forEach { target ->
            if (target.kind != EnemyKind.BOSS) {
                target.moveSpeedBuffTimer = max(target.moveSpeedBuffTimer, 6f)
            }
        }
        rpgToast = "WOLF HOWL • enemies gain +40% speed"
        rpgToastTimer = 2.2f
        burst(player, Color(0xFFCBD5E1), 16, 125f)
    }

    fun consumeHuntersMarkOnCriticalHit() {
        if (huntersMarkTimer > 0f && !huntersMarkConsumed) {
            huntersMarkConsumed = true
            triggerWolfHowl()
        }
    }

    fun applyTimedPoison(percentPerSecond: Float, duration: Float) {
        timedPoisonPercentPerSecond = max(timedPoisonPercentPerSecond, percentPerSecond)
        timedPoisonTimer = max(timedPoisonTimer, duration)
    }

    fun applyPlayerHit(
        rawDamage: Float,
        minimumDamage: Float = 2f,
        stunDuration: Float = 0f,
        poisonPercentPerSecond: Float = 0f,
        poisonDuration: Float = 0f,
        criticalHit: Boolean = false,
        applyHuntersMark: Boolean = false,
    ) {
        if (expedition != null && riftShieldTimer > 0f) return
        if (rawDamage > 0f && workshopDodgeChance > 0f && random.nextFloat() < workshopDodgeChance) {
            rpgToast = "Уклонение"; rpgToastTimer = .7f
            return
        }
        if (rawDamage > 0f) {
            hp -= max(minimumDamage, rawDamage * ((1f - stats.defense) * damageTakenMul))
        }
        if (stunDuration > 0f) playerStunTimer = max(playerStunTimer, stunDuration)
        if (poisonPercentPerSecond > 0f) {
            if (poisonDuration.isInfinite()) persistentPoisonActive = true
            else applyTimedPoison(poisonPercentPerSecond, poisonDuration)
        }
        if (applyHuntersMark) {
            huntersMarkTimer = 3f
            huntersMarkConsumed = false
        }
        if (criticalHit) consumeHuntersMarkOnCriticalHit()
    }

    fun fireBossShot(
        origin: Vec2,
        direction: Vec2,
        speed: Float,
        damage: Float,
        radius: Float,
        color: Color,
        life: Float = 2.4f,
        slow: Float = 1.4f,
        sourceBossId: BossId? = null,
        poisonPercentPerSecond: Float = 0f,
        poisonDuration: Float = 0f,
        criticalHit: Boolean = false,
        homing: Boolean = false,
        activationDelay: Float = 0f,
    ) {
        if (enemySkillShots.size > 62) return
        enemySkillShots += EnemySkillShot(
            position = if (combatArena() != null) clampCombatPoint(origin, 14f) else origin,
            velocity = direction.normalized() * speed,
            damage = damage,
            radius = radius,
            color = color,
            life = life,
            slowDuration = slow,
            sourceBossId = sourceBossId,
            poisonPercentPerSecond = poisonPercentPerSecond,
            poisonDuration = poisonDuration,
            criticalHit = criticalHit,
            homing = homing,
            homingSpeed = speed,
            activationDelay = activationDelay,
        )
    }

    fun updateBossSkills(enemy: Enemy, dir: Vec2, dt: Float) {
        enemy.expeditionEcho?.let { shadow ->
            if (enemy.hp <= 0f) return
            val combat = ExpeditionRules.echoCombat(shadow)
            val skills = expeditionEchoSkills(shadow)
            enemy.hp = min(enemy.maxHp, enemy.hp + combat.regenPerSecond * dt)
            val abilities = combat.abilityLevels
            if (enemy.skillACooldown <= 0f) {
                val critical = if (random.nextFloat() < combat.critChance) 1.6f else 1f
                fun shadowShot(direction: Vec2, multiplier: Float = 1f) {
                    enemySkillShots += EnemySkillShot(enemy.position, direction * 540f,
                        combat.damage * critical * multiplier, skills.projectileRadius,
                        Color(0xFFC4A5FF), 1.2f, slowDuration = 0f, extraDamage = skills.burnDamage)
                }
                shadowShot(dir)
                if ((abilities["wukongDoubleStrike"] ?: 0) > 0) shadowShot(dir)
                if ((abilities["dragonSideWave"] ?: 0) > 0) {
                    val side = Vec2(-dir.y, dir.x)
                    shadowShot((dir + side * .34f).normalized(), .6f)
                    shadowShot((dir - side * .34f).normalized(), .6f)
                }
                enemy.skillACooldown = combat.attackInterval
            }
            if ((abilities["fireball"] ?: 0) > 0 && enemy.skillBCooldown <= 0f) {
                bossTelegraphs += BossAoeTelegraph(player, skills.fireballRadius, .65f, .65f,
                    skills.fireballDamage, Color(0xFFB794F6))
                if ((abilities["fireball"] ?: 0) >= 5) bossTelegraphs += BossAoeTelegraph(
                    player + Vec2(-dir.y, dir.x) * 92f, skills.fireballRadius, .85f, .85f,
                    skills.twinDamage, Color(0xFFB794F6))
                enemy.skillBCooldown = skills.fireballCooldown
            }
            if (enemy.bossCastCounterA == 1 && enemy.dashWarmup <= 0f) {
                val start = enemy.position
                val destination = start + enemy.dashDir * skills.riftDistance
                val resolved = SurvivorCollisionRules.move(start.x, start.y, destination.x, destination.y,
                    worldWidth, worldHeight, latestSolidObjects, destroyedSoulDecorIndices, 14f)
                enemy.position = Vec2(resolved.x, resolved.y)
                if (skills.riftDamage > 0f && distanceToSegment(player, start, enemy.position) <= 40f)
                    applyPlayerHit(skills.riftDamage, .01f)
                if (skills.afterimageDamage > 0f && (enemy.position - player).length() < 105f)
                    applyPlayerHit(skills.afterimageDamage, .01f)
                enemy.expeditionShieldTimer = max(enemy.expeditionShieldTimer, skills.riftGuard)
                enemy.bossCastCounterA = 0; enemy.visualAttackAge = 0f
                burst(enemy.position, Color(0xFFB794F6), 15, 100f)
            }
            if ((abilities["rift"] ?: 0) > 0 && enemy.skillCCooldown <= 0f && enemy.bossCastCounterA == 0) {
                enemy.dashDir = dir; enemy.dashWarmup = .55f; enemy.dashTime = 0f; enemy.bossCastCounterA = 1
                enemy.skillCCooldown = skills.riftCooldown
            }
            if ((abilities["pulse"] ?: 0) > 0 && enemy.skillDCooldown <= 0f) {
                val distance = (enemy.position - player).length()
                if (distance < skills.pulseRadius) {
                    val push = 180f + (1f - distance / skills.pulseRadius) * 120f
                    player = moveWithCollision(player, player + dir * push)
                    if (skills.pulseDamage > 0f) applyPlayerHit(skills.pulseDamage, .01f)
                    burst(enemy.position, Color(0xFFB794F6), 18, 140f)
                }
                enemy.skillDCooldown = skills.pulseCooldown
            }
            if (skills.spinDamage > 0f && (player - enemy.position).length() < 92f && random.nextFloat() < .22f)
                applyPlayerHit(skills.spinDamage, .01f)
            if (enemy.hp < enemy.maxHp * .7f && enemy.expeditionShieldCooldown <= 0f) {
                enemy.expeditionShieldTimer = max(enemy.expeditionShieldTimer, skills.shieldDuration)
                enemy.expeditionShieldCooldown = skills.shieldCooldown
            }
            return
        }
        enemy.legacyHero?.let { echo ->
            val echoCombat = EchoRules.combatFor(echo)
            if (enemy.skillACooldown <= 0f) {
                bossTelegraphs += BossAoeTelegraph(
                    center = player, radius = echoCombat.meleeRadius,
                    delay = 0.85f, maxDelay = 0.85f,
                    damage = echoCombat.meleeDamage, color = Color(0xFFB794F6),
                )
                enemy.skillACooldown = 3.2f
            }
            if (enemy.skillBCooldown <= 0f) {
                enemySkillShots += EnemySkillShot(
                    position = enemy.position, velocity = dir * 260f,
                    damage = echoCombat.projectileDamage, radius = 11f,
                    color = Color(0xFFC4A5FF), life = 2.5f,
                )
                enemy.skillBCooldown = echoCombat.projectileInterval
            }
            if (enemy.skillCCooldown <= 0f) {
                enemy.dashDir = dir
                enemy.dashWarmup = 0.65f
                enemy.dashTime = 0.14f
                enemy.skillCCooldown = echoCombat.dashInterval
            }
            return
        }
        val hpRatio = (enemy.hp / enemy.maxHp).coerceIn(0f, 1f)
        val phaseTwo = hpRatio <= 0.50f
        val phaseThree = hpRatio <= 0.25f

        fun safeBlinkNearPlayer(preferredDistance: Float = 540f): Vec2 {
            val away = (enemy.position - player).normalized().let { if (it.length() < 0.01f) Vec2(1f, 0f) else it }
            val side = Vec2(-away.y, away.x)
            val candidates = listOf(
                player + away * preferredDistance,
                player + (away + side * 0.55f).normalized() * preferredDistance,
                player + (away - side * 0.55f).normalized() * preferredDistance,
                player - side * preferredDistance,
                player + side * preferredDistance,
            )
            val bodyRadius = if (combatArena() != null) (enemy.radius * .6f).coerceIn(10f, 28f) else 14f
            return candidates
                .map { clampCombatPoint(it, 64f) }
                .firstOrNull { !isInsideObstacle(it, bodyRadius) } ?: enemy.position
        }

        when (enemy.bossId) {
            BossId.BANSHI -> {
                // Soul Wail: 1s interruptible cast, then expanding arcs that retarget before every shot.
                if (enemy.banshiSoulWailCastTimer > 0f) {
                    enemy.banshiSoulWailCastTimer = max(0f, enemy.banshiSoulWailCastTimer - dt)
                    if (enemy.banshiSoulWailCastTimer <= 0f) {
                        enemy.skillACooldown = 10f
                        enemy.banshiSoulWailShotsRemaining = when {
                            phaseThree -> 3
                            phaseTwo -> 2
                            else -> 1
                        }
                        enemy.banshiSoulWailShotTimer = 0f
                    }
                }
                if (enemy.banshiSoulWailShotsRemaining > 0) {
                    enemy.banshiSoulWailShotTimer -= dt
                    if (enemy.banshiSoulWailShotTimer <= 0f) {
                        val shotDir = (player - enemy.position).normalized().let { if (it.length() < 0.01f) enemy.facing else it }
                        bossArcWaves += BossArcWave(
                            origin = enemy.position,
                            direction = shotDir,
                            radius = 28f,
                            speed = 430f,
                            maxRadius = 760f,
                            thickness = 44f,
                            damage = 11.5f + wave * 0.42f,
                            color = Color(0xFF67E8F9),
                            sourceBossId = BossId.BANSHI,
                        )
                        enemy.facing = shotDir
                        enemy.banshiSoulWailShotsRemaining -= 1
                        enemy.banshiSoulWailShotTimer = 0.30f
                        burst(enemy.position, Color(0xFF67E8F9), 14, 100f)
                    }
                }
                if (
                    enemy.skillACooldown <= 0f &&
                    enemy.banshiSoulWailCastTimer <= 0f &&
                    enemy.banshiSoulWailShotsRemaining <= 0
                ) {
                    enemy.banshiSoulWailCastTimer = 1f
                    enemy.skillACooldown = 11f
                    enemy.facing = dir
                    rpgToast = "SOUL WAIL • interrupt with Fireball"
                    rpgToastTimer = 1.3f
                    burst(enemy.position, Color(0xFFA5F3FC), 12, 82f)
                }

                // Incorporeal Form replaces Wailing Shards.
                if (enemy.skillBCooldown <= 0f && enemy.banshiChaseTimer <= 0f && enemy.banshiChokeTimer <= 0f) {
                    enemy.banshiChaseTimer = 5f
                    enemy.skillBCooldown = 15f
                    rpgToast = "INCORPOREAL FORM • repel Banshi with Push"
                    rpgToastTimer = 1.8f
                    burst(enemy.position, Color(0xFFBAE6FD), 18, 125f)
                }

                // Soul Echoes: only a successful circular hit summons Elite monsters.
                if (enemy.skillCCooldown <= 0f && nonBossEnemyCount() < bossMinionBudget()) {
                    bossTelegraphs += BossAoeTelegraph(
                        center = clampCombatPoint(player),
                        radius = if (phaseThree) 138f else 124f,
                        delay = 0.82f,
                        maxDelay = 0.82f,
                        damage = 9.5f + wave * 0.34f,
                        color = Color(0xFF38BDF8),
                        sourceBossId = BossId.BANSHI,
                        summonEliteCountOnHit = if (phaseThree) 3 else 2,
                    )
                    enemy.skillCCooldown = 15f
                }

                // Mourning Drift remains unchanged.
                if (enemy.skillDCooldown <= 0f) {
                    areaEffects += SkillAreaEffect(
                        center = player,
                        maxRadius = if (phaseThree) 170f else 150f,
                        life = if (phaseThree) 1.2f else 0.9f,
                        maxLife = if (phaseThree) 1.2f else 0.9f,
                        color = Color(0xFF22D3EE),
                        slowDurationOnTouch = 0.9f,
                        damagePerSecond = if (phaseThree) 3.5f else 2.0f,
                    )
                    if ((player - enemy.position).length() < 320f || phaseThree) {
                        enemy.position = safeBlinkNearPlayer(if (phaseThree) 570f else 500f)
                        burst(enemy.position, Color(0xFFA5F3FC), 12, 92f)
                    }
                    enemy.skillDCooldown = if (phaseThree) 5.4f else 6.8f
                }
            }

            BossId.RAT_LORD -> {
                // Plague Swarm. Every third successful cast creates exactly one Broken Order Scout.
                if (enemy.skillACooldown <= 0f && nonBossEnemyCount() < bossMinionBudget()) {
                    val nextSuccessfulCast = enemy.bossCastCounterA + 1
                    val specialCast = nextSuccessfulCast % 3 == 0
                    val summonCount = if (phaseThree) 5 else if (phaseTwo) 4 else 3
                    var specialAssigned = false
                    var spawnedCount = 0
                    repeat(summonCount) {
                        val summoned = summonMinionNearBoss(enemy, EnemyKind.SCOUT)
                        if (summoned != null) {
                            spawnedCount += 1
                            if (specialCast && !specialAssigned) {
                                summoned.maxHp *= 3f
                                summoned.hp = summoned.maxHp
                                summoned.specialScoutActive = true
                                summoned.specialScoutTimer = 15f
                                specialAssigned = true
                            }
                        }
                    }
                    if (spawnedCount > 0) {
                        enemy.bossCastCounterA = nextSuccessfulCast
                        burst(enemy.position, Color(0xFFA3E635), 16, 104f)
                        enemy.skillACooldown = if (phaseThree) 5.0f else 6.4f
                    }
                }

                // Toxic Cloud remains as the boss's area-denial tool.
                if (enemy.skillBCooldown <= 0f) {
                    val side = Vec2(-dir.y, dir.x)
                    val targets = if (phaseTwo) listOf(player, player + side * 120f) else listOf(player)
                    targets.forEachIndexed { index, target ->
                        bossTelegraphs += BossAoeTelegraph(
                            center = clampCombatPoint(target),
                            radius = if (phaseThree) 142f else 126f,
                            delay = 0.58f + index * 0.10f,
                            maxDelay = 0.58f + index * 0.10f,
                            damage = 9.5f + wave * 0.38f,
                            color = Color(0xFFA3E635),
                            lingeringLife = if (phaseThree) 1.7f else 1.25f,
                            lingeringSlowDuration = 0.55f,
                            lingeringDamagePerSecond = if (phaseThree) 3.1f else 1.8f,
                            sourceBossId = BossId.RAT_LORD,
                        )
                    }
                    enemy.skillBCooldown = if (phaseThree) 3.4f else 4.4f
                }

                // Pursuing Orb replaces Verminous Scepter.
                if (enemy.skillCCooldown <= 0f) {
                    val orbCount = if (phaseTwo) 2 else 1
                    repeat(orbCount) { index ->
                        fireBossShot(
                            origin = enemy.position,
                            direction = (player - enemy.position).normalized(),
                            speed = if (phaseThree) 255f else 225f,
                            damage = 11f + wave * 0.34f,
                            radius = 25f,
                            color = Color(0xFFBEF264),
                            life = 5f + index * 1.5f,
                            slow = 0.35f,
                            sourceBossId = BossId.RAT_LORD,
                            homing = true,
                            activationDelay = if (index == 0) 0f else 1.5f,
                        )
                    }
                    enemy.skillCCooldown = 15f
                }

                // Escape Ring replaces Royal Command. Eight circles leave real gaps.
                // Phase two+ uses a provisional 1.25% max-HP-per-second DoT for balancing.
                if (enemy.skillDCooldown <= 0f) {
                    val ringCenter = player
                    val ringRadius = if (phaseThree) 178f else 166f
                    val zoneRadius = if (phaseThree) 46f else 42f
                    val angleOffset = random.nextFloat() * (PI.toFloat() / 4f)
                    repeat(8) { index ->
                        val angle = angleOffset + index * (2f * PI.toFloat() / 8f)
                        val zoneCenter = clampCombatPoint(ringCenter + Vec2(cos(angle), sin(angle)) * ringRadius)
                        bossTelegraphs += BossAoeTelegraph(
                            center = zoneCenter,
                            radius = zoneRadius,
                            delay = 0.82f,
                            maxDelay = 0.82f,
                            damage = 0f,
                            color = Color(0xFFFACC15),
                            lingeringLife = if (phaseThree) 3.0f else 2.5f,
                            lingeringDamagePerSecond = if (phaseTwo) (stats.maxHp + bonusHp) * 0.0125f else 0f,
                            lingeringStunDuration = 2f,
                            sourceBossId = BossId.RAT_LORD,
                            stunDurationOnHit = 2f,
                        )
                    }
                    enemy.skillDCooldown = if (phaseThree) 8.2f else 10f
                }
            }

            BossId.GRAVE_WARDEN -> {
                // Grave Slam: a traveling ground shockwave. Phase two and three fire two waves.
                if (enemy.graveSlamWavesRemaining > 0) {
                    enemy.graveSlamWaveTimer -= dt
                    if (enemy.graveSlamWaveTimer <= 0f) {
                        val waveDir = (player - enemy.position).normalized().let { if (it.length() < 0.01f) enemy.facing else it }
                        bossGroundWaves += BossGroundWave(
                            position = if (combatArena() != null) {
                                clampCombatPoint(enemy.position + waveDir * (enemy.radius + 20f), 14f)
                            } else enemy.position + waveDir * (enemy.radius + 20f),
                            direction = waveDir,
                            sourceBossId = BossId.GRAVE_WARDEN,
                            speed = 520f,
                            halfWidth = if (phaseThree) 82f else 70f,
                            damage = 13f + wave * 0.52f,
                            life = 1.65f,
                        )
                        enemy.facing = waveDir
                        enemy.graveSlamWavesRemaining -= 1
                        enemy.graveSlamWaveTimer = 0.30f
                        burst(enemy.position, Color(0xFFB7A17A), 16, 120f)
                        screenShake = max(screenShake, 0.38f)
                    }
                }
                if (enemy.skillACooldown <= 0f && enemy.graveSlamWavesRemaining <= 0) {
                    enemy.graveSlamWavesRemaining = if (phaseTwo) 2 else 1
                    enemy.graveSlamWaveTimer = 0f
                    enemy.skillACooldown = if (phaseThree) 2.8f else 3.6f
                }

                // Spectral Chains: a slower homing chain pursues the player for four seconds.
                if (
                    enemy.skillBCooldown <= 0f &&
                    bossHomingChains.none { it.sourceBossId == BossId.GRAVE_WARDEN }
                ) {
                    bossHomingChains += BossHomingChain(
                        position = enemy.position,
                        sourceBossId = BossId.GRAVE_WARDEN,
                        life = 4f,
                    )
                    enemy.skillBCooldown = if (phaseThree) 3.9f else 4.8f
                    burst(enemy.position, Color(0xFFD6C6A6), 12, 88f)
                }

                // Grave Guards: enhanced casters, vulnerable to Holy Fountain.
                if (enemy.skillCCooldown <= 0f && nonBossEnemyCount() < bossMinionBudget()) {
                    val summonCount = when {
                        phaseThree -> 8
                        phaseTwo -> 5
                        else -> 3
                    }
                    val availableSlots = (bossMinionBudget() - nonBossEnemyCount()).coerceAtLeast(0)
                    repeat(min(summonCount, availableSlots)) { summonEnhancedGraveCaster(enemy) }
                    burst(enemy.position, enemy.color.copy(alpha = 0.60f), 18, 110f)
                    enemy.skillCCooldown = if (phaseThree) 7.2f else 8.5f
                }

                // Warden Rush / Push remains unchanged.
                if (enemy.skillDCooldown <= 0f) {
                    enemy.dashWarmup = if (phaseThree) 0.28f else 0.36f
                    enemy.dashDir = dir
                    enemy.dashTime = if (phaseThree) 0.42f else 0.28f
                    enemy.skillDCooldown = if (phaseThree) 6.8f else 9.0f
                    burst(enemy.position, enemy.color.copy(alpha = 0.70f), 10, 80f)
                }
            }

            BossId.SWAMP_MATRIARCH -> {
                // Swamp Bloom leaves infected slow ground for the entire boss fight.
                if (enemy.skillACooldown <= 0f) {
                    val side = Vec2(-dir.y, dir.x)
                    val bloomTargets = when {
                        phaseThree -> listOf(player, player + side * 135f, player - side * 135f)
                        phaseTwo -> listOf(player, player + side * 120f)
                        else -> listOf(player)
                    }
                    bloomTargets.forEachIndexed { index, target ->
                        bossTelegraphs += BossAoeTelegraph(
                            center = clampCombatPoint(target),
                            radius = if (phaseThree) 148f else 136f,
                            delay = 0.72f + index * 0.10f,
                            maxDelay = 0.72f + index * 0.10f,
                            damage = 10f + wave * 0.44f,
                            color = Color(0xFF22C55E),
                            lingeringLife = 99_999f,
                            lingeringSlowDuration = 0.50f,
                            lingeringDamagePerSecond = 0f,
                            sourceBossId = BossId.SWAMP_MATRIARCH,
                            persistentUntilBossDeath = true,
                        )
                    }
                    enemy.skillACooldown = if (phaseThree) 2.7f else 3.2f
                }

                // Existing radial projectiles apply non-stacking 2% max-HP poison until cleansing.
                if (enemy.skillBCooldown <= 0f) {
                    val waves = if (phaseTwo) 2 else 1
                    repeat(waves) { waveIndex ->
                        val count = if (phaseThree) 12 else 8
                        repeat(count) { index ->
                            val angle = (index / count.toFloat()) * 2f * PI.toFloat() + waveIndex * 0.22f
                            fireBossShot(
                                origin = enemy.position,
                                direction = Vec2(cos(angle), sin(angle)),
                                speed = if (phaseThree) 320f else 285f,
                                damage = 6.5f + wave * 0.26f,
                                radius = 11f,
                                color = Color(0xFF86EFAC),
                                life = 3.0f,
                                slow = 0.35f,
                                sourceBossId = BossId.SWAMP_MATRIARCH,
                                poisonPercentPerSecond = 0.02f,
                                poisonDuration = Float.POSITIVE_INFINITY,
                            )
                        }
                    }
                    enemy.skillBCooldown = if (phaseThree) 4.7f else 5.6f
                }

                if (enemy.skillCCooldown <= 0f && nonBossEnemyCount() < bossMinionBudget()) {
                    val summonCount = if (phaseThree) 4 else 3
                    repeat(summonCount) {
                        summonMinionNearBoss(enemy, if (random.nextFloat() < 0.65f) EnemyKind.SCOUT else EnemyKind.CASTER)
                    }
                    burst(enemy.position, Color(0xFF86EFAC), 14, 90f)
                    enemy.skillCCooldown = if (phaseThree) 6.8f else 8.0f
                }

                // Root Snare is replaced by the passive five-second proximity binding mechanic.
                enemy.skillDCooldown = max(enemy.skillDCooldown, 1f)
            }

            BossId.RUNE_LICH -> {
                // Rune Blast: double cast after 50% HP.
                if (enemy.skillACooldown <= 0f) {
                    val side = Vec2(-dir.y, dir.x)
                    val targets = if (phaseTwo) listOf(player, player + side * 115f) else listOf(player)
                    targets.forEachIndexed { index, target ->
                        bossTelegraphs += BossAoeTelegraph(
                            center = clampCombatPoint(target),
                            radius = if (phaseThree) 134f else 126f,
                            delay = 0.58f + index * 0.12f,
                            maxDelay = 0.58f + index * 0.12f,
                            damage = 12f + wave * 0.50f,
                            color = Color(0xFF7C83FF),
                        )
                    }
                    enemy.skillACooldown = if (phaseThree) 2.5f else 3.0f
                }

                // Arcane Fan: 5 bolts -> 7 bolts, then double fan in enrage.
                if (enemy.skillBCooldown <= 0f) {
                    val baseAngle = atan2(dir.y, dir.x)
                    val fanCount = if (phaseTwo) 7 else 5
                    val fanWaves = if (phaseThree) 2 else 1
                    repeat(fanWaves) { waveIndex ->
                        val spread = if (phaseTwo) 0.72f else 0.46f
                        repeat(fanCount) { index ->
                            val t = if (fanCount == 1) 0f else index / (fanCount - 1f)
                            val offset = -spread + spread * 2f * t + waveIndex * 0.10f
                            val a = baseAngle + offset
                            fireBossShot(enemy.position, Vec2(cos(a), sin(a)), if (phaseThree) 385f else 345f, 7.8f + wave * 0.30f, 12f, Color(0xFF93A4FF), 2.8f, 1.7f)
                        }
                    }
                    enemy.skillBCooldown = if (phaseThree) 3.6f else 4.6f
                }

                // Rune Thralls: limited to avoid overwhelming the test build.
                if (enemy.skillCCooldown <= 0f && nonBossEnemyCount() < bossMinionBudget()) {
                    repeat(if (phaseThree) 3 else 2) { summonMinionNearBoss(enemy, if (random.nextFloat() < 0.7f) EnemyKind.CASTER else EnemyKind.ELITE) }
                    burst(enemy.position, Color(0xFF8B5CF6), 16, 104f)
                    enemy.skillCCooldown = if (phaseThree) 7.0f else 8.2f
                }

                // Rune Prison + Phase Step: slows the player and blinks away if too close.
                if (enemy.skillDCooldown <= 0f) {
                    areaEffects += SkillAreaEffect(
                        center = player,
                        maxRadius = 180f,
                        life = if (phaseThree) 1.2f else 0.95f,
                        maxLife = if (phaseThree) 1.2f else 0.95f,
                        color = Color(0xFF6D5BFF),
                        slowDurationOnTouch = 0.85f,
                        damagePerSecond = if (phaseThree) 4.4f else 2.4f,
                    )
                    if ((player - enemy.position).length() < 300f || phaseThree) {
                        enemy.position = safeBlinkNearPlayer(if (phaseThree) 600f else 520f)
                        burst(enemy.position, Color(0xFF93A4FF), 14, 100f)
                        val baseAngle = atan2((player - enemy.position).y, (player - enemy.position).x)
                        repeat(if (phaseThree) 7 else 5) { index ->
                            val spread = if (phaseThree) 0.66f else 0.44f
                            val t = index / ((if (phaseThree) 7 else 5) - 1f)
                            val a = baseAngle - spread + spread * 2f * t
                            fireBossShot(enemy.position, Vec2(cos(a), sin(a)), 355f, 7.2f + wave * 0.25f, 11f, Color(0xFFB4B8FF), 2.6f, 1.5f)
                        }
                    }
                    enemy.skillDCooldown = if (phaseThree) 5.8f else 7.2f
                }
            }

            BossId.MOONFANG_HUNTER -> {
                // Moon Pounce targets a fixed point ahead of movement; boss distance is irrelevant.
                if (enemy.skillACooldown <= 0f) {
                    val forward = if (lastMoveDir.length() < 0.05f) dir else lastMoveDir.normalized()
                    val leadDistance = when {
                        phaseThree -> 220f
                        phaseTwo -> 165f
                        else -> 110f
                    }
                    val pounceTarget = clampCombatPoint(player + forward * leadDistance, 64f)
                    val telegraphDelay = when {
                        phaseThree -> 0.44f
                        phaseTwo -> 0.52f
                        else -> 0.60f
                    }
                    val travelTime = ((pounceTarget - enemy.position).length() / (430f * 3f)).coerceIn(0.12f, 0.52f)
                    bossTelegraphs += BossAoeTelegraph(
                        center = pounceTarget,
                        radius = when {
                            phaseThree -> 132f
                            phaseTwo -> 124f
                            else -> 116f
                        },
                        delay = telegraphDelay,
                        maxDelay = telegraphDelay,
                        damage = 13f + wave * 0.46f,
                        color = Color(0xFFBFC7D5),
                        sourceBossId = BossId.MOONFANG_HUNTER,
                        criticalHit = true,
                    )
                    enemy.dashWarmup = (telegraphDelay - travelTime).coerceAtLeast(0f)
                    enemy.dashDir = (pounceTarget - enemy.position).normalized()
                    enemy.dashTime = travelTime
                    enemy.skillACooldown = 8f
                    burst(enemy.position, Color(0xFFC7D2FE), 10, 82f)
                }

                // Cleaving Line replaces Fang Dash.
                if (enemy.skillBCooldown <= 0f) {
                    bossLineTelegraphs += BossLineTelegraph(
                        origin = enemy.position,
                        direction = dir,
                        length = if (phaseThree) 1160f else 1040f,
                        halfWidth = if (phaseThree) 54f else 46f,
                        trackingTime = 1f,
                        maxTrackingTime = 1f,
                        lockedDelay = 0.3f,
                        maxLockedDelay = 0.3f,
                        damage = 11.5f + wave * 0.38f,
                        sourceBossId = BossId.MOONFANG_HUNTER,
                        color = Color(0xFFFF334D),
                        bleedPercentPerSecond = 0.02f,
                        bleedDuration = 3f,
                        slowDuration = 0.5f,
                    )
                    enemy.skillBCooldown = if (phaseThree) 5.2f else 6.4f
                }

                // Wolf Shades is removed; Wolf Howl is event-driven by a marked critical hit.
                enemy.skillCCooldown = max(enemy.skillCCooldown, 1f)

                if (enemy.skillDCooldown <= 0f) {
                    bossTelegraphs += BossAoeTelegraph(
                        center = player,
                        radius = if (phaseThree) 150f else 128f,
                        delay = 0.64f,
                        maxDelay = 0.64f,
                        damage = 8.5f + wave * 0.26f,
                        color = Color(0xFFFF4D6D),
                        lingeringLife = if (phaseThree) 1.4f else 1.0f,
                        lingeringSlowDuration = 0.45f,
                        lingeringDamagePerSecond = if (phaseThree) 2.6f else 1.5f,
                        sourceBossId = BossId.MOONFANG_HUNTER,
                        stunDurationOnHit = 0.5f,
                        applyHuntersMark = true,
                    )
                    enemy.skillDCooldown = 7f
                }
            }

            else -> {
                if (enemy.attackCooldown <= 0f) {
                    bossTelegraphs += BossAoeTelegraph(
                        center = player,
                        radius = 88f,
                        delay = 0.50f,
                        maxDelay = 0.50f,
                        damage = 7.5f + wave * 0.45f
                    )
                    enemy.attackCooldown = 1.2f
                }
            }
        }
    }

    LaunchedEffect(seed, paused, lifecycleActive) {
        val stepClock = SurvivorStepClock()
        if (exitSubmitted || runFinished) return@LaunchedEffect
        if (practiceBossId != null && !practiceInitialized) {
            practiceInitialized = true
            val position = clampInsideWorld(player + Vec2(0f, -310f), worldWidth, worldHeight)
            val boss = createBoss(practiceBossId, position)
            val duelHp = SurvivorWorldRules.practiceBossHp(boss.maxHp)
            enemies += boss.copy(hp = duelHp, maxHp = duelHp, visualLastHp = duelHp)
            bossBanner = "${bossDisplayName(practiceBossId)} · тренировка без наград"
            bossBannerTimer = 4f
        }
        if (practiceBossId == null && expedition == null && enemies.isEmpty()) repeat(18) { spawnEnemy() }
        if (testLabMode && !testChainInitialized) switchTestBoss(0, resetChain = true)
        while (!runFinished && !exitSubmitted) {
            if (practiceVictory) {
                runFinished = true
                practiceOutcome = "Победа"
                clearCombatStateAfterRun()
                return@LaunchedEffect
            }
            if (hp <= 0f) {
                if (testLabMode && testGodMode) {
                    hp = stats.maxHp + bonusHp
                } else {
                    finishRunOnce()
                    return@LaunchedEffect
                }
            }
            if (paused || !lifecycleActive) {
                stepClock.steps(System.nanoTime(), false)
                delay(50)
                continue
            }
            val steps = stepClock.steps(System.nanoTime(), true)
            if (steps == 0) {
                delay(4)
                continue
            }
            for (step in 0 until steps) {
                // An upgrade/pause/death can be reached partway through catch-up.
                if (paused || !lifecycleActive || runFinished || exitSubmitted) break
            val dt = SurvivorStepClock.GAME_DT
            elapsed += dt
            playerAttackVisualAge = (playerAttackVisualAge + dt).coerceAtMost(10f)
            playerCastVisualAge = (playerCastVisualAge + dt).coerceAtMost(10f)
            val defeatedIterator = defeatedEnemyVisuals.iterator()
            while (defeatedIterator.hasNext()) {
                val defeated = defeatedIterator.next()
                defeated.age += dt
                if (defeated.age >= .36f) defeatedIterator.remove()
            }
            wave = if (practiceBossId != null) 1 else if (expedition != null) expedition.definition.id + (expedition.objectives.currentZone?.waveIndex ?: 0) else 1 + (elapsed / 22f).toInt()
            bossBannerTimer = max(0f, bossBannerTimer - dt)
            rpgToastTimer = max(0f, rpgToastTimer - dt)
            if (rpgToastTimer <= 0f) rpgToast = null
            if (!testLabMode && practiceBossId == null && expedition == null) {
                if (previousHero != null && EchoRules.shouldSpawn(elapsed, previousHeroSpawned, activeBossExists())) {
                    previousHeroSpawned = true
                    val echoCombat = EchoRules.combatFor(previousHero)
                    enemies += Enemy(
                        position = offscreenSpawnPosition(distance = 560f),
                        hp = echoCombat.maxHp,
                        maxHp = echoCombat.maxHp,
                        radius = 28f, speed = echoCombat.speed,
                        color = Color(0xFFB794F6), kind = EnemyKind.BOSS,
                        legacyHero = previousHero, skillACooldown = 2f, skillBCooldown = 4f, skillCCooldown = 6f,
                    )
                    bossBanner = "ПРЕЖНИЙ ТЫ · ${previousHero.name}"
                    bossBannerTimer = 4f
                }
                if (wave > 3 && !activeBossExists() && wave != lastChampionSpawnWave) {
                    spawnWaveChampion()
                    lastChampionSpawnWave = wave
                }
                if (theme.type == BiomeType.DEAD_LAKE) {
                    if (wave >= 15 && !banshiSpawned) {
                        if (spawnScheduledBoss(BossId.BANSHI)) {
                            banshiSpawned = true
                        }
                    }
                    if (wave >= 30 && !graveWardenSpawned) {
                        if (spawnScheduledBoss(BossId.GRAVE_WARDEN)) {
                            graveWardenSpawned = true
                        }
                    }
                    if (wave >= 50 && !runeLichSpawned) {
                        if (spawnScheduledBoss(BossId.RUNE_LICH)) {
                            runeLichSpawned = true
                        }
                    }
                } else if (theme.type == BiomeType.NIGHTMARE) {
                    if (wave >= 15 && !swampMatriarchSpawned) {
                        if (spawnScheduledBoss(BossId.SWAMP_MATRIARCH)) {
                            swampMatriarchSpawned = true
                        }
                    }
                    if (wave >= 30 && !ratLordSpawned) {
                        if (spawnScheduledBoss(BossId.RAT_LORD)) {
                            ratLordSpawned = true
                        }
                    }
                    if (wave >= 50 && !moonfangHunterSpawned) {
                        if (spawnScheduledBoss(BossId.MOONFANG_HUNTER)) {
                            moonfangHunterSpawned = true
                        }
                    }
                } else {
                    if (wave >= 15 && !swampMatriarchSpawned) {
                        if (spawnScheduledBoss(BossId.SWAMP_MATRIARCH)) {
                            swampMatriarchSpawned = true
                        }
                    }
                    if (wave >= 30 && !graveWardenSpawned) {
                        if (spawnScheduledBoss(BossId.GRAVE_WARDEN)) {
                            graveWardenSpawned = true
                        }
                    }
                    if (wave >= 50 && !runeLichSpawned) {
                        if (spawnScheduledBoss(BossId.RUNE_LICH)) {
                            runeLichSpawned = true
                        }
                    }
                    if (wave >= 70 && !moonfangHunterSpawned) {
                        if (spawnScheduledBoss(BossId.MOONFANG_HUNTER)) {
                            moonfangHunterSpawned = true
                        }
                    }
                }
                if (wave >= 20 && wave % 5 == 0 && !activeBossExists() && wave != lastFallenBossSpawnWave) {
                    spawnFallenBossMob()
                    lastFallenBossSpawnWave = wave
                }
            }

            attackCooldown -= dt
            playerCastGlow = max(0f, playerCastGlow - dt)
            playerHitVisualTimer = max(0f, playerHitVisualTimer - dt)
            riftCooldown -= dt
            shieldCooldown = max(0f, shieldCooldown - dt)
            fireballCooldown -= dt
            pulseCooldown -= dt
            playerSlowTimer = max(0f, playerSlowTimer - dt)
            playerHeavySlowTimer = max(0f, playerHeavySlowTimer - dt)
            playerBanshiSlowTimer = max(0f, playerBanshiSlowTimer - dt)
            banshiAutoFocusTimer = max(0f, banshiAutoFocusTimer - dt)
            playerStunTimer = max(0f, playerStunTimer - dt)
            if (playerRootTimer > 0f) {
                playerRootTimer = max(0f, playerRootTimer - dt)
                if (playerRootTimer <= 0f) {
                    playerRootDamageAccum = 0f
                    playerRootBreakDamageThreshold = Float.POSITIVE_INFINITY
                }
            }
            timedPoisonTimer = max(0f, timedPoisonTimer - dt)
            if (timedPoisonTimer <= 0f) timedPoisonPercentPerSecond = 0f
            playerBleedTimer = max(0f, playerBleedTimer - dt)
            if (playerBleedTimer <= 0f) playerBleedPercentPerSecond = 0f
            huntersMarkTimer = max(0f, huntersMarkTimer - dt)
            if (huntersMarkTimer <= 0f) huntersMarkConsumed = false
            riftShieldTimer = max(0f, riftShieldTimer - dt)
            hp = min(stats.maxHp + bonusHp, hp + (stats.regenPerSecond + runRegenBonus) * dt)
            val playerMaxHp = stats.maxHp + bonusHp
            val hpBeforeCombatWhileRoot = hp
            val poisonPercent = max(if (persistentPoisonActive) 0.02f else 0f, timedPoisonPercentPerSecond)
            if (poisonPercent > 0f) hp -= playerMaxHp * poisonPercent * workshopPoisonDamageMultiplier * dt
            if (playerBleedTimer > 0f && playerBleedPercentPerSecond > 0f) {
                hp -= playerMaxHp * playerBleedPercentPerSecond * workshopPoisonDamageMultiplier * dt
            }
            if (emergencyFlaskAvailable && hp > 0f && hp <= (stats.maxHp + bonusHp) * 0.34f) {
                val healAmount = max(34f, (stats.maxHp + bonusHp) * 0.38f)
                hp = min(stats.maxHp + bonusHp, hp + healAmount)
                emergencyFlaskAvailable = false
                rpgToast = "Minor Healing Flask used • +${healAmount.roundToInt()} HP"
                rpgToastTimer = 2.2f
                burst(player, Color(0xFF86EFAC), 18, 130f)
            }

            if (expedition != null) {
                latestMapFields.forEachIndexed { index, field ->
                    val fieldCenter = Vec2(field.center.x, field.center.y)
                    val inside = (player - fieldCenter).length() < field.radius
                    when (field.kind) {
                        ExpeditionMechanic.POISON -> if (inside && riftShieldTimer <= 0f) {
                            applyTimedPoison(.01f, 2.4f)
                        }
                        ExpeditionMechanic.FROST -> {
                            if (inside) playerSlowTimer = max(playerSlowTimer, .35f)
                            enemies.forEach { if ((it.position - fieldCenter).length() < field.radius) it.slowTimer = max(it.slowTimer, .35f) }
                        }
                        ExpeditionMechanic.TRAPS -> {
                            val cycle = (elapsed + index * .7f) % 4f
                            if (cycle < dt) {
                                if (inside) applyPlayerHit(8f + expedition.definition.id, 1f)
                                enemies.forEach { if ((it.position - fieldCenter).length() < field.radius) dealDamageToEnemy(it, 8f + expedition.definition.id) }
                                burst(fieldCenter, MoonCoral, 8, 60f)
                            }
                        }
                        ExpeditionMechanic.RUNES -> if (inside && field.id !in usedRunes) {
                            usedRunes = usedRunes + field.id
                            riftCooldown = 0f; pulseCooldown = 0f; shieldCooldown = 0f
                            riftShieldTimer = max(riftShieldTimer, 1.6f)
                            rpgToast = "Древняя руна · защита и восстановление умений"; rpgToastTimer = 2.4f
                            burst(player, Color(0xFFC3ABF1), 18, 120f)
                        }
                        else -> Unit
                    }
                }
                if (expedition.phase == ExpeditionPhase.OVERWORLD && healingAltar != null &&
                    (player - Vec2(healingAltar.x, healingAltar.y)).length() < 95f) {
                    hp = min(stats.maxHp + bonusHp, hp + (stats.maxHp + bonusHp) * .035f * dt)
                    persistentPoisonActive = false; timedPoisonTimer = 0f; playerBleedTimer = 0f
                    if (hp < stats.maxHp + bonusHp - .1f) { rpgToast = "Лунный алтарь · восстановление и очищение"; rpgToastTimer = .5f }
                }
            }

            if (dragVector.length() > 0.08f) lastMoveDir = dragVector.normalized()
            val activeMatriarch = enemies.firstOrNull {
                it.kind == EnemyKind.BOSS && it.bossId == BossId.SWAMP_MATRIARCH && it.hp > 0f
            }
            if (playerRootTimer <= 0f && activeMatriarch != null) {
                val matriarchPhaseTwo = activeMatriarch.hp / activeMatriarch.maxHp <= 0.50f
                val bindRadius = if (matriarchPhaseTwo) 330f else 260f
                if ((player - activeMatriarch.position).length() <= bindRadius) {
                    matriarchProximityTimer += dt
                    if (matriarchProximityTimer >= 5f) {
                        playerRootTimer = 1.5f
                        playerRootDamageAccum = 0f
                        playerRootBreakDamageThreshold = playerMaxHp * 0.08f
                        matriarchProximityTimer = 0f
                        rpgToast = "ROOTED • escape after 1.5s or 8% max-HP damage"
                        rpgToastTimer = 1.8f
                    }
                } else {
                    matriarchProximityTimer = 0f
                }
            } else if (activeMatriarch == null) {
                matriarchProximityTimer = 0f
            }
            val terrainKind = terrainAt(player)
            val terrainMoveFactor = when (terrainKind) {
                TerrainKind.SWAMP -> if (hasSwampWalkerElixir) max(stats.swampMoveFactor, 0.88f) else stats.swampMoveFactor
                TerrainKind.THORNS -> if (hasThornGuardDraught) max(stats.thornMoveFactor, 0.84f) else stats.thornMoveFactor
                null -> 1f
            }
            val controlFactor = when {
                playerStunTimer > 0f || playerRootTimer > 0f -> 0f
                playerHeavySlowTimer > 0f -> 0.20f
                playerBanshiSlowTimer > 0f -> 0.60f
                playerSlowTimer > 0f -> if (hasSwampWalkerElixir) 0.82f else 0.70f
                else -> 1f
            }
            if (terrainKind == TerrainKind.THORNS) {
                hp -= max(0.20f, 2.4f * ((1f - stats.defense) * damageTakenMul * pactDamageTakenMul) * stats.thornDamageMultiplier * potionHazardDamageMul * pactHazardDamageMul) * dt
                if (random.nextFloat() < 0.025f) {
                    particles += Particle(player, Vec2(random.nextFloat() * 18f - 9f, random.nextFloat() * 10f - 5f), Color(0xFF86EFAC), 4f, 0.18f, 0.18f)
                }
            }
            val currentPlayerMoveSpeed = stats.moveSpeed * moveSpeedMul * potionMoveSpeedMul * pactMoveSpeedMul * theme.heroMoveFactor * controlFactor * terrainMoveFactor
            val move = dragVector.normalized() * (currentPlayerMoveSpeed * dt)
            if (move.length() > 0.01f && random.nextFloat() < 0.18f) playerTrail += player to 0.28f
            val beforePlayerMove = player
            player = moveWithCollision(player, player + move)
            val actualPlayerDistance = (player - beforePlayerMove).length()
            playerVisualTravel = (playerVisualTravel + actualPlayerDistance) % 2240f
            playerVisualSpeed = actualPlayerDistance / dt

            expedition?.let { session ->
                val point = ExpeditionPoint(player.x, player.y)
                session.discover(point)
                session.pursued = session.phase == ExpeditionPhase.OVERWORLD && enemies.any { it.hp > 0f && it.pursuit.pursuing }
                if (!session.initialized) {
                    session.initialized = true
                    // Fixed small patrols inhabit the open map; entering a dungeon never starts a global timer.
                    session.layout.zones.forEachIndexed { index, zone ->
                        val pos = Vec2(zone.entry.x + if (index % 2 == 0) 265f else -265f, zone.entry.y + 265f)
                        if (!isInsideObstacle(pos)) enemies += createExpeditionMonster(pos, index)
                    }
                }
                if (session.phase == ExpeditionPhase.ROOM && session.canFight && !session.wavesComplete) {
                    if (session.waveSpawned && enemies.none { it.hp > 0f && it.expeditionEcho == null }) {
                        if (session.waveRemaining > 0) {
                            session.waveDelay -= dt
                            if (session.waveDelay <= 0f) session.wavePositions(random).forEachIndexed { index, spawn ->
                                enemies += createExpeditionMonster(Vec2(spawn.x, spawn.y), index + (session.objectives.currentZoneId ?: 0))
                            }
                        } else {
                            session.waveDefeated()
                            rpgToast = if (session.roomReady) "Комната очищена · выход открыт" else "Волна отражена · приготовься"
                            rpgToastTimer = 2f
                        }
                    }
                    if (!session.waveSpawned && !session.wavesComplete) {
                        session.waveDelay -= dt
                        if (session.waveDelay <= 0f) {
                            session.waveSpawned = true
                            session.wavePositions(random).forEachIndexed { index, spawn ->
                                val pos = Vec2(spawn.x, spawn.y)
                                enemies += createExpeditionMonster(pos, index + (session.objectives.currentZoneId ?: 0))
                            }
                        }
                    }
                }
                if (session.phase == ExpeditionPhase.BOSS && !session.bossSpawned) {
                    session.bossSpawned = true
                    val bossId = BossId.valueOf(session.definition.bossId)
                    enemies += createBoss(bossId, Vec2(session.layout.bossCenter.x, session.layout.bossCenter.y))
                    bossBanner = bossDisplayName(bossId); bossBannerTimer = 4f
                }
                if (session.shouldSpawnEcho(point)) {
                    session.echoSpawned = true
                    val shadow = session.echo!!; val combat = ExpeditionRules.echoCombat(shadow)
                    enemies += Enemy(Vec2(shadow.x, shadow.y), combat.maxHp, combat.maxHp, 28f, combat.moveSpeed,
                        Color(0xFFB794F6), EnemyKind.BOSS, expeditionEcho = shadow,
                        baseDamageResistance = combat.defense, skillACooldown = 1f, skillBCooldown = 2f, skillCCooldown = 3f, skillDCooldown = 4f)
                    bossBanner = "ПРЕЖНИЙ ТЫ · ${shadow.name}"; bossBannerTimer = 4f
                }
                if (session.phase == ExpeditionPhase.OVERWORLD) {
                    session.respawnDelay += dt
                    if (session.respawnDelay >= 14f && enemies.count { it.hp > 0f } < 8) {
                        val angle = random.nextFloat() * PI.toFloat() * 2f
                        val spawn = clampInsideWorld(player + Vec2(cos(angle), sin(angle)) * (1050f + random.nextFloat() * 250f), worldWidth, worldHeight)
                        val visible = abs(spawn.x - viewportCenter.x) < viewportSize.width * .5f + 100f && abs(spawn.y - viewportCenter.y) < viewportSize.height * .5f + 100f
                        if ((session.objectives.bossDefeated || spawn.y > 760f) && !isInsideObstacle(spawn) && ExpeditionRules.canRespawnOverworld((spawn - player).length(), visible,
                                enemies.count { it.hp > 0f }, session.respawnDelay)) {
                            repeat(min(2, 8 - enemies.count { it.hp > 0f })) { index ->
                                val candidate = spawn + Vec2(index * 65f, index * 48f)
                                if (!isInsideObstacle(candidate)) enemies += createExpeditionMonster(candidate)
                            }
                            session.respawnDelay = 0f
                        }
                    }
                    session.layout.resources.forEachIndexed { index, resource ->
                        if (index !in session.collectedResources && point.distanceTo(resource) < 65f) {
                            session.collectedResources = session.collectedResources + index
                            val found = when (index % 4) { 0 -> ResourceBundle(wood = 3); 1 -> ResourceBundle(stone = 3); 2 -> ResourceBundle(ironScrap = 2); else -> ResourceBundle(runeDust = 2) }
                            runResources = runResources + found; rpgToast = "Найден тайник · ${found.summary()}"; rpgToastTimer = 2f
                        }
                    }
                    session.layout.secrets.forEachIndexed { index, secret ->
                        if (index !in session.collectedSecrets && point.distanceTo(secret) < 70f) {
                            session.collectedSecrets = session.collectedSecrets + index
                            runResources += ResourceBundle(spiritShard = 1, runeDust = 3)
                            hp = min(stats.maxHp + bonusHp, hp + (stats.maxHp + bonusHp) * .15f)
                            xp += 6; rpgToast = "Лунный секрет · осколок духа и восстановление"; rpgToastTimer = 3f
                        }
                    }
                }
                if (session.exitAnimation > 0f) {
                    session.exitAnimation += dt; dragVector = Vec2.Zero
                    val portal = Vec2(session.layout.returnPortal.x, session.layout.returnPortal.y)
                    player += (portal - player) * min(1f, dt * 5f)
                    if (session.exitAnimation >= 1.1f) { finishExpedition(ExpeditionOutcome.VICTORY) }
                }
            }

            val bossSpawnPressure = if (activeBossExists()) 0.35f else 1f
            if (practiceBossId == null && expedition == null && random.nextFloat() < (0.014f * theme.enemySpeedFactor + wave * 0.0007f) * 1.5f * bossSpawnPressure * pactSpawnPressureMul) spawnEnemy()

            hazards.forEach { zone: HazardZone ->
                val d = (player - zone.center).length()
                if (d < zone.radius) {
                    hp -= max(0.5f, zone.damagePerSecond * theme.hazardDamageFactor * stats.hazardDamageMultiplier * potionHazardDamageMul * pactHazardDamageMul * ((1f - stats.defense) * damageTakenMul * pactDamageTakenMul)) * dt
                    if (random.nextFloat() < 0.08f) {
                        particles += Particle(player, Vec2(random.nextFloat() * 30f - 15f, random.nextFloat() * 30f - 15f), Color(0xFFF43F5E), 7f, 0.18f, 0.18f)
                    }
                }
            }
            shrines.forEach { shrine: ShrineZone ->
                val d = (player - shrine.center).length()
                if (d < shrine.radius) {
                    if (persistentPoisonActive || timedPoisonTimer > 0f) {
                        persistentPoisonActive = false
                        timedPoisonTimer = 0f
                        timedPoisonPercentPerSecond = 0f
                        rpgToast = "HOLY FOUNTAIN • poison cleansed"
                        rpgToastTimer = 1.8f
                    }
                    hp = min(stats.maxHp + bonusHp, hp + 5.4f * theme.shrineHealFactor * stats.sanctuaryHealMultiplier * dt)
                    if (random.nextFloat() < 0.03f) {
                        particles += Particle(player, Vec2(0f, -10f - random.nextFloat() * 18f), theme.accent, 6f, 0.35f, 0.35f)
                    }
                }
                enemies.forEach { enemy ->
                    if (
                        enemy.graveCasterEnhanced &&
                        enemy.hp > 0f &&
                        (enemy.position - shrine.center).length() < shrine.radius
                    ) {
                        enemy.hp -= enemy.maxHp * 0.10f * dt
                        enemy.hitFlash = max(enemy.hitFlash, 0.08f)
                        if (random.nextFloat() < 0.05f) {
                            particles += Particle(enemy.position, Vec2(0f, -20f), theme.accent, 5f, 0.24f, 0.24f)
                        }
                    }
                }
            }

            val focusedBanshi = if (banshiAutoFocusTimer > 0f) {
                enemies.firstOrNull { it.kind == EnemyKind.BOSS && it.bossId == BossId.BANSHI && it.hp > 0f }
            } else null
            val nearest = focusedBanshi ?: enemies.minByOrNull { (it.position - player).length() }
            if (nearest != null && attackCooldown in 0f..min(.09f, (stats.attackInterval / attackSpeedMul) * .25f)) {
                facePlayerAction((nearest.position - player).normalized())
            }
            if (nearest != null && attackCooldown <= 0f) {
                val dir = (nearest.position - player).normalized()
                facePlayerAction(dir)
                playerAttackVisualAge = 0f
                val crit = if (random.nextFloat() < (stats.critChance + critBonus).coerceAtMost(0.55f)) 1.6f else 1f
                projectiles += Projectile(
                    position = player,
                    velocity = dir * 540f,
                    damage = stats.damage * damageMul * crit,
                    radius = 8f + (damageMul - 1f) * 2f,
                    color = kit.bulletColor,
                    life = 1.2f,
                    isBasicAttack = true,
                    bouncesRemaining = when {
                        bladeLevel >= 5 -> 2
                        bladeLevel >= 3 -> 1
                        else -> 0
                    },
                )
                if (expedition != null && wukongDoubleStrike) {
                    projectiles += Projectile(player, dir * 540f, stats.damage * damageMul * crit,
                        8f + (damageMul - 1f) * 2f, kit.bulletColor, 1.2f, isBasicAttack = true)
                }
                if (expedition != null && dragonSideWave) {
                    val side = Vec2(-dir.y, dir.x)
                    listOf((dir + side * .34f).normalized(), (dir - side * .34f).normalized()).forEach { direction ->
                        projectiles += Projectile(player, direction * 540f, stats.damage * damageMul * crit * .6f,
                            8f + (damageMul - 1f) * 2f, kit.bulletColor, 1.2f, isBasicAttack = true)
                    }
                }
                attackCooldown = (stats.attackInterval / attackSpeedMul).coerceAtLeast(0.12f)
            }

            if (expedition != null && nearest != null && fireballCooldown <= 0f && (nearest.position - player).length() <= 620f) {
                castFireball(nearest.position)
            }
            fireballRequest?.let { target ->
                castFireball(clampInsideWorld(target, worldWidth, worldHeight))
                fireballRequest = null
            }

            val castIterator = playerCastEffects.iterator()
            while (castIterator.hasNext()) {
                val effect = castIterator.next()
                effect.life -= dt
                if (effect.life <= 0f) castIterator.remove()
            }

            val areaIterator = areaEffects.iterator()
            while (areaIterator.hasNext()) {
                val effect = areaIterator.next()
                if (!effect.persistentUntilBossDeath) effect.life -= dt
                val playerInsideEffect = (player - effect.center).length() < effect.maxRadius
                if (playerInsideEffect) {
                    if (effect.slowDurationOnTouch > 0f) {
                        playerSlowTimer = max(playerSlowTimer, effect.slowDurationOnTouch * if (hasSwampWalkerElixir) 0.72f else 1f)
                    }
                    if (effect.stunDurationOnTouch > 0f && !effect.triggered) {
                        playerStunTimer = max(playerStunTimer, effect.stunDurationOnTouch)
                    }
                    if (effect.damagePerSecond > 0f) {
                        hp -= max(0.4f, effect.damagePerSecond * ((1f - stats.defense) * damageTakenMul)) * dt
                    }
                }
                effect.triggered = playerInsideEffect
                if (!effect.persistentUntilBossDeath && effect.life <= 0f) areaIterator.remove()
            }

            val telegraphIterator = bossTelegraphs.iterator()
            while (telegraphIterator.hasNext()) {
                val telegraph = telegraphIterator.next()
                telegraph.delay -= dt
                if (telegraph.delay <= 0f) {
                    val playerHitByTelegraph = (player - telegraph.center).length() < telegraph.radius
                    if (telegraph.sourceBossId == BossId.MOONFANG_HUNTER && telegraph.criticalHit) {
                        enemies.firstOrNull {
                            it.kind == EnemyKind.BOSS && it.bossId == BossId.MOONFANG_HUNTER && it.hp > 0f
                        }?.let { moonfang ->
                            moonfang.position = resolveTeleportDestination(telegraph.center)
                            moonfang.dashWarmup = 0f
                            moonfang.dashTime = 0f
                        }
                    }
                    if (playerHitByTelegraph) {
                        applyPlayerHit(
                            rawDamage = telegraph.damage,
                            minimumDamage = if (telegraph.damage > 0f) 3f else 0f,
                            stunDuration = telegraph.stunDurationOnHit,
                            poisonPercentPerSecond = telegraph.poisonPercentPerSecond,
                            poisonDuration = telegraph.poisonDuration,
                            criticalHit = telegraph.criticalHit,
                            applyHuntersMark = telegraph.applyHuntersMark,
                        )
                        if (telegraph.summonEliteCountOnHit > 0) {
                            repeat(telegraph.summonEliteCountOnHit) {
                                summonBanshiEliteAt(telegraph.center, telegraph.sourceBossId ?: BossId.BANSHI)
                            }
                            rpgToast = "SOUL ECHOES • Elite monsters arrived"
                            rpgToastTimer = 1.8f
                        }
                        screenShake = max(screenShake, 0.48f)
                    }

                    if (telegraph.championCanHitSwampMatriarch) {
                        enemies.firstOrNull {
                            it.kind == EnemyKind.BOSS &&
                                it.bossId == BossId.SWAMP_MATRIARCH &&
                                (it.position - telegraph.center).length() < it.radius + telegraph.radius
                        }?.let { matriarch ->
                            matriarch.hp -= matriarch.maxHp * 0.10f
                            matriarch.stunTimer = max(matriarch.stunTimer, 1f)
                            matriarch.hitFlash = 0.35f
                            rpgToast = "CHAMPION STRIKE • Matriarch -10% max HP"
                            rpgToastTimer = 1.8f
                            burst(matriarch.position, Color(0xFFFF7A3D), 20, 145f)
                        }
                    }

                    if (
                        telegraph.sourceBossId == BossId.MOONFANG_HUNTER &&
                        telegraph.criticalHit &&
                        terrainCircleIntersects(telegraph.center, telegraph.radius, TerrainKind.THORNS)
                    ) {
                        enemies.firstOrNull {
                            it.kind == EnemyKind.BOSS && it.bossId == BossId.MOONFANG_HUNTER
                        }?.let { moonfang ->
                            moonfang.stunTimer = max(moonfang.stunTimer, 1f)
                            moonfang.bleedTimer = 3f
                            moonfang.bleedDamagePerSecond = moonfang.maxHp * 0.03f
                            rpgToast = "WOLFSBANE THORNS • Moonfang stunned and bleeding"
                            rpgToastTimer = 2f
                            burst(telegraph.center, Color(0xFF84CC16), 18, 135f)
                        }
                    }

                    areaEffects += SkillAreaEffect(
                        center = telegraph.center,
                        maxRadius = telegraph.radius,
                        life = 0.30f,
                        maxLife = 0.30f,
                        color = telegraph.color,
                        sourceBossId = telegraph.sourceBossId,
                    )
                    if (telegraph.lingeringLife > 0f) {
                        areaEffects += SkillAreaEffect(
                            center = telegraph.center,
                            maxRadius = telegraph.radius,
                            life = telegraph.lingeringLife,
                            maxLife = telegraph.lingeringLife,
                            color = telegraph.color.copy(alpha = 0.62f),
                            slowDurationOnTouch = telegraph.lingeringSlowDuration,
                            damagePerSecond = telegraph.lingeringDamagePerSecond,
                            stunDurationOnTouch = telegraph.lingeringStunDuration,
                            sourceBossId = telegraph.sourceBossId,
                            persistentUntilBossDeath = telegraph.persistentUntilBossDeath,
                            triggered = playerHitByTelegraph && telegraph.lingeringStunDuration > 0f,
                        )
                    }
                    burst(telegraph.center, telegraph.color, 12, 115f)
                    telegraphIterator.remove()
                }
            }

            val arcIterator = bossArcWaves.iterator()
            while (arcIterator.hasNext()) {
                val arc = arcIterator.next()
                arc.radius += arc.speed * dt
                val toPlayer = player - arc.origin
                val playerDistance = toPlayer.length()
                val progress = (arc.radius / arc.maxRadius).coerceIn(0f, 1f)
                val halfAngle = 0.34f + progress * 0.58f
                val inArcDirection = if (playerDistance < 0.01f) true else {
                    arc.direction.normalized().x * toPlayer.normalized().x +
                        arc.direction.normalized().y * toPlayer.normalized().y >= cos(halfAngle)
                }
                if (
                    !arc.hitPlayer &&
                    inArcDirection &&
                    kotlin.math.abs(playerDistance - arc.radius) <= arc.thickness * 0.5f + 18f
                ) {
                    applyPlayerHit(rawDamage = arc.damage, minimumDamage = 3f)
                    arc.hitPlayer = true
                    screenShake = max(screenShake, 0.48f)
                    burst(player, arc.color, 12, 105f)
                }
                if (arc.radius >= arc.maxRadius) arcIterator.remove()
            }

            val chainIterator = bossHomingChains.iterator()
            while (chainIterator.hasNext()) {
                val chain = chainIterator.next()
                val sourceBoss = enemies.firstOrNull {
                    it.kind == EnemyKind.BOSS && it.bossId == chain.sourceBossId && it.hp > 0f
                }
                if (sourceBoss == null) {
                    chainIterator.remove()
                    continue
                }
                chain.life -= dt
                val chaseDirection = (player - chain.position).normalized()
                val chainSpeed = max(90f, currentPlayerMoveSpeed * 0.90f)
                chain.position = chain.position + chaseDirection * chainSpeed * dt
                if (!chain.hitPlayer && (chain.position - player).length() < 32f) {
                    chain.hitPlayer = true
                    playerStunTimer = max(playerStunTimer, 1f)
                    val cleaveDirection = (player - sourceBoss.position).normalized().let {
                        if (it.length() < 0.01f) sourceBoss.facing else it
                    }
                    bossLineTelegraphs += BossLineTelegraph(
                        origin = sourceBoss.position,
                        direction = cleaveDirection,
                        length = 900f,
                        halfWidth = 42f,
                        trackingTime = 1f,
                        maxTrackingTime = 1f,
                        lockedDelay = 0.10f,
                        maxLockedDelay = 0.10f,
                        damage = 16f + wave * 0.48f,
                        sourceBossId = BossId.GRAVE_WARDEN,
                        color = Color(0xFFE7D7B8),
                        destroysSoul = true,
                        bossDamagePercentOnSoul = 0.15f,
                        bossStunOnSoul = 1f,
                    )
                    rpgToast = if (expedition != null) "Призрачная цепь · страж готовит удар" else "SPECTRAL CHAIN • cleave incoming"
                    rpgToastTimer = 1.2f
                    burst(player, Color(0xFFD6C6A6), 14, 95f)
                    chainIterator.remove()
                    continue
                }
                if (chain.life <= 0f || isInsideObstacle(chain.position) || (combatArena() != null && !combatPointContains(chain.position))) {
                    chainIterator.remove()
                }
            }

            val groundWaveIterator = bossGroundWaves.iterator()
            while (groundWaveIterator.hasNext()) {
                val groundWave = groundWaveIterator.next()
                groundWave.life -= dt
                groundWave.position = groundWave.position + groundWave.direction.normalized() * groundWave.speed * dt
                val side = Vec2(-groundWave.direction.y, groundWave.direction.x).normalized()
                val waveStart = groundWave.position - side * groundWave.halfWidth
                val waveEnd = groundWave.position + side * groundWave.halfWidth
                if (!groundWave.hitPlayer && distanceToSegment(player, waveStart, waveEnd) <= 34f) {
                    applyPlayerHit(rawDamage = groundWave.damage, minimumDamage = 3f, stunDuration = 0.5f)
                    groundWave.hitPlayer = true
                    screenShake = max(screenShake, 0.52f)
                    burst(player, Color(0xFFB7A17A), 14, 115f)
                }
                if (
                    groundWave.life <= 0f ||
                    isInsideObstacle(groundWave.position) ||
                    !combatPointContains(groundWave.position)
                ) {
                    groundWaveIterator.remove()
                }
            }

            val lineIterator = bossLineTelegraphs.iterator()
            while (lineIterator.hasNext()) {
                val line = lineIterator.next()
                val sourceBoss = enemies.firstOrNull {
                    it.kind == EnemyKind.BOSS && it.bossId == line.sourceBossId && it.hp > 0f
                }
                if (sourceBoss == null) {
                    lineIterator.remove()
                    continue
                }
                if (line.trackingTime > 0f) {
                    line.origin = sourceBoss.position
                    val trackingDirection = (player - sourceBoss.position).normalized()
                    if (trackingDirection.length() > 0.01f) {
                        line.direction = trackingDirection
                        sourceBoss.facing = trackingDirection
                    }
                    line.trackingTime = max(0f, line.trackingTime - dt)
                } else {
                    line.lockedDelay -= dt
                    if (line.lockedDelay <= 0f) {
                        val lineEnd = line.origin + line.direction.normalized() * lineAttackLength(line)
                        if (distanceToSegment(player, line.origin, lineEnd) <= line.halfWidth + 18f) {
                            applyPlayerHit(rawDamage = line.damage, minimumDamage = 3f)
                            playerBleedTimer = max(playerBleedTimer, line.bleedDuration)
                            playerBleedPercentPerSecond = max(playerBleedPercentPerSecond, line.bleedPercentPerSecond)
                            playerHeavySlowTimer = max(playerHeavySlowTimer, line.slowDuration)
                            screenShake = max(screenShake, 0.56f)
                        }
                        if (line.destroysSoul) {
                            val soulHitIndex = decor.indices.firstOrNull { index ->
                                if (destroyedSoulDecorIndices.contains(index)) return@firstOrNull false
                                val node = decor[index]
                                val sprite = decorSprites.getOrNull(node.spriteIndex) ?: return@firstOrNull false
                                sprite.assetName.contains("soul_", ignoreCase = true) &&
                                    distanceToSegment(node.anchor, line.origin, lineEnd) <= line.halfWidth + node.worldWidth * 0.28f
                            }
                            if (soulHitIndex != null) {
                                destroyedSoulDecorIndices += soulHitIndex
                                sourceBoss.hp -= sourceBoss.maxHp * line.bossDamagePercentOnSoul
                                sourceBoss.stunTimer = max(sourceBoss.stunTimer, line.bossStunOnSoul)
                                sourceBoss.hitFlash = 0.45f
                                val soulPosition = decor[soulHitIndex].anchor
                                burst(soulPosition, Color(0xFFA5F3FC), 24, 165f)
                                rpgToast = "SOUL SHATTERED • Grave Warden -15% max HP"
                                rpgToastTimer = 2.2f
                            }
                        }
                        burst(line.origin + line.direction.normalized() * min(line.length, 280f), line.color, 18, 170f)
                        lineIterator.remove()
                    }
                }
            }

            val enemyShotIterator = enemySkillShots.iterator()
            while (enemyShotIterator.hasNext()) {
                val shot = enemyShotIterator.next()
                shot.life -= dt
                if (shot.activationDelay > 0f) {
                    shot.activationDelay = max(0f, shot.activationDelay - dt)
                    if (shot.life <= 0f) enemyShotIterator.remove()
                    continue
                }
                if (shot.homing) {
                    val homingDirection = (player - shot.position).normalized()
                    if (homingDirection.length() > 0.01f) shot.velocity = homingDirection * shot.homingSpeed
                }
                shot.position = shot.position + shot.velocity * dt
                val hitPlayer = (shot.position - player).length() < shot.radius + 18f
                val blockedByWall = isInsideObstacle(shot.position)
                val expired = blockedByWall || shot.life <= 0f || !combatPointContains(shot.position)
                if (hitPlayer) {
                    applyPlayerHit(
                        rawDamage = shot.damage,
                        minimumDamage = 2f,
                        poisonPercentPerSecond = shot.poisonPercentPerSecond,
                        poisonDuration = shot.poisonDuration,
                        criticalHit = shot.criticalHit,
                    )
                    if (shot.extraDamage > 0f) applyPlayerHit(shot.extraDamage, .01f)
                    playerSlowTimer = max(playerSlowTimer, shot.slowDuration * if (hasSwampWalkerElixir) 0.72f else 1f)
                    burst(player, shot.color, 7, 75f)
                    screenShake = max(screenShake, 0.35f)
                }
                if (hitPlayer || expired) enemyShotIterator.remove()
            }

            val projectileIterator = projectiles.iterator()
            while (projectileIterator.hasNext()) {
                val p = projectileIterator.next()
                p.position = p.position + p.velocity * dt
                p.life -= dt
                var remove = p.life <= 0f || !combatPointContains(p.position)
                if (!remove) {
                    val hitEnemy = enemies.firstOrNull { enemy ->
                        enemy.hp > 0f &&
                            System.identityHashCode(enemy) !in p.hitEnemyTokens &&
                            (enemy.position - p.position).length() < enemy.radius + p.radius
                    }
                    if (hitEnemy != null) {
                        p.hitEnemyTokens += System.identityHashCode(hitEnemy)
                        dealDamageToEnemy(hitEnemy, p.damage)
                        if (dragonBurn && spirit == SpiritType.DRAGON) dealDamageToEnemy(hitEnemy, stats.damage * 0.22f)
                        if (p.slowDuration > 0f) hitEnemy.slowTimer = max(hitEnemy.slowTimer, p.slowDuration)
                        hitEnemy.hitFlash = 0.12f
                        burst(p.position, p.color, 4, 55f)
                        screenShake = max(screenShake, 0.45f)

                        val nextTarget = if (p.isBasicAttack && p.bouncesRemaining > 0) {
                            enemies
                                .asSequence()
                                .filter { candidate ->
                                    candidate.hp > 0f &&
                                        System.identityHashCode(candidate) !in p.hitEnemyTokens &&
                                        (candidate.position - hitEnemy.position).length() <= 280f
                                }
                                .minByOrNull { candidate -> (candidate.position - hitEnemy.position).length() }
                        } else {
                            null
                        }

                        if (nextTarget != null) {
                            val bounceDirection = (nextTarget.position - hitEnemy.position).normalized()
                            val projectileSpeed = p.velocity.length().coerceAtLeast(540f)
                            p.position = hitEnemy.position + bounceDirection * (hitEnemy.radius + p.radius + 4f)
                            p.velocity = bounceDirection * projectileSpeed
                            p.damage *= 0.80f
                            p.bouncesRemaining -= 1
                            p.life = max(p.life, 0.55f)
                            burst(hitEnemy.position, p.color.copy(alpha = 0.75f), 5, 65f)
                        } else {
                            remove = true
                        }
                    }
                }
                if (remove) projectileIterator.remove()
            }

            catchUpTeleportsThisFrame = 0

            var expeditionBossCleared = false
            val enemyIterator = enemies.iterator()
            while (enemyIterator.hasNext()) {
                val enemy = enemyIterator.next()
                if (expeditionBossCleared && enemy.summonOwnerBossId != null) {
                    enemyIterator.remove()
                    continue
                }
                val previousAttackCooldown = enemy.attackCooldown
                enemy.visualAttackAge = (enemy.visualAttackAge + dt).coerceAtMost(10f)
                enemy.visualHitAge = (enemy.visualHitAge + dt).coerceAtMost(10f)
                if (enemy.hp < enemy.visualLastHp - .01f) enemy.visualHitAge = 0f
                enemy.visualLastHp = enemy.hp
                enemy.hitFlash = max(0f, enemy.hitFlash - dt * 2f)
                enemy.expeditionShieldTimer = max(0f, enemy.expeditionShieldTimer - dt)
                enemy.expeditionShieldCooldown = max(0f, enemy.expeditionShieldCooldown - dt)
                enemy.attackCooldown -= dt
                enemy.dashCooldown -= dt
                enemy.dashWarmup = max(0f, enemy.dashWarmup - dt)
                if (enemy.dashWarmup <= 0f) enemy.dashTime = max(0f, enemy.dashTime - dt)
                enemy.skillACooldown -= dt
                enemy.skillBCooldown -= dt
                enemy.skillCCooldown -= dt
                enemy.skillDCooldown -= dt
                enemy.slowTimer = max(0f, enemy.slowTimer - dt)
                enemy.stunTimer = max(0f, enemy.stunTimer - dt)
                enemy.temporaryResistanceZeroTimer = max(0f, enemy.temporaryResistanceZeroTimer - dt)
                enemy.moveSpeedBuffTimer = max(0f, enemy.moveSpeedBuffTimer - dt)
                enemy.contactRootCooldown = max(0f, enemy.contactRootCooldown - dt)
                if (enemy.banshiChaseTimer > 0f) {
                    enemy.banshiChaseTimer = max(0f, enemy.banshiChaseTimer - dt)
                }
                if (enemy.banshiChokeTimer > 0f) {
                    enemy.banshiChokeTimer = max(0f, enemy.banshiChokeTimer - dt)
                    hp -= playerMaxHp * 0.03f * workshopPoisonDamageMultiplier * dt
                    enemy.position = clampCombatPoint(player + Vec2(0f, -26f), (enemy.radius * .6f).coerceIn(10f, 28f))
                    if (random.nextFloat() < 0.10f) {
                        particles += Particle(player, Vec2(0f, -22f), Color(0xFF67E8F9), 5f, 0.22f, 0.22f)
                    }
                }
                if (enemy.bleedTimer > 0f) {
                    enemy.bleedTimer = max(0f, enemy.bleedTimer - dt)
                    enemy.hp -= enemy.bleedDamagePerSecond * dt
                    if (enemy.bleedTimer <= 0f) enemy.bleedDamagePerSecond = 0f
                }
                if (enemy.specialScoutActive) {
                    enemy.specialScoutTimer = max(0f, enemy.specialScoutTimer - dt)
                    if (enemy.specialScoutTimer <= 0f && enemy.hp > 0f) {
                        val ratLord = enemies.firstOrNull {
                            it.kind == EnemyKind.BOSS && it.bossId == BossId.RAT_LORD && it.hp > 0f
                        }
                        if (ratLord != null) {
                            ratLord.hp = min(ratLord.maxHp, ratLord.hp + enemy.hp.coerceAtLeast(0f))
                            rpgToast = "BROKEN ORDER FAILED • Rat Lord healed ${enemy.hp.roundToInt()} HP"
                            rpgToastTimer = 2.2f
                            burst(ratLord.position, Color(0xFFA3E635), 16, 105f)
                        }
                        enemy.specialScoutActive = false
                    }
                }

                if (expedition?.phase == ExpeditionPhase.OVERWORLD && enemy.hp > 0f) {
                    val distance = (player - enemy.position).length()
                    val los = ExpeditionRules.hasLineOfSight(ExpeditionPoint(enemy.position.x, enemy.position.y), ExpeditionPoint(player.x, player.y), expedition.layout.occluders)
                    enemy.pursuit = ExpeditionRules.updatePursuit(enemy.pursuit, distance, los, dt)
                    if (!enemy.pursuit.pursuing) {
                        val towardHome = enemy.home - enemy.position
                        if (towardHome.length() > 24f) {
                            val step = towardHome.normalized() * min(towardHome.length(), enemy.speed * dt * .65f)
                            val moved = SurvivorCollisionRules.move(enemy.position.x, enemy.position.y, enemy.position.x + step.x, enemy.position.y + step.y,
                                worldWidth, worldHeight, latestSolidObjects, destroyedSoulDecorIndices, (enemy.radius * .6f).coerceIn(10f, 28f))
                            val old = enemy.position; enemy.position = Vec2(moved.x, moved.y)
                            enemy.visualSpeed = (enemy.position - old).length() / dt; enemy.visualTravel += (enemy.position - old).length()
                            updateEnemyVisualDirection(enemy, towardHome.normalized(), dt, false)
                        } else enemy.visualSpeed = 0f
                        continue
                    }
                }
                catchUpTeleportIfNeeded(enemy)

                val toPlayer = player - enemy.position
                val distanceToPlayer = toPlayer.length()
                val dir = toPlayer.normalized()
                val inWallFactor = if (isInsideObstacle(enemy.position)) 0.60f else 1f
                val howlSpeedFactor = if (enemy.moveSpeedBuffTimer > 0f && enemy.kind != EnemyKind.BOSS) 1.40f else 1f
                var enemySpeed = enemy.speed * inWallFactor * howlSpeedFactor * if (enemy.slowTimer > 0f) 0.55f else 1f
                if (enemy.kind == EnemyKind.BOSS && enemy.bossId == BossId.BANSHI && enemy.banshiChaseTimer > 0f) {
                    val banshiPhaseTwo = enemy.hp / enemy.maxHp <= 0.50f
                    enemySpeed = max(90f, currentPlayerMoveSpeed * if (banshiPhaseTwo) 1.40f else 1.20f)
                }
                val bossLineLocked = enemy.kind == EnemyKind.BOSS && bossLineTelegraphs.any { it.sourceBossId == enemy.bossId }
                val banshiCastingOrAttached =
                    enemy.kind == EnemyKind.BOSS &&
                    enemy.bossId == BossId.BANSHI &&
                    (enemy.banshiSoulWailCastTimer > 0f || enemy.banshiChokeTimer > 0f)
                if (enemy.stunTimer > 0f || (enemy.kind == EnemyKind.BOSS && enemy.dashWarmup > 0f) || bossLineLocked || banshiCastingOrAttached) enemySpeed = 0f

                if (enemy.kind == EnemyKind.ELITE && enemy.dashCooldown <= 0f && enemy.dashWarmup <= 0f && enemy.dashTime <= 0f) {
                    enemy.dashWarmup = 0.30f
                    enemy.dashDir = dir
                    enemy.dashCooldown = 3.0f
                    burst(enemy.position, enemy.color.copy(alpha = 0.85f), 8, 45f)
                }
                if (enemy.kind == EnemyKind.ELITE && enemy.dashWarmup > 0f) {
                    enemySpeed = 0f
                    if (random.nextFloat() < 0.30f) particles += Particle(enemy.position, enemy.dashDir * 20f, enemy.color, 7f, 0.18f, 0.18f)
                } else if (enemy.kind == EnemyKind.ELITE && enemy.dashWarmup <= 0f && enemy.dashCooldown > 2.68f && enemy.dashTime <= 0f) {
                    enemy.dashTime = 0.18f
                }
                val isDashing = (enemy.kind == EnemyKind.ELITE || enemy.kind == EnemyKind.BOSS) && enemy.dashWarmup <= 0f && enemy.dashTime > 0f && enemy.stunTimer <= 0f

                var stableAnimationMoveDir = dir
                val tacticalMoveDir = if (!isDashing && enemy.kind != EnemyKind.BOSS && dir.length() > 0.01f) {
                    val playerHeading = when {
                        dragVector.length() > 0.08f -> dragVector.normalized()
                        lastMoveDir.length() > 0.01f -> lastMoveDir.normalized()
                        else -> Vec2(0f, -1f)
                    }
                    val left = Vec2(-playerHeading.y, playerHeading.x)
                    val roleTarget = when (enemy.surroundRole) {
                        1 -> {
                            val flankDistance = when (enemy.kind) {
                                EnemyKind.SCOUT -> 145f
                                EnemyKind.CASTER -> 175f
                                EnemyKind.TANK -> 112f
                                EnemyKind.ELITE -> 130f
                                EnemyKind.CHAMPION -> 145f
                                EnemyKind.BOSS -> 0f
                            } * enemy.surroundOffsetScale
                            player + left * flankDistance + playerHeading * 28f
                        }
                        2 -> {
                            val flankDistance = when (enemy.kind) {
                                EnemyKind.SCOUT -> 145f
                                EnemyKind.CASTER -> 175f
                                EnemyKind.TANK -> 112f
                                EnemyKind.ELITE -> 130f
                                EnemyKind.CHAMPION -> 145f
                                EnemyKind.BOSS -> 0f
                            } * enemy.surroundOffsetScale
                            player - left * flankDistance + playerHeading * 28f
                        }
                        3 -> {
                            val leadDistance = when (enemy.kind) {
                                EnemyKind.SCOUT -> 170f
                                EnemyKind.CASTER -> 125f
                                EnemyKind.TANK -> 100f
                                EnemyKind.ELITE -> 145f
                                EnemyKind.CHAMPION -> 155f
                                EnemyKind.BOSS -> 0f
                            } * enemy.surroundOffsetScale
                            player + playerHeading * leadDistance
                        }
                        else -> player
                    }
                    val roleDir = (roleTarget - enemy.position).normalized().let {
                        if (it.length() > 0.01f) it else dir
                    }
                    val roleBaseStrength = when (enemy.surroundRole) {
                        0 -> 0f
                        3 -> 0.72f
                        else -> 0.62f
                    }
                    val waveStrength = (0.72f + wave.coerceAtMost(20) * 0.014f).coerceAtMost(1f)
                    val closeInFactor = ((distanceToPlayer - (enemy.radius + 54f)) / 260f).coerceIn(0f, 1f)
                    val roleStrength = roleBaseStrength * waveStrength * closeInFactor
                    val roleSteeredDir = (dir * (1f - roleStrength) + roleDir * roleStrength).normalized()
                    // Animation follows the stable tactical route before local avoidance is added.
                    // This prevents frame-to-frame left/right flicker while enemies separate.
                    stableAnimationMoveDir = roleSteeredDir
                    var desiredDir = roleSteeredDir

                    // Local separation prevents a whole pack from collapsing into one stack.
                    var separation = Vec2.Zero
                    var nearbyCount = 0
                    for (other in enemies) {
                        if (other === enemy || other.kind == EnemyKind.BOSS || other.hp <= 0f) continue
                        val awayDelta = enemy.position - other.position
                        val awayDistance = awayDelta.length()
                        val preferredDistance = enemy.radius + other.radius + 18f
                        val separationRadius = preferredDistance * 1.45f
                        if (awayDistance > 0.001f && awayDistance < separationRadius) {
                            val pressure = ((separationRadius - awayDistance) / separationRadius).coerceIn(0f, 1f)
                            separation = separation + awayDelta.normalized() * pressure
                            nearbyCount += 1
                            if (nearbyCount >= 8) break
                        }
                    }
                    if (separation.length() > 0.01f) {
                        val separationStrength = if (distanceToPlayer < enemy.radius + 75f) 0.38f else 0.62f
                        desiredDir = (desiredDir + separation.normalized() * separationStrength).normalized()
                    }
                    desiredDir
                } else {
                    dir
                }

                val moveDir = if (isDashing) enemy.dashDir else tacticalMoveDir
                val moveSpeed = when {
                    enemy.kind == EnemyKind.ELITE && enemy.dashTime > 0f -> 560f * 1.4f * inWallFactor
                    enemy.kind == EnemyKind.BOSS && enemy.dashTime > 0f -> 430f * 3f * inWallFactor
                    else -> enemySpeed
                }
                if (moveDir.length() > 0.01f) enemy.facing = moveDir
                val visualMoveDir = when {
                    isDashing -> enemy.dashDir
                    enemy.kind == EnemyKind.BOSS -> moveDir
                    else -> stableAnimationMoveDir
                }
                updateEnemyVisualDirection(
                    enemy = enemy,
                    targetDirection = if (distanceToPlayer > .1f) dir else visualMoveDir,
                    dt = dt,
                    immediate = isDashing,
                )
                val beforeEnemyMove = enemy.position
                val bodyRadius = (enemy.radius * .6f).coerceIn(10f, 28f)
                val enemyTarget = clampCombatPoint(enemy.position + moveDir * moveSpeed * dt, bodyRadius)
                // Ground movement and charges share solid scenery. Scripted teleports/attached spirits keep their abilities.
                if ((enemyTarget - enemy.position).length() > .001f) {
                    val resolved = SurvivorCollisionRules.move(enemy.position.x, enemy.position.y, enemyTarget.x, enemyTarget.y,
                        worldWidth, worldHeight, latestSolidObjects, destroyedSoulDecorIndices, bodyRadius)
                    val moved = Vec2(resolved.x, resolved.y)
                    enemy.position = if (combatArena() != null) clampCombatPoint(moved, bodyRadius) else moved
                }
                val actualEnemyDistance = (enemy.position - beforeEnemyMove).length()
                enemy.visualTravel = (enemy.visualTravel + actualEnemyDistance) % 5600f
                enemy.visualSpeed = actualEnemyDistance / dt
                enemy.visualFacingLeft = PresentationMotion.facingToward(
                    enemy.position.x, player.x, enemy.visualFacingLeft, 5f)

                if (enemy.kind == EnemyKind.CASTER && enemy.attackCooldown <= 0f) {
                    enemySkillShots += EnemySkillShot(
                        position = enemy.position,
                        velocity = dir * 330f,
                        damage = 5.5f + wave * 0.35f,
                        radius = 10f,
                        color = Color(0xFF67E8F9),
                        life = 2.0f,
                    )
                    enemy.attackCooldown = 2.0f
                    burst(enemy.position, Color(0xFF67E8F9), 5, 50f)
                }

                if (enemy.kind == EnemyKind.CHAMPION && enemy.bossId == null && enemy.attackCooldown <= 0f) {
                    bossTelegraphs += BossAoeTelegraph(
                        center = player,
                        radius = 94f,
                        delay = 0.58f,
                        maxDelay = 0.58f,
                        damage = 8.0f + wave * 0.34f,
                        color = Color(0xFFFF7A3D),
                        lingeringLife = 0.70f,
                        lingeringSlowDuration = 0.55f,
                        lingeringDamagePerSecond = 2.2f + wave * 0.06f,
                        championCanHitSwampMatriarch = true,
                    )
                    enemy.attackCooldown = 5.0f
                    burst(enemy.position, Color(0xFFFF7A3D), 7, 70f)
                }

                if (enemy.kind == EnemyKind.BOSS && enemy.stunTimer <= 0f) {
                    val previousSkills = floatArrayOf(enemy.skillACooldown, enemy.skillBCooldown, enemy.skillCCooldown, enemy.skillDCooldown)
                    updateBossSkills(enemy, dir, dt)
                    val currentSkills = floatArrayOf(enemy.skillACooldown, enemy.skillBCooldown, enemy.skillCCooldown, enemy.skillDCooldown)
                    if (currentSkills.indices.any { currentSkills[it] > previousSkills[it] + .05f }) {
                        enemy.visualSkillCasts += 1
                        enemy.visualAttackAge = 0f
                    }
                }

                val distance = (enemy.position - player).length()
                if (enemy.attackCooldown > previousAttackCooldown + .05f ||
                    (distance < enemy.radius + 24f && enemy.visualAttackAge > .72f && enemy.stunTimer <= 0f)) {
                    enemy.visualAttackAge = 0f
                }
                if (
                    enemy.kind == EnemyKind.BOSS &&
                    enemy.bossId == BossId.BANSHI &&
                    enemy.banshiChaseTimer > 0f &&
                    distance < enemy.radius + 22f
                ) {
                    enemy.banshiChaseTimer = 0f
                    enemy.banshiChokeTimer = 3f
                    playerBanshiSlowTimer = max(playerBanshiSlowTimer, 5f)
                    rpgToast = "BANSHI CHOKE • 3% max HP/s • Push to escape"
                    rpgToastTimer = 2f
                    burst(player, Color(0xFF67E8F9), 18, 115f)
                }
                if (distance < enemy.radius + 18f) {
                    val contactBase = enemy.expeditionEcho?.let { it.damage / it.attackInterval.coerceAtLeast(.03f) }
                        ?: enemy.legacyHero?.let { EchoRules.combatFor(it).contactDamagePerSecond }
                        ?: if (enemy.kind == EnemyKind.BOSS) 8.0f + wave * 0.24f else 4.8f + wave * 0.18f
                    val suppressBanshiContact =
                        enemy.kind == EnemyKind.BOSS &&
                        enemy.bossId == BossId.BANSHI &&
                        (enemy.banshiChaseTimer > 0f || enemy.banshiChokeTimer > 0f)
                    val isRatSummonedScout = enemy.kind == EnemyKind.SCOUT && enemy.summonOwnerBossId == BossId.RAT_LORD
                    if (suppressBanshiContact) {
                        // Incorporeal chase and choke replace normal melee/contact damage.
                    } else if (enemy.expeditionEcho != null) {
                        // The copied hero attacks through its original basic-shot cadence above.
                    } else if (isRatSummonedScout) {
                        if (enemy.attackCooldown <= 0f) {
                            enemy.basicAttackCounter += 1
                            val criticalAttack = enemy.basicAttackCounter % 3 == 0
                            applyPlayerHit(
                                rawDamage = contactBase * if (criticalAttack) 1.6f else 1f,
                                minimumDamage = 2.2f,
                                criticalHit = criticalAttack,
                            )
                            if (criticalAttack) applyTimedPoison(percentPerSecond = 0.03f, duration = 3f)
                            enemy.attackCooldown = 0.90f
                            screenShake = max(screenShake, 0.35f)
                        }
                    } else {
                        applyPlayerHit(rawDamage = contactBase * dt, minimumDamage = 2.2f * dt)
                    }
                    if (enemy.kind == EnemyKind.ELITE && enemy.dashTime > 0f) playerStunTimer = max(playerStunTimer, 0.30f)
                    if (enemy.kind == EnemyKind.BOSS && enemy.dashTime > 0f) playerStunTimer = max(playerStunTimer, 0.25f)
                    if (enemy.kind == EnemyKind.BOSS && enemy.bossId == BossId.RAT_LORD && enemy.contactRootCooldown <= 0f) {
                        playerRootTimer = max(playerRootTimer, 1f)
                        playerRootDamageAccum = 0f
                        playerRootBreakDamageThreshold = Float.POSITIVE_INFINITY
                        enemy.contactRootCooldown = 15f
                    }
                    screenShake = max(screenShake, if (enemy.kind == EnemyKind.BOSS) 0.44f else 0.35f)
                }
                if (enemy.attackCooldown > previousAttackCooldown + .05f) enemy.visualAttackAge = 0f
                if (enemy.hp <= 0f) {
                    if (practiceBossId != null) {
                        if (enemy.kind == EnemyKind.BOSS && enemy.bossId == practiceBossId) practiceVictory = true
                        enemyIterator.remove()
                        continue
                    }
                    if (enemy.specialScoutActive && enemy.summonOwnerBossId == BossId.RAT_LORD) {
                        enemies.firstOrNull {
                            it.kind == EnemyKind.BOSS && it.bossId == BossId.RAT_LORD && it.hp > 0f
                        }?.let { ratLord ->
                            ratLord.stunTimer = max(ratLord.stunTimer, 3f)
                            ratLord.temporaryResistanceZeroTimer = max(ratLord.temporaryResistanceZeroTimer, 20f)
                            rpgToast = "BROKEN ORDER • Rat Lord stunned, resistance 0% for 20s"
                            rpgToastTimer = 2.5f
                            burst(ratLord.position, Color(0xFFEF4444), 22, 145f)
                        }
                        enemy.specialScoutActive = false
                    }
                    if (enemy.expeditionEcho != null) {
                        defeatedEchoId = enemy.expeditionEcho.id; expedition?.defeatEcho()
                        runResources += ResourceBundle(spiritShard = 3, runeDust = 5)
                        rpgToast = "Прежний ты побеждён · путь к боссу свободен"; rpgToastTimer = 4f
                    }
                    if (expedition != null && expedition.phase == ExpeditionPhase.BOSS && enemy.bossId != null) {
                        expeditionBossCleared = true
                    }
                    if (enemy.legacyHero != null) {
                        defeatedEchoId = enemy.legacyHero.id
                        runResources = (runResources + ResourceBundle(spiritShard = 3, runeDust = 5)).capped(runMaterialCapacity)
                        rpgToast = "Ты стал сильнее прежнего себя · +3 осколка духа"
                        rpgToastTimer = 4f
                    }
                    kills += 1
                    val crystalGain = when (enemy.kind) {
                        EnemyKind.BOSS -> when (enemy.bossId) {
                            BossId.BANSHI -> 48
                            BossId.GRAVE_WARDEN -> 55
                            BossId.SWAMP_MATRIARCH -> 85
                            BossId.RAT_LORD -> 74
                            BossId.RUNE_LICH -> 110
                            BossId.MOONFANG_HUNTER -> 140
                            else -> 18
                        }
                        EnemyKind.ELITE -> 6
                        EnemyKind.CHAMPION -> 8
                        EnemyKind.TANK -> 3
                        else -> 2
                    }
                    if (expedition != null) crystals = (crystals.toLong() + crystalGain).coerceAtMost(1_000_000L).toInt()
                    val xpGain = when (enemy.kind) {
                        EnemyKind.BOSS -> when (enemy.bossId) {
                            BossId.BANSHI -> 40
                            BossId.GRAVE_WARDEN -> 45
                            BossId.SWAMP_MATRIARCH -> 70
                            BossId.RAT_LORD -> 62
                            BossId.RUNE_LICH -> 92
                            BossId.MOONFANG_HUNTER -> 120
                            else -> 16
                        }
                        EnemyKind.ELITE -> 8
                        EnemyKind.CHAMPION -> 12
                        else -> 4
                    }
                    if (enemy.kind == EnemyKind.BOSS) {
                        val defeatedBossId = enemy.bossId
                        clearBossEffects(defeatedBossId)
                        if (defeatedBossId == BossId.SWAMP_MATRIARCH) {
                            matriarchProximityTimer = 0f
                            enemies.forEach { unit ->
                                if (unit.testLabMechanicUnit && unit.summonOwnerBossId == BossId.SWAMP_MATRIARCH) {
                                    unit.hp = 0f
                                }
                            }
                        }
                        if (defeatedBossId == BossId.MOONFANG_HUNTER) {
                            huntersMarkTimer = 0f
                            huntersMarkConsumed = false
                        }
                        if (defeatedBossId == BossId.RAT_LORD) {
                            enemies.forEach { summoned ->
                                if (summoned.summonOwnerBossId == BossId.RAT_LORD) summoned.specialScoutActive = false
                            }
                        }
                        when (enemy.bossId) {
                            BossId.BANSHI -> banshiDefeatedAsBoss = true
                            BossId.GRAVE_WARDEN -> graveWardenDefeatedAsBoss = true
                            BossId.SWAMP_MATRIARCH -> swampMatriarchDefeatedAsBoss = true
                            BossId.RAT_LORD -> ratLordDefeatedAsBoss = true
                            BossId.RUNE_LICH -> runeLichDefeatedAsBoss = true
                            BossId.MOONFANG_HUNTER -> moonfangHunterDefeatedAsBoss = true
                            else -> Unit
                        }
                        if (testLabMode && defeatedBossId != null) {
                            val defeatedIndex = testBossChain.indexOf(defeatedBossId)
                            if (defeatedIndex >= 0 && defeatedIndex < testBossChain.lastIndex) {
                                val nextIndex = defeatedIndex + 1
                                val nextBossId = testBossChain[nextIndex]
                                testBossChainIndex = nextIndex
                                pendingEnemySpawns += createBoss(nextBossId, testBossSpawnPosition())
                                if (nextBossId == BossId.SWAMP_MATRIARCH) {
                                    pendingEnemySpawns += createTestMatriarchChampion()
                                }
                                bossBanner = "TEST LAB • ${bossDisplayName(nextBossId)} incoming"
                                bossBannerTimer = 4f
                            } else {
                                bossBanner = "TEST LAB • boss chain complete"
                                bossBannerTimer = 5f
                            }
                        } else {
                            bossBanner = if (enemy.legacyHero != null) "ПРЕЖНИЙ ТЫ ПОБЕЖДЁН" else "${bossDisplayName(enemy.bossId)} defeated"
                            bossBannerTimer = 4.0f
                        }
                        rpgToast = if (enemy.legacyHero != null) "Ты стал сильнее прежнего себя · +3 осколка духа" else "Босс побеждён · забери добычу"
                        rpgToastTimer = 2.5f
                    }
                    pickups += Pickup(enemy.position, xp = xpGain.coerceAtLeast(1), resources = resourceDropForEnemy(enemy))
                    burst(enemy.position, enemy.color, if (enemy.kind == EnemyKind.ELITE || enemy.kind == EnemyKind.CHAMPION || enemy.kind == EnemyKind.BOSS) 18 else 10, 120f)
                    if (defeatedEnemyVisuals.size >= 32) defeatedEnemyVisuals.removeAt(0)
                    defeatedEnemyVisuals += DefeatedEnemyVisual(enemy.position, enemy.kind, enemy.bossId,
                        enemy.legacyHero != null || enemy.expeditionEcho != null, enemy.visualFacingLeft,
                        enemy.expeditionFamily.ifBlank { expedition?.definition?.enemyFamilies?.firstOrNull()?.name.orEmpty() })
                    enemyIterator.remove()
                }
            }

            if (expeditionBossCleared && expedition != null) {
                enemies.removeAll { it.summonOwnerBossId != null }
                pendingEnemySpawns.clear()
                enemySkillShots.clear()
                enemies.addAll(suspendedOverworld.filter { it.hp > 0f })
                suspendedOverworld.clear()
                expedition.defeatBoss()
                rpgToast = "Босс побеждён · портал в убежище открыт"
                rpgToastTimer = 5f
            }

            if (pendingEnemySpawns.isNotEmpty()) {
                enemies.addAll(pendingEnemySpawns)
                pendingEnemySpawns.clear()
            }

            if (playerRootTimer > 0f && playerRootBreakDamageThreshold.isFinite()) {
                playerRootDamageAccum += max(0f, hpBeforeCombatWhileRoot - hp)
                if (playerRootDamageAccum >= playerRootBreakDamageThreshold) {
                    playerRootTimer = 0f
                    playerRootDamageAccum = 0f
                    playerRootBreakDamageThreshold = Float.POSITIVE_INFINITY
                    matriarchProximityTimer = 0f
                    rpgToast = "ROOT BROKEN"
                    rpgToastTimer = 1.2f
                }
            }

            val pickupIterator = pickups.iterator()
            while (pickupIterator.hasNext()) {
                val pickup = pickupIterator.next()
                val dir = player - pickup.position
                if (dir.length() < 120f) {
                    pickup.position = pickup.position + dir.normalized() * dt * 260f
                }
                if (dir.length() < 32f) {
                    xp += pickup.xp
                    runResources = (runResources + pickup.resources).capped(runMaterialCapacity)
                    val lootText = pickup.resources.summary().takeIf { it != "no materials" }
                    rpgToast = if (lootText != null) "+${pickup.xp} XP • $lootText" else "+${pickup.xp} XP"
                    rpgToastTimer = 1.8f
                    burst(pickup.position, theme.accent, 6, 70f)
                    pickupIterator.remove()
                }
            }

            while (xp >= xpToNext) {
                xp -= xpToNext
                level += 1
                pendingLevelUps += 1
                xpToNext = (xpToNext * 1.22f).toInt().coerceAtLeast(24)
                hp = min(stats.maxHp + bonusHp, hp + 18f)
                rpgToast = if (pendingLevelUps > 1) {
                    "LEVEL UP • $pendingLevelUps powers waiting"
                } else {
                    "LEVEL UP • Choose a new power"
                }
                rpgToastTimer = 2.2f
                burst(player, Color.White, 14, 140f)
            }

            if (pendingLevelUps > 0 && levelUpChoices.isEmpty()) {
                val queuedChoices = buildUpgradeChoices(
                    spirit = spirit,
                    random = random,
                    bladeLevel = bladeLevel,
                    fireballLevel = fireballLevel,
                    riftLevel = riftLevel,
                    pulseLevel = pulseLevel,
                    guardianLevel = guardianLevel,
                    bossHunterLevel = bossHunterLevel,
                    spiritBondLevel = spiritBondLevel,
                    foxAfterimage = foxAfterimage,
                    foxDoubleDash = foxDoubleDash,
                    dragonBurn = dragonBurn,
                    dragonSideWave = dragonSideWave,
                    wukongDoubleStrike = wukongDoubleStrike,
                    wukongSpin = wukongSpin,
                    abilitiesOnly = expedition != null,
                )
                if (queuedChoices.isNotEmpty()) {
                    levelUpChoices = queuedChoices
                    paused = true
                } else {
                    if (expedition != null) {
                        pendingLevelUps = 0; levelUpChoices = emptyList(); paused = false
                        rpgToast = "Все способности и эволюции развиты полностью"; rpgToastTimer = 2.6f
                    } else {
                        val ascensionLevels = pendingLevelUps.coerceAtLeast(1)
                        val ascensionHp = 6f * ascensionLevels
                        bonusHp += ascensionHp; hp = min(stats.maxHp + bonusHp, hp + ascensionHp)
                        repeat(ascensionLevels) { damageMul *= 1.02f }
                        pendingLevelUps = 0; levelUpChoices = emptyList(); paused = false
                        rpgToast = "ASCENSION ×$ascensionLevels • +${ascensionHp.toInt()} MAX HP • +${ascensionLevels * 2}% DMG"; rpgToastTimer = 2.6f
                        burst(player, theme.accent, 18, 150f)
                    }
                }
            }

            if (wukongSpin && random.nextFloat() < 0.22f) {
                enemies.forEach { enemy: Enemy ->
                    if ((enemy.position - player).length() < 92f) {
                        dealDamageToEnemy(enemy, stats.damage * damageMul * 0.22f)
                        enemy.hitFlash = 0.08f
                    }
                }
            }

            val trailIterator = playerTrail.listIterator()
            while (trailIterator.hasNext()) {
                val item = trailIterator.next()
                val nextAlpha = item.second - dt
                if (nextAlpha <= 0f) trailIterator.remove() else trailIterator.set(item.first to nextAlpha)
            }
            // Presentation only: the damage calculation above remains authoritative.
            if (hpBeforeCombatWhileRoot - hp > 0.01f && playerHitVisualTimer <= 0f) playerHitVisualTimer = 0.20f
            screenShake = max(0f, screenShake - dt * 1.8f)

            val particleIterator = particles.iterator()
            while (particleIterator.hasNext()) {
                val part = particleIterator.next()
                part.position = part.position + part.velocity * dt
                part.life -= dt
                if (part.life <= 0f) particleIterator.remove()
            }

            val damageNumberIterator = damageNumbers.iterator()
            while (damageNumberIterator.hasNext()) {
                val number = damageNumberIterator.next()
                number.position = number.position + number.velocity * dt
                number.life -= dt
                if (number.life <= 0f) damageNumberIterator.remove()
            }

            // Hard safety caps to avoid state-list growth and ANR spikes on lower-end phones.
            while (particles.size > 120) particles.removeAt(0)
            while (damageNumbers.size > 70) damageNumbers.removeAt(0)
            while (projectiles.size > 48) projectiles.removeAt(0)
            while (enemySkillShots.size > 40) enemySkillShots.removeAt(0)
            while (pickups.size > 80) pickups.removeAt(0)
            while (areaEffects.size > 48) {
                val removableIndex = areaEffects.indexOfFirst { !it.persistentUntilBossDeath }
                if (removableIndex >= 0) areaEffects.removeAt(removableIndex) else break
            }
            while (bossLineTelegraphs.size > 6) bossLineTelegraphs.removeAt(0)
            while (playerTrail.size > 18) playerTrail.removeAt(0)

            if (hp <= 0f) {
                if (testLabMode && testGodMode) {
                    hp = stats.maxHp + bonusHp
                } else {
                    finishRunOnce()
                    return@LaunchedEffect
                }
            }

            }
            delay(4)
        }
    }

    var objectsSemanticTag by remember { mutableStateOf("survivor_arena_objects:count=${obstacles.size};visible=0") }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF050A12))
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag(objectsSemanticTag)
    ) {
        val screenWidth = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val screenHeight = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val bossFight = expedition?.phase == ExpeditionPhase.BOSS
        val framedArena = expedition?.let { session ->
            session.layout.bossArena.takeIf {
                bossFight || (session.objectives.bossDefeated &&
                    session.phase == ExpeditionPhase.OVERWORLD && it.containsActor(player.x, player.y))
            }
        }
        val safeTop = with(LocalDensity.current) { 130.dp.toPx() }.coerceAtMost(screenHeight * .38f)
        val safeBottom = screenHeight - with(LocalDensity.current) { 136.dp.toPx() }.coerceAtMost(screenHeight * .36f)
        val arenaEntryProgress by animateFloatAsState(
            targetValue = if (framedArena == null) 0f else 1f,
            animationSpec = tween(300),
            label = "expedition arena framing",
        )
        val arenaView = framedArena?.let {
            ExpeditionArenaView.fit(it, screenWidth, screenHeight, safeTop, screenHeight - safeBottom, arenaEntryProgress)
        }
        val cameraZoom = arenaView?.zoom ?: 1f
        val viewWidth = screenWidth / cameraZoom
        val viewHeight = screenHeight / cameraZoom
        // Rendering must never consume the gameplay RNG; elapsed freezes with pause/lifecycle.
        val shakeOffset = if (!runFinished && screenShake > 0.01f) Vec2(
            sin(elapsed * 87f) * 8f * screenShake,
            sin(elapsed * 113f + .7f) * 6f * screenShake,
        ) else Vec2.Zero
        val camera = arenaView?.let { Vec2(it.center.x, it.center.y) + shakeOffset } ?: Vec2(
            x = player.x.coerceIn(min(screenWidth * .5f, worldWidth * .5f), max(worldWidth - screenWidth * .5f, worldWidth * .5f)) + shakeOffset.x,
            y = player.y.coerceIn(min(screenHeight * .5f, worldHeight * .5f), max(worldHeight - screenHeight * .5f, worldHeight * .5f)) + shakeOffset.y,
        )

        fun toScreen(world: Vec2): Offset {
            return Offset(
                x = world.x - camera.x + viewWidth * 0.5f,
                y = world.y - camera.y + viewHeight * 0.5f,
            )
        }

        SideEffect { viewportSize = Size(viewWidth, viewHeight); viewportCenter = camera }
        val latestCamera by rememberUpdatedState(camera)

        val activeGuardian = enemies.firstOrNull { it.kind == EnemyKind.BOSS && it.bossId != null }
        val wardenPreparingDash = bossFight && activeGuardian?.let {
            it.bossId == BossId.GRAVE_WARDEN && it.dashWarmup > 0f && it.dashTime > 0f && it.stunTimer <= 0f
        } == true
        val bossStateTag = activeGuardian?.let { enemy ->
            val fraction = enemy.hp / enemy.maxHp.coerceAtLeast(1f)
            val phase = if (fraction <= .25f) 3 else if (fraction <= .5f) 2 else 1
            val base = "survivor_boss:${enemy.bossId!!.name};hp=${enemy.hp};maxHp=${enemy.maxHp};phase=$phase;clock=${(elapsed * 1000).toLong()};telegraphs=${bossTelegraphs.size + bossLineTelegraphs.size + bossArcWaves.size + bossGroundWaves.size};casts=${enemy.visualSkillCasts};practice=${practiceBossId != null};testLab=$testLabMode;god=$testGodMode;heroHp=$hp"
            if (arenaFixture != null && framedArena != null) base +
                ";bossX=${enemy.position.x};bossY=${enemy.position.y};heroX=${player.x};heroY=${player.y}" +
                ";arenaLeft=${framedArena.left};arenaTop=${framedArena.top};arenaRight=${framedArena.right};arenaBottom=${framedArena.bottom}" +
                ";cameraX=${camera.x};cameraY=${camera.y};zoom=$cameraZoom;screenW=$screenWidth;screenH=$screenHeight;safeTop=$safeTop;safeBottom=$safeBottom" +
                ";bossFight=$bossFight;attackWarnings=${bossTelegraphs.size + bossLineTelegraphs.size + (if (wardenPreparingDash) 1 else 0)}" +
                ";minionCoordinates=${enemies.filter { it.summonOwnerBossId != null }.joinToString("|") { "${it.position.x},${it.position.y}" }}"
            else base
        } ?: "survivor_arena"
        val visibleProps = obstacles.count {
            val g = SurvivorWorldRules.objectGeometry(it.kind.name, it.x, it.y, it.width, it.height)
            val p = toScreen(Vec2(g.left, g.top))
            p.x + g.width > 0 && p.x < screenWidth && p.y + g.height > 0 && p.y < screenHeight
        }
        val baseObjectsTag = "survivor_arena_objects:count=${obstacles.size};visible=$visibleProps;kinds=${obstacles.map { it.kind.name }.distinct().joinToString(",")}"
        val actualObjectsTag = if (paused) {
            // Detailed diagnostic snapshots are formed only after simulation is frozen.
            val activeSolids = solidObjects.filter { it.decorIndex < 0 || it.decorIndex !in destroyedSoulDecorIndices }
            val nearestSolids = activeSolids.sortedBy {
                val dx = it.geometry.centerX - player.x
                val dy = it.geometry.centerY - player.y
                dx * dx + dy * dy
            }.take(12)
            val solidState = nearestSolids.joinToString("|") { solid ->
                val id = if (solid.decorIndex >= 0) "d${solid.decorIndex}" else "o${solidObstacles.indexOf(solid)}"
                val g = solid.geometry
                "$id,${solid.kind},${g.centerX},${g.centerY},${g.radiusX},${g.radiusY}"
            }
            val altarState = shrines.joinToString("|") { "${it.center.x},${it.center.y},${it.radius}" }
            baseObjectsTag + ";heroX=${player.x};heroY=${player.y};hp=$hp;paused=true;clock=${(elapsed * 1000).toLong()};actorRadius=14" +
                ";walkBlocks=$walkCollisionBlocks;dashBlocks=$dashCollisionBlocks;lastKind=$lastCollisionKind" +
                ";lastFromX=${lastCollisionFrom.x};lastFromY=${lastCollisionFrom.y};lastDesiredX=${lastCollisionDesired.x};lastDesiredY=${lastCollisionDesired.y}" +
                ";lastResolvedX=${lastCollisionResolved.x};lastResolvedY=${lastCollisionResolved.y}" +
                ";cameraX=${camera.x};cameraY=${camera.y};screenW=$screenWidth;screenH=$screenHeight" +
                ";solidCount=${activeSolids.size};solidKinds=${activeSolids.map { it.kind }.distinct().joinToString(",")};solids=$solidState;altars=$altarState"
        } else baseObjectsTag + ";paused=false"
        SideEffect { objectsSemanticTag = actualObjectsTag }

        val expeditionStateTag = expedition?.metadata(ExpeditionPoint(player.x, player.y), hp, paused, elapsed, wave, levelUpChoices.size)
        val sceneModifier = Modifier.fillMaxSize().testTag(bossStateTag)
            .pointerInput(fireballAimMode, isMageCaster, screenWidth, screenHeight) {
                if (fireballAimMode && !isMageCaster) {
                    detectTapGestures { offset ->
                        val target = Vec2(
                            x = offset.x + latestCamera.x - screenWidth * 0.5f,
                            y = offset.y + latestCamera.y - screenHeight * 0.5f,
                        )
                        fireballAimMode = false
                        fireballRequest = clampInsideWorld(target, worldWidth, worldHeight)
                    }
                }
            }
        val drawScene: DrawScope.() -> Unit = {
            // The expedition uses real map coordinates, the practice arena keeps its existing scenery.
            if (expedition != null) {
                val cameraOffset = Offset(camera.x, camera.y)
                if (expedition.phase == ExpeditionPhase.ROOM) {
                    val room = expedition.currentRoom!!
                    drawExpeditionRoom(expeditionArt, expedition.definition, room.width, room.height, cameraOffset, room.blockedArea)
                    val door = toScreen(Vec2(expedition.roomDoor.x, expedition.roomDoor.y))
                    drawCircle(if (expedition.roomReady) MoonAmber.copy(alpha = .25f) else MoonCoral.copy(alpha = .12f), 65f, door)
                    drawCircle(if (expedition.roomReady) MoonAmber else MoonCoral.copy(alpha = .45f), 42f, door, style = Stroke(4f))
                    val arrival = toScreen(Vec2(expedition.roomArrival.x, expedition.roomArrival.y))
                    drawCircle(Color(0xFF99A7C9).copy(alpha = .5f), 28f, arrival, style = Stroke(3f))
                } else {
                    drawExpeditionGround(expeditionArt, expedition.definition, expedition.layout, cameraOffset)
                    drawExpeditionScenery(expeditionArt, expedition.definition, expedition.layout, cameraOffset,
                        expedition.objectives.zones.filter { it.discovered }.map { it.id }.toSet(),
                        expedition.objectives.zones.filter { it.clears > 0 }.map { it.id }.toSet(),
                        expedition.gateOpen, expedition.objectives.returnPortalOpen, elapsed, inBossFight = bossFight)
                    expedition.layout.resources.forEachIndexed { index, resource ->
                        if (index !in expedition.collectedResources) {
                            val p = toScreen(Vec2(resource.x, resource.y))
                            drawCircle(MoonAmber.copy(alpha = .12f), 26f, p)
                            drawExpeditionPropArt(expeditionArt, when (index % 4) { 0 -> "CHEST"; 1 -> "ORE"; 2 -> "ORE"; else -> "CRYSTAL" }, p, 64f)
                        }
                    }
                    expedition.layout.secrets.forEachIndexed { index, secret ->
                        if (index !in expedition.collectedSecrets && (player - Vec2(secret.x, secret.y)).length() < 420f) {
                            val p = toScreen(Vec2(secret.x, secret.y))
                            drawCircle(Color(0xFFBCA0F4).copy(alpha = .22f), 30f + sin(elapsed * 3f) * 4f, p)
                            drawExpeditionPropArt(expeditionArt, "CHEST", p, 82f)
                        }
                    }
                    expedition.echo?.takeIf { !expedition.objectives.echoDefeated && it.zoneId == null && !expedition.echoSpawned }?.let { shadow ->
                        val p = toScreen(Vec2(shadow.x, shadow.y))
                        drawCircle(Color(0xFFC0A2E5).copy(alpha = .16f), 55f + sin(elapsed * 2f) * 6f, p)
                    }
                }
            } else {
            drawRect(Color(0xFF5F7088))
            drawImage(
                image = mapBackground,
                dstOffset = IntOffset((-camera.x + size.width * 0.5f).roundToInt(), (-camera.y + size.height * 0.5f).roundToInt()),
                dstSize = IntSize(worldWidth.roundToInt(), worldHeight.roundToInt()),
            )
            drawRect(theme.haze.copy(alpha = 0.10f))
            }

            if (expedition != null) {
                mapFields.forEachIndexed { index, field ->
                    val p = toScreen(Vec2(field.center.x, field.center.y))
                    val color = when (field.kind) { ExpeditionMechanic.POISON -> Color(0xFF80B982); ExpeditionMechanic.FROST -> Color(0xFF9ACBE1); ExpeditionMechanic.RUNES -> Color(0xFFC6A0EF); else -> MoonCoral }
                    val spent = field.kind == ExpeditionMechanic.RUNES && field.id in usedRunes
                    val cycle = (elapsed + index * .7f) % 4f
                    val warning = field.kind == ExpeditionMechanic.TRAPS && cycle > 3.2f
                    drawCircle(color.copy(alpha = if (spent) .04f else if (warning) .35f else .16f), field.radius, p)
                    drawCircle(color.copy(alpha = if (spent) .18f else if (warning) .9f else .48f), field.radius,
                        p, style = Stroke(if (warning) 4f else 2f))
                    if (field.kind == ExpeditionMechanic.RUNES) drawDiamond(p, 16f, color.copy(alpha = if (spent) .2f else .8f))
                    if (field.kind == ExpeditionMechanic.TRAPS) repeat(6) { tooth ->
                        val angle = tooth * PI.toFloat() / 3f
                        val base = p + Offset(cos(angle), sin(angle)) * field.radius * .65f
                        drawLine(color.copy(alpha = .7f), base, base + Offset(-4f, -12f), 3f)
                    }
                }
                if (expedition.phase != ExpeditionPhase.ROOM && healingAltar != null) {
                    val altar = toScreen(Vec2(healingAltar.x, healingAltar.y))
                    drawCircle(Color(0xFFE4CF9A).copy(alpha = .12f), 95f + sin(elapsed * 2f) * 5f, altar)
                    drawExpeditionPropArt(expeditionArt, "HEALING_SHRINE", altar, 128f)
                }
            }

            terrainZones.forEach { zone ->
                val p = toScreen(zone.center)
                if (p.x > -zone.radius && p.x < size.width + zone.radius && p.y > -zone.radius && p.y < size.height + zone.radius) {
                    val color = if (zone.kind == TerrainKind.SWAMP) Color(0xFF75958D) else MoonCoral
                    drawCircle(color.copy(alpha = 0.15f), zone.radius, p)
                    drawCircle(color.copy(alpha = 0.48f), zone.radius, p, style = Stroke(2f))
                    if (zone.kind == TerrainKind.THORNS) {
                        repeat(8) { i ->
                            val angle = i * PI.toFloat() / 4f
                            val point = p + Offset(cos(angle), sin(angle)) * zone.radius * 0.72f
                            drawLine(color.copy(alpha = 0.68f), point, point + Offset(-6f, -12f), 2f, StrokeCap.Round)
                        }
                    }
                }
            }

            decor.forEachIndexed { index, node ->
                if (destroyedSoulDecorIndices.contains(index)) return@forEachIndexed
                val sprite = decorSprites.getOrNull(node.spriteIndex) ?: return@forEachIndexed
                val anchor = toScreen(node.anchor)
                if (anchor.x > -120f && anchor.x < size.width + 120f && anchor.y > -120f && anchor.y < size.height + 120f) {
                    if (sprite.assetName.contains("soul", ignoreCase = true)) {
                        drawCircle(MoonInk.copy(alpha = 0.09f), 17f, anchor)
                        drawDiamond(anchor + Offset(0f, -10f), 8f, MoonInk.copy(alpha = 0.85f))
                    } else {
                        val solid = solidDecor.getOrNull(index) ?: return@forEachIndexed
                        val g = solid.geometry
                        val topLeft = toScreen(Vec2(g.left, g.top))
                        drawSurvivorPropArt(worldArt, solid.kind, Rect(topLeft, Size(g.width, g.height)), node.alpha)
                    }
                }
            }

            hazards.forEach { zone ->
                val p = toScreen(zone.center)
                if (p.x > -zone.radius && p.x < size.width + zone.radius && p.y > -zone.radius && p.y < size.height + zone.radius) {
                    drawCircle(MoonCoral.copy(alpha = 0.09f), zone.radius, p)
                    drawCircle(MoonCoral.copy(alpha = 0.75f), zone.radius, p, style = Stroke(2.5f))
                    drawLine(MoonCoral.copy(alpha = 0.75f), p + Offset(-7f, -7f), p + Offset(7f, 7f), 2.5f)
                    drawLine(MoonCoral.copy(alpha = 0.75f), p + Offset(7f, -7f), p + Offset(-7f, 7f), 2.5f)
                }
            }

            shrines.forEach { shrine ->
                val p = toScreen(shrine.center)
                if (p.x > -shrine.radius && p.x < size.width + shrine.radius && p.y > -shrine.radius && p.y < size.height + shrine.radius) {
                    drawCircle(MoonAmber.copy(alpha = 0.06f), shrine.radius, p)
                    drawCircle(MoonAmber.copy(alpha = 0.48f), shrine.radius, p, style = Stroke(2f))
                    drawOval(Color(0xFF172238).copy(alpha = 0.5f), p + Offset(-35f, 12f), Size(70f, 18f))
                    drawArc(MoonInk, 42f, 275f, false, p + Offset(-30f, -64f), Size(60f, 74f), style = Stroke(7f, cap = StrokeCap.Round))
                    drawDiamond(p + Offset(0f, -27f + sin(elapsed * 2f) * 3f), 10f, MoonAmber)
                }
            }

            obstacles.forEach { obstacle ->
                val visual = SurvivorWorldRules.objectGeometry(obstacle.kind.name, obstacle.x, obstacle.y, obstacle.width, obstacle.height)
                val topLeft = toScreen(Vec2(visual.left, visual.top))
                val rect = Rect(topLeft, Size(visual.width, visual.height))
                if (rect.right > -80f && rect.left < size.width + 80f && rect.bottom > -80f && rect.top < size.height + 80f) {
                    val geometry = SurvivorWorldRules.objectGeometry(obstacle.kind.name, obstacle.x, obstacle.y, obstacle.width, obstacle.height)
                    val visualTop = toScreen(Vec2(geometry.left, geometry.top))
                    drawSurvivorPropArt(worldArt, obstacle.kind.name, Rect(visualTop, Size(geometry.width, geometry.height)))
                }
            }

            if (riftCooldown <= 0.05f) {
                drawCircle(MoonAmber.copy(alpha = 0.30f), radius = 29f, center = toScreen(player) + Offset(0f, 18f), style = Stroke(2f))
            }

            playerTrail.forEach { (trailPos, alphaValue) ->
                drawCircle(MoonAmber.copy(alpha = 0.06f * alphaValue), radius = 20f + 10f * alphaValue, center = toScreen(trailPos))
            }

            pickups.forEach { pickup: Pickup ->
                val p = toScreen(pickup.position)
                if (p.x > -40f && p.x < size.width + 40f && p.y > -40f && p.y < size.height + 40f) {
                    drawDiamond(p, 8f + sin(elapsed * 3f), MoonAmber)
                }
            }

            bossTelegraphs.forEach { telegraph: BossAoeTelegraph ->
                val p = toScreen(telegraph.center)
                val progress = (1f - telegraph.delay / telegraph.maxDelay).coerceIn(0f, 1f)
                val alpha = 0.08f + 0.10f * progress
                val radius = telegraph.radius
                if (p.x > -radius && p.x < size.width + radius && p.y > -radius && p.y < size.height + radius) {
                    drawCircle(MoonCoral.copy(alpha = alpha), radius = radius, center = p)
                    drawCircle(MoonCoral.copy(alpha = 0.82f), radius = radius, center = p, style = Stroke(width = 3f + 4f * progress))
                    drawCircle(Color.White.copy(alpha = 0.45f * progress), radius = radius * progress, center = p, style = Stroke(width = 2f))
                }
            }

            bossArcWaves.forEach { arc: BossArcWave ->
                val center = toScreen(arc.origin)
                val progress = (arc.radius / arc.maxRadius).coerceIn(0f, 1f)
                val halfAngle = 0.34f + progress * 0.58f
                val directionAngle = atan2(arc.direction.y, arc.direction.x) * 180f / PI.toFloat()
                val sweep = halfAngle * 2f * 180f / PI.toFloat()
                val topLeft = Offset(center.x - arc.radius, center.y - arc.radius)
                drawArc(
                    color = MoonCoral.copy(alpha = 0.26f),
                    startAngle = directionAngle - sweep * 0.5f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = Size(arc.radius * 2f, arc.radius * 2f),
                    style = Stroke(width = arc.thickness + 4f, cap = StrokeCap.Round),
                )
                drawArc(
                    color = MoonCoral.copy(alpha = 0.92f),
                    startAngle = directionAngle - sweep * 0.5f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = Size(arc.radius * 2f, arc.radius * 2f),
                    style = Stroke(width = arc.thickness, cap = StrokeCap.Round),
                )
            }

            bossHomingChains.forEach { chain: BossHomingChain ->
                val p = toScreen(chain.position)
                drawCircle(MoonCoral.copy(alpha = 0.24f), radius = 25f, center = p)
                drawCircle(MoonCoral, radius = 13f, center = p, style = Stroke(width = 6f))
                drawLine(MoonCoral.copy(alpha = 0.78f), p - Offset(24f, 0f), p + Offset(24f, 0f), strokeWidth = 5f)
            }

            bossGroundWaves.forEach { groundWave: BossGroundWave ->
                val center = toScreen(groundWave.position)
                val side = Vec2(-groundWave.direction.y, groundWave.direction.x).normalized()
                val sideOffset = Offset(side.x * groundWave.halfWidth, side.y * groundWave.halfWidth)
                drawLine(
                    color = Color(0xFF5B4630).copy(alpha = 0.34f),
                    start = center - sideOffset,
                    end = center + sideOffset,
                    strokeWidth = 34f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = MoonCoral.copy(alpha = 0.92f),
                    start = center - sideOffset,
                    end = center + sideOffset,
                    strokeWidth = 8f,
                    cap = StrokeCap.Round,
                )
            }

            bossLineTelegraphs.forEach { line: BossLineTelegraph ->
                val start = toScreen(line.origin)
                val end = toScreen(line.origin + line.direction.normalized() * lineAttackLength(line))
                val tracking = line.trackingTime > 0f
                val alpha = if (tracking) 0.38f else 0.92f
                drawLine(
                    color = MoonCoral.copy(alpha = alpha),
                    start = start,
                    end = end,
                    strokeWidth = line.halfWidth * 2f,
                )
                drawLine(
                    color = Color.White.copy(alpha = if (tracking) 0.22f else 0.66f),
                    start = start,
                    end = end,
                    strokeWidth = if (tracking) 3f else 6f,
                )
            }

            if (wardenPreparingDash && framedArena != null && activeGuardian != null) {
                val direction = activeGuardian.dashDir.normalized()
                val length = framedArena.clipAttackLength(activeGuardian.position.x, activeGuardian.position.y,
                    direction.x, direction.y, 430f * 3f * activeGuardian.dashTime)
                val start = toScreen(activeGuardian.position)
                val end = toScreen(activeGuardian.position + direction * length)
                val intensity = (1f - activeGuardian.dashWarmup / .36f).coerceIn(0f, 1f)
                drawLine(MoonCoral.copy(alpha = .22f + .26f * intensity), start, end, 72f, StrokeCap.Round)
                drawLine(MoonCoral.copy(alpha = .55f + .32f * intensity), start, end, 5f, StrokeCap.Round)
            }

            playerCastEffects.forEach { effect ->
                val p = toScreen(effect.center)
                val fade = (effect.life / effect.maxLife).coerceIn(0f, 1f)
                drawCircle(MoonAmber.copy(alpha = fade * 0.46f), 24f + (1f - fade) * 36f, p, style = Stroke(2.5f))
            }

            areaEffects.forEach { effect: SkillAreaEffect ->
                val p = toScreen(effect.center)
                val alpha = if (effect.persistentUntilBossDeath) 0.88f else (effect.life / effect.maxLife).coerceIn(0f, 1f)
                val radius = if (effect.persistentUntilBossDeath) effect.maxRadius else effect.maxRadius * (1f - 0.45f * alpha)
                if (p.x > -radius && p.x < size.width + radius && p.y > -radius && p.y < size.height + radius) {
                    drawCircle(MoonAmber.copy(alpha = 0.12f * alpha), radius = radius, center = p)
                    drawCircle(MoonAmber.copy(alpha = 0.62f * alpha), radius = radius, center = p, style = Stroke(width = 4f))
                }
            }

            particles.forEach { particle: Particle ->
                val p = toScreen(particle.position)
                if (p.x > -40f && p.x < size.width + 40f && p.y > -40f && p.y < size.height + 40f) {
                    val alpha = (particle.life / particle.maxLife).coerceIn(0f, 1f)
                    drawCircle(MoonAmber.copy(alpha = alpha * 0.45f), radius = particle.size * alpha * 0.70f, center = p)
                }
            }

            enemySkillShots.forEach { shot: EnemySkillShot ->
                if (shot.activationDelay > 0f) return@forEach
                val p = toScreen(shot.position)
                if (p.x > -40f && p.x < size.width + 40f && p.y > -40f && p.y < size.height + 40f) {
                    drawCircle(MoonCoral.copy(alpha = 0.18f), radius = shot.radius + 9f, center = p)
                    drawCircle(MoonCoral, radius = shot.radius, center = p)
                }
            }

            projectiles.forEach { projectile: Projectile ->
                val p = toScreen(projectile.position)
                if (p.x > -40f && p.x < size.width + 40f && p.y > -40f && p.y < size.height + 40f) {
                    drawCircle(MoonAmber.copy(alpha = 0.20f), radius = projectile.radius + 6f, center = p)
                    drawCircle(MoonAmber, radius = projectile.radius, center = p)
                }
            }

            defeatedEnemyVisuals.forEach { defeated ->
                val p = toScreen(defeated.position)
                if (p.x > -180f && p.x < size.width + 180f && p.y > -180f && p.y < size.height + 180f) {
                    drawDefeatedEnemy(defeated, p, moonEnemyCombat, moonHeroActions, worldArt,
                        if (expedition != null) expeditionArt else null)
                }
            }
            enemies.forEach { enemy: Enemy ->
                val p = toScreen(enemy.position)
                if (p.x > -80f && p.x < size.width + 80f && p.y > -80f && p.y < size.height + 80f) {
                    if (enemy.expeditionShieldTimer > 0f) drawCircle(Color(0xFFBEA0EC).copy(alpha = .75f), enemy.radius + 14f, p, style = Stroke(3f))
                    if (enemy.banshiSoulWailCastTimer > 0f || enemy.banshiChaseTimer > 0f || enemy.banshiChokeTimer > 0f) {
                        drawCircle(MoonCoral.copy(alpha = 0.70f), enemy.radius + 12f, p, style = Stroke(2.5f))
                    }
                    if (expedition != null && enemy.kind != EnemyKind.BOSS) {
                        val family = enemy.expeditionFamily.ifBlank { expedition.definition.enemyFamilies.first().name }
                        val frame = if (enemy.visualAttackAge < .38f) 3 else if (enemy.visualSpeed > 1f) 1 + ((enemy.visualTravel / 25f).toInt() % 2) else 0
                        drawExpeditionEnemyArt(expeditionArt, family, p, survivorEnemyHeight(enemy.kind), frame,
                            enemy.visualFacingLeft, enemy.hitFlash)
                        if (enemy.hp < enemy.maxHp) {
                            drawLine(Color(0xFF171B30), p + Offset(-22f, -54f), p + Offset(22f, -54f), 5f, StrokeCap.Round)
                            drawLine(MoonCoral, p + Offset(-22f, -54f), p + Offset(-22f + 44f * (enemy.hp / enemy.maxHp).coerceIn(0f, 1f), -54f), 4f, StrokeCap.Round)
                        }
                    } else drawEnemy(enemy, p, elapsed, moonEnemyAtlas, moonEnemyCombat, moonHeroAtlas, moonHeroActions, worldArt)
                }
            }

            damageNumbers.forEach { number: FloatingDamageNumber ->
                val p = toScreen(number.position)
                if (p.x > -80f && p.x < size.width + 80f && p.y > -80f && p.y < size.height + 80f) {
                    drawFloatingDamageNumber(number, p)
                }
            }

            val playerOffset = toScreen(player)
            if (expedition != null && riftShieldTimer > 0f) {
                drawCircle(Color(0xFF9ACBEE).copy(alpha = .12f), 48f, playerOffset)
                drawCircle(Color(0xFF9ACBEE).copy(alpha = .75f), 44f + sin(elapsed * 8f) * 2f, playerOffset, style = Stroke(3f))
            }
            if (huntersMarkTimer > 0f) {
                val pulse = 36f + sin(elapsed * 9f) * 5f
                drawCircle(MoonCoral.copy(alpha = 0.18f), radius = pulse + 8f, center = playerOffset)
                drawCircle(MoonCoral.copy(alpha = 0.90f), radius = pulse, center = playerOffset, style = Stroke(width = 2.5f))
            }
            if (playerRootTimer > 0f) {
                drawCircle(MoonCoral.copy(alpha = 0.26f), radius = 38f, center = playerOffset)
                drawCircle(MoonCoral.copy(alpha = 0.88f), radius = 34f, center = playerOffset, style = Stroke(width = 2.5f))
            }
            if (persistentPoisonActive || timedPoisonTimer > 0f) {
                drawCircle(MoonCoral.copy(alpha = 0.32f), radius = 25f + sin(elapsed * 7f) * 3f, center = playerOffset, style = Stroke(width = 3f))
            }
            val companion = playerOffset + Offset(34f, -43f + sin(elapsed * 2f) * 4f)
            drawCircle(MoonInk.copy(alpha = 0.10f), 12f, companion)
            drawDiamond(companion, 5f, MoonInk.copy(alpha = 0.88f))
            val isMoving = playerVisualSpeed > 1f && playerStunTimer <= 0f && playerRootTimer <= 0f
            val heroHeight = 48.dp.toPx().coerceIn(108f, 160f)
            val attackInterval = (stats.attackInterval / attackSpeedMul).coerceAtLeast(0.12f)
            val anticipating = attackCooldown in .001f..min(.09f, attackInterval * .25f) && enemies.any { it.hp > 0f }
            val action = when {
                hp <= 0f || runFinished -> 3
                playerCastVisualAge < .36f -> 1
                playerAttackVisualAge < .30f || anticipating -> 0
                playerHitVisualTimer > 0f -> 2
                else -> -1
            }
            val stridePhase = playerVisualTravel / 28f
            val step = sin(stridePhase * PI.toFloat() / 4f)
            val breath = sin(elapsed * 2.4f)
            val foot = playerOffset + Offset(0f, heroHeight * .42f)
            val shadowWidth = heroHeight * (if (isMoving) .48f - abs(step) * .035f else .48f)
            drawOval(Color(0xFF070A15).copy(alpha = .30f),
                topLeft = foot - Offset(shadowWidth / 2f, 4f), size = Size(shadowWidth, heroHeight * .075f))
            var sx = 1f
            var sy = 1f
            var lean = 0f
            var shift = Offset.Zero
            var frame = 0
            var flash = 0f
            if (action >= 0) {
                when (action) {
                    0 -> {
                        // Wind-up uses the existing cooldown; the release phase begins on the real shot event.
                        val release = playerAttackVisualAge.coerceAtMost(.30f) / .30f
                        val snap = if (anticipating && playerAttackVisualAge >= .30f) {
                            PresentationMotion.attackOffset((1f - attackCooldown / .09f).coerceIn(0f, 1f) * .20f)
                        } else PresentationMotion.attackOffset(.375f + release * .625f)
                        val attackDirection = if (playerActionDirection.length() > .01f) playerActionDirection else lastMoveDir
                        shift = Offset(attackDirection.x, attackDirection.y) * (heroHeight * .075f * snap)
                        sx = 1f + snap * .035f; sy = 1f - snap * .025f
                        lean = if (attackDirection.x < 0f) -3.8f * snap else 3.8f * snap
                        frame = if (anticipating && playerAttackVisualAge >= .30f) {
                            PresentationMotion.actionFrame(1f - attackCooldown / .09f, frameCount = 3)
                        } else 3 + PresentationMotion.actionFrame(release, frameCount = 5)
                    }
                    1 -> {
                        val progress = (playerCastVisualAge / .36f).coerceIn(0f, 1f)
                        val lift = sin(progress * PI.toFloat())
                        shift = Offset(0f, -heroHeight * .025f * lift)
                        sy = 1f + .025f * lift; sx = 1f - .02f * lift
                        frame = PresentationMotion.actionFrame(progress)
                    }
                    2 -> {
                        val progress = (1f - playerHitVisualTimer / .20f).coerceIn(0f, 1f)
                        val recoil = sin(progress * PI.toFloat())
                        val away = if (playerActionDirection.length() > .01f) playerActionDirection else lastMoveDir
                        shift = Offset(-away.x, -away.y) * (heroHeight * .035f * recoil)
                        sx = 1f + .055f * recoil; sy = 1f - .065f * recoil
                        flash = (playerHitVisualTimer / .20f).coerceIn(0f, 1f) * .70f
                        frame = PresentationMotion.actionFrame(progress)
                    }
                    else -> { frame = 7; sy = .96f }
                }
                if (action != 2 && action != 3 && playerHitVisualTimer > 0f) {
                    val impact = (playerHitVisualTimer / .20f).coerceIn(0f, 1f)
                    sx += impact * .025f; sy -= impact * .035f
                    flash = max(flash, impact * .65f)
                }
                drawMoonHeroAction(
                    atlas = moonHeroActions, center = playerOffset + shift, height = heroHeight,
                    action = action, frame = frame, columns = 8,
                    flipX = playerVisualFacingLeft, scaleX = sx, scaleY = sy,
                    rotationDegrees = lean, flash = flash,
                )
            } else {
                val bob = if (isMoving) -abs(step) * heroHeight * .018f else -breath * heroHeight * .007f
                sx = if (isMoving) 1f + abs(step) * .018f else 1f - breath * .006f
                sy = if (isMoving) 1f - abs(step) * .014f else 1f + breath * .008f
                lean = if (isMoving) step * 1.4f else breath * .35f
                drawMoonHero(
                    atlas = moonHeroAtlas, center = playerOffset + Offset(0f, bob), height = heroHeight,
                    direction = moonDirection(foxDirectionFrom(if (isMoving) lastMoveDir else playerActionDirection)),
                    frame = if (isMoving) PresentationMotion.distanceWalkFrame(playerVisualTravel, 224f) else 0, columns = 8,
                    scaleX = sx, scaleY = sy, rotationDegrees = lean,
                )
            }

        }

        Canvas(sceneModifier) {
            if (cameraZoom == 1f) {
                drawScene()
            } else {
                // Expand DrawScope to the visible world span before scene culling.
                val horizontal = (screenWidth - viewWidth) * .5f
                val vertical = (screenHeight - viewHeight) * .5f
                withTransform({
                    scale(cameraZoom, cameraZoom, Offset(screenWidth * .5f, screenHeight * .5f))
                    inset(horizontal, vertical, horizontal, vertical)
                }) { drawScene() }
            }
        }

        if (expedition != null && ExpeditionMechanic.DARKNESS in expedition.definition.mechanics && framedArena == null) {
            Canvas(Modifier.fillMaxSize()) {
                val hero = toScreen(player)
                drawRect(Brush.radialGradient(listOf(Color.Transparent, Color.Transparent, Color(0xF0060814)),
                    center = hero, radius = 460f))
            }
        }

        InGameHudOverlay(
            theme = theme,
            expeditionStateTag = expeditionStateTag,
            spiritName = "${kit.emoji} ${kit.title}",
            petBondName = stats.bondName,
            petBondScore = stats.bondScore,
            hp = hp,
            maxHp = stats.maxHp + bonusHp,
            xp = xp.toFloat() / xpToNext.toFloat(),
            level = level,
            wave = wave,
            kills = kills,
            crystals = crystals,
            materialSummary = runResources.summary(),
            workshopSummary = workshopSummary,
            timeSeconds = elapsed.toInt(),
            riftReady = if (expedition != null) riftCooldown <= 0f && !paused && levelUpChoices.isEmpty() else if (isMageCaster) !paused && levelUpChoices.isEmpty() else riftCooldown <= 0f && !paused && levelUpChoices.isEmpty(),
            riftProgress = if (expedition != null) (1f - riftCooldown / (4.6f * effectiveCooldownFactor)).coerceIn(0f, 1f) else if (isMageCaster) 1f else (1f - (riftCooldown / max(0.1f, ((4.6f - riftCooldownBonus).coerceAtLeast(2.0f)) * effectiveCooldownFactor))).coerceIn(0f, 1f),
            fireballReady = if (expedition != null) shieldCooldown <= 0f && !paused && levelUpChoices.isEmpty() else if (isMageCaster) !paused && levelUpChoices.isEmpty() else fireballCooldown <= 0f && !paused && levelUpChoices.isEmpty(),
            fireballProgress = if (expedition != null) (1f - shieldCooldown / (12f * effectiveCooldownFactor)).coerceIn(0f, 1f) else if (isMageCaster) 1f else (1f - (fireballCooldown / max(0.1f, ((7.0f - fireballCooldownBonus).coerceAtLeast(3.4f)) * effectiveCooldownFactor))).coerceIn(0f, 1f),
            pulseReady = if (expedition != null) pulseCooldown <= 0f && !paused && levelUpChoices.isEmpty() else if (isMageCaster) fireballCooldown <= 0f && !paused && levelUpChoices.isEmpty() else pulseCooldown <= 0f && !paused && levelUpChoices.isEmpty(),
            pulseProgress = if (expedition != null) (1f - pulseCooldown / (8f * effectiveCooldownFactor)).coerceIn(0f, 1f) else if (isMageCaster) (1f - (fireballCooldown / max(0.1f, 3.2f * effectiveCooldownFactor))).coerceIn(0f, 1f) else (1f - (pulseCooldown / max(0.1f, ((8.0f - pulseCooldownBonus).coerceAtLeast(4.8f)) * effectiveCooldownFactor))).coerceIn(0f, 1f),
            fireballAimMode = fireballAimMode,
            isMageCaster = isMageCaster,
            statusText = when {
                practiceBossId != null -> "${survivorBossTitle(practiceBossId.name)} · ${activeGuardian?.hp?.toInt() ?: 0}/${activeGuardian?.maxHp?.toInt() ?: 0} HP · тренировка без наград"
                rpgToastTimer > 0f -> rpgToast
                bossBannerTimer > 0f -> bossBanner
                playerStunTimer > 0f -> "Оглушение"
                playerRootTimer > 0f -> "Корни удерживают тебя"
                playerHeavySlowTimer > 0f -> "Сильное замедление"
                persistentPoisonActive -> "Яд · найди янтарное святилище"
                timedPoisonTimer > 0f -> "Отравление"
                playerBleedTimer > 0f -> "Кровотечение"
                huntersMarkTimer > 0f -> "Метка охотника"
                playerSlowTimer > 0f -> "Замедление"
                hunterScoutBuffActive -> "Следопыт · +25% к находкам"
                activeRunPotions.isNotEmpty() -> activePotionHudText(activeRunPotions, emergencyFlaskAvailable)
                activeEnchantHudText(activeSkillEnchantments) != null -> activeEnchantHudText(activeSkillEnchantments)
                druidPactHudText(riftPactId) != null -> druidPactHudText(riftPactId)
                isMageCaster -> "Runes: ${mageRuneText(mageRuneSequence)} • Next: ${mageComboName(mageRuneSequence)}"
                else -> null
            },
            onPause = { paused = !paused },
            onExit = { if (practiceBossId != null) { exitSubmitted = true; onBackToLobby() } else showAbandonConfirmation = true },
            skill1Title = skill1Title,
            skill2Title = skill2Title,
            skill3Title = skill3Title,
            onRift = { if (expedition != null) castRift() else if (isMageCaster) addMageRune(MageRune.FLAME) else castRift() },
            onFireball = {
                if (expedition != null) {
                    if (!paused && levelUpChoices.isEmpty() && shieldCooldown <= 0f) {
                        riftShieldTimer = 1.6f; shieldCooldown = 12f * effectiveCooldownFactor
                        burst(player, Color(0xFF9CC9FF), 16, 100f)
                        rpgToast = "Лунный щит · 1,6 сек."; rpgToastTimer = 1.6f
                    }
                } else if (isMageCaster) {
                    addMageRune(MageRune.FROST)
                } else if (!paused && levelUpChoices.isEmpty() && fireballCooldown <= 0f) {
                    fireballAimMode = !fireballAimMode
                }
            },
            onPulse = { if (expedition != null) castRepulse() else if (isMageCaster) castMageSpell() else castRepulse() },
            paused = paused,
            practiceMode = practiceBossId != null,
            expeditionSession = expedition,
            compactBossFight = bossFight,
            expeditionAltar = healingAltar,
            expeditionSummary = expedition?.let { "${it.definition.titleRu} · печати ${it.objectives.seals}/${it.definition.sealQuota}" },
            expeditionDetail = expedition?.let { session -> when {
                session.phase == ExpeditionPhase.BOSS -> "СТРАЖ КАРТЫ"
                session.phase == ExpeditionPhase.ROOM -> "${session.currentZone?.titleRu} · комната ${(session.objectives.currentZone?.roomIndex ?: 0) + 1}/${session.currentZone?.roomCount} · " + if (session.roomReady) "выход открыт" else if (session.wavesComplete) "победи прежнего себя" else "волна ${(session.objectives.currentZone?.waveIndex ?: 0) + 1}/${session.currentRoom?.waveCount}"
                session.objectives.returnPortalOpen -> "Портал открыт · вернись в убежище"
                session.pursued -> "Преследование · оторвись и скройся из виду"
                !session.objectives.echoDefeated -> "Исследуй карту · найди прежнего себя"
                else -> "Найдено входов ${session.objectives.zones.count { it.discovered }}/6 · исследуй карту"
            } },
            player = player,
            worldWidth = worldWidth,
            worldHeight = worldHeight,
            hazards = hazards,
            shrines = shrines,
            enemies = enemies,
            joystickVector = dragVector,
            onJoystickChange = { dragVector = if (paused || !lifecycleActive) Vec2.Zero else it }
        )

        if (expedition != null && !paused && levelUpChoices.isEmpty() && !runFinished) {
            expedition.interaction(ExpeditionPoint(player.x, player.y))?.let { interaction ->
                StoryGameSurface(Modifier.align(Alignment.BottomCenter).padding(start = 95.dp, end = 95.dp, bottom = 150.dp)
                    .testTag("expedition_enter")) {
                    TextButton(onClick = { activateExpedition(interaction) }, enabled = interaction.enabled,
                        modifier = Modifier.fillMaxWidth()) {
                        Text(interaction.title, color = if (interaction.enabled) StoryPalette.Gold else StoryPalette.Muted,
                            textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
        if (expedition != null && expedition.exitAnimation > 0f && !runFinished) {
            Box(Modifier.fillMaxSize().background(Color(0xFF161329).copy(alpha = (expedition.exitAnimation * .7f).coerceIn(0f, .8f))), contentAlignment = Alignment.Center) {
                Text("Возвращение в Лунное убежище…", color = StoryPalette.Gold, fontFamily = FontFamily.Serif, fontSize = 20.sp)
            }
        }
        if (expeditionResult != null && deathSummary == null) {
            ExpeditionDeliveryOverlay(saved = resultSaved, victory = expeditionResult?.outcome == ExpeditionOutcome.VICTORY,
                onRetry = { resultSaved = null; resultRetry += 1 },
                onReturn = { if (resultSaved == true) { exitSubmitted = true; onReturnToSettlement() } })
        }

        if (testLabMode) {
            val activeTestBoss = enemies.firstOrNull { it.kind == EnemyKind.BOSS }
            TestLabBossPanel(
                bossLabel = activeTestBoss?.bossId?.let(::bossDisplayName) ?: "No active boss",
                chainPosition = "${testBossChainIndex + 1}/${testBossChain.size}",
                godMode = testGodMode,
                onKill = {
                    enemies.firstOrNull { it.kind == EnemyKind.BOSS }?.hp = 0f
                },
                onNext = {
                    switchTestBoss(testBossChainIndex + 1)
                },
                onHeal = {
                    hp = stats.maxHp + bonusHp
                },
                onToggleGod = {
                    testGodMode = !testGodMode
                    if (testGodMode) hp = stats.maxHp + bonusHp
                },
                onRestart = {
                    hp = stats.maxHp + bonusHp
                    switchTestBoss(0, resetChain = true)
                },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
            )
        }

        if (levelUpChoices.isNotEmpty()) {
            LevelUpOverlay(
                choices = levelUpChoices,
                accent = theme.accent,
                onPick = { option ->
                    when (option.kind) {
                        UpgradeKind.BLADE_PATH -> {
                            bladeLevel = option.level
                            when (option.level) {
                                2 -> damageMul *= 1.16f
                                3 -> Unit
                                4 -> critBonus += 0.07f
                                5 -> Unit
                                6 -> { critBonus += 0.08f; attackSpeedMul *= 1.10f }
                            }
                        }
                        UpgradeKind.FIREBALL_PATH -> {
                            fireballLevel = option.level
                            when (option.level) {
                                2 -> fireballCooldownBonus = (fireballCooldownBonus + 0.65f).coerceAtMost(3.6f)
                                3 -> fireballDamageMul *= 1.25f
                                4 -> fireballRadiusMul *= 1.22f
                                5 -> twinFireball = true
                                6 -> { fireballDamageMul *= 1.30f; fireballCooldownBonus = (fireballCooldownBonus + 0.55f).coerceAtMost(3.6f) }
                            }
                        }
                        UpgradeKind.RIFT_PATH -> {
                            riftLevel = option.level
                            when (option.level) {
                                2 -> Unit
                                3 -> riftDistanceMul *= 1.18f
                                4 -> riftDamageMul *= 1.45f
                                5 -> damageTakenMul *= 0.94f
                                6 -> { riftDamageMul *= 1.35f; riftCooldownBonus = (riftCooldownBonus + 0.45f).coerceAtMost(3.0f) }
                            }
                        }
                        UpgradeKind.PULSE_PATH -> {
                            pulseLevel = option.level
                            when (option.level) {
                                2 -> pulseRadiusMul *= 1.18f
                                3 -> pulseDamageMul = max(pulseDamageMul, 0.80f)
                                4 -> pulseCooldownBonus = (pulseCooldownBonus + 1.0f).coerceAtMost(3.0f)
                                5 -> { pulseDamageMul *= 1.55f; pulseRadiusMul *= 1.10f }
                            }
                        }
                        UpgradeKind.GUARDIAN_PATH -> {
                            guardianLevel = option.level
                            when (option.level) {
                                1 -> { bonusHp += 24f; hp = min(stats.maxHp + bonusHp, hp + 24f) }
                                2 -> damageTakenMul *= 0.92f
                                3 -> runRegenBonus += 1.2f
                                4 -> { bonusHp += 28f; hp = min(stats.maxHp + bonusHp, hp + 28f); damageTakenMul *= 0.94f }
                                5 -> { damageTakenMul *= 0.90f; hp = min(stats.maxHp + bonusHp, hp + 42f) }
                            }
                        }
                        UpgradeKind.BOSS_HUNTER_PATH -> {
                            bossHunterLevel = option.level
                            when (option.level) {
                                1 -> bossHunterDamageMul *= 1.18f
                                2 -> bossHunterDamageMul *= 1.20f
                                3 -> bossHunterDamageMul *= 1.25f
                                4 -> bossHunterDamageMul *= 1.35f
                            }
                        }
                        UpgradeKind.SPIRIT_BOND_PATH -> {
                            spiritBondLevel = option.level
                            when (option.level) {
                                1 -> { damageMul *= 1.08f; attackSpeedMul *= 1.06f }
                                2 -> { bonusHp += 18f; hp = min(stats.maxHp + bonusHp, hp + 18f); damageTakenMul *= 0.95f }
                                3 -> { damageMul *= 1.10f; critBonus += 0.05f; moveSpeedMul *= 1.06f }
                                4 -> { damageMul *= 1.12f; attackSpeedMul *= 1.08f; damageTakenMul *= 0.94f }
                            }
                        }
                        UpgradeKind.FOX_AFTERIMAGE -> foxAfterimage = true
                        UpgradeKind.FOX_DOUBLE_DASH -> { foxDoubleDash = true; riftDistanceMul *= 1.10f; riftDamageMul *= 1.15f }
                        UpgradeKind.DRAGON_BURN -> dragonBurn = true
                        UpgradeKind.DRAGON_SIDE_WAVE -> dragonSideWave = true
                        UpgradeKind.WUKONG_DOUBLE_STRIKE -> wukongDoubleStrike = true
                        UpgradeKind.WUKONG_SPIN -> wukongSpin = true
                    }
                    val remainingLevelUps = (pendingLevelUps - 1).coerceAtLeast(0)
                    pendingLevelUps = remainingLevelUps
                    if (remainingLevelUps > 0) {
                        val nextChoices = buildUpgradeChoices(
                            spirit = spirit,
                            random = random,
                            bladeLevel = bladeLevel,
                            fireballLevel = fireballLevel,
                            riftLevel = riftLevel,
                            pulseLevel = pulseLevel,
                            guardianLevel = guardianLevel,
                            bossHunterLevel = bossHunterLevel,
                            spiritBondLevel = spiritBondLevel,
                            foxAfterimage = foxAfterimage,
                            foxDoubleDash = foxDoubleDash,
                            dragonBurn = dragonBurn,
                            dragonSideWave = dragonSideWave,
                            wukongDoubleStrike = wukongDoubleStrike,
                            wukongSpin = wukongSpin,
                            abilitiesOnly = expedition != null,
                        )
                        if (nextChoices.isNotEmpty()) {
                            levelUpChoices = nextChoices
                            paused = true
                            rpgToast = "LEVEL UP • $remainingLevelUps choice${if (remainingLevelUps == 1) "" else "s"} remaining"
                            rpgToastTimer = 2.2f
                        } else {
                            // The selected card completed the final finite upgrade. Convert every
                            // remaining queued level into endless HP and damage progression.
                            val ascensionLevels = remainingLevelUps.coerceAtLeast(1)
                            val ascensionHp = 6f * ascensionLevels
                            bonusHp += ascensionHp
                            hp = min(stats.maxHp + bonusHp, hp + ascensionHp)
                            repeat(ascensionLevels) { damageMul *= 1.02f }
                            pendingLevelUps = 0
                            levelUpChoices = emptyList()
                            paused = false
                            rpgToast = "ASCENSION ×$ascensionLevels • +${ascensionHp.toInt()} MAX HP • +${ascensionLevels * 2}% DMG"
                            rpgToastTimer = 2.6f
                            burst(player, theme.accent, 18, 150f)
                        }
                    } else {
                        levelUpChoices = emptyList()
                        paused = false
                    }
                    burst(player, theme.accent, 16, 130f)
                }
            )
        }

        if (showAbandonConfirmation && deathSummary == null) {
            AlertDialog(
                onDismissRequest = { showAbandonConfirmation = false },
                title = { Text("Завершить путешествие?") },
                text = { Text(if (expedition != null) "Возвращение без победы завершит эту экспедицию. При добровольном выходе добыча не переносится. Бой остаётся на паузе." else "Ты вернёшься к порталу. Незавершённый забег и его находки не сохранятся. Бой остаётся на паузе.") },
                confirmButton = { TextButton(onClick = {
                    showAbandonConfirmation = false
                    if (expedition != null) finishExpedition(ExpeditionOutcome.ABANDON)
                    else { exitSubmitted = true; onBackToLobby() }
                }) { Text("Вернуться к порталу") } },
                dismissButton = { TextButton(onClick = { showAbandonConfirmation = false }) { Text("Остаться") } },
            )
        }
        practiceOutcome?.let { outcome ->
            Box(Modifier.fillMaxSize().background(Color(0xCC101525)), contentAlignment = Alignment.Center) {
                StoryPanel(Modifier.fillMaxWidth().padding(24.dp), contentPadding = PaddingValues(22.dp)) {
                    Text(outcome, fontSize = 26.sp, lineHeight = 32.sp, color = StoryPalette.Gold, fontWeight = FontWeight.Bold)
                    Text(practiceBossId?.let { survivorBossTitle(it.name) }.orEmpty(), color = StoryPalette.Cream, fontSize = 18.sp, lineHeight = 24.sp)
                    Text("Тренировочный бой завершён. Прогресс и инвентарь не изменены.", color = StoryPalette.Muted, fontSize = 13.sp, lineHeight = 18.sp)
                    StoryActionButton("К стражам", { exitSubmitted = true; onBackToLobby() }, Modifier.fillMaxWidth().testTag("survivor_practice_back"))
                }
            }
        }
        deathSummary?.let { summary ->
            RunFinishedOverlay(
                summary = summary,
                accent = theme.accent,
                saved = resultSaved,
                onExitToLobby = {
                    if (resultSaved == true) {
                        exitSubmitted = true
                        if (expedition != null) onReturnToSettlement() else onExit(summary)
                    } else if (resultSaved == false) {
                        resultSaved = null
                        resultRetry += 1
                    }
                }
            )
        }

    }
}


private fun DrawScope.drawFloatingDamageNumber(number: FloatingDamageNumber, position: Offset) {
    val alpha = (number.life / number.maxLife).coerceIn(0f, 1f)
    val scale = if (number.isBossHit) 1.18f else 1.0f
    val paint = Paint().apply {
        isAntiAlias = true
        textAlign = Paint.Align.CENTER
        textSize = 27f * scale
        color = android.graphics.Color.argb(
            (255f * alpha).roundToInt().coerceIn(0, 255),
            (number.color.red * 255f).roundToInt().coerceIn(0, 255),
            (number.color.green * 255f).roundToInt().coerceIn(0, 255),
            (number.color.blue * 255f).roundToInt().coerceIn(0, 255)
        )
        typeface = android.graphics.Typeface.DEFAULT_BOLD
    }
    val shadowPaint = Paint(paint).apply {
        color = android.graphics.Color.argb((170f * alpha).roundToInt().coerceIn(0, 255), 0, 0, 0)
        textSize = paint.textSize + 3f
    }

    drawIntoCanvas { canvas ->
        canvas.nativeCanvas.drawText(number.text, position.x + 2f, position.y + 2f, shadowPaint)
        canvas.nativeCanvas.drawText(number.text, position.x, position.y, paint)
    }
}

@Composable
private fun RunFinishedOverlay(
    summary: RunSummary,
    accent: Color,
    saved: Boolean?,
    onExitToLobby: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(100f)
            .background(Color.Black.copy(alpha = 0.74f)),
        contentAlignment = Alignment.Center
    ) {
        StoryGameSurface(
            modifier = Modifier
                .padding(18.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(30.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.24f))
                ) {
                    Text(
                        "ПАМЯТЬ ПУТЕШЕСТВИЯ",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        color = MoonInk,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    )
                }

                Text(
                    text = "Свет остаётся с тобой",
                    color = StoryPalette.Gold,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Serif,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = when (saved) {
                        true -> "Лис возвращается в святилище. Твоя история и собранные награды сохранены."
                        false -> "Не удалось сохранить результат. Освободи место на устройстве и повтори попытку. Награды не будут начислены дважды."
                        null -> "Сохраняем результат и находки путешествия…"
                    },
                    color = MoonInk.copy(alpha = 0.66f),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 17.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RunSummaryStat(label = "Время", value = "${summary.bestTimeSeconds}s", accent = accent, modifier = Modifier.weight(1f))
                    RunSummaryStat(label = "Волна", value = "${summary.wave}", accent = accent, modifier = Modifier.weight(1f))
                    RunSummaryStat(label = "Победы", value = "${summary.kills}", accent = accent, modifier = Modifier.weight(1f))
                }

                StoryGameSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StoryIcon(StoryIconKind.CRYSTAL, Modifier.size(28.dp))
                            Text("Находки путешествия", color = StoryPalette.Gold, fontFamily = FontFamily.Serif, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "Кристаллы +${summary.crystals}",
                            color = accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = summary.resources.summary().ifBlank { "Материалы не найдены" },
                            color = MoonInk.copy(alpha = 0.72f),
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                StoryActionButton(
                    text = when (saved) { true -> "Вернуться к порталу"; false -> "Повторить сохранение"; null -> "Сохранение…" },
                    onClick = onExitToLobby,
                    enabled = saved != null,
                    modifier = Modifier.fillMaxWidth().zIndex(101f),
                )
            }
        }
    }
}

@Composable
private fun RunSummaryStat(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    StoryGameSurface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(label.uppercase(), color = MoonInk.copy(alpha = 0.50f), fontSize = 8.sp, fontWeight = FontWeight.Black)
            Text(value, color = MoonInk, fontSize = 16.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun TestLabBossPanel(
    bossLabel: String,
    chainPosition: String,
    godMode: Boolean,
    onKill: () -> Unit,
    onNext: () -> Unit,
    onHeal: () -> Unit,
    onToggleGod: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Color(0xE6141822),
        border = BorderStroke(1.dp, Color(0xFFFFC857).copy(alpha = 0.68f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "TEST LAB • $chainPosition • $bossLabel",
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1
            )
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                CompactHudAction(text = "KILL", onClick = onKill)
                CompactHudAction(text = "NEXT", onClick = onNext)
                CompactHudAction(text = "HEAL", onClick = onHeal)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                CompactHudAction(text = if (godMode) "GOD ON" else "GOD OFF", onClick = onToggleGod)
                CompactHudAction(text = "RESTART CHAIN", onClick = onRestart)
            }
        }
    }
}

@Composable
private fun InGameHudOverlay(
    theme: BiomeTheme,
    spiritName: String,
    petBondName: String,
    petBondScore: Int,
    hp: Float,
    maxHp: Float,
    xp: Float,
    level: Int,
    wave: Int,
    kills: Int,
    crystals: Int,
    materialSummary: String,
    timeSeconds: Int,
    riftReady: Boolean,
    riftProgress: Float,
    fireballReady: Boolean,
    fireballProgress: Float,
    pulseReady: Boolean,
    pulseProgress: Float,
    fireballAimMode: Boolean,
    isMageCaster: Boolean,
    statusText: String?,
    workshopSummary: String,
    skill1Title: String = "Rift",
    skill2Title: String = "Fireball",
    skill3Title: String = "Push",
    onPause: () -> Unit,
    onExit: () -> Unit,
    onRift: () -> Unit,
    onFireball: () -> Unit,
    onPulse: () -> Unit,
    paused: Boolean,
    practiceMode: Boolean,
    expeditionSummary: String? = null,
    expeditionStateTag: String? = null,
    expeditionDetail: String? = null,
    expeditionSession: ExpeditionSession? = null,
    compactBossFight: Boolean = false,
    expeditionAltar: ExpeditionPoint? = null,
    player: Vec2,
    worldWidth: Float,
    worldHeight: Float,
    hazards: List<HazardZone>,
    shrines: List<ShrineZone>,
    enemies: List<Enemy>,
    joystickVector: Vec2,
    onJoystickChange: (Vec2) -> Unit,
) {
    val expeditionAccessibility = if (expeditionStateTag == null) Modifier else
        Modifier.testTag(expeditionStateTag).semantics {
            contentDescription = "Путешествие. ${expeditionSummary.orEmpty()}. ${if (paused) "Пауза" else "В пути"}. ${expeditionDetail.orEmpty()}"
        }
    Box(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp).then(expeditionAccessibility)) {
        Column(Modifier.align(Alignment.TopCenter).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            val boss = enemies.firstOrNull { it.kind == EnemyKind.BOSS }
            StoryGameSurface(
                modifier = if (compactBossFight) Modifier.testTag("expedition_boss_hud") else Modifier,
                shape = RoundedCornerShape(22.dp),
            ) {
                Row(Modifier.padding(start = 14.dp, end = 5.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("ЛИС · УР. $level", color = StoryPalette.Gold, fontFamily = FontFamily.Serif, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            Text("${hp.coerceAtLeast(0f).toInt()} / ${maxHp.toInt()}", color = MoonInk.copy(alpha = 0.72f), fontSize = 11.sp)
                        }
                        Box(Modifier.fillMaxWidth().height(7.dp).background(MoonInk.copy(alpha = 0.10f), CircleShape)) {
                            Box(Modifier.fillMaxWidth((hp / maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)).height(7.dp).background(MoonCoral, CircleShape))
                        }
                        if (compactBossFight && boss != null) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(boss.bossId?.let { survivorBossTitle(it.name) } ?: "Страж", color = MoonAmber,
                                    fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                Box(Modifier.weight(1f).height(4.dp).background(MoonInk.copy(alpha = .12f), CircleShape)) {
                                    Box(Modifier.fillMaxWidth((boss.hp / boss.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f))
                                        .height(4.dp).background(MoonAmber, CircleShape))
                                }
                            }
                        } else {
                            Box(Modifier.fillMaxWidth().height(3.dp).background(MoonInk.copy(alpha = 0.08f), CircleShape)) {
                                Box(Modifier.fillMaxWidth(xp.coerceIn(0f, 1f)).height(3.dp).background(MoonAmber, CircleShape))
                            }
                        }
                    }
                    if (!compactBossFight) {
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(if (expeditionSummary != null) "ПЕЧАТИ" else "ВОЛНА $wave", color = MoonAmber, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            Text(if (expeditionSummary != null) expeditionSummary.substringAfter("печати ") else "${timeSeconds / 60}:${(timeSeconds % 60).toString().padStart(2, '0')}", color = MoonInk.copy(alpha = 0.65f), fontSize = 12.sp)
                        }
                    }
                    StoryGameSurface(
                        modifier = Modifier.size(48.dp).testTag(if (paused) "survivor_resume" else "survivor_pause").semantics { contentDescription = if (paused) "Продолжить забег" else "Пауза" }.clickable(onClick = onPause),
                        shape = CircleShape,
                    ) {
                        Canvas(Modifier.fillMaxSize().padding(16.dp)) {
                                    if (paused) {
                                val triangle = Path().apply { moveTo(size.width * 0.18f, 0f); lineTo(size.width, size.height * 0.5f); lineTo(size.width * 0.18f, size.height); close() }
                                drawPath(triangle, MoonInk)
                            } else {
                                drawLine(MoonInk, Offset(size.width * 0.25f, 0f), Offset(size.width * 0.25f, size.height), 3.dp.toPx(), StrokeCap.Round)
                                drawLine(MoonInk, Offset(size.width * 0.75f, 0f), Offset(size.width * 0.75f, size.height), 3.dp.toPx(), StrokeCap.Round)
                            }
                        }
                    }
                }
            }
            if (expeditionSummary != null && !compactBossFight) {
                Column(Modifier.fillMaxWidth().background(MoonPanel.copy(alpha = .90f), RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 7.dp)) {
                    Text(expeditionSummary.substringBefore(" · печати"), color = StoryPalette.Gold, fontSize = 14.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
                    Text(expeditionDetail.orEmpty(), color = StoryPalette.Cream, fontSize = 11.sp, lineHeight = 15.sp)
                }
            }
            if (boss != null && !compactBossFight) {
                StoryGameSurface(shape = RoundedCornerShape(14.dp)) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(if (boss.legacyHero != null || boss.expeditionEcho != null) "ТВОЁ ЭХО · ПРЕВЗОЙДИ СЕБЯ" else "СТРАЖ ПОРТАЛА", color = if (boss.legacyHero != null || boss.expeditionEcho != null) Color(0xFFCEB0DB) else MoonCoral, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Box(Modifier.fillMaxWidth().height(4.dp).background(MoonInk.copy(alpha = 0.08f), CircleShape)) {
                            Box(Modifier.fillMaxWidth((boss.hp / boss.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)).height(4.dp).background(MoonCoral, CircleShape))
                        }
                    }
                }
            }
            if (fireballAimMode && !isMageCaster) {
                Text("Укажи цель на арене", color = MoonAmber, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().background(MoonPanel.copy(alpha = 0.90f), CircleShape).padding(8.dp))
            } else if (!statusText.isNullOrBlank()) {
                Text(statusText, color = MoonInk.copy(alpha = 0.90f), fontSize = 11.sp, textAlign = TextAlign.Center, maxLines = 2, modifier = Modifier.fillMaxWidth().background(MoonPanel.copy(alpha = 0.82f), RoundedCornerShape(12.dp)).padding(7.dp))
            }
        }
        Row(
            modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.Bottom,
        ) {
            SkillButtonSmall(1, skill1Title, MoonAmber, riftReady, riftProgress, onRift)
            SkillButtonSmall(2, if (fireballAimMode) "Цель" else skill2Title, MoonAmber, fireballReady, fireballProgress, onFireball)
            SkillButtonSmall(3, skill3Title, Color(0xFFB8C9BD), pulseReady, pulseProgress, onPulse)
        }
        VirtualJoystick(Modifier.align(Alignment.BottomStart).padding(bottom = 16.dp).testTag("survivor_joystick"), joystickVector, onJoystickChange)
        if (paused) {
            StoryGameSurface(
                modifier = Modifier.align(Alignment.Center).widthIn(max = 330.dp),
                shape = RoundedCornerShape(28.dp),
            ) {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    Text("ЛУННАЯ ПЕРЕДЫШКА", color = StoryPalette.Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text("Приключение подождёт", color = MoonInk, fontFamily = FontFamily.Serif, fontSize = 21.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    Text(if (expeditionSummary != null) "$expeditionSummary · Победы $kills" else "Волна $wave  ·  Победы $kills  ·  Кристаллы $crystals", color = MoonInk.copy(alpha = 0.72f), fontSize = 12.sp, textAlign = TextAlign.Center)
                    Text("Связь с духом: $petBondScore / 100", color = MoonInk.copy(alpha = 0.60f), fontSize = 12.sp)
                    Text(workshopSummary, color = MoonAmber.copy(alpha = .90f), fontSize = 12.sp, textAlign = TextAlign.Center)
                    if (expeditionSession != null) {
                        ExpeditionSurveyMap(expeditionSession, ExpeditionPoint(player.x, player.y), expeditionAltar)
                    } else MiniMap(Modifier, player, worldWidth, worldHeight, hazards, shrines, enemies, theme)
                    StoryActionButton(text = "Продолжить", onClick = onPause, modifier = Modifier.fillMaxWidth().testTag("survivor_resume"))
                    StoryGameSurface(Modifier.fillMaxWidth().testTag(if (practiceMode) "survivor_practice_back" else "survivor_exit").clickable(onClick = onExit), shape = RoundedCornerShape(15.dp)) {
                        Text("Вернуться к порталу", color = MoonInk.copy(alpha = 0.72f), textAlign = TextAlign.Center, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().padding(14.dp))
                    }
                    Text(if (practiceMode) "Тренировка без наград. Зелья и прогресс сохранены." else "Награды сохраняются после завершения забега.", color = MoonInk.copy(alpha = 0.45f), fontSize = 10.sp, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun RightEdgeBars(hp: Float, maxHp: Float, xp: Float, level: Int, expColor: Color) {
    Surface(
        modifier = Modifier.width(172.dp),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF071018).copy(alpha = 0.46f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            EdgeBar(label = "HP", progress = (hp / maxHp).coerceIn(0f, 1f), fill = ArcaneColors.Danger, rightText = "${hp.toInt()}/${maxHp.toInt()}")
            EdgeBar(label = "XP", progress = xp.coerceIn(0f, 1f), fill = expColor, rightText = "Lv $level")
        }
    }
}

@Composable
private fun EdgeBar(label: String, progress: Float, fill: Color, rightText: String? = null) {
    Row(
        modifier = Modifier.height(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            label,
            color = fill,
            fontSize = 8.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.width(16.dp),
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .background(Color.White.copy(alpha = 0.13f), RoundedCornerShape(999.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .height(6.dp)
                    .background(fill, RoundedCornerShape(999.dp))
            )
        }
        if (rightText != null) {
            Text(
                rightText,
                color = Color.White.copy(alpha = 0.76f),
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.widthIn(min = 28.dp),
                maxLines = 1
            )
        }
    }
}


@Composable
private fun RunStatsPanel(
    expanded: Boolean,
    spiritName: String,
    petBondName: String,
    petBondScore: Int,
    wave: Int,
    timeSeconds: Int,
    kills: Int,
    crystals: Int,
    materialSummary: String,
    accent: Color,
    statusText: String?
) {
    StoryGameSurface(
        modifier = Modifier.widthIn(max = if (expanded) 238.dp else 190.dp),
        shape = RoundedCornerShape(if (expanded) 22.dp else 18.dp),
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (expanded) 12.dp else 9.dp,
                vertical = if (expanded) 10.dp else 7.dp
            ),
            verticalArrangement = Arrangement.spacedBy(if (expanded) 7.dp else 4.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("RIFT RUN", color = StoryPalette.Gold, fontFamily = FontFamily.Serif, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 0.8.sp)
                statusText?.let {
                    val isLoot = it.contains("XP") || it.contains("BOSS") || it.contains("LEVEL")
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isLoot) Color(0xFFF5E8C8).copy(alpha = 0.88f) else Color(0xFFFBBF24).copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, if (isLoot) accent.copy(alpha = 0.26f) else Color(0xFFFBBF24).copy(alpha = 0.18f))
                    ) {
                        Text(
                            it.take(if (expanded) 34 else 22),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            color = if (isLoot) Color(0xFF111827) else Color(0xFFFBBF24),
                            fontSize = 7.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1
                        )
                    }
                }
            }

            if (expanded) {
                Text(spiritName, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Black, maxLines = 1)
                Text("$petBondName • bond $petBondScore%", color = accent, fontSize = 10.sp, fontWeight = FontWeight.Black, maxLines = 1)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTiny("Wave", wave.toString(), accent)
                    StatTiny("Time", "${timeSeconds}s", Color.White)
                    StatTiny("Kills", kills.toString(), Color.White)
                    StatTiny("Gems", crystals.toString(), Color(0xFFFBBF24))
                }
            } else {
                CompactStatLine(
                    wave = wave,
                    timeSeconds = timeSeconds,
                    kills = kills,
                    crystals = crystals,
                    accent = accent
                )
            }

            if (materialSummary.isNotBlank()) {
                if (expanded) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.065f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.12f))
                    ) {
                        Text(
                            "Loot: ${materialSummary.take(28)}",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                } else {
                    Text(
                        "Loot: ${materialSummary.take(22)}",
                        color = Color.White.copy(alpha = 0.66f),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactStatLine(
    wave: Int,
    timeSeconds: Int,
    kills: Int,
    crystals: Int,
    accent: Color
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        InlineRunStat("W", wave.toString(), accent)
        InlineRunStat("T", "${timeSeconds}s", Color.White)
        InlineRunStat("K", kills.toString(), Color.White)
        InlineRunStat("G", crystals.toString(), Color(0xFFFBBF24))
    }
}

@Composable
private fun InlineRunStat(label: String, value: String, color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color.White.copy(alpha = 0.46f), fontSize = 7.sp, fontWeight = FontWeight.Black)
        Text(value, color = color, fontSize = 10.sp, fontWeight = FontWeight.Black, maxLines = 1)
    }
}

@Composable
private fun StatTiny(label: String, value: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.075f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.07f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(label.uppercase(), color = Color.White.copy(alpha = 0.46f), fontSize = 7.sp, fontWeight = FontWeight.Black)
            Text(value, color = color, fontSize = 12.sp, fontWeight = FontWeight.Black, maxLines = 1)
        }
    }
}


@Composable
private fun SkillButtonSmall(index: Int, title: String, accent: Color, active: Boolean, progress: Float, onClick: () -> Unit) {
    val label = when (title) {
        "Rift" -> "Рывок"
        "Fireball" -> "Искра"
        "Push" -> "Волна"
        "Flame Rune" -> "Пламя"
        "Frost Rune" -> "Иней"
        "Cast Spell" -> "Чары"
        else -> title
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Surface(
            modifier = Modifier.size(56.dp).semantics { contentDescription = "$label, ${if (active) "готово" else "восстанавливается"}" }.clickable(enabled = active || index == 2, onClick = onClick),
            shape = CircleShape, color = MoonPanel.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, accent.copy(alpha = if (active) 0.70f else 0.18f)),
        ) {
            Canvas(Modifier.fillMaxSize().padding(6.dp)) {
                val r = size.minDimension * 0.46f
                val c = center
                val ink = accent.copy(alpha = if (active) 1f else 0.37f)
                drawArc(accent.copy(alpha = if (active) 0.70f else 0.38f), -90f, progress.coerceIn(0f, 1f) * 360f, false, c - Offset(r, r), Size(r * 2f, r * 2f), style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round))
                when (index) {
                    1 -> {
                        val p = Path().apply { moveTo(c.x - r * 0.38f, c.y + r * 0.45f); lineTo(c.x + r * 0.32f, c.y - r * 0.48f); lineTo(c.x + r * 0.21f, c.y + r * 0.05f); lineTo(c.x + r * 0.49f, c.y + r * 0.05f) }
                        drawPath(p, ink, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                    }
                    2 -> {
                        val flame = Path().apply { moveTo(c.x, c.y - r * 0.56f); cubicTo(c.x + r * 0.70f, c.y + r * 0.08f, c.x + r * 0.40f, c.y + r * 0.63f, c.x, c.y + r * 0.49f); cubicTo(c.x - r * 0.58f, c.y + r * 0.49f, c.x - r * 0.42f, c.y - r * 0.04f, c.x, c.y - r * 0.56f) }
                        drawPath(flame, ink, style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round))
                    }
                    else -> {
                        drawCircle(ink, r * 0.15f, c)
                        drawArc(ink, -65f, 130f, false, c - Offset(r * 0.48f, r * 0.48f), Size(r * 0.96f, r * 0.96f), style = Stroke(1.7.dp.toPx(), cap = StrokeCap.Round))
                        drawArc(ink, 115f, 130f, false, c - Offset(r * 0.48f, r * 0.48f), Size(r * 0.96f, r * 0.96f), style = Stroke(1.7.dp.toPx(), cap = StrokeCap.Round))
                    }
                }
            }
        }
        Text(label, color = MoonInk.copy(alpha = if (active) 0.94f else 0.48f), fontSize = 10.sp, maxLines = 1, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun VirtualJoystick(modifier: Modifier = Modifier, vector: Vec2, onVectorChange: (Vec2) -> Unit) {
    Canvas(modifier = modifier.size(108.dp).semantics { contentDescription = "Джойстик движения" }.pointerInput(Unit) {
        detectDragGestures(onDragEnd = { onVectorChange(Vec2.Zero) }, onDragCancel = { onVectorChange(Vec2.Zero) }) { change, _ ->
            val maxRadius = (min(size.width, size.height).toFloat() * 0.31f).coerceAtLeast(1f)
            val px = change.position.x - size.width * 0.5f
            val py = change.position.y - size.height * 0.5f
            val len = sqrt(px * px + py * py)
            val scale = if (len > maxRadius && len > 0f) maxRadius / len else 1f
            onVectorChange(Vec2(px * scale / maxRadius, py * scale / maxRadius))
            change.consume()
        }
    }) {
        val r = size.minDimension * 0.46f
        drawCircle(MoonPanel.copy(alpha = 0.78f), r)
        drawCircle(MoonInk.copy(alpha = 0.20f), r, style = Stroke(1.dp.toPx()))
        repeat(4) { i ->
            val a = i * PI.toFloat() * 0.5f
            val dir = Offset(cos(a), sin(a))
            drawLine(MoonInk.copy(alpha = 0.22f), center + dir * r * 0.77f, center + dir * r * 0.87f, 1.5.dp.toPx(), StrokeCap.Round)
        }
        val knob = center + Offset(vector.x, vector.y) * (size.minDimension * 0.31f)
        drawCircle(Color(0xFF46516A), size.minDimension * 0.18f, knob)
        drawCircle(MoonInk.copy(alpha = 0.54f), size.minDimension * 0.18f, knob, style = Stroke(1.dp.toPx()))
        drawDiamond(knob, 4.dp.toPx(), MoonAmber)
    }
}

@Composable
private fun CombatHudPanel(
    modifier: Modifier = Modifier,
    accent: Color,
    content: @Composable ColumnScope.() -> Unit,
) {
    StoryGameSurface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(
                            accent.copy(alpha = 0.12f),
                            Color.Black.copy(alpha = 0.18f)
                        )
                    )
                )
                .padding(12.dp),
            content = content
        )
    }
}

@Composable
private fun CombatHudBar(label: String, progress: Float, fill: Color, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Color.White.copy(alpha = 0.76f), fontSize = 10.sp, fontWeight = FontWeight.Black)
            Text(value, color = Color.White.copy(alpha = 0.66f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(9.dp)
                .background(Color.White.copy(alpha = 0.13f), RoundedCornerShape(999.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .height(9.dp)
                    .background(fill, RoundedCornerShape(999.dp))
            )
        }
    }
}

@Composable
private fun CombatHudMetric(label: String, value: String, accent: Color) {
    Column(horizontalAlignment = Alignment.End) {
        Text(label, color = Color.White.copy(alpha = 0.46f), fontSize = 9.sp, fontWeight = FontWeight.Black)
        Text(value, color = accent, fontSize = 15.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun CompactHudAction(text: String, onClick: () -> Unit) {
    val icon = when (text) {
        "Pause" -> R.drawable.ic_action_pause
        "Resume" -> R.drawable.ic_action_play
        "Lobby" -> R.drawable.ic_action_back
        else -> R.drawable.ic_action_back
    }
    StoryGameSurface(
        modifier = Modifier.heightIn(min = 48.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
    ) {
        Row(
            modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Image(
                painter = painterResource(id = icon),
                contentDescription = text,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = text,
                color = StoryPalette.Cream,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}

@Composable
private fun SpiritSkillRune(
    modifier: Modifier = Modifier,
    accent: Color,
    progress: Float,
    ready: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(28.dp)
    Surface(
        modifier = modifier
            .size(112.dp)
            .clickable(enabled = ready, onClick = onClick),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, if (ready) accent.copy(alpha = 0.62f) else Color.White.copy(alpha = 0.14f)),
        shadowElevation = if (ready) 18.dp else 4.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            accent.copy(alpha = if (ready) 0.36f else 0.12f),
                            Color.Black.copy(alpha = 0.54f)
                        )
                    )
                )
                .padding(10.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = size.minDimension * 0.42f
                drawCircle(Color.White.copy(alpha = 0.09f), radius = radius, center = center, style = Stroke(width = 8f, cap = StrokeCap.Round))
                drawArc(
                    color = accent.copy(alpha = if (ready) 1f else 0.72f),
                    startAngle = -90f,
                    sweepAngle = 360f * progress.coerceIn(0f, 1f),
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = 8f, cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(if (ready) "RIFT" else "CHARGE", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Black)
                Text("SKILL", color = accent, fontSize = 15.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}


@Composable
private fun LevelUpOverlay(
    choices: List<UpgradeOption>,
    accent: Color,
    onPick: (UpgradeOption) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.54f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .padding(18.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Новая искра силы",
                color = StoryPalette.Gold,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Serif,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "Выбери дар для этого путешествия",
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            choices.forEach { option ->
                StoryGameSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expedition_upgrade_${option.kind.name.lowercase()}")
                        .clickable { onPick(option) },
                    shape = RoundedCornerShape(24.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(option.displayTitle, color = StoryPalette.Gold, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text(option.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(option.description, color = Color.White.copy(alpha = 0.82f), fontSize = 12.sp, lineHeight = 17.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniMap(
    modifier: Modifier,
    player: Vec2,
    worldWidth: Float,
    worldHeight: Float,
    hazards: List<HazardZone>,
    shrines: List<ShrineZone>,
    enemies: List<Enemy>,
    theme: BiomeTheme,
) {
    Canvas(
        modifier = modifier
            .size(112.dp)
            .background(Color.Black.copy(alpha = 0.22f), RoundedCornerShape(20.dp))
            .padding(10.dp)
    ) {
        drawRoundRect(color = Color.White.copy(alpha = 0.04f), size = size, cornerRadius = CornerRadius(18f, 18f))
        hazards.forEach { zone: HazardZone ->
            drawCircle(
                color = Color(0xFFF43F5E).copy(alpha = 0.18f),
                radius = zone.radius / worldWidth * size.width,
                center = Offset(zone.center.x / worldWidth * size.width, zone.center.y / worldHeight * size.height)
            )
        }
        shrines.forEach { shrine: ShrineZone ->
            drawCircle(
                color = theme.accent.copy(alpha = 0.24f),
                radius = shrine.radius / worldWidth * size.width,
                center = Offset(shrine.center.x / worldWidth * size.width, shrine.center.y / worldHeight * size.height)
            )
        }
        enemies.take(20).forEach { enemy: Enemy ->
            drawCircle(
                color = enemy.color.copy(alpha = 0.78f),
                radius = if (enemy.kind == EnemyKind.ELITE) 4.5f else 3f,
                center = Offset(enemy.position.x / worldWidth * size.width, enemy.position.y / worldHeight * size.height)
            )
        }
        drawCircle(
            color = Color.White,
            radius = 4.6f,
            center = Offset(player.x / worldWidth * size.width, player.y / worldHeight * size.height)
        )
    }
}

@Composable
private fun HudBar(label: String, progress: Float, fill: Color, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Color.White.copy(alpha = 0.84f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(value, color = Color.White.copy(alpha = 0.64f), fontSize = 11.sp)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .background(Color.White.copy(alpha = 0.14f), RoundedCornerShape(999.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .height(10.dp)
                    .background(fill, RoundedCornerShape(999.dp))
            )
        }
    }
}

@Composable
private fun HudPill(text: String) {
    Surface(shape = RoundedCornerShape(999.dp), color = Color.Black.copy(alpha = 0.26f)) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

private fun loadGroundTexture(context: android.content.Context, assetPath: String = "maps/grass.png"): GroundTexture? {
    return runCatching {
        val bytes = context.assets.open(assetPath).use { it.readBytes() }
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        GroundTexture(bitmap = bitmap.asImageBitmap())
    }.getOrNull()
}

private fun loadGroundMap(context: android.content.Context): TmxGroundMap? {
    // Prefer Tiled JSON/TMJ because it is more stable to parse on Android.
    return loadTmjGroundMap(context, "maps/grass.tmj")
        ?: loadTmxGroundMap(context, "maps/grass.tmx")
}

private fun loadTmjGroundMap(context: android.content.Context, assetPath: String): TmxGroundMap? {
    return runCatching {
        val jsonText = context.assets.open(assetPath).bufferedReader().use { it.readText() }
        val root = JSONObject(jsonText)
        val width = root.getInt("width")
        val height = root.getInt("height")
        val tileWidth = root.optDouble("tilewidth", 32.0).toFloat()
        val tileHeight = root.optDouble("tileheight", tileWidth.toDouble()).toFloat()
        val layers = root.getJSONArray("layers")

        var bestData: JSONArray? = null
        var bestNonZero = -1
        for (i in 0 until layers.length()) {
            val layer = layers.optJSONObject(i) ?: continue
            if (layer.optString("type") != "tilelayer") continue
            val data = layer.optJSONArray("data") ?: continue
            var nonZero = 0
            for (j in 0 until data.length()) {
                if (data.optInt(j, 0) != 0) nonZero++
            }
            if (nonZero > bestNonZero) {
                bestNonZero = nonZero
                bestData = data
            }
        }

        val data = bestData ?: return null
        val expected = width * height
        val gids = IntArray(expected)
        val count = min(expected, data.length())
        for (i in 0 until count) {
            gids[i] = data.optInt(i, 0)
        }

        TmxGroundMap(
            width = width,
            height = height,
            tileWidth = tileWidth,
            tileHeight = tileHeight,
            gids = gids,
        )
    }.getOrNull()
}

private fun loadTmxGroundMap(context: android.content.Context, assetPath: String): TmxGroundMap? {
    return runCatching {
        val xml = context.assets.open(assetPath).bufferedReader().use { it.readText() }
        val width = Regex("<map[^>]*\\bwidth=\"(\\d+)\"").find(xml)?.groupValues?.get(1)?.toInt() ?: return null
        val height = Regex("<map[^>]*\\bheight=\"(\\d+)\"").find(xml)?.groupValues?.get(1)?.toInt() ?: return null
        val tileWidth = Regex("<map[^>]*\\btilewidth=\"(\\d+)\"").find(xml)?.groupValues?.get(1)?.toFloat() ?: 32f
        val tileHeight = Regex("<map[^>]*\\btileheight=\"(\\d+)\"").find(xml)?.groupValues?.get(1)?.toFloat() ?: tileWidth
        val dataBlocks = Regex("""<data[^>]*encoding="csv"[^>]*>(.*?)</data>""", RegexOption.DOT_MATCHES_ALL)
            .findAll(xml)
            .map { it.groupValues[1] }
            .toList()
        val csv = dataBlocks.maxByOrNull { block ->
            block.split(',', '\n', '\r', '\t', ' ')
                .count { it.trim().toIntOrNull()?.let { gid -> gid != 0 } == true }
        } ?: return null
        val gids = csv
            .split(',', '\n', '\r', '\t', ' ')
            .mapNotNull { it.trim().takeIf { value -> value.isNotEmpty() }?.toIntOrNull() }
            .toIntArray()
        TmxGroundMap(
            width = width,
            height = height,
            tileWidth = tileWidth,
            tileHeight = tileHeight,
            gids = gids,
        )
    }.getOrNull()
}


private fun groundColorForGid(gid: Int): Color {
    return when {
        gid <= 0 -> Color(0xFF4F7440) // empty/grass base
        gid >= 4564 -> Color(0xFF466747) // moss_01 range from TMX tileset
        gid >= 3043 -> Color(0xFF557A42) // grass_02 range from TMX tileset
        gid >= 1522 -> Color(0xFF375D55) // swamp_01 range from TMX tileset
        gid % 11 == 0 -> Color(0xFF5B7F45) // grass variation from the main grass tileset
        gid % 7 == 0 -> Color(0xFF496E3F)
        gid % 5 == 0 -> Color(0xFF557747)
        else -> Color(0xFF4F7440)
    }
}

private fun DrawScope.drawWorldGround(
    theme: BiomeTheme,
    camera: Vec2,
    worldWidth: Float,
    worldHeight: Float,
    groundTexture: GroundTexture?,
    tmxGroundMap: TmxGroundMap?,
) {
    val offsetX = camera.x - size.width * 0.5f
    val offsetY = camera.y - size.height * 0.5f

    if (groundTexture != null) {
        drawImage(
            image = groundTexture.bitmap,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(groundTexture.bitmap.width, groundTexture.bitmap.height),
            dstOffset = IntOffset((-offsetX).roundToInt(), (-offsetY).roundToInt()),
            dstSize = IntSize(worldWidth.roundToInt(), worldHeight.roundToInt()),
            alpha = 0.98f
        )
    } else if (tmxGroundMap != null) {
        val tileW = tmxGroundMap.tileWidth
        val tileH = tmxGroundMap.tileHeight
        val startX = floor(offsetX / tileW).toInt().coerceAtLeast(0)
        val startY = floor(offsetY / tileH).toInt().coerceAtLeast(0)
        val endX = floor((offsetX + size.width) / tileW).toInt().coerceAtMost(tmxGroundMap.width - 1)
        val endY = floor((offsetY + size.height) / tileH).toInt().coerceAtMost(tmxGroundMap.height - 1)

        for (ty in startY..endY) {
            for (tx in startX..endX) {
                val index = ty * tmxGroundMap.width + tx
                val gid = tmxGroundMap.gids.getOrNull(index) ?: 0
                val worldX = tx * tileW
                val worldY = ty * tileH
                val screenX = worldX - offsetX
                val screenY = worldY - offsetY
                drawRect(
                    color = groundColorForGid(gid),
                    topLeft = Offset(screenX, screenY),
                    size = Size(tileW + 1f, tileH + 1f),
                    alpha = 0.98f
                )
            }
        }
    } else {
        drawRect(
            color = Color(0xFF4F7440),
            topLeft = Offset(-offsetX, -offsetY),
            size = Size(worldWidth, worldHeight),
            alpha = 0.98f
        )
    }

    // Soft biome ambience over the ground: keeps the map readable but less flat.
    val topVeil = if (theme.type == BiomeType.DEAD_LAKE) Color(0xFF07111F).copy(alpha = 0.16f) else Color(0xFF0F3B34).copy(alpha = 0.18f)
    val bottomVeil = if (theme.type == BiomeType.DEAD_LAKE) Color(0xFF120A20).copy(alpha = 0.18f) else Color(0xFF071B18).copy(alpha = 0.20f)
    drawRect(
        brush = Brush.verticalGradient(
            listOf(
                topVeil,
                Color.Transparent,
                bottomVeil
            )
        ),
        size = size
    )
    drawCircle(
        brush = Brush.radialGradient(listOf(theme.haze.copy(alpha = 0.18f), Color.Transparent)),
        radius = size.minDimension * 0.55f,
        center = Offset(size.width * 0.12f, size.height * 0.18f)
    )
    drawCircle(
        brush = Brush.radialGradient(listOf(theme.accent.copy(alpha = 0.12f), Color.Transparent)),
        radius = size.minDimension * 0.46f,
        center = Offset(size.width * 0.86f, size.height * 0.24f)
    )
}

private fun updateEnemyVisualDirection(
    enemy: Enemy,
    targetDirection: Vec2,
    dt: Float,
    immediate: Boolean = false,
) {
    if (targetDirection.length() < 0.01f) return

    val desiredDirection = foxDirectionFrom(targetDirection)
    if (desiredDirection == enemy.visualDirection) {
        enemy.visualDirectionCandidate = desiredDirection
        enemy.visualDirectionCandidateTimer = 0f
        return
    }

    if (enemy.visualDirectionCandidate != desiredDirection) {
        enemy.visualDirectionCandidate = desiredDirection
        enemy.visualDirectionCandidateTimer = 0f
    }

    enemy.visualDirectionCandidateTimer += dt
    // A direction must remain stable briefly before the sprite row changes.
    // Dash movement is switched immediately because it is an intentional sharp action.
    val confirmationTime = 0.12f
    if (immediate || enemy.visualDirectionCandidateTimer >= confirmationTime) {
        enemy.visualDirection = desiredDirection
        enemy.visualDirectionCandidateTimer = 0f
    }
}

private fun foxDirectionFrom(direction: Vec2): FoxWalkDirection {
    val angle = atan2(direction.y, direction.x)
    val octant = ((angle + PI.toFloat()) / (PI.toFloat() / 4f)).toInt().coerceIn(0, 7)
    return when (octant) {
        0 -> FoxWalkDirection.LEFT
        1 -> FoxWalkDirection.UP_LEFT
        2 -> FoxWalkDirection.UP
        3 -> FoxWalkDirection.UP_RIGHT
        4 -> FoxWalkDirection.RIGHT
        5 -> FoxWalkDirection.DOWN_RIGHT
        6 -> FoxWalkDirection.DOWN
        else -> FoxWalkDirection.DOWN_LEFT
    }
}

private val fixedGridSpriteFrameCache = mutableMapOf<String, List<IntRange>>()

private fun fixedGridFrameRanges(image: ImageBitmap, expectedFrames: Int = 8): List<IntRange> {
    val cacheKey = "fixed_${expectedFrames}_${image.width}x${image.height}_${image.hashCode()}"
    fixedGridSpriteFrameCache[cacheKey]?.let { return it }
    val ranges = (0 until expectedFrames).map { index ->
        val start = ((index * image.width.toFloat()) / expectedFrames).toInt().coerceIn(0, image.width - 1)
        val rawEnd = ((((index + 1) * image.width.toFloat()) / expectedFrames).toInt() - 1)
        val end = rawEnd.coerceIn(start, image.width - 1)
        start..end
    }
    fixedGridSpriteFrameCache[cacheKey] = ranges
    return ranges
}

private fun DrawScope.drawFoxWalkSprite(
    center: Offset,
    sprites: FoxWalkSprites,
    direction: FoxWalkDirection,
    frame: Int,
    moving: Boolean,
    elapsed: Float,
    accent: Color,
    castGlow: Float,
    movingSpriteSize: Int = 104,
    idleSpriteSize: Int = 100,
    shadowRadius: Float = 30f,
    auraBaseRadius: Float = 54f,
    widthScale: Float = 1f,
    anchorX: Float = 0.5f,
    anchorY: Float = 0.5f,
    useFixedGrid: Boolean = false,
    expectedFrames: Int = 8,
) {
    val image = sprites.imageFor(direction)
    val frameRanges = if (useFixedGrid) fixedGridFrameRanges(image, expectedFrames) else detectFoxFrameRanges(image)
    val frameCount = frameRanges.size.coerceAtLeast(1)
    val safeFrame = ((frame % frameCount) + frameCount) % frameCount
    val sourceRange = frameRanges[safeFrame]
    val frameWidth = (sourceRange.last - sourceRange.first + 1).coerceAtLeast(1)
    val frameHeight = image.height.coerceAtLeast(1)
    val spriteHeight = if (moving) movingSpriteSize else idleSpriteSize
    val aspectWidth = spriteHeight * (frameWidth.toFloat() / frameHeight.toFloat())
    val spriteWidth = (aspectWidth * widthScale).toInt().coerceAtLeast(1)
    val bob = if (moving) 0f else sin(elapsed * 2.2f) * 0.8f
    val drawCenter = center + Offset(0f, bob)
    drawCircle(Color.Black.copy(alpha = 0.18f), radius = shadowRadius, center = center + Offset(0f, shadowRadius + 5f))
    val idlePulse = if (moving) 0f else ((sin(elapsed * 2.6f) + 1f) * 0.5f)
    val auraRadius = if (moving) auraBaseRadius else auraBaseRadius + sin(elapsed * 4f) * 3f
    drawCircle(accent.copy(alpha = if (moving) 0.16f else 0.10f + 0.05f * idlePulse), radius = auraRadius, center = drawCenter)
    if (castGlow > 0f) {
        drawCircle(Color(0xFF66B8FF).copy(alpha = 0.30f * castGlow / 0.20f), radius = 62f + 18f * (castGlow / 0.20f), center = drawCenter)
    }
    drawImage(
        image = image,
        srcOffset = IntOffset(sourceRange.first, 0),
        srcSize = IntSize(frameWidth, frameHeight),
        dstOffset = IntOffset(
            (drawCenter.x - spriteWidth * anchorX).toInt(),
            (drawCenter.y - spriteHeight * anchorY).toInt()
        ),
        dstSize = IntSize(spriteWidth, spriteHeight),
        alpha = 1f
    )
}

private fun DrawScope.drawRiftCastEffect(
    effect: PlayerCastEffect,
    toScreen: (Vec2) -> Offset,
) {
    val alpha = (effect.life / effect.maxLife).coerceIn(0f, 1f)
    val dir = if (effect.direction.length() < 0.01f) Vec2(1f, 0f) else effect.direction.normalized()
    val start = toScreen(effect.center)
    val reach = effect.radius * (1f - alpha * 0.15f)
    val tip = toScreen(effect.center + dir * reach)
    val stroke = 18f * alpha + 8f
    drawLine(Color(0xFF7BD0FF).copy(alpha = 0.55f * alpha), start = start, end = tip, strokeWidth = stroke, cap = StrokeCap.Round)
    drawLine(Color(0xFFA8EAFF).copy(alpha = 0.92f * alpha), start = start, end = tip, strokeWidth = stroke * 0.38f, cap = StrokeCap.Round)
    repeat(3) { idx ->
        val orb = toScreen(effect.center + dir * (reach * (0.25f + idx * 0.24f)))
        drawCircle(Color(0xFFBDEFFF).copy(alpha = (0.42f - idx * 0.08f) * alpha), radius = 20f - idx * 4f, center = orb)
    }
}

private fun DrawScope.drawFireballCastEffect(
    effect: PlayerCastEffect,
    elapsed: Float,
    toScreen: (Vec2) -> Offset,
) {
    val target = effect.target ?: effect.center
    val p = toScreen(target)
    val alpha = (effect.life / effect.maxLife).coerceIn(0f, 1f)
    val radius = effect.radius * (0.48f + 0.18f * (1f - alpha))
    val spin = elapsed * 180f
    drawCircle(Color(0xFF5EAFFF).copy(alpha = 0.10f * alpha), radius = radius, center = p)
    drawCircle(Color(0xFF88D6FF).copy(alpha = 0.75f * alpha), radius = radius, center = p, style = Stroke(width = 3.5f))
    drawCircle(Color(0xFFBDEFFF).copy(alpha = 0.45f * alpha), radius = radius * 0.72f, center = p, style = Stroke(width = 2.2f))
    rotate(degrees = spin, pivot = p) {
        repeat(6) { index ->
            val angle = index * 60f
            val a = angle / 180f * PI.toFloat()
            val inner = Offset(p.x + cos(a) * radius * 0.40f, p.y + sin(a) * radius * 0.40f)
            val outer = Offset(p.x + cos(a) * radius * 0.88f, p.y + sin(a) * radius * 0.88f)
            drawLine(Color(0xFF6BC8FF).copy(alpha = 0.78f * alpha), start = inner, end = outer, strokeWidth = 3f, cap = StrokeCap.Round)
            drawCircle(Color(0xFFCFF6FF).copy(alpha = 0.75f * alpha), radius = 4.5f, center = outer)
        }
    }
}

private fun DrawScope.drawPushCastEffect(
    effect: PlayerCastEffect,
    elapsed: Float,
    toScreen: (Vec2) -> Offset,
) {
    val p = toScreen(effect.center)
    val alpha = (effect.life / effect.maxLife).coerceIn(0f, 1f)
    val progress = 1f - alpha
    val radius = effect.radius * (0.18f + progress * 0.95f)
    drawCircle(Color(0xFF70D9FF).copy(alpha = 0.12f * alpha), radius = radius, center = p)
    drawCircle(Color(0xFF9DEAFF).copy(alpha = 0.82f * alpha), radius = radius, center = p, style = Stroke(width = 4.5f))
    drawCircle(Color(0xFFC8F5FF).copy(alpha = 0.56f * alpha), radius = radius * 0.72f, center = p, style = Stroke(width = 2.8f))
    val slamHeight = 26f + 8f * sin(elapsed * 16f)
    drawLine(Color(0xFFB6F0FF).copy(alpha = 0.65f * alpha), start = Offset(p.x, p.y - slamHeight), end = Offset(p.x, p.y + 10f), strokeWidth = 8f, cap = StrokeCap.Round)
}

private fun DrawScope.drawPlayer(center: Offset, kit: SpiritKit, spirit: SpiritType, elapsed: Float, moveAmount: Float) {
    val bob = sin(elapsed * 7f) * min(5f, moveAmount * 0.7f + 1.2f)
    val body = center + Offset(0f, bob)
    val capeColor = when (spirit) {
        SpiritType.FOX -> Color(0xFFFB7185)
        SpiritType.DRAGON -> Color(0xFF38BDF8)
        SpiritType.WUKONG -> Color(0xFFFBBF24)
        else -> kit.primaryColor
    }
    val aura = 52f + sin(elapsed * 5f) * 5f
    drawCircle(kit.primaryColor.copy(alpha = 0.15f), radius = aura, center = body)
    drawCircle(Color.Black.copy(alpha = 0.16f), radius = 28f, center = body + Offset(0f, 30f))
    val cape = Path().apply {
        moveTo(body.x - 18f, body.y + 2f)
        quadraticTo(body.x - 40f, body.y + 26f, body.x - 20f, body.y + 50f)
        lineTo(body.x + 20f, body.y + 50f)
        quadraticTo(body.x + 40f, body.y + 26f, body.x + 18f, body.y + 2f)
        close()
    }
    drawPath(cape, color = capeColor.copy(alpha = 0.92f))
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF263247), Color(0xFF121A28))),
        topLeft = body + Offset(-16f, -8f),
        size = Size(32f, 40f),
        cornerRadius = CornerRadius(16f, 16f)
    )
    drawCircle(Color(0xFFFFE7C9), radius = 17f, center = body + Offset(0f, -18f))
    drawCircle(Color(0xFF111827), radius = 2.4f, center = body + Offset(-5.5f, -20f))
    drawCircle(Color(0xFF111827), radius = 2.4f, center = body + Offset(5.5f, -20f))
    drawRoundRect(color = kit.primaryColor, topLeft = body + Offset(-11f, -31f), size = Size(22f, 9f), cornerRadius = CornerRadius(9f, 9f))
    when (spirit) {
        SpiritType.FOX -> {
            drawPath(
                Path().apply {
                    moveTo(body.x - 13f, body.y - 26f)
                    lineTo(body.x - 5f, body.y - 44f)
                    lineTo(body.x - 1f, body.y - 24f)
                    close()
                },
                color = capeColor
            )
            drawPath(
                Path().apply {
                    moveTo(body.x + 13f, body.y - 26f)
                    lineTo(body.x + 5f, body.y - 44f)
                    lineTo(body.x + 1f, body.y - 24f)
                    close()
                },
                color = capeColor
            )
        }
        SpiritType.DRAGON -> {
            drawCircle(capeColor.copy(alpha = 0.22f), radius = 12f, center = body + Offset(-22f, -8f))
            drawCircle(capeColor.copy(alpha = 0.22f), radius = 12f, center = body + Offset(22f, -8f))
        }
        SpiritType.WUKONG -> {
            drawLine(Color(0xFFFCD34D), body + Offset(-26f, -8f), body + Offset(26f, 14f), strokeWidth = 7f, cap = StrokeCap.Round)
        }
        else -> Unit
    }
    drawLine(Color(0xFF0F172A), body + Offset(-11f, 12f), body + Offset(-16f, 32f), strokeWidth = 5.5f, cap = StrokeCap.Round)
    drawLine(Color(0xFF0F172A), body + Offset(11f, 12f), body + Offset(16f, 32f), strokeWidth = 5.5f, cap = StrokeCap.Round)
}

private fun DrawScope.drawSpiritCompanion(spirit: SpiritType, kit: SpiritKit, center: Offset, elapsed: Float, orbitCenter: Offset) {
    drawLine(color = kit.primaryColor.copy(alpha = 0.16f), start = orbitCenter, end = center, strokeWidth = 2f, cap = StrokeCap.Round)
    when (spirit) {
        SpiritType.FOX -> {
            repeat(6) { tail: Int ->
                val angle = (-1.2f + tail * 0.46f) + sin(elapsed * 2.3f + tail) * 0.10f
                val end = center + Offset(cos(angle) * (18f + tail * 3f), sin(angle) * (14f + tail * 2f))
                drawLine(Color(0xFFFFB4D0), center, end, strokeWidth = 4f, cap = StrokeCap.Round)
            }
            drawCircle(kit.primaryColor.copy(alpha = 0.22f), radius = 22f + sin(elapsed * 3f) * 4f, center = center)
            drawCircle(kit.primaryColor, radius = 10f, center = center)
        }
        SpiritType.DRAGON -> {
            repeat(3) { ring: Int ->
                drawCircle(color = kit.bulletColor.copy(alpha = 0.14f), radius = 16f + ring * 10f + sin(elapsed * 3f + ring) * 2f, center = center, style = Stroke(width = 2f))
            }
            drawPath(
                Path().apply {
                    moveTo(center.x - 10f, center.y + 8f)
                    quadraticTo(center.x, center.y - 18f, center.x + 10f, center.y + 8f)
                    quadraticTo(center.x, center.y + 2f, center.x - 10f, center.y + 8f)
                    close()
                },
                color = kit.primaryColor
            )
        }
        SpiritType.WUKONG -> {
            drawCircle(kit.primaryColor.copy(alpha = 0.16f), radius = 20f + sin(elapsed * 3f) * 4f, center = center)
            drawCircle(kit.primaryColor, radius = 10f, center = center)
            drawLine(Color(0xFFFCD34D), center + Offset(-22f, -12f), center + Offset(22f, 12f), strokeWidth = 6f, cap = StrokeCap.Round)
        }
        else -> {
            drawCircle(kit.primaryColor, radius = 10f, center = center)
        }
    }
}

private fun moonDirection(direction: FoxWalkDirection): Int = when (direction) {
    FoxWalkDirection.DOWN, FoxWalkDirection.DOWN_LEFT, FoxWalkDirection.DOWN_RIGHT -> 0
    FoxWalkDirection.RIGHT -> 1
    FoxWalkDirection.UP, FoxWalkDirection.UP_LEFT, FoxWalkDirection.UP_RIGHT -> 2
    FoxWalkDirection.LEFT -> 3
}

private fun survivorEnemyKind(kind: EnemyKind, bossId: BossId?): Int = when (kind) {
    EnemyKind.SCOUT -> 0
    EnemyKind.TANK -> 1
    EnemyKind.ELITE -> 2
    EnemyKind.CASTER -> 3
    EnemyKind.CHAMPION, EnemyKind.BOSS -> when (bossId) {
        BossId.GRAVE_WARDEN, BossId.SWAMP_MATRIARCH -> 1
        BossId.MOONFANG_HUNTER -> 2
        BossId.BANSHI, BossId.RUNE_LICH -> 3
        else -> 0
    }
}

private fun survivorEnemyHeight(kind: EnemyKind): Float = when (kind) {
    EnemyKind.SCOUT -> 84f
    EnemyKind.CASTER -> 96f
    EnemyKind.TANK -> 112f
    EnemyKind.ELITE -> 104f
    EnemyKind.CHAMPION -> 124f
    EnemyKind.BOSS -> 146f
}

private val SurvivorBossCaptionPaint by lazy {
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(232, 227, 212)
        textSize = 15f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
}

private fun DrawScope.drawEnemy(
    enemy: Enemy, center: Offset, elapsed: Float,
    enemyAtlas: ImageBitmap, combatAtlas: ImageBitmap, heroAtlas: ImageBitmap, heroActions: ImageBitmap,
    worldArt: SurvivorWorldArt,
) {
    val boss = enemy.kind == EnemyKind.BOSS
    val echo = enemy.legacyHero != null || enemy.expeditionEcho != null
    val height = survivorEnemyHeight(enemy.kind) * density.coerceIn(1f, 1.35f) * if (enemy.bossId != null && !echo) 1.22f else 1f
    val phaseOffset = (System.identityHashCode(enemy) and 1023) * .013f
    val moving = enemy.visualSpeed > 1f && enemy.stunTimer <= 0f
    val walkPhase = enemy.visualTravel / 25f
    val step = sin(walkPhase * PI.toFloat() / 2f)
    val breath = sin(elapsed * 2.2f + phaseOffset)
    val attackProgress = (enemy.visualAttackAge / .38f).coerceIn(0f, 1f)
    val attacking = enemy.visualAttackAge < .38f && enemy.stunTimer <= 0f
    val impact = (1f - enemy.visualHitAge / .20f).coerceIn(0f, 1f)
    val warmup = (enemy.dashWarmup / .30f).coerceIn(0f, 1f)
    val dashing = enemy.dashTime > 0f && enemy.dashWarmup <= 0f
    val faceSign = if (enemy.visualFacingLeft) -1f else 1f
    val attackPulse = if (attacking) PresentationMotion.attackOffset(attackProgress) else 0f
    val hitRecoil = sin(impact * PI.toFloat())
    val lean = when {
        impact > 0f -> -faceSign * 5f * hitRecoil
        warmup > 0f -> -faceSign * 4f * warmup
        dashing -> faceSign * 8f
        attacking -> faceSign * 4f * attackPulse
        moving -> step * 1.5f
        else -> breath * .45f
    }
    val sx = 1f + .045f * hitRecoil + .035f * warmup + if (dashing) .075f else 0f
    val sy = 1f - .055f * hitRecoil - .045f * warmup + if (dashing) -.035f else breath * .009f
    val offset = Offset(
        faceSign * height * (.055f * attackPulse - .025f * hitRecoil),
        if (moving) -abs(step) * height * .014f else -breath * height * .006f,
    )
    val foot = center + Offset(0f, height * .42f)
    drawOval(Color(0xFF070A15).copy(alpha = .27f),
        foot - Offset(height * .25f, 3f), Size(height * .5f, height * .075f))
    val color = if (echo) Color(0xFFBFA2CC) else MoonCoral
    if (enemy.specialScoutActive || enemy.stunTimer > 0f) {
        drawCircle(if (enemy.stunTimer > 0f) MoonAmber else MoonCoral, enemy.radius + 5f,
            center + Offset(0f, 12f), style = Stroke(2f))
    }
    val combatPose = attacking || warmup > 0f || dashing || impact > 0f
    val combatFrame = when {
        impact > 0f -> 6
        warmup > 0f -> (2f * (1f - warmup)).toInt().coerceIn(0, 2)
        dashing -> 3
        else -> PresentationMotion.actionFrame(attackProgress)
    }
    if (echo && combatPose) {
        drawMoonHeroAction(heroActions, center + offset, height, if (impact > 0f) 2 else 0,
            combatFrame, echo = true, columns = 8, flipX = enemy.visualFacingLeft,
            scaleX = sx, scaleY = sy, rotationDegrees = lean, flash = impact * .70f)
    } else if (echo) {
        drawMoonHero(heroAtlas, center + offset, height, moonDirection(enemy.visualDirection),
            if (moving) PresentationMotion.distanceWalkFrame(enemy.visualTravel, 224f) else 0, echo = true, columns = 8,
            scaleX = sx, scaleY = sy, rotationDegrees = lean)
    } else if (enemy.bossId != null) {
        val pose = when { impact > 0f -> 3; combatPose || enemy.visualAttackAge < .55f -> 2; moving -> (enemy.visualTravel / 32f).toInt() % 2; else -> 0 }
        drawSurvivorBossArt(worldArt, enemy.bossId.name, center + offset, height, pose,
            flipX = enemy.visualFacingLeft, scaleX = sx, scaleY = sy, rotationDegrees = lean, flash = impact * .70f)
    } else {
        drawMoonEnemy(if (combatPose) combatAtlas else enemyAtlas, center + offset, height,
            survivorEnemyKind(enemy.kind, enemy.bossId),
            if (combatPose) combatFrame else if (moving) PresentationMotion.distanceWalkFrame(enemy.visualTravel, 100f, 4) else 0,
            columns = if (combatPose) 8 else 4, flipX = enemy.visualFacingLeft,
            scaleX = sx, scaleY = sy, rotationDegrees = lean, flash = impact * .70f)
    }
    if (enemy.hp < enemy.maxHp || boss || enemy.kind == EnemyKind.CHAMPION) {
        val width = if (boss) 90f else 48f
        val origin = center + Offset(-width * .5f, -height * .58f)
        drawRoundRect(Color(0xFF111626).copy(alpha = .86f), origin, Size(width, 5f), CornerRadius(5f, 5f))
        drawRoundRect(color, origin, Size(width * (enemy.hp / enemy.maxHp).coerceIn(0f, 1f), 5f), CornerRadius(5f, 5f))
    }
    if (boss) {
        drawContext.canvas.nativeCanvas.drawText(if (echo) "ТВОЁ ЭХО" else enemy.bossId?.let { survivorBossTitle(it.name) } ?: "СТРАЖ ПОРТАЛА",
            center.x, center.y - height * .58f - 8f, SurvivorBossCaptionPaint)
    }
}

private fun DrawScope.drawDefeatedEnemy(
    defeated: DefeatedEnemyVisual, center: Offset, combatAtlas: ImageBitmap, heroActions: ImageBitmap, worldArt: SurvivorWorldArt,
    expeditionArt: ExpeditionWorldArt? = null,
) {
    val progress = if (defeated.age.isFinite()) (defeated.age / .36f).coerceIn(0f, 1f) else 1f
    val alpha = (1f - progress) * (1f - progress)
    val actorScale = if (expeditionArt != null && defeated.bossId == null && !defeated.echo && defeated.expeditionFamily.isNotBlank()) 1f else density.coerceIn(1f, 1.35f)
    val height = survivorEnemyHeight(defeated.kind) * actorScale * if (defeated.bossId != null && !defeated.echo) 1.22f else 1f
    val collapse = 1f - progress * .26f
    val lean = (if (defeated.facingLeft) 1f else -1f) * progress * 19f
    val offset = Offset(0f, -height * progress * .025f)
    if (defeated.echo) {
        drawMoonHeroAction(heroActions, center + offset, height, 3,
            PresentationMotion.actionFrame(progress), echo = true, alpha = alpha, columns = 8,
            flipX = defeated.facingLeft, scaleX = 1f + progress * .07f, scaleY = collapse,
            rotationDegrees = lean)
    } else if (defeated.bossId != null) {
        drawSurvivorBossArt(worldArt, defeated.bossId.name, center + offset, height, 3,
            flipX = defeated.facingLeft, scaleX = 1f + progress * .07f, scaleY = collapse, rotationDegrees = lean, alpha = alpha)
    } else if (expeditionArt != null && defeated.expeditionFamily.isNotBlank()) {
        withTransform({ rotate(lean, center); scale(1f + progress * .07f, collapse, center) }) {
            drawExpeditionEnemyArt(expeditionArt, defeated.expeditionFamily, center + offset,
                height, 3, defeated.facingLeft, alpha = alpha)
        }
    } else {
        drawMoonEnemy(combatAtlas, center + offset, height, survivorEnemyKind(defeated.kind, defeated.bossId),
            7, alpha = alpha, columns = 8, flipX = defeated.facingLeft,
            scaleX = 1f + progress * .07f, scaleY = collapse, rotationDegrees = lean)
    }
}

private fun DrawScope.drawDiamond(center: Offset, size: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - size)
        lineTo(center.x + size * 0.7f, center.y)
        lineTo(center.x, center.y + size)
        lineTo(center.x - size * 0.7f, center.y)
        close()
    }
    drawPath(path, color = color)
    drawPath(path, color = Color.White.copy(alpha = 0.24f), style = Stroke(width = 2f))
}

private fun DrawScope.drawProjectileSprite(projectile: Projectile, center: Offset) {
    val angle = atan2(projectile.velocity.y, projectile.velocity.x)
    val trail = center - Offset(cos(angle) * (projectile.radius * 2.8f), sin(angle) * (projectile.radius * 2.8f))
    drawLine(
        color = projectile.color.copy(alpha = 0.28f),
        start = trail,
        end = center,
        strokeWidth = projectile.radius * 1.8f,
        cap = StrokeCap.Round
    )
    val body = Path().apply {
        moveTo(center.x + cos(angle) * projectile.radius * 1.7f, center.y + sin(angle) * projectile.radius * 1.7f)
        lineTo(center.x + cos(angle + 2.45f) * projectile.radius, center.y + sin(angle + 2.45f) * projectile.radius)
        lineTo(center.x + cos(angle - 2.45f) * projectile.radius, center.y + sin(angle - 2.45f) * projectile.radius)
        close()
    }
    drawPath(body, color = projectile.color)
    drawCircle(Color.White.copy(alpha = 0.22f), radius = projectile.radius * 0.46f, center = center)
}

private fun DrawScope.drawPickupOrb(center: Offset, size: Float, color: Color) {
    drawCircle(color.copy(alpha = 0.18f), radius = size * 1.55f, center = center)
    drawCircle(color = color, radius = size, center = center)
    drawCircle(color = Color.White.copy(alpha = 0.30f), radius = size * 0.45f, center = center + Offset(-size * 0.2f, -size * 0.24f))
    drawDiamond(center, size * 0.72f, Color.White.copy(alpha = 0.72f))
}


private fun rpgRunBackgroundRes(selectedMap: RpgMapSelection): Int = R.drawable.moon_arena

private fun chooseBiome(result: EngineResult, seed: Long, selectedMap: RpgMapSelection = RpgMapSelection.NIGHTMARE): BiomeTheme {
    val resolvedMap = when (selectedMap) {
        RpgMapSelection.DEAD_LAKE -> RpgMapSelection.DEAD_LAKE
        RpgMapSelection.NIGHTMARE -> RpgMapSelection.NIGHTMARE
        RpgMapSelection.AUTO -> if (result.scores.sleepScore < result.petState.mood) RpgMapSelection.DEAD_LAKE else RpgMapSelection.NIGHTMARE
        RpgMapSelection.BALANCED,
        RpgMapSelection.DESERT,
        RpgMapSelection.SWAMP,
        RpgMapSelection.HOLLOW -> RpgMapSelection.NIGHTMARE
    }

    val base = when (resolvedMap) {
        RpgMapSelection.NIGHTMARE -> BiomeTheme(
            type = BiomeType.NIGHTMARE,
            title = "Сумрачный разлом",
            subtitle = "Шёпот в кронах",
            skyTop = Color(0xFF07120B),
            skyBottom = Color(0xFF13210F),
            groundA = Color(0xFF172314),
            groundB = Color(0xFF26351F),
            accent = MoonAmber,
            haze = Color(0xFF817493),
            heroMoveFactor = 0.96f,
            enemyHpFactor = 1.12f,
            enemySpeedFactor = 1.08f,
            hazardDamageFactor = 1.06f,
            shrineHealFactor = 1.00f,
            description = "Лунная тропа ведёт через тёмные кроны. Сохрани свой свет и отыщи янтарные святилища.",
            mutators = listOf(
                "Стражи разлома приходят на волнах 15, 30 и 50.",
                "Коралловые круги предупреждают об опасности. Янтарные огни восстанавливают силы.",
                "Побеждай врагов, собирай искры и сочетай дары между волнами.",
            )
        )
        RpgMapSelection.DEAD_LAKE -> BiomeTheme(
            type = BiomeType.DEAD_LAKE,
            title = "Зеркальное озеро",
            subtitle = "По ту сторону сна",
            skyTop = Color(0xFF060B12),
            skyBottom = Color(0xFF101827),
            groundA = Color(0xFF111827),
            groundB = Color(0xFF1E293B),
            accent = MoonAmber,
            haze = Color(0xFF6B88A7),
            heroMoveFactor = 0.97f,
            enemyHpFactor = 1.06f,
            enemySpeedFactor = 1.10f,
            hazardDamageFactor = 1.04f,
            shrineHealFactor = 0.96f,
            description = "Тихая вода хранит отголоски прошлого. Лунные камни укажут путь сквозь туман.",
            mutators = listOf(
                "Следуй между лунными камнями и не задерживайся в опасных зонах.",
                "Святилища с янтарной искрой помогут восстановить здоровье.",
                "Стражи озера приходят на волнах 15, 30 и 50.",
            )
        )
        else -> error("Unsupported real RPG map")
    }
    return when (selectedMap) {
        RpgMapSelection.BALANCED -> base.copy(title = "Лунный лес", subtitle = "Начало пути", haze = Color(0xFF75958D))
        RpgMapSelection.DESERT -> base.copy(title = "Янтарные руины", subtitle = "Забытые огни", haze = Color(0xFFB28A6B))
        RpgMapSelection.SWAMP -> base.copy(title = "Туманная чаща", subtitle = "Следы в тумане", haze = Color(0xFF6A8E88))
        RpgMapSelection.HOLLOW -> base.copy(title = "Безмолвный сад", subtitle = "Память лунных камней", haze = Color(0xFF9B8AAB))
        else -> base
    }
}

private fun obstacleVisualHeightMultiplier(kind: ObstacleKind): Float = when (kind) {
    ObstacleKind.CRYPT -> 2.05f
    ObstacleKind.RUINS -> 1.72f
    ObstacleKind.STAKE -> 1.42f
    ObstacleKind.DEAD_TREE_LANTERN -> 1.95f
    ObstacleKind.DEATH_STATUE -> 1.90f
    ObstacleKind.ANGEL_STATUE -> 1.90f
    ObstacleKind.DEAD_LAKE_1, ObstacleKind.DEAD_LAKE_2, ObstacleKind.DEAD_LAKE_3 -> 1.04f
}

private fun deadLakeObstacles(width: Float, height: Float): List<ObstacleRect> {
    fun ox(value: Float) = value.coerceIn(0f, width - 10f)
    fun oy(value: Float) = value.coerceIn(0f, height - 10f)
    return listOf(
        ObstacleRect(x = ox(250f), y = oy(520f), width = 640f, height = 640f, kind = ObstacleKind.DEAD_LAKE_1),
        ObstacleRect(x = ox(1780f), y = oy(780f), width = 700f, height = 700f, kind = ObstacleKind.DEAD_LAKE_2),
        ObstacleRect(x = ox(1620f), y = oy(3020f), width = 760f, height = 760f, kind = ObstacleKind.DEAD_LAKE_3),
        ObstacleRect(x = ox(390f), y = oy(2750f), width = 250f, height = 270f, kind = ObstacleKind.DEATH_STATUE),
        ObstacleRect(x = ox(2250f), y = oy(1910f), width = 255f, height = 270f, kind = ObstacleKind.ANGEL_STATUE),
        ObstacleRect(x = ox(980f), y = oy(3420f), width = 290f, height = 290f, kind = ObstacleKind.DEAD_TREE_LANTERN),
    )
}

private fun generateObstacles(seed: Long, width: Float, height: Float, theme: BiomeTheme): List<ObstacleRect> {
    if (theme.type == BiomeType.DEAD_LAKE) {
        return deadLakeObstacles(width, height)
    }
    val random = Random(seed + 73)
    val obstacles = mutableListOf<ObstacleRect>()
    val count = when (theme.type) {
        BiomeType.DEAD_LAKE -> 0
        BiomeType.DESERT -> 12
        BiomeType.NIGHTMARE -> 17
        BiomeType.SWAMP -> 18
        BiomeType.HOLLOW -> 18
        BiomeType.BALANCED -> 13
    }
    repeat(count) {
        val kind = when (random.nextInt(100)) {
            in 0..18 -> ObstacleKind.CRYPT
            in 19..42 -> ObstacleKind.RUINS
            in 43..57 -> ObstacleKind.STAKE
            in 58..76 -> ObstacleKind.DEAD_TREE_LANTERN
            in 77..88 -> ObstacleKind.DEATH_STATUE
            else -> ObstacleKind.ANGEL_STATUE
        }
        val w = when (kind) {
            ObstacleKind.CRYPT -> 210f + random.nextFloat() * 90f
            ObstacleKind.RUINS -> 150f + random.nextFloat() * 90f
            ObstacleKind.STAKE -> 180f + random.nextFloat() * 130f
            else -> 180f
        }
        val h = when (kind) {
            ObstacleKind.CRYPT -> 125f + random.nextFloat() * 45f
            ObstacleKind.RUINS -> 110f + random.nextFloat() * 45f
            ObstacleKind.STAKE -> 95f + random.nextFloat() * 45f
            else -> 120f
        }
        val candidate = ObstacleRect(
            x = 100f + random.nextFloat() * (width - w - 200f),
            y = 150f + random.nextFloat() * (height - h - 300f),
            width = w,
            height = h,
            kind = kind,
        )
        val center = Vec2(candidate.x + candidate.width * 0.5f, candidate.y + candidate.height * 0.5f)
        val tooCloseToSpawn = (center - Vec2(width * 0.5f, height * 0.5f)).length() < 360f
        val overlaps = obstacles.any { other ->
            candidate.x < other.x + other.width + 80f &&
                candidate.x + candidate.width + 80f > other.x &&
                candidate.y < other.y + other.height + 80f &&
                candidate.y + candidate.height + 80f > other.y
        }
        if (!tooCloseToSpawn && !overlaps) obstacles += candidate
    }
    return obstacles
}

private fun generateTerrainZones(seed: Long, width: Float, height: Float, theme: BiomeTheme, obstacles: List<ObstacleRect>): List<TerrainZone> {
    val random = Random(seed + 245)
    val count = when (theme.type) {
        BiomeType.DEAD_LAKE -> 0 // Keep the painted Dead Lake map clean; prop footprints are separate.
        BiomeType.SWAMP -> 11
        BiomeType.NIGHTMARE -> 9
        BiomeType.HOLLOW -> 8
        else -> 7
    }
    val zones = mutableListOf<TerrainZone>()
    var attempts = 0
    while (zones.size < count && attempts < count * 18) {
        attempts++
        val kind = if (random.nextInt(100) < if (theme.type == BiomeType.SWAMP) 68 else 48) TerrainKind.SWAMP else TerrainKind.THORNS
        val radius = when (kind) {
            TerrainKind.SWAMP -> 130f + random.nextFloat() * 70f
            TerrainKind.THORNS -> 105f + random.nextFloat() * 55f
        }
        val center = Vec2(
            x = 180f + random.nextFloat() * (width - 360f),
            y = 220f + random.nextFloat() * (height - 440f),
        )
        val tooCloseToSpawn = (center - Vec2(width * 0.5f, height * 0.5f)).length() < 240f
        val overlapsObstacle = obstacles.any { obstacle ->
            center.x + radius > obstacle.x - 30f &&
                center.x - radius < obstacle.x + obstacle.width + 30f &&
                center.y + radius > obstacle.y - 30f &&
                center.y - radius < obstacle.y + obstacle.height + 30f
        }
        val overlapsZone = zones.any { zone -> (center - zone.center).length() < radius + zone.radius + 90f }
        if (!tooCloseToSpawn && !overlapsObstacle && !overlapsZone) {
            zones += TerrainZone(center = center, radius = radius, kind = kind, rotationSeed = random.nextFloat())
        }
    }
    return zones
}

private fun generateHazards(seed: Long, width: Float, height: Float, theme: BiomeTheme): List<HazardZone> {
    val random = Random(seed + 177)
    val count = when (theme.type) {
        BiomeType.DEAD_LAKE -> 0 // No invisible damage/collision over the new painted map in this integration step.
        BiomeType.DESERT -> 10
        BiomeType.NIGHTMARE -> 8
        BiomeType.SWAMP -> 9
        BiomeType.HOLLOW -> 7
        BiomeType.BALANCED -> 6
    }
    return List(count) {
        HazardZone(
            center = Vec2(160f + random.nextFloat() * (width - 320f), 180f + random.nextFloat() * (height - 360f)),
            radius = when (theme.type) {
                BiomeType.DEAD_LAKE -> 95f + random.nextFloat() * 36f
                BiomeType.SWAMP -> 110f + random.nextFloat() * 40f
                else -> 80f + random.nextFloat() * 52f
            },
            damagePerSecond = when (theme.type) {
                BiomeType.DEAD_LAKE -> 6.8f + random.nextFloat() * 1.5f
                BiomeType.DESERT -> 8.5f + random.nextFloat() * 2f
                BiomeType.NIGHTMARE -> 7.2f + random.nextFloat() * 2f
                BiomeType.HOLLOW -> 7.8f + random.nextFloat() * 1.6f
                BiomeType.SWAMP -> 6.5f + random.nextFloat() * 1.8f
                BiomeType.BALANCED -> 6f + random.nextFloat() * 1.4f
            },
        )
    }
}

private fun generateShrines(
    seed: Long, width: Float, height: Float, theme: BiomeTheme, sanctuaryCount: Int, obstacles: List<ObstacleRect>,
): List<ShrineZone> {
    val random = Random(seed + 411)
    val count = when (theme.type) {
        BiomeType.DEAD_LAKE -> 4
        BiomeType.DESERT -> 5
        BiomeType.HOLLOW -> 5
        else -> 4
    }
    val geometry = obstacles.map { SurvivorWorldRules.objectGeometry(it.kind.name, it.x, it.y, it.width, it.height) }
    val result = mutableListOf<ShrineZone>()
    var attempts = 0
    while (result.size < count && attempts++ < count * 30) {
        val center = Vec2(180f + random.nextFloat() * (width - 360f), 220f + random.nextFloat() * (height - 440f))
        val radius = 74f + random.nextFloat() * 20f
        // A walkable healing altar must not be buried inside a solid pool or building.
        if (geometry.any { it.blocksActor(center.x, center.y, radius + 14f) }) continue
        if (result.any { (it.center - center).length() < it.radius + radius + 40f }) continue
        result += ShrineZone(center = center, radius = radius,
            spriteIndex = if (sanctuaryCount > 0) result.size % sanctuaryCount else 0)
    }
    return result
}

private fun generateDecor(
    seed: Long,
    width: Float,
    height: Float,
    theme: BiomeTheme,
    sprites: List<DecorSprite>,
    obstacles: List<ObstacleRect>,
    hazards: List<HazardZone>,
    shrines: List<ShrineZone>,
): List<DecorPlacement> {
    if (sprites.isEmpty()) return emptyList()
    val random = Random(seed + 901)
    val targetCount = when (theme.type) {
        BiomeType.DEAD_LAKE -> 92
        BiomeType.DESERT -> 46
        BiomeType.NIGHTMARE -> 62
        BiomeType.SWAMP -> 68
        BiomeType.HOLLOW -> 58
        BiomeType.BALANCED -> 54
    }
    val placements = mutableListOf<DecorPlacement>()
    var attempts = 0
    while (placements.size < targetCount && attempts < targetCount * 18) {
        attempts++
        val spriteIndex = random.nextInt(sprites.size)
        val sprite = sprites[spriteIndex]
        val scale = when {
            sprite.baseWorldHeight <= 24f -> 0.92f + random.nextFloat() * 0.20f
            sprite.baseWorldHeight <= 42f -> 0.95f + random.nextFloat() * 0.18f
            sprite.baseWorldHeight <= 70f -> 0.97f + random.nextFloat() * 0.16f
            else -> 0.98f + random.nextFloat() * 0.14f
        }
        val worldHeight = sprite.baseWorldHeight * scale
        val worldWidth = worldHeight * (sprite.pixelWidth.toFloat() / sprite.pixelHeight.toFloat())
        val anchor = Vec2(
            x = 80f + random.nextFloat() * (width - 160f),
            y = 80f + random.nextFloat() * (height - 160f),
        )
        val kind = SurvivorWorldRules.decorKind(placements.size, sprite.assetName.contains("soul", ignoreCase = true))
        val geometry = SurvivorWorldRules.decorGeometry(kind, anchor.x, anchor.y, worldHeight)
        if (!SurvivorWorldRules.decorSpawnClear(geometry, width * .5f, height * .5f)) continue
        if (decorOverlapsGameplay(anchor, worldWidth, worldHeight, obstacles, hazards, shrines)) continue
        val overlayBias = when (theme.type) {
            BiomeType.DEAD_LAKE -> 0.98f
            BiomeType.SWAMP -> 1f
            BiomeType.HOLLOW -> 0.97f
            else -> 0.94f
        }
        placements += DecorPlacement(
            anchor = anchor,
            spriteIndex = spriteIndex,
            worldWidth = worldWidth,
            worldHeight = worldHeight,
            alpha = (0.94f + random.nextFloat() * 0.06f) * overlayBias,
            shadowAlpha = 0.16f + random.nextFloat() * 0.10f,
        )
    }
    return placements.sortedBy { it.anchor.y }
}

private fun decorOverlapsGameplay(
    anchor: Vec2,
    width: Float,
    height: Float,
    obstacles: List<ObstacleRect>,
    hazards: List<HazardZone>,
    shrines: List<ShrineZone>,
): Boolean {
    val halfW = width * 0.5f
    val left = anchor.x - halfW
    val right = anchor.x + halfW
    val top = anchor.y - height
    val bottom = anchor.y

    if (obstacles.any { obstacle ->
            right >= obstacle.x - 22f &&
                left <= obstacle.x + obstacle.width + 22f &&
                bottom >= obstacle.y - 22f &&
                top <= obstacle.y + obstacle.height + 22f
        }
    ) return true

    if (hazards.any { zone ->
            val dx = anchor.x - zone.center.x
            val dy = anchor.y - zone.center.y
            sqrt(dx * dx + dy * dy) < zone.radius + max(width, height) * 0.35f + 28f
        }
    ) return true

    if (shrines.any { shrine ->
            val dx = anchor.x - shrine.center.x
            val dy = anchor.y - shrine.center.y
            sqrt(dx * dx + dy * dy) < shrine.radius + max(width, height) * 0.35f + 34f
        }
    ) return true

    return false
}


private fun Bitmap.trimTransparentPadding(): Bitmap {
    val alphaThreshold = 8
    var left = width
    var top = height
    var right = -1
    var bottom = -1

    for (y in 0 until height) {
        for (x in 0 until width) {
            val alpha = (getPixel(x, y) ushr 24) and 0xFF
            if (alpha > alphaThreshold) {
                if (x < left) left = x
                if (x > right) right = x
                if (y < top) top = y
                if (y > bottom) bottom = y
            }
        }
    }

    if (right < left || bottom < top) return this

    val padding = 2
    val cropLeft = (left - padding).coerceAtLeast(0)
    val cropTop = (top - padding).coerceAtLeast(0)
    val cropRight = (right + padding).coerceAtMost(width - 1)
    val cropBottom = (bottom + padding).coerceAtMost(height - 1)
    val cropWidth = cropRight - cropLeft + 1
    val cropHeight = cropBottom - cropTop + 1

    if (cropLeft == 0 && cropTop == 0 && cropWidth == width && cropHeight == height) return this
    return Bitmap.createBitmap(this, cropLeft, cropTop, cropWidth, cropHeight)
}

private data class TrimResult(
    val bitmap: Bitmap,
    val left: Int,
    val top: Int,
    val width: Int,
    val height: Int,
)

private fun Bitmap.trimTransparentPaddingWithBounds(alphaThreshold: Int = 4): TrimResult {
    var left = width
    var right = -1
    var top = height
    var bottom = -1

    for (y in 0 until height) {
        for (x in 0 until width) {
            val alpha = (getPixel(x, y) ushr 24) and 0xFF
            if (alpha > alphaThreshold) {
                if (x < left) left = x
                if (x > right) right = x
                if (y < top) top = y
                if (y > bottom) bottom = y
            }
        }
    }

    if (right < left || bottom < top) return TrimResult(this, 0, 0, width, height)

    val padding = 2
    val cropLeft = (left - padding).coerceAtLeast(0)
    val cropTop = (top - padding).coerceAtLeast(0)
    val cropRight = (right + padding).coerceAtMost(width - 1)
    val cropBottom = (bottom + padding).coerceAtMost(height - 1)
    val cropWidth = cropRight - cropLeft + 1
    val cropHeight = cropBottom - cropTop + 1

    val cropped = if (cropLeft == 0 && cropTop == 0 && cropWidth == width && cropHeight == height) {
        this
    } else {
        Bitmap.createBitmap(this, cropLeft, cropTop, cropWidth, cropHeight)
    }
    return TrimResult(cropped, cropLeft, cropTop, cropWidth, cropHeight)
}

private fun Bitmap.toCollisionMask(alphaThreshold: Int = 24): CollisionMask {
    val data = BooleanArray(width * height)
    for (y in 0 until height) {
        for (x in 0 until width) {
            val pixel = getPixel(x, y)
            val alpha = (pixel ushr 24) and 0xFF
            val red = (pixel ushr 16) and 0xFF
            val green = (pixel ushr 8) and 0xFF
            val blue = pixel and 0xFF
            // If a real *_mask.png exists, both white and colored opaque pixels count as solid.
            // If no mask exists, the visible alpha of the sprite becomes the collision shape.
            data[y * width + x] = alpha > alphaThreshold && (red + green + blue > 12)
        }
    }
    return CollisionMask(width, height, data)
}

private fun loadBitmapFromAssets(context: Context, path: String): Bitmap? {
    return try {
        val bytes = context.assets.open(path).use { it.readBytes() }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (_: Throwable) {
        null
    }
}

private fun cropMaskWithVisualBounds(maskBitmap: Bitmap?, fallbackBitmap: Bitmap, trim: TrimResult): Bitmap {
    val source = maskBitmap ?: fallbackBitmap
    val cropLeft = trim.left.coerceIn(0, source.width - 1)
    val cropTop = trim.top.coerceIn(0, source.height - 1)
    val cropWidth = trim.width.coerceAtMost(source.width - cropLeft).coerceAtLeast(1)
    val cropHeight = trim.height.coerceAtMost(source.height - cropTop).coerceAtLeast(1)
    return if (cropLeft == 0 && cropTop == 0 && cropWidth == source.width && cropHeight == source.height) {
        source
    } else {
        Bitmap.createBitmap(source, cropLeft, cropTop, cropWidth, cropHeight)
    }
}

private fun loadSanctuarySprites(context: Context): List<SanctuarySprite> {
    return try {
        val fileNames = context.assets.list("sanctuary")
            ?.filter { it.endsWith(".png", ignoreCase = true) }
            ?.sorted()
            ?: emptyList()
        fileNames.mapNotNull { fileName ->
            val source = loadBitmapFromAssets(context, "sanctuary/$fileName") ?: return@mapNotNull null
            val trim = source.trimTransparentPaddingWithBounds(alphaThreshold = 4).bitmap
            SanctuarySprite(
                bitmap = trim.asImageBitmap(),
                pixelWidth = trim.width,
                pixelHeight = trim.height,
            )
        }
    } catch (_: Throwable) {
        emptyList()
    }
}

private fun loadObstacleSprites(context: Context): Map<ObstacleKind, ObstacleSprite> {
    fun load(fileName: String, maskFileName: String): ObstacleSprite? {
        val visual = loadBitmapFromAssets(context, "obstacles/$fileName") ?: return null
        val trim = visual.trimTransparentPaddingWithBounds()
        val rawMask = loadBitmapFromAssets(context, "obstacles/$maskFileName")
        val maskBitmap = cropMaskWithVisualBounds(rawMask, visual, trim)
        return ObstacleSprite(
            bitmap = trim.bitmap.asImageBitmap(),
            pixelWidth = trim.bitmap.width,
            pixelHeight = trim.bitmap.height,
            mask = maskBitmap.toCollisionMask(),
        )
    }
    return buildMap {
        load("crypt.png", "crypt_mask.png")?.let { put(ObstacleKind.CRYPT, it) }
        load("ruins.png", "ruins_mask.png")?.let { put(ObstacleKind.RUINS, it) }
        load("stake.png", "stake_mask.png")?.let { put(ObstacleKind.STAKE, it) }
        load("dead_tree_lantern.png", "dead_tree_lantern_mask.png")?.let { put(ObstacleKind.DEAD_TREE_LANTERN, it) }
        load("death_statue.png", "death_statue_mask.png")?.let { put(ObstacleKind.DEATH_STATUE, it) }
        load("angel_statue.png", "angel_statue_mask.png")?.let { put(ObstacleKind.ANGEL_STATUE, it) }
        load("dead_lake_1.png", "dead_lake_1_mask.png")?.let { put(ObstacleKind.DEAD_LAKE_1, it) }
        load("dead_lake_2.png", "dead_lake_2_mask.png")?.let { put(ObstacleKind.DEAD_LAKE_2, it) }
        load("dead_lake_3.png", "dead_lake_3_mask.png")?.let { put(ObstacleKind.DEAD_LAKE_3, it) }
    }
}

private fun loadTerrainSprites(context: Context): Map<TerrainKind, TerrainSprite> {
    fun load(fileName: String, maskFileName: String): TerrainSprite? {
        val visual = loadBitmapFromAssets(context, "obstacles/$fileName") ?: return null
        val trim = visual.trimTransparentPaddingWithBounds()
        val rawMask = loadBitmapFromAssets(context, "obstacles/$maskFileName")
        val maskBitmap = cropMaskWithVisualBounds(rawMask, visual, trim)
        return TerrainSprite(
            bitmap = trim.bitmap.asImageBitmap(),
            pixelWidth = trim.bitmap.width,
            pixelHeight = trim.bitmap.height,
            mask = maskBitmap.toCollisionMask(alphaThreshold = 18),
        )
    }
    return buildMap {
        load("swamp.png", "swamp_mask.png")?.let { put(TerrainKind.SWAMP, it) }
        load("thorns.png", "thorns_mask.png")?.let { put(TerrainKind.THORNS, it) }
    }
}

private fun obstacleVisualRect(obstacle: ObstacleRect, sprite: ObstacleSprite?): Rect {
    val g = SurvivorWorldRules.objectGeometry(obstacle.kind.name, obstacle.x, obstacle.y, obstacle.width, obstacle.height)
    return Rect(Offset(g.left, g.top), Size(g.width, g.height))
}

private fun terrainVisualRect(zone: TerrainZone, sprite: TerrainSprite?): Rect {
    val drawSize = zone.radius * 2.15f
    return Rect(Offset(zone.center.x - drawSize * 0.5f, zone.center.y - drawSize * 0.5f), Size(drawSize, drawSize))
}

private fun CollisionMask.containsWorldPoint(position: Vec2, worldRect: Rect): Boolean {
    if (position.x < worldRect.left || position.x > worldRect.right || position.y < worldRect.top || position.y > worldRect.bottom) return false
    val u = ((position.x - worldRect.left) / worldRect.width).coerceIn(0f, 0.9999f)
    val v = ((position.y - worldRect.top) / worldRect.height).coerceIn(0f, 0.9999f)
    return containsPixel((u * width).toInt(), (v * height).toInt())
}

private fun isInsideTerrainByMask(position: Vec2, zone: TerrainZone, sprite: TerrainSprite?): Boolean {
    if (sprite == null) return (position - zone.center).length() < zone.radius
    val rect = terrainVisualRect(zone, sprite)
    return sprite.mask.containsWorldPoint(position, rect)
}

private fun loadDecorSprites(context: Context, assetDir: String = "decor/items"): List<DecorSprite> {
    return try {
        val fileNames = context.assets.list(assetDir)
            ?.filter { it.endsWith(".png", ignoreCase = true) }
            ?.sorted()
            ?: emptyList()
        fileNames.mapNotNull { fileName ->
            val path = "$assetDir/$fileName"
            val bytes = context.assets.open(path).use { it.readBytes() }
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@mapNotNull null
            val heightPx = bitmap.height
            val baseWorldHeight = when {
                heightPx <= 40 -> 14f
                heightPx <= 55 -> 18f
                heightPx <= 70 -> 24f
                heightPx <= 85 -> 30f
                heightPx <= 100 -> 42f
                heightPx <= 115 -> 58f
                heightPx <= 130 -> 84f
                else -> 106f
            }
            DecorSprite(
                assetName = fileName,
                bitmap = bitmap.asImageBitmap(),
                pixelWidth = bitmap.width,
                pixelHeight = bitmap.height,
                baseWorldHeight = baseWorldHeight,
            )
        }
    } catch (_: Throwable) {
        emptyList()
    }
}

private fun clampInsideWorld(position: Vec2, width: Float, height: Float): Vec2 {
    return Vec2(position.x.coerceIn(40f, width - 40f), position.y.coerceIn(40f, height - 40f))
}

private fun pushOutOfObstacles(position: Vec2, obstacles: List<ObstacleRect>): Vec2 {
    var current = position
    obstacles.forEach { rect: ObstacleRect ->
        val insideX = current.x in rect.x..(rect.x + rect.width)
        val insideY = current.y in rect.y..(rect.y + rect.height)
        if (insideX && insideY) {
            val left = current.x - rect.x
            val right = rect.x + rect.width - current.x
            val top = current.y - rect.y
            val bottom = rect.y + rect.height - current.y
            val minEdge = min(min(left, right), min(top, bottom))
            current = when (minEdge) {
                left -> Vec2(rect.x - 28f, current.y)
                right -> Vec2(rect.x + rect.width + 28f, current.y)
                top -> Vec2(current.x, rect.y - 28f)
                else -> Vec2(current.x, rect.y + rect.height + 28f)
            }
        }
    }
    return current
}

private fun SpiritType.kit(): SpiritKit = when (this) {
    SpiritType.FOX -> SpiritKit(
        title = "Nine-Tailed Fox",
        emoji = "🦊",
        blurb = "Мобильный иллюзионист. Быстрые залпы, фантомные хвосты и взрывной темп.",
        primaryColor = Color(0xFFF97316),
        secondaryColor = Color(0xFFFFEDD5),
        bulletColor = Color(0xFFFFB4D0),
        activeLabel = "Phantom Bloom"
    )
    SpiritType.DRAGON -> SpiritKit(
        title = "Moon Dragon",
        emoji = "🐉",
        blurb = "Контроль пространства. Лунный импульс сжигает толпу и держит дистанцию.",
        primaryColor = Color(0xFF38BDF8),
        secondaryColor = Color(0xFFDBEAFE),
        bulletColor = Color(0xFF7DD3FC),
        activeLabel = "Moon Pulse"
    )
    SpiritType.WUKONG -> SpiritKit(
        title = "Sun Wukong",
        emoji = "🐒",
        blurb = "Агрессивный прорыв. Посох, круговой удар и ближний бой без страха.",
        primaryColor = Color(0xFFF59E0B),
        secondaryColor = Color(0xFFFEF3C7),
        bulletColor = Color(0xFFFCD34D),
        activeLabel = "Sky Breaker"
    )
}

private fun mapHeroStats(result: EngineResult): HeroStats {
    fun normalize(score: Int): Float = ((score.coerceIn(0, 100) - 50f) / 50f).coerceIn(-1f, 1f)

    val moodScore = result.petState.mood.coerceIn(0, 100)
    val hydrationScore = result.petState.hydration.coerceIn(0, 100)
    val foodScore = result.petState.hunger.coerceIn(0, 100)
    val energyScore = result.petState.energy.coerceIn(0, 100)

    val mood = normalize(moodScore)
    val hydration = normalize(hydrationScore)
    val food = normalize(foodScore)
    val energy = normalize(energyScore)
    val bondScore = ((moodScore + hydrationScore + foodScore + energyScore) / 4f).roundToInt().coerceIn(0, 100)
    val bond = normalize(bondScore)

    val bondName = when {
        bondScore >= 78 -> "Spirit Bond"
        bondScore >= 58 -> "Stable Bond"
        bondScore >= 38 -> "Weak Bond"
        else -> "Fractured Bond"
    }
    val bondTagline = when {
        bondScore >= 78 -> "Your pet is synchronized: stronger attacks, safer terrain, and empowered sanctuary healing."
        bondScore >= 58 -> "Your pet is stable: combat stats stay reliable with light bonuses from today’s care."
        bondScore >= 38 -> "Your pet is weakened: you can fight, but terrain and cooldowns feel harsher."
        else -> "Your pet is drained: survival is harder until real-world care improves the bond."
    }

    val globalBondBonus = if (bond >= 0f) bond * 0.12f else bond * 0.09f

    val hpBonus = (0.24f * food + 0.10f * hydration + 0.14f * energy + globalBondBonus).coerceIn(-0.22f, 0.34f)
    val damageBonus = (0.30f * food + 0.18f * mood + 0.10f * energy + globalBondBonus).coerceIn(-0.22f, 0.36f)
    val moveBonus = (0.28f * mood + 0.14f * energy + 0.06f * hydration + globalBondBonus).coerceIn(-0.24f, 0.34f)
    val attackBonus = (0.22f * mood + 0.26f * energy + globalBondBonus).coerceIn(-0.26f, 0.36f)
    val regenBonus = (0.42f * hydration + 0.16f * energy + globalBondBonus * 1.25f).coerceIn(-0.28f, 0.48f)
    val defenseBonus = (0.22f * hydration + 0.10f * food + 0.06f * energy + globalBondBonus).coerceIn(-0.12f, 0.32f)
    val critBonus = (0.18f * mood + 0.08f * energy + max(0f, bond) * 0.05f).coerceIn(-0.04f, 0.24f)
    val cooldownBonus = (0.26f * energy + 0.06f * mood + globalBondBonus).coerceIn(-0.22f, 0.34f)

    val sanctuaryHealMultiplier = (1f + max(0f, hydration) * 0.28f + max(0f, energy) * 0.12f + globalBondBonus).coerceIn(0.72f, 1.62f)
    val swampMoveFactor = (0.34f + (hydrationScore / 100f) * 0.18f + max(0f, bond) * 0.06f - max(0f, -bond) * 0.04f).coerceIn(0.28f, 0.62f)
    val thornMoveFactor = (0.72f + (hydrationScore / 100f) * 0.10f + (moodScore / 100f) * 0.04f - max(0f, -bond) * 0.05f).coerceIn(0.62f, 0.88f)
    val thornDamageMultiplier = (1.12f - (hydrationScore / 100f) * 0.36f - max(0f, bond) * 0.10f + max(0f, -bond) * 0.10f).coerceIn(0.54f, 1.28f)
    val hazardDamageMultiplier = (1.08f - (hydrationScore / 100f) * 0.22f - (foodScore / 100f) * 0.08f - max(0f, bond) * 0.08f + max(0f, -bond) * 0.08f).coerceIn(0.62f, 1.22f)
    val enemyChallengeSpeedMultiplier = (1f + ((bondScore - 60).coerceAtLeast(0) / 40f) * 0.35f).coerceIn(1f, 1.35f)

    return HeroStats(
        maxHp = 120f * (1f + hpBonus),
        damage = 16f * (1f + damageBonus),
        moveSpeed = 170f * (1f + moveBonus),
        attackInterval = (0.90f * (1f - attackBonus)).coerceIn(0.42f, 1.18f),
        critChance = (0.05f + critBonus).coerceIn(0.02f, 0.34f),
        regenPerSecond = (1.6f * (1f + regenBonus)).coerceAtLeast(0.45f),
        cooldownFactor = (1f - cooldownBonus).coerceIn(0.66f, 1.16f),
        defense = (0.08f + defenseBonus).coerceIn(0.02f, 0.34f),
        bondName = bondName,
        bondScore = bondScore,
        bondTagline = bondTagline,
        sanctuaryHealMultiplier = sanctuaryHealMultiplier,
        swampMoveFactor = swampMoveFactor,
        thornMoveFactor = thornMoveFactor,
        thornDamageMultiplier = thornDamageMultiplier,
        hazardDamageMultiplier = hazardDamageMultiplier,
        enemyChallengeSpeedMultiplier = enemyChallengeSpeedMultiplier,
    )
}
