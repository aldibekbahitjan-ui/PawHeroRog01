package com.example.activitypet.phone

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.key
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.activitypet.engine.PresentationMotion
import kotlin.math.*
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

private val BattleInk = Color(0xFFEAE4D8)
private val BattleGold = Color(0xFFE8AB68)
private val BattleBlue = Color(0xFFA6BED4)
private val BattleGreen = Color(0xFF91B9A6)
private val BattleRed = Color(0xFFE48D87)
private val BattlePanel = Color(0xF01B2033)
private val BattleNavy = Color(0xFF171B2D)

internal fun compactCombatTimeline(events: List<CombatVisualEvent>): List<CombatVisualEvent> {
    if (events.isEmpty()) return emptyList()
    val magicalLabels = listOf(
        "Ульта",
        "Катаклизм",
        "Огненная волна",
        "Кровавый взрыв",
        "Ледяная тюрьма",
        "Призрачный танец",
        "Багровая луна",
    )
    val normalized = events.toMutableList()
    val first = normalized.firstOrNull()
    if (
        first?.actor == CombatVisualActor.HERO &&
        first.action == RogSpriteAction.ATTACK &&
        normalized.any { event -> magicalLabels.any { key -> event.label.contains(key) } }
    ) {
        normalized[0] = first.copy(action = RogSpriteAction.CAST, durationMs = 600L, label = "Применение способности")
    }

    val compacted = mutableListOf<CombatVisualEvent>()
    normalized.forEach { event ->
        val previous = compacted.lastOrNull()
        if (
            previous != null &&
            previous.actor == event.actor &&
            previous.actorId == event.actorId &&
            previous.action == event.action &&
            event.action == RogSpriteAction.HIT
        ) {
            compacted[compacted.lastIndex] = previous.copy(
                amount = previous.amount + event.amount,
                label = event.label.ifBlank { previous.label },
                durationMs = maxOf(previous.durationMs, event.durationMs),
            )
        } else {
            compacted += event
        }
    }
    if (compacted.size <= 16) return compacted
    val deaths = compacted.filter { it.action == RogSpriteAction.DIE }.takeLast(2)
    return (compacted.take(14) + deaths).distinct()
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun AutomaticCombatScreen(
    state: CombatState,
    rank: EncounterRank,
    skillCount: Int,
    activeEvent: CombatVisualEvent?,
    playbackToken: Int,
    presentationActive: Boolean = true,
    eventElapsedMs: Long = 0L,
    paused: Boolean = false,
    onTogglePause: () -> Unit = {},
    onExit: () -> Unit = {},
    onAbandon: () -> Unit = {},
    defeatedActorIds: Set<Int> = emptySet(),
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.semantics { testTagsAsResourceId = true }, shape = RoundedCornerShape(20.dp),
        color = BattleNavy, shadowElevation = 8.dp, border = BorderStroke(1.dp, BattleGold.copy(alpha = .28f))) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val compact = maxHeight < 570.dp
            Column(Modifier.fillMaxSize().padding(if (compact) 7.dp else 10.dp),
                verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 7.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { BattleHeader(state, rank, activeEvent, compact) }
                    androidx.compose.material3.TextButton(onClick = onTogglePause,
                        modifier = Modifier.testTag("rog_combat_pause").semantics {
                            contentDescription = if (paused) "Продолжить бой" else "Приостановить бой"
                        }) { Text(if (paused) "▶" else "Ⅱ", color = BattleGold, fontSize = 24.sp) }
                }
                BattleArena(state, activeEvent, playbackToken, compact, presentationActive, eventElapsedMs, defeatedActorIds,
                    Modifier.weight(1f).fillMaxWidth())
                BattleFooter(state, skillCount, compact)
            }
            if (paused) {
                Surface(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(10.dp),
                    shape = RoundedCornerShape(16.dp), color = BattlePanel,
                    border = BorderStroke(1.dp, BattleGold.copy(alpha = .5f))) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text("ЛУННАЯ ПЕРЕДЫШКА", color = BattleGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text("Бой приостановлен", color = BattleInk, fontSize = 11.sp)
                            }
                            androidx.compose.material3.Button(onClick = onTogglePause, modifier = Modifier.testTag("rog_combat_resume")) {
                                Text("Продолжить бой", fontSize = 11.sp)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            androidx.compose.material3.TextButton(onClick = onExit, modifier = Modifier.testTag("rog_combat_save_exit")) {
                                Text("Сохранить и в убежище", color = BattleInk, fontSize = 11.sp)
                            }
                            androidx.compose.material3.TextButton(onClick = onAbandon) {
                                Text("Завершить поход", color = BattleRed, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BattleHeader(
    state: CombatState,
    rank: EncounterRank,
    activeEvent: CombatVisualEvent?,
    compact: Boolean,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().height(if (compact) 46.dp else 52.dp),
        shape = RoundedCornerShape(15.dp),
        color = BattleNavy,
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(modifier = Modifier.size(if (compact) 32.dp else 38.dp), shape = CircleShape, color = Color(0xFF3D2E66)) {
                Box(contentAlignment = Alignment.Center) { Text(rank.icon, fontSize = if (compact) 17.sp else 20.sp) }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                Text(
                    rank.title.uppercase(),
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = if (compact) 11.sp else 13.sp,
                    maxLines = 1,
                )
                Text(
                    activeEvent?.label?.takeIf { it.isNotBlank() }
                        ?: "Раунд ${state.round} · ${if (state.turn == CombatTurn.HERO) "ход героя" else "ход противников"}",
                    color = if (activeEvent != null) Color(0xFFFFDF83) else Color(0xFFBFD3E6),
                    fontWeight = FontWeight.Bold,
                    fontSize = if (compact) 10.sp else 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                "AUTO",
                color = Color(0xFF91B9A6),
                fontWeight = FontWeight.Black,
                fontSize = if (compact) 9.sp else 10.sp,
            )
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun BattleArena(
    state: CombatState,
    activeEvent: CombatVisualEvent?,
    playbackToken: Int,
    compact: Boolean,
    presentationActive: Boolean,
    eventElapsedMs: Long,
    defeatedActorIds: Set<Int>,
    modifier: Modifier = Modifier,
) {
    val clock = rememberBattleClock(presentationActive)
    val eventProgress = if (activeEvent == null) 0f else (eventElapsedMs.toFloat() / activeEvent.durationMs.coerceAtLeast(1)).coerceIn(0f, 1f)
    Surface(
        modifier = modifier.testTag("rog_combat_arena").semantics {
            testTagsAsResourceId = true
            contentDescription = "Арена пошагового боя"
        },
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF111625),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF111625)),
        ) {
            val arenaWidth = maxWidth
            Image(
                painter = painterResource(R.drawable.moon_arena),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alignment = Alignment.Center,
            )
            Spacer(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color(0x33020A18),
                            0.42f to Color.Transparent,
                            0.78f to Color(0x16000000),
                            1f to Color(0x42000000),
                        )
                    ),
            )

            val visibleEnemies = state.enemies.filter { enemy ->
                val dyingNow = activeEvent?.actor == CombatVisualActor.ENEMY && activeEvent.actorId == enemy.id && activeEvent.action == RogSpriteAction.DIE
                (enemy.id !in defeatedActorIds || dyingNow) && (enemy.hp > 0 || dyingNow)
            }
            val isDuel = visibleEnemies.size == 1
            val targetEnemyIndex = visibleEnemies
                .indexOfFirst { it.id == activeEvent?.actorId }
                .coerceAtLeast(0)
            val heroAttackTravelFraction = when {
                isDuel -> 0.30f
                visibleEnemies.size == 2 -> 0.46f
                else -> 0.42f
            }.coerceIn(0.24f, 0.48f)
            val heroIsApproaching =
                activeEvent?.actor == CombatVisualActor.HERO &&
                    activeEvent.action in setOf(RogSpriteAction.ATTACK, RogSpriteAction.PARRY)

            HeroFighter(
                state = state,
                activeEvent = activeEvent,
                playbackToken = playbackToken,
                compact = compact,
                duelMode = isDuel,
                targetEnemyCount = visibleEnemies.size,
                targetEnemyIndex = targetEnemyIndex,
                attackTravel = arenaWidth * heroAttackTravelFraction,
                clock = clock,
                eventProgress = eventProgress,
                modifier = if (isDuel) {
                    Modifier
                        .align(Alignment.BottomStart)
                        .zIndex(if (heroIsApproaching) 20f else 0f)
                        .fillMaxWidth(0.48f)
                        .fillMaxHeight(0.88f)
                        .padding(start = 3.dp, bottom = 5.dp)
                } else {
                    Modifier
                        .align(Alignment.BottomStart)
                        .zIndex(if (heroIsApproaching) 20f else 0f)
                        .fillMaxWidth(0.43f)
                        .fillMaxHeight(0.86f)
                        .padding(start = 4.dp, bottom = 5.dp)
                },
            )

            if (isDuel) {
                EnemyFighter(
                    enemy = visibleEnemies.first(),
                    enemyCount = 1,
                    enemyIndex = 0,
                    activeEvent = activeEvent,
                    playbackToken = playbackToken,
                    compact = compact,
                    duelMode = true,
                    attackTravel = arenaWidth * 0.30f,
                    approachOffsetY = 0.dp,
                    forceFadeOut = activeEvent?.action == RogSpriteAction.DIE && activeEvent.actorId == visibleEnemies.first().id && eventProgress > .8f,
                    clock = clock,
                    eventProgress = eventProgress,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .fillMaxWidth(0.48f)
                        .fillMaxHeight(0.88f)
                        .padding(end = 3.dp, bottom = 5.dp),
                )
            } else {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .fillMaxWidth(0.43f)
                        .fillMaxHeight(0.90f)
                        .padding(end = 2.dp, bottom = 5.dp),
                ) {
                    visibleEnemies.forEachIndexed { index, enemy ->
                        val slotModifier = when (visibleEnemies.size) {
                            2 -> if (index == 0) {
                                Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth(0.96f)
                                    .fillMaxHeight(0.50f)
                            } else {
                                Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth(0.96f)
                                    .fillMaxHeight(0.50f)
                            }
                            else -> when (index) {
                                0 -> Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth(0.96f)
                                    .fillMaxHeight(0.36f)
                                1 -> Modifier
                                    .align(Alignment.Center)
                                    .fillMaxWidth(0.96f)
                                    .fillMaxHeight(0.36f)
                                else -> Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth(0.96f)
                                    .fillMaxHeight(0.36f)
                            }
                        }
                        key(enemy.id) {
                            EnemyFighter(
                                enemy = enemy,
                                enemyCount = visibleEnemies.size,
                                enemyIndex = index,
                                activeEvent = activeEvent,
                                playbackToken = playbackToken,
                                compact = compact,
                                duelMode = false,
                                attackTravel = arenaWidth * 0.43f,
                                approachOffsetY = enemyApproachOffsetY(visibleEnemies.size, index),
                                forceFadeOut = activeEvent?.action == RogSpriteAction.DIE && activeEvent.actorId == enemy.id && eventProgress > .8f,
                                clock = clock,
                                eventProgress = eventProgress,
                                modifier = slotModifier
                                    .zIndex(
                                        if (
                                            activeEvent?.actor == CombatVisualActor.ENEMY &&
                                            activeEvent.actorId == enemy.id &&
                                            activeEvent.action == RogSpriteAction.ATTACK
                                        ) 21f else index.toFloat()
                                    ),
                            )
                        }
                    }
                }
            }

            Box(Modifier.size(1.dp).testTag("rog_combat_event:action=${activeEvent?.action ?: RogSpriteAction.IDLE};actor=${activeEvent?.actor ?: CombatVisualActor.SYSTEM};token=$playbackToken").semantics {
                contentDescription = activeEvent?.label?.ifBlank { "Боевой эпизод" } ?: "Ожидание хода"
            })
            if (activeEvent?.action == RogSpriteAction.CAST) {
                CastOverlay(activeEvent = activeEvent, progress = eventProgress, modifier = Modifier.fillMaxSize())
            }
            if (activeEvent?.action == RogSpriteAction.PARRY) {
                ParryFlash(Modifier.align(Alignment.Center).offset(x = (-14).dp))
            }
        }
    }
}

@Composable
private fun HeroFighter(
    state: CombatState,
    activeEvent: CombatVisualEvent?,
    playbackToken: Int,
    compact: Boolean,
    duelMode: Boolean,
    targetEnemyCount: Int,
    targetEnemyIndex: Int,
    attackTravel: Dp,
    clock: Float,
    eventProgress: Float,
    modifier: Modifier = Modifier,
) {
    val heroEvent = activeEvent?.takeIf { it.actor == CombatVisualActor.HERO }
    val action = heroEvent?.action ?: if (state.heroHp <= 0) RogSpriteAction.DIE else RogSpriteAction.IDLE
    val p = if (heroEvent != null) eventProgress else 0f
    val attack = if (action == RogSpriteAction.ATTACK || action == RogSpriteAction.PARRY) PresentationMotion.attackOffset(p) else 0f
    val animatedX = when (action) {
        RogSpriteAction.ATTACK -> attackTravel * attack
        RogSpriteAction.PARRY -> attackTravel * (attack * .36f)
        RogSpriteAction.DODGE -> (-34f * sin(PI.toFloat() * p)).dp
        RogSpriteAction.HIT -> (-10f * sin(p * PI.toFloat() * 3f) * exp(-p * 3f)).dp
        else -> 0.dp
    }
    val animatedY = when (action) {
        RogSpriteAction.ATTACK, RogSpriteAction.PARRY -> heroApproachOffsetY(targetEnemyCount, targetEnemyIndex) * attack
        RogSpriteAction.DODGE -> (-6f * sin(PI.toFloat() * p)).dp
        RogSpriteAction.CAST -> (-5f * sin(PI.toFloat() * p)).dp
        else -> 0.dp
    }
    val alpha = if (action == RogSpriteAction.DIE) 1f - p * .28f else 1f
    val facingLeft = PresentationMotion.facingToward(actorX = 0f, targetX = 1f)

    Box(modifier = modifier) {
        if (action == RogSpriteAction.DODGE) {
            SpriteAfterImage(
                kind = RogSpriteKind.FOX,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(0.88f)
                    .fillMaxHeight(0.75f)
                    .offset(x = 18.dp)
                    .graphicsLayer { this.alpha = 0.23f },
            )
        }

        CombatSprite(
            kind = RogSpriteKind.FOX,
            action = action,
            playbackToken = playbackToken,
            actionDurationMs = heroEvent?.durationMs ?: 360L,
            progress = p,
            clock = clock,
            mirrorHorizontally = facingLeft,
            modifier = Modifier
                .testTag("rog_actor_hero:facing=${if (facingLeft) "left" else "right"}")
                .semantics { contentDescription = "Лис-герой, лицом к противнику" }
                .align(Alignment.BottomCenter)
                .fillMaxWidth(if (duelMode) 0.96f else 0.98f)
                .fillMaxHeight(if (duelMode) 0.80f else 0.80f)
                .offset(x = animatedX, y = animatedY - 22.dp)
                .graphicsLayer {
                    this.alpha = alpha
                    rotationZ = if (action == RogSpriteAction.DIE) -7f else 0f
                },
        )

        FighterHpHud(
            hp = state.heroHp,
            maxHp = state.heroMaxHp,
            hpColor = BattleGreen,
            compact = compact,
            secondaryText = "🛡 ${state.shield}   ✦ ${state.ultimate}%",
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(if (duelMode) 0.72f else 0.76f)
                .offset(x = animatedX, y = animatedY - 1.dp)
                .zIndex(8f),
        )

        FloatingCombatValue(
            event = heroEvent,
            modifier = Modifier.align(Alignment.Center).offset(y = (-22).dp),
        )

    }
}

@Composable
private fun EnemyFighter(
    enemy: EnemyState,
    enemyCount: Int,
    enemyIndex: Int,
    activeEvent: CombatVisualEvent?,
    playbackToken: Int,
    compact: Boolean,
    duelMode: Boolean,
    attackTravel: Dp,
    approachOffsetY: Dp,
    forceFadeOut: Boolean,
    clock: Float,
    eventProgress: Float,
    modifier: Modifier = Modifier,
) {
    val enemyEvent = activeEvent?.takeIf { it.actor == CombatVisualActor.ENEMY && it.actorId == enemy.id }
    val action = enemyEvent?.action ?: if (enemy.hp <= 0) RogSpriteAction.DIE else RogSpriteAction.IDLE
    val p = if (enemyEvent != null) eventProgress else 0f
    val facingLeft = PresentationMotion.facingToward(actorX = 1f, targetX = 0f, previousFacingLeft = true)
    val attack = if (action == RogSpriteAction.ATTACK) PresentationMotion.attackOffset(p) else 0f
    val animatedX = when (action) {
        RogSpriteAction.ATTACK -> attackTravel * -attack
        RogSpriteAction.HIT -> (10f * sin(p * PI.toFloat() * 3f) * exp(-p * 3f)).dp
        else -> 0.dp
    }
    val animatedY = when (action) {
        RogSpriteAction.ATTACK -> approachOffsetY * attack
        RogSpriteAction.CAST -> (-5f * sin(PI.toFloat() * p)).dp
        else -> 0.dp
    }
    val enemyAlpha = if (forceFadeOut) (1f - (p - .8f) / .2f).coerceIn(0f, 1f) else 1f
    val visualScale = enemyCombatScale(
        kind = enemy.visualKind,
        enemyCount = enemyCount,
        duelMode = duelMode,
    )
    val enemyStatusText = buildString {
        if (enemy.bleed > 0) append("🩸${enemy.bleed} ")
        if (enemy.poison > 0) append("☠${enemy.poison} ")
        if (enemy.burn > 0) append("🔥${enemy.burn} ")
        if (enemy.frost > 0) append("❄${enemy.frost} ")
        if (enemy.stunnedTurns > 0) append("💫 ")
        if (enemy.staggeredTurns > 0) append("⚡ ")
    }.trim()

    Box(modifier = modifier.graphicsLayer { this.alpha = enemyAlpha }) {
        CombatSprite(
            kind = enemy.visualKind,
            action = action,
            playbackToken = playbackToken,
            actionDurationMs = enemyEvent?.durationMs ?: 360L,
            mirrorHorizontally = facingLeft,
            progress = p,
            clock = clock,
            visualScale = visualScale,
            modifier = Modifier
                .testTag("rog_actor_enemy_${enemy.id}:facing=${if (facingLeft) "left" else "right"}")
                .semantics { contentDescription = "${enemy.name}, лицом к герою" }
                .align(Alignment.BottomCenter)
                .fillMaxWidth(if (duelMode) 0.96f else 1f)
                .fillMaxHeight(if (duelMode) 0.80f else 0.78f)
                .offset(x = animatedX, y = animatedY - 20.dp)
                .graphicsLayer {
                    rotationZ = if (action == RogSpriteAction.DIE) 10f else 0f
                    scaleY = if (action == RogSpriteAction.DIE) 0.88f else 1f
                },
        )

        FighterHpHud(
            hp = enemy.hp,
            maxHp = enemy.maxHp,
            hpColor = BattleRed,
            compact = true,
            secondaryText = enemyStatusText.ifBlank { enemy.visualKind.moonRoleTitle },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(if (duelMode) 0.72f else 0.82f)
                .offset(
                    x = animatedX,
                    y = animatedY - 1.dp,
                )
                .zIndex(8f),
        )

        FloatingCombatValue(
            event = enemyEvent,
            modifier = Modifier.align(Alignment.Center).offset(y = (-18).dp),
        )
    }
}

private fun heroApproachOffsetY(
    enemyCount: Int,
    targetEnemyIndex: Int,
): Dp = when (enemyCount.coerceAtLeast(1)) {
    2 -> if (targetEnemyIndex <= 0) (-112).dp else 46.dp
    3 -> when (targetEnemyIndex.coerceIn(0, 2)) {
        0 -> (-118).dp
        1 -> (-28).dp
        else -> 54.dp
    }
    else -> 0.dp
}

private fun enemyApproachOffsetY(
    enemyCount: Int,
    enemyIndex: Int,
): Dp = when (enemyCount.coerceAtLeast(1)) {
    2 -> if (enemyIndex <= 0) 108.dp else (-44).dp
    3 -> when (enemyIndex.coerceIn(0, 2)) {
        0 -> 112.dp
        1 -> 26.dp
        else -> (-52).dp
    }
    else -> 0.dp
}

private fun enemyCombatScale(
    kind: RogSpriteKind,
    enemyCount: Int,
    duelMode: Boolean,
): Float {
    // A common atlas baseline keeps every role legible without letting tall enemies overlap neighbours.
    val roleScale = when (kind.moonAtlasRow) {
        1 -> 1.04f
        2 -> 0.97f
        else -> 1f
    }
    return roleScale * if (!duelMode && enemyCount >= 3) 0.96f else 1f
}

@Composable
private fun CombatSprite(
    kind: RogSpriteKind,
    action: RogSpriteAction,
    playbackToken: Int,
    modifier: Modifier = Modifier,
    mirrorHorizontally: Boolean = false,
    visualScale: Float = 1f,
    actionDurationMs: Long = 360L,
    progress: Float = 0f,
    clock: Float = 0f,
) {
    val heroActionRow = action.moonHeroActionRow.takeIf { kind == RogSpriteKind.FOX }
    val atlas = rememberMoonAtlas(when {
        heroActionRow != null -> R.drawable.moon_hero_action_motion
        kind == RogSpriteKind.FOX -> R.drawable.moon_hero_motion
        else -> R.drawable.moon_enemy_combat_atlas
    })
    val p = progress.coerceIn(0f, 1f)
    val frame = if (kind == RogSpriteKind.FOX) {
        if (heroActionRow == null) 0 else PresentationMotion.actionFrame(p)
    } else when (action) {
        RogSpriteAction.IDLE -> 0
        RogSpriteAction.HIT -> if (p < .55f) 6 else 7
        RogSpriteAction.DIE, RogSpriteAction.STUN -> 6
        RogSpriteAction.DODGE -> 7
        RogSpriteAction.PARRY -> 2
        else -> PresentationMotion.actionFrame(p)
    }
    Canvas(modifier) {
        val h = min(size.height * .94f, size.width * 1.18f) * visualScale
        val foot = Offset(size.width / 2f, size.height - h * .06f)
        val breath = if (action == RogSpriteAction.IDLE) sin(clock * 2.4f + kind.ordinal * .7f) else 0f
        val load = if (action == RogSpriteAction.ATTACK && p < .2f) sin(p / .2f * PI.toFloat() * .5f) else 0f
        val recoil = if (action == RogSpriteAction.HIT) sin(p * PI.toFloat()) else 0f
        val bodyScaleX = 1f + load * .035f - recoil * .055f + breath * .006f
        val bodyScaleY = 1f - load * .03f + recoil * .035f + breath * .012f
        val lean = when (action) {
            RogSpriteAction.HIT -> -7f * sin(p * PI.toFloat() * 2f) * exp(-p * 2f)
            RogSpriteAction.DODGE -> -7f * sin(p * PI.toFloat())
            RogSpriteAction.STUN -> sin(clock * 9f) * 2f
            else -> 0f
        }
        val flash = if (action == RogSpriteAction.HIT && p < .28f) (1f - p / .28f) * .8f else 0f
        val center = foot - Offset(0f, h * .42f)
        drawOval(Color(0x650B101B), topLeft = Offset(foot.x - h * .27f, foot.y - h * .035f),
            size = androidx.compose.ui.geometry.Size(h * .54f, h * .075f))
        if (heroActionRow != null) {
            drawMoonHeroAction(atlas, center, h, action = heroActionRow, frame = frame, columns = 8,
                flipX = mirrorHorizontally, scaleX = bodyScaleX, scaleY = bodyScaleY, rotationDegrees = lean, flash = flash)
        } else if (kind == RogSpriteKind.FOX) {
            drawMoonHero(atlas, center, h, direction = 1, frame = frame, columns = 8,
                flipX = mirrorHorizontally, scaleX = bodyScaleX, scaleY = bodyScaleY, rotationDegrees = lean, flash = flash)
        } else {
            drawMoonEnemy(atlas, center, h, kind = kind.moonAtlasRow, frame = frame, columns = 8,
                flipX = mirrorHorizontally, scaleX = bodyScaleX, scaleY = bodyScaleY, rotationDegrees = lean, flash = flash)
        }
        if ((action == RogSpriteAction.ATTACK || action == RogSpriteAction.PARRY) && p in .38f.. .78f) {
            val strike = sin(((p - .38f) / .4f).coerceIn(0f, 1f) * PI.toFloat())
            val sweep = 115f * strike
            val arcCenter = center + Offset(if (mirrorHorizontally) -h * .13f else h * .13f, h * .03f)
            drawArc(if (kind == RogSpriteKind.FOX) BattleGold.copy(alpha = strike * .8f) else BattleRed.copy(alpha = strike * .8f),
                if (mirrorHorizontally) 135f else -65f, sweep, false,
                topLeft = arcCenter - Offset(h * .41f, h * .30f), size = androidx.compose.ui.geometry.Size(h * .82f, h * .64f), style = Stroke(2.dp.toPx()))
        }
        if (action == RogSpriteAction.HIT && p < .4f) {
            val impact = (1f - p / .4f).coerceIn(0f, 1f)
            val contact = center + Offset(if (mirrorHorizontally) -h * .25f else h * .25f, 0f)
            repeat(6) { index ->
                val angle = index * PI.toFloat() / 3f
                val start = contact + Offset(cos(angle), sin(angle)) * h * .05f
                val end = contact + Offset(cos(angle), sin(angle)) * h * (.05f + (1f - impact) * .25f)
                drawLine(BattleGold.copy(alpha = impact * .8f), start, end, 1.5.dp.toPx())
            }
        }
    }
}

@Composable
private fun rememberBattleClock(active: Boolean): Float {
    var time by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(active) {
        if (!active) return@LaunchedEffect
        var previous = 0L
        while (isActive) {
            withFrameNanos { now ->
                if (previous != 0L) time += ((now - previous) / 1_000_000_000f).coerceIn(0f, .2f)
                previous = now
            }
            delay(16L) // Render at about30fps, independently of combat resolution.
        }
    }
    return time
}

@Composable
private fun SpriteAfterImage(kind: RogSpriteKind, modifier: Modifier = Modifier) {
    val atlas = rememberMoonAtlas(
        if (kind == RogSpriteKind.FOX) R.drawable.moon_hero_motion else R.drawable.moon_enemy_combat_atlas,
    )
    Canvas(modifier) {
        val height = min(size.height * 0.94f, size.width * 1.18f)
        val center = Offset(size.width / 2f, size.height - height / 2f)
        if (kind == RogSpriteKind.FOX) drawMoonHero(atlas, center, height, direction = 1, columns = 8)
        else drawMoonEnemy(atlas, center, height, kind = kind.moonAtlasRow, columns = 8, flipX = true)
    }
}

@Composable
private fun FighterHpHud(
    hp: Int,
    maxHp: Int,
    hpColor: Color,
    compact: Boolean,
    secondaryText: String? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        LinearProgressIndicator(
            progress = { (hp.toFloat().coerceAtLeast(0f) / maxHp.coerceAtLeast(1)).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 4.dp else 5.dp)
                .clip(CircleShape),
            color = hpColor,
            trackColor = Color.Black.copy(alpha = 0.38f),
        )
        Text(
            "${hp.coerceAtLeast(0)}/${maxHp.coerceAtLeast(1)}",
            color = Color.White,
            fontWeight = FontWeight.Black,
            fontSize = if (compact) 9.sp else 10.sp,
            maxLines = 1,
        )
        if (!secondaryText.isNullOrBlank()) {
            Text(
                secondaryText,
                color = Color.White.copy(alpha = 0.88f),
                fontWeight = FontWeight.Bold,
                fontSize = if (compact) 9.sp else 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun EnemyDebuffs(enemy: EnemyState, compact: Boolean) {
    val text = buildString {
        if (enemy.bleed > 0) append("🩸${enemy.bleed} ")
        if (enemy.poison > 0) append("☠${enemy.poison} ")
        if (enemy.burn > 0) append("🔥${enemy.burn} ")
        if (enemy.frost > 0) append("❄${enemy.frost} ")
        if (enemy.stunnedTurns > 0) append("💫 ")
        if (enemy.staggeredTurns > 0) append("⚡ ")
    }
    if (text.isNotBlank()) {
        Surface(shape = RoundedCornerShape(7.dp), color = Color(0xE525283D)) {
            Text(
                text.trim(),
                modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp),
                color = BattleInk,
                fontSize = if (compact) 9.sp else 10.sp,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun FloatingCombatValue(event: CombatVisualEvent?, modifier: Modifier = Modifier) {
    if (event == null) return
    val text = when (event.action) {
        RogSpriteAction.DODGE -> "DODGE"
        RogSpriteAction.PARRY -> "PARRY"
        RogSpriteAction.DIE -> if (event.amount > 0) "-${event.amount}" else "KO"
        RogSpriteAction.HIT -> if (event.amount > 0) "-${event.amount}" else "BLOCK"
        RogSpriteAction.STUN -> "STUN"
        else -> ""
    }
    if (text.isBlank()) return
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(9.dp),
        color = if (event.action == RogSpriteAction.DODGE || event.action == RogSpriteAction.PARRY) Color(0xEF826342) else Color(0xEF843E4A),
        shadowElevation = 5.dp,
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            color = Color.White,
            fontWeight = FontWeight.Black,
            fontSize = 10.sp,
        )
    }
}

@Composable
private fun CastOverlay(activeEvent: CombatVisualEvent, progress: Float, modifier: Modifier = Modifier) {
    val envelope = sin(progress.coerceIn(0f, 1f) * PI.toFloat()).coerceAtLeast(0f)
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Surface(modifier = Modifier.size(86.dp).graphicsLayer { scaleX = .75f + envelope * .4f; scaleY = .75f + envelope * .4f; alpha = envelope },
            shape = CircleShape, color = Color(0x169DB2D2), border = BorderStroke(2.dp, Color(0x669DB2D2))) {}
        Text(if (activeEvent.actor == CombatVisualActor.HERO) "✦" else "☄", color = Color.White.copy(alpha = envelope), fontSize = 25.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun ParryFlash(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.size(54.dp),
        shape = CircleShape,
        color = Color(0x22E8AB68),
        border = androidx.compose.foundation.BorderStroke(2.dp, Color(0x99E8AB68)),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text("✦", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun BattlePill(text: String, compact: Boolean) {
    Surface(shape = RoundedCornerShape(8.dp), color = Color(0xE51B2033)) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = if (compact) 4.dp else 6.dp, vertical = 2.dp),
            color = Color.White,
            fontWeight = FontWeight.Black,
            fontSize = if (compact) 9.sp else 10.sp,
        )
    }
}

@Composable
private fun BattleFooter(state: CombatState, skillCount: Int, compact: Boolean) {
    Surface(
        modifier = Modifier.fillMaxWidth().height(if (compact) 70.dp else 82.dp),
        shape = RoundedCornerShape(15.dp),
        color = BattlePanel,
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(if (compact) 6.dp else 8.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Column(
                modifier = Modifier.weight(0.42f).fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceEvenly,
            ) {
                Text("БОЕВОЙ РИТМ", color = BattleInk, fontWeight = FontWeight.Black, fontSize = if (compact) 10.sp else 11.sp)
                Text(
                    "↶ ${state.counterCount}   ◇ ${state.dodgeCount}   ⛨ ${state.parryCount}",
                    color = Color(0xFFA8A9BA),
                    fontWeight = FontWeight.Bold,
                    fontSize = if (compact) 9.sp else 10.sp,
                    maxLines = 1,
                )
                Text("Навыков забега: $skillCount", color = Color(0xFFADBBD3), fontWeight = FontWeight.Black, fontSize = if (compact) 9.sp else 10.sp)
            }
            Surface(
                modifier = Modifier.weight(0.58f).fillMaxHeight(),
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF25283D),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    state.log.takeLast(if (compact) 2 else 3).forEach { line ->
                        Text(
                            line,
                            color = BattleInk,
                            fontSize = if (compact) 9.sp else 10.sp,
                            lineHeight = if (compact) 12.sp else 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
