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
import kotlin.math.min
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay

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
        color = Color(0xFF171B2D),
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, BattleGold.copy(alpha = 0.28f)),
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
            actionDurationMs = heroEvent?.durationMs ?: 360L,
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
            actionDurationMs = enemyEvent?.durationMs ?: 360L,
            mirrorHorizontally = false,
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
) {
    val heroActionRow = action.moonHeroActionRow.takeIf { kind == RogSpriteKind.FOX }
    val atlas = rememberMoonAtlas(
        when {
            heroActionRow != null -> R.drawable.moon_hero_actions
            kind == RogSpriteKind.FOX -> R.drawable.moon_hero_atlas
            else -> R.drawable.moon_enemy_atlas
        },
    )
    // A defeated character must hold its last pose while other actors finish their timeline.
    val animationToken = if (action == RogSpriteAction.DIE) 0 else playbackToken
    var frameIndex by remember(kind, action, animationToken) { mutableIntStateOf(0) }
    val idleTransition = rememberInfiniteTransition(label = "moonBattleIdle$kind")
    val idleScale by idleTransition.animateFloat(
        initialValue = 0.99f,
        targetValue = 1.015f,
        animationSpec = infiniteRepeatable(tween(1050), RepeatMode.Reverse),
        label = "moonBattleBreath$kind",
    )
    LaunchedEffect(kind, action, animationToken) {
        frameIndex = 0
        if (action == RogSpriteAction.IDLE) {
            while (true) {
                delay(if (kind == RogSpriteKind.FOX) 230L else 340L)
                frameIndex = (frameIndex + 1) % 4
            }
        } else if (action != RogSpriteAction.STUN) {
            for (index in 1..3) {
                delay((actionDurationMs / 4L).coerceIn(24L, 180L))
                frameIndex = index
            }
        }
    }
    Canvas(
        modifier = modifier.graphicsLayer {
            transformOrigin = TransformOrigin(0.5f, 1f)
            val breathing = if (action == RogSpriteAction.IDLE) idleScale else 1f
            scaleX = (if (mirrorHorizontally) -1f else 1f) * visualScale * breathing
            scaleY = visualScale * breathing
        },
    ) {
        val spriteHeight = min(size.height * 0.94f, size.width * 1.18f)
        val center = Offset(size.width / 2f, size.height - spriteHeight / 2f)
        drawOval(
            Color(0x650B101B),
            topLeft = Offset(center.x - spriteHeight * 0.27f, size.height - spriteHeight * 0.075f),
            size = androidx.compose.ui.geometry.Size(spriteHeight * 0.54f, spriteHeight * 0.09f),
        )
        if (heroActionRow != null) {
            drawMoonHeroAction(atlas, center, spriteHeight, action = heroActionRow, frame = frameIndex)
        } else if (kind == RogSpriteKind.FOX) {
            drawMoonHero(atlas, center, spriteHeight, direction = 1, frame = frameIndex)
        } else {
            drawMoonEnemy(atlas, center, spriteHeight, kind = kind.moonAtlasRow, frame = frameIndex)
        }
        // Restrained, local effects leave the body and attack direction visible.
        if (action == RogSpriteAction.ATTACK || action == RogSpriteAction.PARRY) {
            drawArc(
                color = if (kind == RogSpriteKind.FOX) BattleGold.copy(alpha = 0.72f) else BattleRed.copy(alpha = 0.68f),
                startAngle = if (kind == RogSpriteKind.FOX) -65f else 115f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(center.x - spriteHeight * 0.39f, center.y - spriteHeight * 0.20f),
                size = androidx.compose.ui.geometry.Size(spriteHeight * 0.78f, spriteHeight * 0.70f),
                style = Stroke(width = 2.dp.toPx()),
            )
        }
    }
}

@Composable
private fun SpriteAfterImage(kind: RogSpriteKind, modifier: Modifier = Modifier) {
    val atlas = rememberMoonAtlas(
        if (kind == RogSpriteKind.FOX) R.drawable.moon_hero_atlas else R.drawable.moon_enemy_atlas,
    )
    Canvas(modifier) {
        val height = min(size.height * 0.94f, size.width * 1.18f)
        val center = Offset(size.width / 2f, size.height - height / 2f)
        if (kind == RogSpriteKind.FOX) drawMoonHero(atlas, center, height, direction = 1)
        else drawMoonEnemy(atlas, center, height, kind = kind.moonAtlasRow)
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
            color = Color(0x169DB2D2),
            border = androidx.compose.foundation.BorderStroke(2.dp, Color(0x669DB2D2)),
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
