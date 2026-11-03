package com.example.activitypet.phone

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.key
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay

private val BattleInk = Color(0xFF18243A)
private val BattleGold = Color(0xFFE6B84C)
private val BattleBlue = Color(0xFF64D8FF)
private val BattleGreen = Color(0xFF62C67B)
private val BattleRed = Color(0xFFE15E67)
private val BattlePanel = Color(0xEAF7F0DE)
private val BattleNavy = Color(0xFF102A44)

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

@Composable
internal fun AutomaticCombatScreen(
    state: CombatState,
    rank: EncounterRank,
    skillCount: Int,
    activeEvent: CombatVisualEvent?,
    playbackToken: Int,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFFF7EEDC),
        shadowElevation = 8.dp,
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val compact = maxHeight < 570.dp
            Column(
                modifier = Modifier.fillMaxSize().padding(if (compact) 7.dp else 10.dp),
                verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 7.dp),
            ) {
                BattleHeader(state = state, rank = rank, activeEvent = activeEvent, compact = compact)
                BattleArena(
                    state = state,
                    activeEvent = activeEvent,
                    playbackToken = playbackToken,
                    compact = compact,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
                BattleFooter(state = state, skillCount = skillCount, compact = compact)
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
                    fontSize = if (compact) 8.sp else 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                "AUTO",
                color = Color(0xFF86F0A2),
                fontWeight = FontWeight.Black,
                fontSize = if (compact) 9.sp else 10.sp,
            )
        }
    }
}

@Composable
private fun BattleArena(
    state: CombatState,
    activeEvent: CombatVisualEvent?,
    playbackToken: Int,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF080B14),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF080B14)),
        ) {
            val arenaWidth = maxWidth
            Image(
                painter = painterResource(R.drawable.ph_battle_background_fortress),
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

            val enemyRosterKey = state.enemies.joinToString(separator = "-") { it.id.toString() }
            val fadingEnemyIds = remember(enemyRosterKey) { mutableStateListOf<Int>() }
            val vanishedEnemyIds = remember(enemyRosterKey) { mutableStateListOf<Int>() }

            LaunchedEffect(playbackToken, activeEvent) {
                val deathEvent = activeEvent?.takeIf { event ->
                    event.actor == CombatVisualActor.ENEMY && event.action == RogSpriteAction.DIE
                } ?: return@LaunchedEffect
                val fadeDurationMs = 90L
                delay((deathEvent.durationMs - fadeDurationMs).coerceAtLeast(220L))
                if (deathEvent.actorId !in fadingEnemyIds) fadingEnemyIds += deathEvent.actorId
                delay(fadeDurationMs)
                if (deathEvent.actorId !in vanishedEnemyIds) vanishedEnemyIds += deathEvent.actorId
            }

            val visibleEnemies = state.enemies.filter { enemy ->
                enemy.id !in vanishedEnemyIds &&
                    (enemy.hp > 0 ||
                        (activeEvent?.actor == CombatVisualActor.ENEMY &&
                            activeEvent.actorId == enemy.id &&
                            activeEvent.action == RogSpriteAction.DIE))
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
                    forceFadeOut = visibleEnemies.first().id in fadingEnemyIds,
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
                                forceFadeOut = enemy.id in fadingEnemyIds,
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

            if (activeEvent?.action == RogSpriteAction.CAST) {
                CastOverlay(activeEvent = activeEvent, modifier = Modifier.fillMaxSize())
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
    modifier: Modifier = Modifier,
) {
    val heroEvent = activeEvent?.takeIf { it.actor == CombatVisualActor.HERO }
    val action = heroEvent?.action ?: if (state.heroHp <= 0) RogSpriteAction.DIE else RogSpriteAction.IDLE
    val targetX = when (action) {
        RogSpriteAction.DODGE -> (-34).dp
        RogSpriteAction.PARRY -> attackTravel * 0.78f
        RogSpriteAction.ATTACK -> attackTravel
        RogSpriteAction.HIT -> (-8).dp
        else -> 0.dp
    }
    val targetY = when (action) {
        RogSpriteAction.ATTACK,
        RogSpriteAction.PARRY -> heroApproachOffsetY(targetEnemyCount, targetEnemyIndex)
        RogSpriteAction.HIT -> 4.dp
        else -> 0.dp
    }
    val approachDuration = when (action) {
        RogSpriteAction.ATTACK -> 220
        RogSpriteAction.PARRY -> 185
        RogSpriteAction.DODGE -> 130
        else -> 160
    }
    val animatedX by animateDpAsState(
        targetValue = targetX,
        animationSpec = tween(approachDuration),
        label = "foxCombatX",
    )
    val animatedY by animateDpAsState(
        targetValue = targetY,
        animationSpec = tween(approachDuration),
        label = "foxCombatY",
    )
    val alpha by animateFloatAsState(
        targetValue = if (action == RogSpriteAction.DIE) 0.72f else 1f,
        animationSpec = tween(350),
        label = "foxCombatAlpha",
    )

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
            modifier = Modifier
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
                .offset(x = animatedX, y = animatedY - 92.dp)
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
    modifier: Modifier = Modifier,
) {
    val enemyEvent = activeEvent?.takeIf { it.actor == CombatVisualActor.ENEMY && it.actorId == enemy.id }
    val action = enemyEvent?.action ?: if (enemy.hp <= 0) RogSpriteAction.DIE else RogSpriteAction.IDLE
    val targetX = when (action) {
        RogSpriteAction.ATTACK -> attackTravel * -1f
        RogSpriteAction.HIT -> 7.dp
        else -> 0.dp
    }
    val targetY = when (action) {
        RogSpriteAction.ATTACK -> approachOffsetY
        RogSpriteAction.HIT -> approachOffsetY * 0.35f
        else -> 0.dp
    }
    val animatedX by animateDpAsState(
        targetValue = targetX,
        animationSpec = tween(if (action == RogSpriteAction.ATTACK) 220 else 150),
        label = "enemyCombatX${enemy.id}",
    )
    val animatedY by animateDpAsState(
        targetValue = targetY,
        animationSpec = tween(if (action == RogSpriteAction.ATTACK) 220 else 150),
        label = "enemyCombatY${enemy.id}",
    )
    val enemyAlpha by animateFloatAsState(
        targetValue = if (forceFadeOut) 0f else 1f,
        animationSpec = tween(90),
        label = "enemyAlpha${enemy.id}",
    )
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
            mirrorHorizontally = enemyShouldMirrorHorizontally(enemy.visualKind),
            visualScale = visualScale,
            modifier = Modifier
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
            secondaryText = enemyStatusText.ifBlank { null },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(if (duelMode) 0.72f else 0.82f)
                .offset(
                    x = animatedX,
                    y = animatedY - (if (duelMode) 90.dp else 34.dp),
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
    if (duelMode) {
        // Battle assets are normalized to a 512x512 canvas and a shared foot baseline.
        // These coefficients normalize each visible silhouette against the fox.
        // Ent and wolf intentionally remain only slightly larger than the hero.
        return when (kind) {
            RogSpriteKind.ANT -> 0.94f
            RogSpriteKind.WOLF -> 0.98f
            RogSpriteKind.GOBLIN -> 1.11f
            RogSpriteKind.SLIME -> 1.10f
            RogSpriteKind.RAT_LORD -> 1.21f
            RogSpriteKind.ZOMBIE -> 1.03f
            RogSpriteKind.SKELETON -> 1.05f
            RogSpriteKind.BANSHI -> 1.07f
            RogSpriteKind.WARDEN -> 1.15f
            RogSpriteKind.LICH -> 1.20f
            else -> 1f
        }
    }

    val groupScale = when (enemyCount.coerceAtLeast(1)) {
        1 -> 1f
        2 -> 1.28f
        else -> 1.72f
    }
    val kindScale = when (kind) {
        RogSpriteKind.ANT -> 1.03f
        RogSpriteKind.WOLF -> 1.02f
        RogSpriteKind.GOBLIN -> 1.08f
        RogSpriteKind.SLIME -> 1.08f
        RogSpriteKind.ZOMBIE -> 1.04f
        RogSpriteKind.SKELETON -> 1.05f
        RogSpriteKind.BANSHI -> 1.07f
        RogSpriteKind.WARDEN -> 1.12f
        RogSpriteKind.LICH -> 1.16f
        else -> 1f
    }
    return groupScale * kindScale
}

private fun enemyShouldMirrorHorizontally(kind: RogSpriteKind): Boolean = when (kind) {
    // Warden and Lich source art already looks toward the hero from the right side.
    RogSpriteKind.WARDEN, RogSpriteKind.LICH -> false
    else -> true
}

@Composable
private fun CombatSprite(
    kind: RogSpriteKind,
    action: RogSpriteAction,
    playbackToken: Int,
    modifier: Modifier = Modifier,
    mirrorHorizontally: Boolean = false,
    visualScale: Float = 1f,
) {
    val frames = remember(kind, action) { RogSpriteFrames.frames(kind, action) }
    var frameIndex by remember(kind, action, playbackToken) { mutableIntStateOf(0) }
    val idleTransition = rememberInfiniteTransition(label = "battleIdle$kind")
    val idleScale by idleTransition.animateFloat(
        initialValue = 0.985f,
        targetValue = 1.015f,
        animationSpec = infiniteRepeatable(tween(720), RepeatMode.Reverse),
        label = "battleIdleScale$kind",
    )

    LaunchedEffect(kind, action, playbackToken, frames.size) {
        frameIndex = 0
        if (frames.isEmpty()) return@LaunchedEffect
        val isLoopingIdle = action == RogSpriteAction.IDLE && kind == RogSpriteKind.FOX
        val frameDelay = when (action) {
            RogSpriteAction.PARRY -> 26L
            RogSpriteAction.ATTACK -> 34L
            RogSpriteAction.CAST -> 52L
            RogSpriteAction.HIT -> 48L
            RogSpriteAction.DIE -> 40L
            RogSpriteAction.DODGE -> 42L
            else -> 90L
        }
        if (isLoopingIdle) {
            while (true) {
                delay(frameDelay)
                frameIndex = (frameIndex + 1) % frames.size
            }
        } else if (action != RogSpriteAction.IDLE && action != RogSpriteAction.STUN) {
            for (index in 1 until frames.size) {
                delay(frameDelay)
                frameIndex = index
            }
        }
    }

    if (frames.isNotEmpty()) {
        Image(
            painter = painterResource(frames[frameIndex.coerceIn(0, frames.lastIndex)]),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = modifier.graphicsLayer {
                val idlePulse = if (action == RogSpriteAction.IDLE) idleScale else 1f
                transformOrigin = TransformOrigin(0.5f, 1f)
                scaleX = (if (mirrorHorizontally) -1f else 1f) * idlePulse * visualScale
                scaleY = idlePulse * visualScale
            },
        )
    }
}

@Composable
private fun SpriteAfterImage(kind: RogSpriteKind, modifier: Modifier = Modifier) {
    val frame = RogSpriteFrames.frames(kind, RogSpriteAction.IDLE).firstOrNull() ?: return
    Image(
        painter = painterResource(frame),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier,
    )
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
            fontSize = if (compact) 6.sp else 7.sp,
            maxLines = 1,
        )
        if (!secondaryText.isNullOrBlank()) {
            Text(
                secondaryText,
                color = Color.White.copy(alpha = 0.88f),
                fontWeight = FontWeight.Bold,
                fontSize = if (compact) 5.sp else 6.sp,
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
        Surface(shape = RoundedCornerShape(7.dp), color = Color(0xCCF8F0DE)) {
            Text(
                text.trim(),
                modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp),
                color = BattleInk,
                fontSize = if (compact) 6.sp else 7.sp,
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
        color = if (event.action == RogSpriteAction.DODGE || event.action == RogSpriteAction.PARRY) Color(0xEAF6D26D) else Color(0xEAB53E48),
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
private fun CastOverlay(activeEvent: CombatVisualEvent, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "castAura")
    val scale by transition.animateFloat(
        initialValue = 0.75f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "castAuraScale",
    )
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Surface(
            modifier = Modifier.size(86.dp).graphicsLayer { scaleX = scale; scaleY = scale },
            shape = CircleShape,
            color = Color(0x2264D8FF),
            border = androidx.compose.foundation.BorderStroke(2.dp, Color(0xAA64D8FF)),
        ) {}
        Text(
            if (activeEvent.actor == CombatVisualActor.HERO) "✦" else "☄",
            color = Color.White,
            fontSize = 25.sp,
            fontWeight = FontWeight.Black,
        )
    }
}

@Composable
private fun ParryFlash(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.size(54.dp),
        shape = CircleShape,
        color = Color(0x55FFF4B0),
        border = androidx.compose.foundation.BorderStroke(2.dp, Color(0xFFFFE37D)),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text("✦", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun BattlePill(text: String, compact: Boolean) {
    Surface(shape = RoundedCornerShape(8.dp), color = Color(0xD9102438)) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = if (compact) 4.dp else 6.dp, vertical = 2.dp),
            color = Color.White,
            fontWeight = FontWeight.Black,
            fontSize = if (compact) 6.sp else 7.sp,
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
                Text("БОЕВОЙ РИТМ", color = BattleInk, fontWeight = FontWeight.Black, fontSize = if (compact) 8.sp else 9.sp)
                Text(
                    "Контр.: ${state.counterCount}   Уклон.: ${state.dodgeCount}   Парир.: ${state.parryCount}",
                    color = Color(0xFF426071),
                    fontWeight = FontWeight.Bold,
                    fontSize = if (compact) 6.sp else 7.sp,
                    maxLines = 1,
                )
                Text("Навыков забега: $skillCount", color = Color(0xFF287C96), fontWeight = FontWeight.Black, fontSize = if (compact) 7.sp else 8.sp)
            }
            Surface(
                modifier = Modifier.weight(0.58f).fillMaxHeight(),
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFFE5EEF1),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    state.log.takeLast(if (compact) 3 else 4).forEach { line ->
                        Text(
                            line,
                            color = BattleInk,
                            fontSize = if (compact) 6.sp else 7.sp,
                            lineHeight = if (compact) 7.sp else 9.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
