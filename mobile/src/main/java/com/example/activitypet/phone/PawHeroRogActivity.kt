package com.example.activitypet.phone

import android.annotation.SuppressLint
import android.os.Bundle
import android.os.SystemClock
import android.view.KeyEvent
import kotlinx.serialization.Serializable
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.activitypet.engine.FallenHeroSnapshot
import com.example.activitypet.engine.CombatKit
import com.example.activitypet.engine.RpgMetaState
import com.example.activitypet.engine.WorkshopBonuses
import com.example.activitypet.engine.WorkshopRules
import com.example.activitypet.engine.WorkshopRunPreparation
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import com.example.activitypet.engine.PresentationMotion
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.random.Random
import java.util.UUID

@OptIn(FlowPreview::class)
class PawHeroRogActivity : ComponentActivity() {
    private var currentRun: RogRunState? = null
    private val checkpointStore by lazy { RogCheckpointStore.get(applicationContext) }
    private var progressGeneration = -1L
    private var checkpointWritesEnabled = true

    private fun persistCurrentRun(): Boolean {
        val run = currentRun ?: return true
        if (!checkpointWritesEnabled) return false
        return PhoneRepository.get(this).withProgressGeneration(progressGeneration) {
            checkpointStore.writeNow(run.checkpoint().copy(progressGeneration = progressGeneration))
        }
    }

    override fun onStart() {
        super.onStart()
        // An import/reset in Settings invalidates a retained expedition as one unit.
        if (progressGeneration >= 0L && PhoneRepository.get(this).progressGeneration != progressGeneration) {
            checkpointWritesEnabled = false
            finish()
        }
    }

    override fun onStop() {
        currentRun?.let { run ->
            if (run.phase.value == RogPhase.COMBAT) run.combatPaused.value = true
            run.timerRunning.value = false
            if (checkpointWritesEnabled && !persistCurrentRun()) run.persistenceNotice.value = "Не удалось сохранить поход. Освободите место и повторите сохранение перед выходом."
        }
        super.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        persistCurrentRun()
        super.onSaveInstanceState(outState)
    }

    // Unhandled framework keys must reach Activity/Compose; the inherited method
    // is marked restricted by ComponentActivity despite being the platform hook.
    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val run = currentRun
        if (run?.phase?.value == RogPhase.COMBAT && event.keyCode in setOf(KeyEvent.KEYCODE_P, KeyEvent.KEYCODE_SPACE)) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                // P always pauses; Space and the on-screen control toggle resume.
                run.combatPaused.value = if (event.keyCode == KeyEvent.KEYCODE_P) true else !run.combatPaused.value
            }
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        val druidBlessingId = intent.getStringExtra(EXTRA_DRUID_BLESSING).orEmpty()
        val boosts = DailyBoosts.fromScores(
            activity = intent.getIntExtra(EXTRA_ACTIVITY_SCORE, 50),
            hydration = intent.getIntExtra(EXTRA_HYDRATION_SCORE, 50),
            nutrition = intent.getIntExtra(EXTRA_NUTRITION_SCORE, 50),
            energy = intent.getIntExtra(EXTRA_ENERGY_SCORE, 50),
        )
            .withDruidBlessing(druidBlessingId)
            .withDamageMultiplier(intent.getFloatExtra(EXTRA_DAMAGE_MULTIPLIER, 1.0f))
        val mapLabel = intent.getStringExtra(EXTRA_MAP_LABEL).orEmpty().ifBlank { "Древний замок" }
        val repository = PhoneRepository.get(this)
        progressGeneration = repository.progressGeneration
        val savedCheckpoint = checkpointStore.read()?.takeIf { it.canResumeAtGeneration(progressGeneration) }
        val retainedRun = ViewModelProvider(this, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                RogRunViewModel(boosts, mapLabel, savedCheckpoint) as T
        })[RogRunViewModel::class.java]
        currentRun = retainedRun.run
        val actualRun = retainedRun.run
        if (checkpointStore.lastReadFailed || (savedCheckpoint != null && !validRogCatalogCheckpoint(savedCheckpoint))) {
            actualRun.persistenceNotice.value = "Сохранение похода не удалось прочитать. Общий прогресс деревни сохранён; начата новая экспедиция."
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Elapsed visual milliseconds are deliberately excluded from observation.
                // Real state transitions are debounced; onStop always flushes the newest full state.
                snapshotFlow { actualRun.checkpoint(includeElapsed = false) }
                    .map { checkpointStore.capture(actualRun.checkpoint().copy(progressGeneration = progressGeneration)) }
                    .debounce(120L)
                    .collect { record ->
                        val saved = withContext(Dispatchers.IO) {
                            if (checkpointWritesEnabled) repository.withProgressGeneration(progressGeneration) { checkpointStore.write(record) } else true
                        }
                        if (!saved) actualRun.persistenceNotice.value = "Поход пока не сохранён. Проверьте свободное место и повторите попытку."
                    }
            }
        }
        fun guardedReward(deliver: () -> ProgressWriteResult): ProgressWriteResult {
            var result = ProgressWriteResult.FAILED
            repository.withProgressGeneration(progressGeneration) {
                result = deliver()
                result != ProgressWriteResult.FAILED
            }
            return result
        }
        fun prepareWorkshop() {
            if (actualRun.workshopPrepared.value || actualRun.preparingWorkshop.value) return
            actualRun.preparingWorkshop.value = true
            lifecycleScope.launch {
                // The stable run ID must exist on disk before an inventory item is
                // consumed. A retry after process death asks for the same snapshot.
                val before = actualRun.checkpoint().copy(progressGeneration = progressGeneration)
                val initialSaved = withContext(Dispatchers.IO) {
                    repository.withProgressGeneration(progressGeneration) { checkpointStore.writeNow(before) }
                }
                val preparation = if (initialSaved) withContext(Dispatchers.IO) {
                    var value: WorkshopRunPreparation? = null
                    repository.withProgressGeneration(progressGeneration) {
                        value = repository.beginWorkshopRun(actualRun.runId)
                        value != null
                    }
                    value
                } else null
                if (preparation != null) {
                    actualRun.applyWorkshop(preparation)
                    if (!persistCurrentRun()) {
                        actualRun.restore(before, fromProcess = false)
                        actualRun.persistenceNotice.value = "Не удалось сохранить подготовку похода. Освободи место и повтори попытку."
                    }
                } else {
                    actualRun.persistenceNotice.value = "Не удалось подготовить поход. Проверь свободное место и повтори попытку."
                }
                actualRun.preparingWorkshop.value = false
            }
        }
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFFE8AB68),
                    onPrimary = Color(0xFF191B2B),
                    secondary = Color(0xFFB0A0CD),
                    onSurface = Color(0xFFEAE4D8),
                    outline = Color(0xFF55536E),
                    surface = Color(0xFF1B2033),
                )
            ) {
                LaunchedEffect(actualRun.workshopPrepared.value) {
                    if (!actualRun.workshopPrepared.value) prepareWorkshop()
                }
                if (!actualRun.workshopPrepared.value) {
                    BackHandler { finish() }
                    Surface(Modifier.fillMaxSize(), color = RogNavyDeep) {
                        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("ГОТОВИМСЯ В ПУТЬ", color = RogGold, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            Spacer(Modifier.height(14.dp))
                            Text(if (actualRun.preparingWorkshop.value) "Проверяем снаряжение и дорожное зелье…"
                                else actualRun.persistenceNotice.value, color = RogInk, textAlign = TextAlign.Center)
                            Spacer(Modifier.height(14.dp))
                            Button(onClick = ::prepareWorkshop, enabled = !actualRun.preparingWorkshop.value) { Text("Повторить") }
                            TextButton(onClick = { finish() }) { Text("В убежище") }
                        }
                    }
                } else {
                PawHeroRogGame(
                    run = retainedRun.run,
                    boosts = actualRun.boosts,
                    mapLabel = actualRun.mapLabel,
                    onBack = { if (persistCurrentRun()) finish() else actualRun.persistenceNotice.value = "Не удалось сохранить поход. Освободите место и повторите выход." },
                    onCheckpoint = ::persistCurrentRun,
                    onAbandon = {
                        val abandoned = repository.withProgressGeneration(progressGeneration) {
                            // A durable tombstone is safer than delete(), whose failure
                            // can otherwise resurrect an explicitly abandoned run.
                            checkpointStore.writeNow(actualRun.checkpoint().copy(progressGeneration = progressGeneration, abandoned = true))
                        }
                        if (abandoned) {
                            checkpointWritesEnabled = false
                            finish()
                        } else actualRun.persistenceNotice.value = "Не удалось сохранить завершение похода. Повторите попытку."
                    },
                    onStageLoot = { rare, enemies, rewardId ->
                        val before = repository.state.value.rpgMeta
                        val result = guardedReward { repository.grantRogStageMaterials(actualRun.mapLabel, rare, rewardId = rewardId, enemyIds = enemies) }
                        RogLootDelivery(result, if (result == ProgressWriteResult.APPLIED)
                            rogMaterialDeltaSummary(before, repository.state.value.rpgMeta)
                        else "Добыча с ${enemies.size} монстр. сохранена в хранилище.")
                    },
                    onSeedDrop = { rare, rewardId -> guardedReward { repository.grantRogSeedDrop(actualRun.mapLabel, rare, rewardId = rewardId) } },
                    onRunCompleted = { heroLevel, rewardId -> guardedReward { repository.completeRogBoardRun(actualRun.mapLabel, heroLevel, rewardId = rewardId) } },
                )
                }
            }
        }
    }

    companion object {
        const val EXTRA_ACTIVITY_SCORE = "pawhero.activity_score"
        const val EXTRA_HYDRATION_SCORE = "pawhero.hydration_score"
        const val EXTRA_NUTRITION_SCORE = "pawhero.nutrition_score"
        const val EXTRA_ENERGY_SCORE = "pawhero.energy_score"
        const val EXTRA_MAP_LABEL = "pawhero.map_label"
        const val EXTRA_DRUID_BLESSING = "pawhero.druid_blessing"
        const val EXTRA_VILLAGE_ATTACK_BONUS = "pawhero.village_attack_bonus"
        const val EXTRA_VILLAGE_HP_BONUS = "pawhero.village_hp_bonus"
        const val EXTRA_VILLAGE_POTION = "pawhero.village_potion"
        const val EXTRA_DAMAGE_MULTIPLIER = "pawhero.damage_multiplier"
    }
}

private enum class RogPhase {
    START_SKILL,
    BOARD,
    COMBAT,
    VICTORY,
    LEVEL_UP,
    MANDATORY_UPGRADE,
    BONUS_OFFER,
    BONUS_ROLL,
    EXERCISE,
    BONUS_REWARD,
    PORTAL_OFFER,
    ELIXIR_CHOICE,
    SHOP,
    MYTHIC_REWARD,
    GAME_OVER,
    RUN_COMPLETE,
}

@Serializable
internal enum class CombatTurn { HERO, ENEMIES }

@Serializable
internal enum class EncounterRank(val title: String, val icon: String) {
    NORMAL("Обычная группа", "⚔️"),
    ELITE("Элитная группа", "🟣"),
    EPIC("Эпическая группа", "💜"),
    MINI_BOSS("Мини-босс", "🟠"),
    BOSS("Главный босс", "🔴"),
}

private enum class StageKind(val title: String, val icon: String) {
    START("Старт", "🐾"),
    NORMAL("Бой", "⚔️"),
    TRAINING("Тренировка", "🏋️"),
    CAMP("Лечение", "🔥"),
    TREASURE("Сундук", "🧰"),
    GOLD("Золото", "🪙"),
    PORTAL("Портал", "🌀"),
    ELIXIR("Эликсир", "🧪"),
    SHOP("Магазин", "🍀"),
    MAGIC_ORB("Предвидение", "🔮"),
}

private enum class SkillRarity(val title: String, val color: Color) {
    BASIC("Обычная", Color(0xFFB8C0CC)),
    RARE("Редкая", Color(0xFF55A7FF)),
    EPIC("Эпическая", Color(0xFFAF70FF)),
    MYTHIC("Мифическая", Color(0xFFFFB84D)),
}

private data class SkillDef(
    val number: Int,
    val id: String,
    val name: String,
    val description: String,
    val icon: String,
    val rarity: SkillRarity,
    val tags: Set<String> = emptySet(),
)

@Serializable
internal data class OwnedSkill(
    val id: String,
    val level: Int = 1,
)

@Serializable
internal data class DailyBoosts(
    val activityScore: Int,
    val hydrationScore: Int,
    val nutritionScore: Int,
    val energyScore: Int,
    val dodgeBonus: Float,
    val chainBonus: Float,
    val startingShieldPercent: Float,
    val maxHpBonus: Int,
    val attackBonus: Int,
    val ultimateGainBonus: Int,
    val counterBonus: Float,
    val damageMultiplier: Float = 1.0f,
    val damageReductionPercent: Int = 0,
    val critBonusPercent: Int = 0,
    val moveSpeedBonusPercent: Int = 0,
    val mageKit: Boolean = false,
) {
    companion object {
        fun fromScores(activity: Int, hydration: Int, nutrition: Int, energy: Int): DailyBoosts {
            val safeActivity = activity.coerceIn(0, 100)
            val safeHydration = hydration.coerceIn(0, 100)
            val safeNutrition = nutrition.coerceIn(0, 100)
            val safeEnergy = energy.coerceIn(0, 100)
            return DailyBoosts(
                activityScore = safeActivity,
                hydrationScore = safeHydration,
                nutritionScore = safeNutrition,
                energyScore = safeEnergy,
                // Strong pet-to-hero link: up to 2x the original v0.5.12 bonuses.
                dodgeBonus = safeActivity / 100f * 0.10f,
                chainBonus = safeActivity / 100f * 0.10f,
                startingShieldPercent = safeHydration / 100f * 0.16f,
                maxHpBonus = (safeNutrition / 6.25f).roundToInt(),
                attackBonus = (safeNutrition / 17f).roundToInt(),
                ultimateGainBonus = (safeEnergy / 10f).roundToInt(),
                counterBonus = safeEnergy / 100f * 0.10f,
            )
        }
    }
}

private fun DailyBoosts.withDruidBlessing(blessingId: String): DailyBoosts = when (blessingId) {
    "life" -> copy(maxHpBonus = maxHpBonus + 15)
    "power" -> copy(attackBonus = attackBonus + 3)
    "wind" -> copy(dodgeBonus = (dodgeBonus + 0.08f).coerceAtMost(0.45f))
    else -> this
}

internal fun DailyBoosts.withWorkshop(bonuses: WorkshopBonuses, kit: CombatKit): DailyBoosts = copy(
    attackBonus = attackBonus + bonuses.attackBonus,
    maxHpBonus = maxHpBonus + bonuses.maxHpBonus,
    damageReductionPercent = bonuses.damageReductionPercent.coerceIn(0, 60),
    dodgeBonus = (dodgeBonus + bonuses.dodgePercent / 100f).coerceAtMost(.45f),
    critBonusPercent = bonuses.critPercent.coerceIn(0, 40),
    ultimateGainBonus = (ultimateGainBonus + bonuses.ultimateGainBonus).coerceAtMost(100),
    moveSpeedBonusPercent = bonuses.moveSpeedPercent.coerceIn(0, 100),
    mageKit = kit == CombatKit.MAGE_CASTER,
)

private fun DailyBoosts.withDamageMultiplier(multiplier: Float): DailyBoosts =
    copy(damageMultiplier = multiplier.coerceIn(0.10f, 1.0f))

internal fun applyRogWorkshopDefense(rawDamage: Int, reductionPercent: Int): Int =
    (rawDamage.coerceAtLeast(0) * (1f - reductionPercent.coerceIn(0, 60) / 100f))
        .roundToInt().coerceAtLeast(if (rawDamage > 0) 1 else 0)

private data class RogLootDelivery(val result: ProgressWriteResult, val summary: String)

internal fun rogMaterialDeltaSummary(before: RpgMetaState, after: RpgMetaState): String {
    val gained = WorkshopRules.materials.mapNotNull { material ->
        val delta = WorkshopRules.count(after, material.id) - WorkshopRules.count(before, material.id)
        if (delta > 0) "${material.titleRu} +$delta" else null
    }
    return if (gained.isEmpty()) "Материалы уже на пределе хранилища."
    else "В хранилище: ${gained.joinToString(", ")}."
}

private fun rogWorkshopSummary(preparation: WorkshopRunPreparation?): String {
    if (preparation == null) return ""
    val heroClass = if (preparation.combatKit == CombatKit.MAGE_CASTER) "Маг" else "Воин"
    val gear = preparation.gearIds.mapNotNull { WorkshopRules.item(it)?.titleRu }
        .joinToString(" · ").ifBlank { "без снаряжения" }
    val potion = WorkshopRules.potion(preparation.potionId)?.titleRu ?: "без зелья"
    return "$heroClass · $gear\nЗелье: $potion"
}

@Serializable
internal data class EnemyState(
    val id: Int,
    val name: String,
    val icon: String,
    val rank: EncounterRank,
    @Serializable(with = RogSpriteKindCodec::class) val visualKind: RogSpriteKind,
    val hp: Int,
    val maxHp: Int,
    val damage: Int,
    val bleed: Int = 0,
    val poison: Int = 0,
    val burn: Int = 0,
    val frost: Int = 0,
    val stunnedTurns: Int = 0,
    val stunImmunityRounds: Int = 0,
    val staggeredTurns: Int = 0,
)

@Serializable
internal enum class CombatVisualActor { HERO, ENEMY, SYSTEM }

@Serializable
internal data class CombatVisualEvent(
    val actor: CombatVisualActor,
    val actorId: Int = 0,
    @Serializable(with = RogSpriteActionCodec::class) val action: RogSpriteAction,
    val amount: Int = 0,
    val label: String = "",
    val durationMs: Long = 360L,
)

@Serializable
internal data class CombatState(
    val heroHp: Int,
    val heroMaxHp: Int,
    val shield: Int,
    val ultimate: Int,
    val enemies: List<EnemyState>,
    val round: Int = 1,
    val turn: CombatTurn = CombatTurn.HERO,
    val heroAttackCount: Int = 0,
    val counterCount: Int = 0,
    val dodgeCount: Int = 0,
    val parryCount: Int = 0,
    val defenseReactionCount: Int = 0,
    val nextAttackBleed: Boolean = false,
    val nextAttackBurn: Boolean = false,
    val nextAttackAoe: Boolean = false,
    val nextCounterBonus: Boolean = false,
    val counterBuffRounds: Int = 0,
    val lowHpDodgeRounds: Int = 0,
    val belowHalfTriggered: Boolean = false,
    val belowThirtyTriggered: Boolean = false,
    val reactionEnergyGranted: Boolean = false,
    val ghostDanceTriggeredRound: Int = 0,
    val bleedExplosionRound: Int = 0,
    val cataclysmCooldown: Int = 0,
    val shieldWaveCooldown: Int = 0,
    val icePrisonCooldown: Int = 0,
    val running: Boolean = true,
    val serial: Int = 0,
    val visualEvents: List<CombatVisualEvent> = emptyList(),
    val log: List<String> = listOf("Бой начинается. Лис выбирает самую опасную цель."),
)

private const val BOARD_CELLS = 57
private const val FINAL_ROLL = 40
private const val BOARD_LAYOUT_VERSION = "v15"

/**
 * Точная траектория из пользовательского файла координат.
 * Координаты являются центрами ячеек и нормализованы относительно фона 941 × 1672.
 * Ячейка №1 и ячейка №28 — два фиксированных костра.
 */
private val boardRoutePoints: List<Pair<Float, Float>> = listOf(
    0.523911f to 0.851077f, // 1: x=493, y=1423
    0.453773f to 0.853469f, // 2: x=427, y=1427
    0.385760f to 0.843301f, // 3: x=363, y=1410
    0.330499f to 0.818780f, // 4: x=311, y=1369
    0.275239f to 0.793660f, // 5: x=259, y=1327
    0.241233f to 0.763158f, // 6: x=227, y=1276
    0.241233f to 0.731459f, // 7: x=227, y=1223
    0.241233f to 0.698565f, // 8: x=227, y=1168
    0.232731f to 0.667464f, // 9: x=219, y=1116
    0.232731f to 0.635766f, // 10: x=219, y=1063
    0.207226f to 0.604067f, // 11: x=195, y=1010
    0.198725f to 0.572368f, // 12: x=187, y=957
    0.147715f to 0.544258f, // 13: x=139, y=910
    0.100956f to 0.517344f, // 14: x=95, y=865
    0.057386f to 0.488038f, // 15: x=54, y=816
    0.057386f to 0.456340f, // 16: x=54, y=763
    0.069075f to 0.423445f, // 17: x=65, y=708
    0.092455f to 0.390550f, // 18: x=87, y=653
    0.113709f to 0.356459f, // 19: x=107, y=596
    0.131775f to 0.322967f, // 20: x=124, y=540
    0.139214f to 0.290072f, // 21: x=131, y=485
    0.147715f to 0.257177f, // 22: x=139, y=430
    0.160468f to 0.224282f, // 23: x=151, y=375
    0.194474f to 0.190789f, // 24: x=183, y=319
    0.228480f to 0.157895f, // 25: x=215, y=264
    0.285866f to 0.133971f, // 26: x=269, y=224
    0.353879f to 0.117823f, // 27: x=333, y=197
    0.422954f to 0.104665f, // 28: x=398, y=175
    0.492030f to 0.117823f, // 29: x=463, y=197
    0.561105f to 0.125000f, // 30: x=528, y=209
    0.631243f to 0.133971f, // 31: x=594, y=224
    0.702444f to 0.142943f, // 32: x=661, y=239
    0.758767f to 0.164474f, // 33: x=714, y=275
    0.817216f to 0.185407f, // 34: x=769, y=310
    0.859724f to 0.213517f, // 35: x=809, y=357
    0.891605f to 0.243421f, // 36: x=839, y=407
    0.893730f to 0.276316f, // 37: x=841, y=462
    0.903294f to 0.309809f, // 38: x=850, y=518
    0.869288f to 0.340311f, // 39: x=818, y=569
    0.859724f to 0.372608f, // 40: x=809, y=623
    0.893730f to 0.404306f, // 41: x=841, y=676
    0.903294f to 0.435407f, // 42: x=850, y=728
    0.914984f to 0.467105f, // 43: x=861, y=781
    0.925611f to 0.498804f, // 44: x=871, y=834
    0.891605f to 0.527512f, // 45: x=839, y=882
    0.851222f to 0.556220f, // 46: x=801, y=930
    0.803401f to 0.581340f, // 47: x=756, y=972
    0.750266f to 0.604067f, // 48: x=706, y=1010
    0.770457f to 0.632177f, // 49: x=725, y=1057
    0.782147f to 0.660287f, // 50: x=736, y=1104
    0.784272f to 0.690191f, // 51: x=738, y=1154
    0.767269f to 0.719498f, // 52: x=722, y=1203
    0.737513f to 0.749402f, // 53: x=694, y=1253
    0.682253f to 0.771531f, // 54: x=642, y=1290
    0.631243f to 0.794258f, // 55: x=594, y=1328
    0.613177f to 0.824163f, // 56: x=577, y=1378
    0.591923f to 0.853469f, // 57: x=557, y=1427
)

/**
 * Dead Lake / Graveyard: точные координаты пользователя.
 * Фон: 941 × 1672 px. Одна ячейка: 61 × 59 px.
 * В пользовательском файле x/y трактуются как координаты ЛЕВОГО ВЕРХНЕГО угла ячейки;
 * здесь они преобразованы в нормализованные координаты центра, потому что LoopBoard
 * позиционирует ячейку относительно её центра.
 * Всего 54 ячейки. №1 и №27 — фиксированные костры.
 * Для №7 в исходнике было y=1968 (за пределами фона); используется y=1068 как очевидная опечатка
 * между соседними y=1117 и y=1019.
 */
private val deadLakeBoardRoutePoints: List<Pair<Float, Float>> = listOf(
    0.561637f to 0.802333f, // 1: left=498, top=1312
    0.605207f to 0.780203f, // 2: left=539, top=1275
    0.647715f to 0.757476f, // 3: left=579, top=1237
    0.697662f to 0.738337f, // 4: left=626, top=1205
    0.738045f to 0.714414f, // 5: left=664, top=1165
    0.761424f to 0.685706f, // 6: left=686, top=1117
    0.763549f to 0.656400f, // 7: left=688, top=1068 (source y=1968 corrected to 1068)
    0.765675f to 0.627093f, // 8: left=690, top=1019
    0.765675f to 0.597787f, // 9: left=690, top=970
    0.802869f to 0.572667f, // 10: left=725, top=928
    0.830499f to 0.543959f, // 11: left=751, top=880
    0.843252f to 0.517045f, // 12: left=763, top=835
    0.848565f to 0.485347f, // 13: left=768, top=782
    0.854942f to 0.456041f, // 14: left=774, top=733
    0.851753f to 0.426734f, // 15: left=771, top=684
    0.839001f to 0.397428f, // 16: left=759, top=635
    0.809245f to 0.369318f, // 17: left=731, top=588
    0.772051f to 0.343600f, // 18: left=696, top=545
    0.748672f to 0.314294f, // 19: left=674, top=496
    0.713603f to 0.287978f, // 20: left=641, top=452
    0.728480f to 0.258672f, // 21: left=655, top=403
    0.744421f to 0.229366f, // 22: left=670, top=354
    0.740170f to 0.200060f, // 23: left=666, top=305
    0.696599f to 0.177931f, // 24: left=625, top=268
    0.648778f to 0.157596f, // 25: left=580, top=234
    0.588204f to 0.151017f, // 26: left=523, top=223
    0.526567f to 0.148624f, // 27: left=465, top=219
    0.464931f to 0.151017f, // 28: left=407, top=223
    0.404357f to 0.154007f, // 29: left=350, top=228
    0.352285f to 0.171950f, // 30: left=301, top=258
    0.299150f to 0.189892f, // 31: left=251, top=288
    0.248140f to 0.208433f, // 32: left=203, top=319
    0.210946f to 0.233553f, // 33: left=168, top=361
    0.205632f to 0.262859f, // 34: left=163, top=410
    0.199256f to 0.292165f, // 35: left=157, top=459
    0.195005f to 0.321471f, // 36: left=153, top=508
    0.191817f to 0.350778f, // 37: left=150, top=557
    0.178002f to 0.380084f, // 38: left=137, top=606
    0.156748f to 0.409390f, // 39: left=117, top=655
    0.151435f to 0.438696f, // 40: left=112, top=704
    0.136557f to 0.468002f, // 41: left=98, top=753
    0.126993f to 0.497309f, // 42: left=89, top=802
    0.131243f to 0.526615f, // 43: left=93, top=851
    0.176939f to 0.547548f, // 44: left=136, top=886
    0.216259f to 0.572667f, // 45: left=173, top=928
    0.267269f to 0.595993f, // 46: left=221, top=967
    0.299150f to 0.618122f, // 47: left=251, top=1004
    0.342721f to 0.639653f, // 48: left=292, top=1040
    0.352285f to 0.668361f, // 49: left=301, top=1088
    0.367163f to 0.697069f, // 50: left=315, top=1136
    0.400106f to 0.723983f, // 51: left=346, top=1181
    0.417109f to 0.753888f, // 52: left=362, top=1231
    0.453241f to 0.779605f, // 53: left=396, top=1274
    0.500000f to 0.800538f, // 54: left=440, top=1309
)

private fun isDeadLakeBoard(mapLabel: String): Boolean =
    mapLabel.contains("DEAD_LAKE", ignoreCase = true) ||
        mapLabel.contains("Dead Lake", ignoreCase = true) ||
        mapLabel.contains("dead lake", ignoreCase = true)

private fun boardRoutePointsForMap(mapLabel: String): List<Pair<Float, Float>> =
    if (isDeadLakeBoard(mapLabel)) deadLakeBoardRoutePoints else boardRoutePoints

private fun boardBackgroundDrawable(mapLabel: String): Int =
    if (isDeadLakeBoard(mapLabel)) R.drawable.ph_rog_board_dead_lake_graveyard else R.drawable.ph_rog_board_castle_background


private fun randomCount(range: IntRange): Int = Random.nextInt(range.first, range.last + 1)

private fun hasFourBattleCellsInSequence(cells: List<StageKind>): Boolean {
    if (cells.isEmpty()) return false
    var streak = 0
    repeat(cells.size + 3) { offset ->
        val kind = cells[offset % cells.size]
        if (kind == StageKind.NORMAL) {
            streak += 1
            if (streak >= 4) return true
        } else {
            streak = 0
        }
    }
    return false
}

private fun boardCellCountForMap(mapLabel: String): Int =
    if (isDeadLakeBoard(mapLabel)) deadLakeBoardRoutePoints.size else BOARD_CELLS

private fun fixedCampIndicesForMap(mapLabel: String): Set<Int> =
    if (isDeadLakeBoard(mapLabel)) setOf(0, 26) else setOf(0, 27)

private fun generateBoardLayout(mapLabel: String): List<StageKind> {
    val cellCount = boardCellCountForMap(mapLabel)
    // Dead Lake: №1 и №27. Первая карта: №1 и №28.
    val fixedCamps = fixedCampIndicesForMap(mapLabel)

    repeat(80) {
        val cells = MutableList(cellCount) { StageKind.NORMAL }
        fixedCamps.forEach { index -> if (index in cells.indices) cells[index] = StageKind.CAMP }

        val free = cells.indices
            .filterNot { it in fixedCamps }
            .shuffled()
            .toMutableList()

        fun place(kind: StageKind, count: Int) {
            repeat(count.coerceAtMost(free.size)) {
                cells[free.removeAt(0)] = kind
            }
        }

        // Обязательные количества сохраняем одинаковыми для обеих карт.
        place(StageKind.TRAINING, 8)
        place(StageKind.PORTAL, randomCount(2..4))
        place(StageKind.TREASURE, randomCount(2..4))
        place(StageKind.GOLD, randomCount(4..6))
        place(StageKind.ELIXIR, randomCount(2..4))
        place(StageKind.SHOP, randomCount(2..4))
        place(StageKind.MAGIC_ORB, randomCount(2..4))

        if (!hasFourBattleCellsInSequence(cells)) return cells
    }

    val fallback = MutableList(cellCount) { StageKind.NORMAL }
    fixedCamps.forEach { index -> if (index in fallback.indices) fallback[index] = StageKind.CAMP }
    val improvements = listOf(
        StageKind.TRAINING, StageKind.TRAINING, StageKind.GOLD,
        StageKind.TRAINING, StageKind.SHOP, StageKind.TRAINING,
        StageKind.PORTAL, StageKind.TRAINING, StageKind.ELIXIR,
        StageKind.TRAINING, StageKind.MAGIC_ORB, StageKind.TRAINING,
        StageKind.TREASURE, StageKind.TRAINING,
    )
    improvements.forEachIndexed { index, kind ->
        val position = (4 + index * 3) % cellCount
        if (fallback[position] == StageKind.NORMAL) fallback[position] = kind
    }
    return fallback
}

private fun encodeBoardLayout(layout: List<StageKind>): String =
    "$BOARD_LAYOUT_VERSION:" + layout.joinToString(separator = "|") { it.name }

private fun decodeBoardLayout(encoded: String, mapLabel: String): List<StageKind> {
    val cellCount = boardCellCountForMap(mapLabel)
    val fixedCamps = fixedCampIndicesForMap(mapLabel)
    if (!encoded.startsWith("$BOARD_LAYOUT_VERSION:")) return generateBoardLayout(mapLabel)
    val decoded = encoded
        .removePrefix("$BOARD_LAYOUT_VERSION:")
        .split("|")
        .mapNotNull { name -> runCatching { StageKind.valueOf(name) }.getOrNull() }
    val campsValid = fixedCamps.all { index -> decoded.getOrNull(index) == StageKind.CAMP }
    return if (decoded.size == cellCount && campsValid) decoded else generateBoardLayout(mapLabel)
}

private fun comboCapableStartingSkills(): List<SkillDef> {
    val synergyTags = skillCatalog
        .filter { it.rarity != SkillRarity.BASIC }
        .flatMap { it.tags }
        .toSet()
    return skillCatalog.filter { skill ->
        skill.rarity == SkillRarity.BASIC && skill.tags.any { it in synergyTags }
    }
}

private fun guaranteedEncounterForRoll(rollCount: Int): EncounterRank? = when (rollCount) {
    10 -> EncounterRank.ELITE
    20 -> EncounterRank.EPIC
    30 -> EncounterRank.MINI_BOSS
    40 -> EncounterRank.BOSS
    else -> null
}

private fun warningEncounterForRoll(rollCount: Int): EncounterRank? = when (rollCount) {
    8 -> EncounterRank.ELITE
    18 -> EncounterRank.EPIC
    28 -> EncounterRank.MINI_BOSS
    38 -> EncounterRank.BOSS
    else -> null
}

private fun nextSpecialEncounter(rollCount: Int): Pair<Int, EncounterRank>? = listOf(
    10 to EncounterRank.ELITE,
    20 to EncounterRank.EPIC,
    30 to EncounterRank.MINI_BOSS,
    40 to EncounterRank.BOSS,
).firstOrNull { it.first > rollCount }

private val skillCatalog = listOf(
    SkillDef(1, "keen_eye", "Острый взгляд", "Шанс критического удара увеличен на 8%.", "👁️", SkillRarity.BASIC, setOf("CRIT")),
    SkillDef(2, "crushing_crit", "Сокрушительный крит", "Критические удары наносят на 30% больше урона.", "💥", SkillRarity.BASIC, setOf("CRIT")),
    SkillDef(3, "chain_attack", "Цепная атака", "Есть 10% шанс сразу атаковать ещё раз с половиной урона.", "⛓️", SkillRarity.BASIC, setOf("ATTACK")),
    SkillDef(4, "answer_instinct", "Инстинкт ответа", "Шанс контратаки увеличен на 10%.", "↩️", SkillRarity.BASIC, setOf("COUNTER")),
    SkillDef(5, "fox_agility", "Лисья ловкость", "Шанс уклонения увеличен на 8%.", "🦊", SkillRarity.BASIC, setOf("DODGE")),
    SkillDef(6, "duelist_stance", "Стойка дуэлянта", "Шанс парирования увеличен на 6%.", "⚔️", SkillRarity.BASIC, setOf("PARRY")),
    SkillDef(7, "tempered_fur", "Закалённая шерсть", "Герой получает на 8% меньше урона.", "🛡️", SkillRarity.BASIC, setOf("DEFENSE")),
    SkillDef(9, "serrated_blade", "Зазубренный клинок", "Обычная атака с вероятностью 25% вызывает кровотечение.", "🩸", SkillRarity.BASIC, setOf("BLEED")),
    SkillDef(10, "poison_tip", "Ядовитое острие", "Каждая третья обычная атака отравляет врага.", "☠️", SkillRarity.BASIC, setOf("POISON")),
    SkillDef(11, "burning_edge", "Пылающая кромка", "Первая обычная атака в каждом раунде поджигает врага.", "🔥", SkillRarity.BASIC, setOf("BURN")),
    SkillDef(12, "cold_steel", "Холодная сталь", "Каждая третья обычная атака накладывает мороз.", "❄️", SkillRarity.BASIC, setOf("FROST")),
    SkillDef(23, "water_barrier", "Водный барьер", "В начале боя герой получает щит, равный 10% максимального здоровья.", "💧", SkillRarity.BASIC, setOf("SHIELD")),
    SkillDef(29, "charged_start", "Заряженный старт", "В начале боя шкала ульты заполнена на 25%.", "⚡", SkillRarity.BASIC, setOf("ULTIMATE")),
    SkillDef(33, "reserve_strength", "Запас сил", "Когда здоровье впервые падает ниже 50%, герой восстанавливает 8% здоровья.", "🍀", SkillRarity.BASIC, setOf("HEAL")),

    SkillDef(8, "weakness_hunter", "Охотник на слабости", "Каждый разный негативный эффект на враге увеличивает урон на 4%. Максимум — 16%.", "🎯", SkillRarity.RARE, setOf("DEBUFF")),
    SkillDef(13, "bloody_answer", "Кровавый ответ", "Контратака вызывает кровотечение.", "🩸", SkillRarity.RARE, setOf("COUNTER", "BLEED")),
    SkillDef(14, "burning_revenge", "Горящее возмездие", "Контратака поджигает врага.", "🔥", SkillRarity.RARE, setOf("COUNTER", "BURN")),
    SkillDef(15, "toxic_retribution", "Токсичная расплата", "Каждая вторая контратака отравляет врага.", "☠️", SkillRarity.RARE, setOf("COUNTER", "POISON")),
    SkillDef(16, "frost_retribution", "Морозная расплата", "Контратака наносит на 20% больше урона врагу под действием мороза.", "❄️", SkillRarity.RARE, setOf("COUNTER", "FROST")),
    SkillDef(17, "poison_trail", "Ядовитый след", "После уклонения враг получает яд. Срабатывает один раз за раунд.", "🌫️", SkillRarity.RARE, setOf("DODGE", "POISON")),
    SkillDef(18, "cutting_maneuver", "Режущий манёвр", "После уклонения следующая атака вызывает кровотечение.", "🗡️", SkillRarity.RARE, setOf("DODGE", "BLEED")),
    SkillDef(19, "frost_step", "Морозный шаг", "Каждое второе уклонение накладывает два уровня мороза.", "🧊", SkillRarity.RARE, setOf("DODGE", "FROST")),
    SkillDef(20, "fire_trail", "Огненный след", "После уклонения следующая атака или контратака поджигает врага.", "🔥", SkillRarity.RARE, setOf("DODGE", "BURN")),
    SkillDef(21, "frost_parry", "Морозное парирование", "Парирование накладывает два уровня мороза. На сильного врага — один уровень.", "❄️", SkillRarity.RARE, setOf("PARRY", "FROST")),
    SkillDef(22, "burning_parry", "Пылающее парирование", "Парирование поджигает врага и усиливает следующую контратаку.", "🔥", SkillRarity.RARE, setOf("PARRY", "BURN")),
    SkillDef(24, "flowing_defense", "Текучая защита", "После уклонения герой получает щит, равный 4% максимального здоровья.", "💦", SkillRarity.RARE, setOf("DODGE", "SHIELD")),
    SkillDef(25, "mirror_barrier", "Зеркальный барьер", "Если щит полностью блокирует удар, есть 35% шанс контратаковать.", "🪞", SkillRarity.RARE, setOf("SHIELD", "COUNTER")),
    SkillDef(26, "guarded_fury", "Защищённая ярость", "Пока у героя есть щит, шанс контратаки увеличен на 8%.", "🛡️", SkillRarity.RARE, setOf("SHIELD", "COUNTER")),
    SkillDef(27, "fragile_maneuver", "Хрупкий манёвр", "Пока действует щит, шанс уклонения увеличен на 7%, но щит разрушается быстрее.", "🪶", SkillRarity.RARE, setOf("SHIELD", "DODGE")),
    SkillDef(30, "reaction_energy", "Энергия реакции", "Первая защитная реакция во время хода врагов восстанавливает 6% ульты.", "⚡", SkillRarity.RARE, setOf("ULTIMATE")),
    SkillDef(31, "focused_answer", "Сосредоточенный ответ", "После ульты шанс контратаки увеличен на 15% на два раунда.", "🔁", SkillRarity.RARE, setOf("ULTIMATE", "COUNTER")),
    SkillDef(35, "excess_armor", "Доспех излишка", "Лишнее лечение превращается в щит. Размер щита — не более 12% здоровья.", "💚", SkillRarity.RARE, setOf("HEAL", "SHIELD")),
    SkillDef(55, "stunning_lunge", "Оглушающий выпад", "Каждая пятая обычная атака оглушает основного врага.", "💫", SkillRarity.RARE, setOf("STUN")),

    SkillDef(28, "ice_shell", "Ледяной панцирь", "Когда враг бьёт по щиту, он получает мороз. Срабатывает один раз за раунд.", "🧊", SkillRarity.EPIC, setOf("SHIELD", "FROST")),
    SkillDef(32, "overload", "Перегрузка", "Ульта наносит на 25% больше урона врагу с двумя или более негативными эффектами.", "⚡", SkillRarity.EPIC, setOf("ULTIMATE", "DEBUFF")),
    SkillDef(34, "blood_thirst", "Жажда крови", "При пяти уровнях кровотечения герой восстанавливает 3% здоровья, а кровотечение снижается до двух уровней.", "🩸", SkillRarity.EPIC, setOf("BLEED", "HEAL")),
    SkillDef(36, "last_reserve", "Последний резерв", "Когда здоровье впервые падает ниже 30%, герой получает щит 18% и дополнительно 10% уклонения.", "🛡️", SkillRarity.EPIC, setOf("LOW_HP", "SHIELD")),
    SkillDef(37, "infected_wound", "Заражённая рана", "Пять уровней кровотечения дополнительно накладывают яд.", "🦠", SkillRarity.EPIC, setOf("BLEED", "POISON")),
    SkillDef(38, "thermal_strike", "Термический удар", "Если на враге одновременно есть огонь и мороз, следующая прямая атака наносит на 30% больше урона.", "🌡️", SkillRarity.EPIC, setOf("BURN", "FROST")),
    SkillDef(39, "ailment_chain", "Цепь недугов", "Когда враг получает новый вид негативного эффекта, остальные эффекты сразу наносят часть своего урона.", "🔗", SkillRarity.EPIC, setOf("DEBUFF")),
    SkillDef(41, "wide_swing", "Широкий взмах", "Обычная атака с вероятностью 20% наносит остальным врагам 45% урона.", "🌀", SkillRarity.EPIC, setOf("AOE")),
    SkillDef(42, "chain_counter", "Цепной ответ", "Первая контратака во время хода врагов также бьёт второго врага с силой 60%.", "↪️", SkillRarity.EPIC, setOf("COUNTER", "AOE")),
    SkillDef(43, "shadow_sweep", "Теневой размах", "После уклонения следующая атака наносит дополнительным врагам 55% урона.", "🌑", SkillRarity.EPIC, setOf("DODGE", "AOE")),
    SkillDef(44, "poison_cloud", "Ядовитое облако", "Первый яд в каждом раунде также накладывает один уровень яда на остальных врагов.", "☁️", SkillRarity.EPIC, setOf("POISON", "AOE")),
    SkillDef(45, "frost_ring", "Морозное кольцо", "После парирования все враги получают один уровень мороза.", "⭕", SkillRarity.EPIC, setOf("PARRY", "FROST", "AOE")),
    SkillDef(46, "fire_wave", "Огненная волна", "Каждая третья атака наносит всем врагам 50% урона и поджигает их.", "🌊", SkillRarity.EPIC, setOf("BURN", "AOE")),
    SkillDef(47, "blood_explosion", "Кровавый взрыв", "Пять уровней кровотечения наносят урон всей группе и распространяют кровотечение.", "💣", SkillRarity.EPIC, setOf("BLEED", "AOE")),
    SkillDef(48, "formation_fall", "Падение строя", "После убийства врага герой получает щит 5% и атакует самого слабого противника.", "🏹", SkillRarity.EPIC, setOf("KILL", "SHIELD")),
    SkillDef(56, "disrupting_answer", "Сбивающий ответ", "Каждая третья контратака оглушает врага.", "💫", SkillRarity.EPIC, setOf("COUNTER", "STUN")),
    SkillDef(57, "ice_shatter", "Ледяной раскол", "Когда мороз впервые достигает четырёх уровней, враг оглушается или ошеломляется.", "🧊", SkillRarity.EPIC, setOf("FROST", "STUN")),
    SkillDef(58, "crushing_parry", "Сокрушительное парирование", "Каждое второе парирование оглушает атакующего врага.", "🔨", SkillRarity.EPIC, setOf("PARRY", "STUN")),
    SkillDef(59, "shockwave", "Волна ошеломления", "Когда щит разрушается, все враги получают урон, а один из них оглушается.", "🌊", SkillRarity.EPIC, setOf("SHIELD", "AOE", "STUN")),

    SkillDef(40, "berserk", "Берсерк", "Чем меньше здоровья остаётся у героя, тем больше он наносит урона. Максимальный бонус — 35%.", "😡", SkillRarity.MYTHIC, setOf("LOW_HP")),
    SkillDef(49, "pandemic", "Пандемия", "После смерти врага половина его негативных эффектов переходит на другого врага.", "🦠", SkillRarity.MYTHIC, setOf("DEBUFF", "KILL")),
    SkillDef(50, "ghost_dance", "Призрачный танец", "Первое уклонение в каждом раунде наносит всем врагам урон, равный 40% силы атаки.", "👻", SkillRarity.MYTHIC, setOf("DODGE", "AOE")),
    SkillDef(51, "steel_storm", "Стальная буря", "После парирования герой контратакует всех врагов.", "🌪️", SkillRarity.MYTHIC, setOf("PARRY", "COUNTER", "AOE")),
    SkillDef(52, "crimson_moon", "Багровая луна", "Пять уровней кровотечения наносят периодический урон всем раненым врагам и лечат героя.", "🌕", SkillRarity.MYTHIC, setOf("BLEED", "HEAL", "AOE")),
    SkillDef(53, "ailment_cataclysm", "Катаклизм недугов", "Четыре разных негативных эффекта вызывают мощный взрыв по всем врагам.", "☄️", SkillRarity.MYTHIC, setOf("DEBUFF", "AOE")),
    SkillDef(54, "last_assault", "Последний натиск", "При здоровье ниже 30% каждая третья обычная атака поражает всех врагов.", "⚔️", SkillRarity.MYTHIC, setOf("LOW_HP", "AOE")),
    SkillDef(60, "time_stopped", "Время остановилось", "После трёх защитных реакций вся группа врагов получает эффект контроля.", "⏳", SkillRarity.MYTHIC, setOf("STUN", "REACTION")),
    SkillDef(61, "ice_prison", "Ледяная тюрьма", "Когда у двух врагов накоплено по четыре уровня мороза, вся группа получает эффект контроля.", "🧊", SkillRarity.MYTHIC, setOf("FROST", "AOE", "STUN")),
).sortedBy { it.number }

/**
 * A run is a single retained unit: board, build, encounter, choices and reward flags.
 * Rotation retains the live object. Process recreation restores a single bounded
 * checkpoint containing build, board and already-resolved combat together. Shared
 * village rewards use stable durable receipts and cannot be replayed on recovery.
 */
private class RogRunViewModel(boosts: DailyBoosts, mapLabel: String, checkpoint: RogRunCheckpoint?) : ViewModel() {
    val run = checkpoint?.takeIf(::validRogCatalogCheckpoint)?.let { saved ->
        RogRunState(saved.boosts, saved.mapLabel).also {
            it.nextRunBoosts = boosts
            it.restore(saved, fromProcess = true)
        }
    } ?: RogRunState(boosts, mapLabel)
}

private class RogRunState(initialBoosts: DailyBoosts, val mapLabel: String) {
    var boosts by mutableStateOf(initialBoosts)
    var nextRunBoosts: DailyBoosts = initialBoosts
    val workshopPrepared = mutableStateOf(false)
    val preparingWorkshop = mutableStateOf(false)
    var workshopPreparation by mutableStateOf<WorkshopRunPreparation?>(null)
    val phase = mutableStateOf(RogPhase.START_SKILL)
    val currentCell = mutableIntStateOf(0)
    val isBoardMoving = mutableStateOf(false)
    val isTurnLocked = mutableStateOf(false)
    val moveStepsRemaining = mutableIntStateOf(0)
    val rollCount = mutableIntStateOf(0)
    val level = mutableIntStateOf(1)
    val xp = mutableIntStateOf(0)
    val maxHp = mutableIntStateOf(100 + boosts.maxHpBonus)
    val hp = mutableIntStateOf(100 + boosts.maxHpBonus)
    val lastRoll = mutableIntStateOf(0)
    val lastDieOne = mutableIntStateOf(0)
    val lastDieTwo = mutableIntStateOf(0)
    val message = mutableStateOf("Выберите основной обычный навык для начала экспедиции.")
    val gold = mutableIntStateOf(0)
    val consecutiveBattles = mutableIntStateOf(0)
    val foresightBattles = mutableIntStateOf(0)
    val deferredEncounterRankName = mutableStateOf<String?>(null)
    val deferredEncounterCell = mutableIntStateOf(-1)
    val completeAfterLevelUp = mutableStateOf(false)
    val boardLayoutCode = mutableStateOf(encodeBoardLayout(generateBoardLayout(mapLabel)))
    val exercise = mutableStateOf(RogExercise.SQUATS)
    val lastExerciseName = mutableStateOf<String?>(null)
    val reps = mutableIntStateOf(0)
    val targetReps = mutableIntStateOf(1)
    val secondsLeft = mutableIntStateOf(90)
    val timerRunning = mutableStateOf(false)
    val bonusDieRoll = mutableIntStateOf(0)
    val rewardRarity = mutableStateOf(SkillRarity.BASIC)
    val pendingRewardSkillId = mutableStateOf<String?>(null)
    val ownedSkills = mutableStateOf(listOf<OwnedSkill>())
    val levelChoices = mutableStateOf(listOf<SkillDef>())
    val startChoices = mutableStateOf(comboCapableStartingSkills().shuffled().take(3))
    val mythicChoices = mutableStateOf(listOf<SkillDef>())
    val shopChoices = mutableStateOf(listOf<SkillDef>())
    val showSkillBook = mutableStateOf(false)
    val villageRewardGranted = mutableStateOf(false)
    val combatState = mutableStateOf<CombatState?>(null)
    val activeCombatEvent = mutableStateOf<CombatVisualEvent?>(null)
    val activeCombatEventToken = mutableIntStateOf(0)
    val activeCombatEventElapsedMs = mutableLongStateOf(0L)
    val combatPaused = mutableStateOf(false)
    val currentEncounterRank = mutableStateOf(EncounterRank.NORMAL)
    val defeatedEnemyNames = mutableStateOf("")
    val victoryXp = mutableIntStateOf(0)
    val victoryHeal = mutableIntStateOf(0)
    val victoryGold = mutableIntStateOf(0)
    // Keep the rolled outcome while its visual timeline is interrupted by rotation
    // or onStop. Resuming does not roll a different attack or apply damage twice.
    var pendingResolvedTurn: CombatState? = null
    var pendingEventIndex: Int = 0
    var pendingEventStarted: Boolean = false
    var runId: String = UUID.randomUUID().toString()
    var fallenRecorded: Boolean = false
    val activeSeconds = mutableIntStateOf(0)
    var encounterIndex: Int = 0
    var victorySeedDropped: Boolean? = null
    val persistenceNotice = mutableStateOf("")
    val completionRetry = mutableIntStateOf(0)

    fun checkpoint(includeElapsed: Boolean = true): RogRunCheckpoint = RogRunCheckpoint(
        mapLabel = mapLabel, boosts = boosts,
        phase = phase.value.name,
        currentCell = currentCell.value,
        isBoardMoving = isBoardMoving.value,
        isTurnLocked = isTurnLocked.value,
        moveStepsRemaining = moveStepsRemaining.value,
        rollCount = rollCount.value,
        level = level.value,
        xp = xp.value,
        maxHp = maxHp.value,
        hp = hp.value,
        lastRoll = lastRoll.value,
        lastDieOne = lastDieOne.value,
        lastDieTwo = lastDieTwo.value,
        message = message.value,
        gold = gold.value,
        consecutiveBattles = consecutiveBattles.value,
        foresightBattles = foresightBattles.value,
        deferredEncounterRankName = deferredEncounterRankName.value,
        deferredEncounterCell = deferredEncounterCell.value,
        completeAfterLevelUp = completeAfterLevelUp.value,
        boardLayoutCode = boardLayoutCode.value,
        exercise = exercise.value.name,
        lastExerciseName = lastExerciseName.value,
        reps = reps.value,
        targetReps = targetReps.value,
        secondsLeft = secondsLeft.value,
        timerRunning = timerRunning.value,
        bonusDieRoll = bonusDieRoll.value,
        rewardRarity = rewardRarity.value.name,
        pendingRewardSkillId = pendingRewardSkillId.value,
        ownedSkills = ownedSkills.value,
        levelChoices = levelChoices.value.map { it.id },
        startChoices = startChoices.value.map { it.id },
        mythicChoices = mythicChoices.value.map { it.id },
        shopChoices = shopChoices.value.map { it.id },
        showSkillBook = showSkillBook.value,
        villageRewardGranted = villageRewardGranted.value,
        combatState = combatState.value,
        activeCombatEvent = activeCombatEvent.value,
        activeCombatEventToken = activeCombatEventToken.value,
        activeCombatEventElapsedMs = if (includeElapsed) activeCombatEventElapsedMs.longValue else 0L,
        combatPaused = combatPaused.value,
        currentEncounterRank = currentEncounterRank.value,
        defeatedEnemyNames = defeatedEnemyNames.value,
        victoryXp = victoryXp.value,
        victoryHeal = victoryHeal.value,
        victoryGold = victoryGold.value,
        pendingResolvedTurn = pendingResolvedTurn,
        pendingEventIndex = pendingEventIndex,
        pendingEventStarted = pendingEventStarted,
        runId = runId,
        fallenRecorded = fallenRecorded,
        activeSeconds = if (includeElapsed) activeSeconds.intValue else 0,
        encounterIndex = encounterIndex,
        victorySeedDropped = victorySeedDropped,
        workshopPrepared = workshopPrepared.value,
        workshopPreparation = workshopPreparation,
    )

    fun applyWorkshop(preparation: WorkshopRunPreparation) {
        require(preparation.runId == runId && WorkshopRules.validPreparation(preparation))
        check(!workshopPrepared.value)
        boosts = boosts.withWorkshop(preparation.bonuses, preparation.combatKit)
        maxHp.intValue = 100 + boosts.maxHpBonus
        hp.intValue = maxHp.intValue
        workshopPreparation = preparation
        workshopPrepared.value = true
    }

    fun restore(saved: RogRunCheckpoint, fromProcess: Boolean) {
        require(validRogCatalogCheckpoint(saved))
        boosts = saved.boosts
        workshopPrepared.value = saved.workshopPrepared
        workshopPreparation = saved.workshopPreparation
        phase.value = RogPhase.valueOf(saved.phase)
        currentCell.value = saved.currentCell
        isBoardMoving.value = saved.isBoardMoving
        isTurnLocked.value = saved.isTurnLocked
        moveStepsRemaining.value = saved.moveStepsRemaining
        rollCount.value = saved.rollCount
        level.value = saved.level
        xp.value = saved.xp
        maxHp.value = saved.maxHp
        hp.value = saved.hp
        lastRoll.value = saved.lastRoll
        lastDieOne.value = saved.lastDieOne
        lastDieTwo.value = saved.lastDieTwo
        message.value = saved.message
        gold.value = saved.gold
        consecutiveBattles.value = saved.consecutiveBattles
        foresightBattles.value = saved.foresightBattles
        deferredEncounterRankName.value = saved.deferredEncounterRankName
        deferredEncounterCell.value = saved.deferredEncounterCell
        completeAfterLevelUp.value = saved.completeAfterLevelUp
        boardLayoutCode.value = saved.boardLayoutCode
        exercise.value = RogExercise.valueOf(saved.exercise)
        lastExerciseName.value = saved.lastExerciseName
        reps.value = saved.reps
        targetReps.value = saved.targetReps
        secondsLeft.value = saved.secondsLeft
        timerRunning.value = if (fromProcess) false else saved.timerRunning
        bonusDieRoll.value = saved.bonusDieRoll
        rewardRarity.value = SkillRarity.valueOf(saved.rewardRarity)
        pendingRewardSkillId.value = saved.pendingRewardSkillId
        ownedSkills.value = saved.ownedSkills
        levelChoices.value = saved.levelChoices.map { id -> skillCatalog.first { it.id == id } }
        startChoices.value = saved.startChoices.map { id -> skillCatalog.first { it.id == id } }
        mythicChoices.value = saved.mythicChoices.map { id -> skillCatalog.first { it.id == id } }
        shopChoices.value = saved.shopChoices.map { id -> skillCatalog.first { it.id == id } }
        showSkillBook.value = saved.showSkillBook
        villageRewardGranted.value = saved.villageRewardGranted
        combatState.value = saved.combatState
        activeCombatEvent.value = saved.activeCombatEvent
        activeCombatEventToken.value = saved.activeCombatEventToken
        activeCombatEventElapsedMs.value = saved.activeCombatEventElapsedMs
        combatPaused.value = fromProcess || saved.combatPaused
        currentEncounterRank.value = saved.currentEncounterRank
        defeatedEnemyNames.value = saved.defeatedEnemyNames
        victoryXp.value = saved.victoryXp
        victoryHeal.value = saved.victoryHeal
        victoryGold.value = saved.victoryGold
        pendingResolvedTurn = saved.pendingResolvedTurn
        pendingEventIndex = saved.pendingEventIndex
        pendingEventStarted = saved.pendingEventStarted
        runId = saved.runId
        fallenRecorded = saved.fallenRecorded
        activeSeconds.value = saved.activeSeconds
        encounterIndex = saved.encounterIndex
        victorySeedDropped = saved.victorySeedDropped
        if (fromProcess && saved.phase == RogPhase.EXERCISE.name) persistenceNotice.value = "Тренировка восстановлена на паузе. Продолжите, когда будете готовы."
    }
}

internal fun validRogCatalogCheckpoint(saved: RogRunCheckpoint): Boolean {
    if (!saved.structurallyValid()) return false
    if (RogPhase.entries.none { it.name == saved.phase } || RogExercise.entries.none { it.name == saved.exercise } ||
        SkillRarity.entries.none { it.name == saved.rewardRarity } ||
        (saved.lastExerciseName != null && RogExercise.entries.none { it.name == saved.lastExerciseName }) ||
        (saved.deferredEncounterRankName != null && EncounterRank.entries.none { it.name == saved.deferredEncounterRankName })) return false
    val ids = skillCatalog.map { it.id }.toSet()
    if ((saved.ownedSkills.map { it.id } + saved.levelChoices + saved.startChoices + saved.mythicChoices + saved.shopChoices + listOfNotNull(saved.pendingRewardSkillId)).any { it !in ids }) return false
    val encoded = saved.boardLayoutCode
    if (!encoded.startsWith("$BOARD_LAYOUT_VERSION:")) return false
    val cells = encoded.removePrefix("$BOARD_LAYOUT_VERSION:").split("|")
    if (cells.size != boardCellCountForMap(saved.mapLabel) || cells.any { value -> StageKind.entries.none { it.name == value } } ||
        fixedCampIndicesForMap(saved.mapLabel).any { cells.getOrNull(it) != StageKind.CAMP.name } || saved.currentCell !in cells.indices) return false
    if (saved.phase == RogPhase.COMBAT.name && saved.combatState == null) return false
    if (saved.phase == RogPhase.BONUS_REWARD.name && saved.pendingRewardSkillId == null) return false
    if (saved.phase == RogPhase.START_SKILL.name && saved.startChoices.isEmpty()) return false
    if (saved.phase in setOf(RogPhase.LEVEL_UP.name, RogPhase.MANDATORY_UPGRADE.name) && saved.levelChoices.isEmpty()) return false
    if (saved.phase == RogPhase.MYTHIC_REWARD.name && saved.mythicChoices.isEmpty()) return false
    return true
}


@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun PawHeroRogGame(
    run: RogRunState,
    boosts: DailyBoosts,
    mapLabel: String,
    onBack: () -> Unit,
    onCheckpoint: () -> Boolean,
    onAbandon: () -> Unit,
    onStageLoot: (Boolean, List<String>, String) -> RogLootDelivery,
    onSeedDrop: (Boolean, String) -> ProgressWriteResult,
    onRunCompleted: (Int, String) -> ProgressWriteResult,
) {
    val context = LocalContext.current
    val legacyStore = remember(context) { SurvivorLegacyStore(context.applicationContext) }
    val repository = remember(context) { PhoneRepository.get(context.applicationContext) }
    val runGeneration = remember(run) { repository.progressGeneration }
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    val isForeground = lifecycleState.isAtLeast(Lifecycle.State.STARTED)
    val combatForeground = lifecycleState.isAtLeast(Lifecycle.State.RESUMED)
    var combatPaused by run.combatPaused
    val activeCombatEventElapsedMs by run.activeCombatEventElapsedMs
    var phase by run.phase
    var currentCell by run.currentCell
    var isBoardMoving by run.isBoardMoving
    var isTurnLocked by run.isTurnLocked
    var moveStepsRemaining by run.moveStepsRemaining
    var rollCount by run.rollCount
    var level by run.level
    var xp by run.xp
    var maxHp by run.maxHp
    var hp by run.hp
    var lastRoll by run.lastRoll
    var lastDieOne by run.lastDieOne
    var lastDieTwo by run.lastDieTwo
    var message by run.message
    var gold by run.gold
    var consecutiveBattles by run.consecutiveBattles
    var foresightBattles by run.foresightBattles
    var deferredEncounterRankName by run.deferredEncounterRankName
    var deferredEncounterCell by run.deferredEncounterCell
    var completeAfterLevelUp by run.completeAfterLevelUp
    var boardLayoutCode by run.boardLayoutCode
    val boardLayout = remember(boardLayoutCode, mapLabel) { decodeBoardLayout(boardLayoutCode, mapLabel) }

    LaunchedEffect(mapLabel, boardLayout.size) {
        if (currentCell !in boardLayout.indices) currentCell = 0
    }

    var exercise by run.exercise
    var lastExerciseName by run.lastExerciseName
    var reps by run.reps
    var targetReps by run.targetReps
    var secondsLeft by run.secondsLeft
    var timerRunning by run.timerRunning
    var bonusDieRoll by run.bonusDieRoll
    var rewardRarity by run.rewardRarity
    var pendingRewardSkillId by run.pendingRewardSkillId
    var ownedSkills by run.ownedSkills
    var levelChoices by run.levelChoices
    var startChoices by run.startChoices
    var mythicChoices by run.mythicChoices
    var shopChoices by run.shopChoices
    var showSkillBook by run.showSkillBook
    var villageRewardGranted by run.villageRewardGranted

    var combatState by run.combatState
    var activeCombatEvent by run.activeCombatEvent
    var activeCombatEventToken by run.activeCombatEventToken
    var currentEncounterRank by run.currentEncounterRank
    var defeatedEnemyNames by run.defeatedEnemyNames
    var victoryXp by run.victoryXp
    var victoryHeal by run.victoryHeal
    var victoryGold by run.victoryGold

    LaunchedEffect(isForeground) {
        if (!isForeground) return@LaunchedEffect
        while (true) {
            delay(1_000L)
            if (phase != RogPhase.GAME_OVER && phase != RogPhase.RUN_COMPLETE &&
                !(phase == RogPhase.COMBAT && combatPaused)) {
                run.activeSeconds.intValue += 1
            }
        }
    }

    fun recordFallenHero() {
        if (run.fallenRecorded) return
        // Rog combat is turn based. Preserve actual level, HP and baseline attack;
        // map the strongest corresponding skill family to the survivor's 3 paths.
        // This is a cross-mode conversion, not an exact copy of situational procs.
        fun pathLevel(vararg ids: String): Int = ownedSkills
            .filter { it.id in ids }.maxOfOrNull { it.level }?.coerceIn(1, 5) ?: 1
        val name = PhoneRepository.get(context).state.value.appearance.name.ifBlank { "Лис" }
        val fallen = FallenHeroSnapshot(
            id = run.runId,
            name = name,
            level = level,
            maxHp = maxHp.toFloat(),
            damage = ((8 + level * 2 + boosts.attackBonus) * boosts.damageMultiplier).coerceAtLeast(1f),
            moveSpeed = 170f * (1f + boosts.dodgeBonus),
            bladeLevel = pathLevel("serrated_blade", "chain_attack", "wide_swing", "steel_storm"),
            fireballLevel = pathLevel("burning_edge", "fire_wave", "burning_revenge", "fire_trail"),
            riftLevel = pathLevel("charged_start", "reaction_energy", "overload", "focused_answer"),
            survivedSeconds = run.activeSeconds.intValue,
        )
        val saved = repository.withProgressGeneration(runGeneration) { legacyStore.save(fallen) }
        run.fallenRecorded = saved
        if (!saved) run.persistenceNotice.value = "Не удалось сохранить прежнего героя. Повторите попытку перед началом нового похода."
    }

    fun xpToNextLevel(): Int = 20 + level * 10
    fun ownedLevel(id: String): Int = ownedSkills.firstOrNull { it.id == id }?.level ?: 0

    fun grantSkill(selectedSkill: SkillDef) {
        val current = ownedSkills.firstOrNull { it.id == selectedSkill.id }
        ownedSkills = if (current == null) {
            ownedSkills + OwnedSkill(selectedSkill.id, 1)
        } else {
            ownedSkills.map { if (it.id == selectedSkill.id) it.copy(level = (it.level + 1).coerceAtMost(5)) else it }
        }
    }

    fun createLevelChoices(): List<SkillDef> {
        val weightedRarity = when (Random.nextInt(100)) {
            in 0..49 -> SkillRarity.BASIC
            in 50..79 -> SkillRarity.RARE
            in 80..94 -> SkillRarity.EPIC
            else -> SkillRarity.MYTHIC
        }
        val preferred = skillCatalog.filter { it.rarity == weightedRarity }.shuffled().take(2)
        val alternative = skillCatalog.filterNot { it.id in preferred.map(SkillDef::id) }.random()
        return (preferred + alternative).distinctBy { it.id }.take(3)
    }

    fun createMandatoryUpgradeChoices(): List<SkillDef> {
        val available = skillCatalog.filter { skill ->
            skill.rarity != SkillRarity.MYTHIC && ownedLevel(skill.id) < 5
        }
        val source = if (available.isNotEmpty()) available else comboCapableStartingSkills()
        return source.shuffled().take(3)
    }

    fun prepareBonusChallenge() {
        val available = RogExercise.entries.filter { candidate ->
            candidate != RogExercise.CRUNCHES && candidate.name != lastExerciseName
        }
        exercise = available.random()
        lastExerciseName = exercise.name
        bonusDieRoll = Random.nextInt(1, 7)
        targetReps = if (exercise == RogExercise.PLANK) plankSecondsForDie(bonusDieRoll) else bonusDieRoll
        rewardRarity = rarityForDie(bonusDieRoll)
        pendingRewardSkillId = skillCatalog.filter { it.rarity == rewardRarity }.random().id
        reps = 0
        secondsLeft = if (exercise == RogExercise.PLANK) targetReps else 90
        timerRunning = false
    }

    fun startCombat(cell: Int, rank: EncounterRank) {
        run.encounterIndex += 1
        run.victorySeedDropped = null
        run.pendingResolvedTurn = null
        run.pendingEventIndex = 0
        combatPaused = false
        run.pendingEventStarted = false
        run.activeCombatEventElapsedMs.longValue = 0L
        activeCombatEvent = null
        currentEncounterRank = rank
        val enemies = enemyGroupFor(cell, rank, level, rollCount, mapLabel)
        val startShield = (
            maxHp * boosts.startingShieldPercent +
                if (ownedLevel("water_barrier") > 0) maxHp * (0.10f + 0.02f * (ownedLevel("water_barrier") - 1)) else 0f
            ).roundToInt()
        val startUltimate = if (ownedLevel("charged_start") > 0) 25 else 0
        combatState = CombatState(
            heroHp = hp,
            heroMaxHp = maxHp,
            shield = startShield,
            ultimate = startUltimate,
            enemies = enemies,
            log = buildList {
                if (boosts.damageMultiplier < 1f) add("☠ Проклятие активно: весь урон героя снижен на 10%.")
                addAll(listOf(
                "${rank.icon} Встреча: ${enemies.joinToString { it.name }}.",
                "Стартовый щит: $startShield • ульта: $startUltimate%.",
                ))
            },
        )
        phase = RogPhase.COMBAT
    }

    fun prepareMandatoryUpgrade(cell: Int, rank: EncounterRank) {
        deferredEncounterCell = cell
        deferredEncounterRankName = rank.name
        levelChoices = createMandatoryUpgradeChoices()
        message = "После трёх боёв подряд сначала выберите улучшение."
        phase = RogPhase.MANDATORY_UPGRADE
    }

    fun resolveLanding(cell: Int, forcedRank: EncounterRank?) {
        val kind = boardLayout[cell]
        val requestedBattle = forcedRank ?: if (kind == StageKind.NORMAL) EncounterRank.NORMAL else null

        if (requestedBattle != null && consecutiveBattles >= 3) {
            prepareMandatoryUpgrade(cell, requestedBattle)
            return
        }

        if (forcedRank != null) {
            message = "Бросок $rollCount: ${forcedRank.title} выходит на охоту."
            startCombat(cell, forcedRank)
            return
        }

        when (kind) {
            StageKind.START -> {
                consecutiveBattles = 0
                message = "Стартовая площадка. Экспедиция продолжается."
            }
            StageKind.CAMP -> {
                val healed = (maxHp * 0.40f).roundToInt().coerceAtLeast(1)
                val old = hp
                hp = (hp + healed).coerceAtMost(maxHp)
                consecutiveBattles = 0
                message = "Костёр восстановил ${hp - old} HP."
            }
            StageKind.TREASURE -> {
                val reward = Random.nextInt(300, 401)
                gold += reward
                consecutiveBattles = 0
                message = "Сундук: получено $reward золота."
            }
            StageKind.GOLD -> {
                val reward = Random.nextInt(200, 251)
                gold += reward
                consecutiveBattles = 0
                message = "Найдено $reward золота."
            }
            StageKind.TRAINING -> {
                consecutiveBattles = 0
                bonusDieRoll = 0
                pendingRewardSkillId = null
                phase = RogPhase.BONUS_OFFER
            }
            StageKind.PORTAL -> {
                // Сам портал не считается улучшением. Серия боёв сбросится только,
                // если внутри выпадет небоевое событие.
                phase = RogPhase.PORTAL_OFFER
            }
            StageKind.ELIXIR -> {
                consecutiveBattles = 0
                phase = RogPhase.ELIXIR_CHOICE
            }
            StageKind.SHOP -> {
                consecutiveBattles = 0
                shopChoices = skillCatalog
                    .filter { ownedLevel(it.id) < 5 }
                    .shuffled()
                    .take(3)
                phase = RogPhase.SHOP
            }
            StageKind.MAGIC_ORB -> {
                consecutiveBattles = 0
                foresightBattles = 2
                message = "Магический шар: +20% уклонения на следующие 2 боя."
            }
            StageKind.NORMAL -> startCombat(cell, EncounterRank.NORMAL)
        }
    }

    fun rollAndMove() {
        // Dice must be usable only on the board itself. Modal screens (skill choice,
        // shop, rewards, portal, etc.) are rendered above BoardScreen, so without
        // this guard a tap could leak through and trigger the hidden roll button.
        if (phase != RogPhase.BOARD || showSkillBook || isTurnLocked) return
        if (rollCount >= FINAL_ROLL) {
            phase = RogPhase.RUN_COMPLETE
            return
        }
        val dieOne = Random.nextInt(1, 7)
        val dieTwo = Random.nextInt(1, 7)
        val total = dieOne + dieTwo
        lastRoll = total
        lastDieOne = dieOne
        lastDieTwo = dieTwo
        rollCount += 1
        moveStepsRemaining = total
        isTurnLocked = true
        isBoardMoving = true
        message = "Кубики: $dieOne + $dieTwo = $total. Лис начинает движение."
    }

    fun finishVictory() {
        // Decide the seed once and persist that decision before touching shared economy.
        if (phase != RogPhase.VICTORY) return
        if (run.victorySeedDropped == null) {
            run.victorySeedDropped = currentEncounterRank != EncounterRank.NORMAL || Random.nextInt(100) < 25
        }
        val before = run.checkpoint()
        if (!onCheckpoint()) {
            run.persistenceNotice.value = "Не удалось сохранить победу. Награда ожидает сохранения; повторите попытку."
            return
        }
        val rare = currentEncounterRank != EncounterRank.NORMAL
        val rewardPrefix = "${run.runId}:encounter:${run.encounterIndex}"
        val killedEnemies = combatState?.enemies.orEmpty().filter { it.hp <= 0 }.map { it.visualKind.name }
        val materialLoot = onStageLoot(rare, killedEnemies, "$rewardPrefix:materials")
        if (materialLoot.result == ProgressWriteResult.FAILED ||
            (run.victorySeedDropped == true && onSeedDrop(rare, "$rewardPrefix:seed") == ProgressWriteResult.FAILED)) {
            run.persistenceNotice.value = "Награда пока не сохранена. Повторная попытка не выдаст её дважды."
            return
        }
        hp = combatState?.heroHp?.coerceAtLeast(1) ?: hp
        xp += victoryXp
        gold += victoryGold
        consecutiveBattles += 1
        if (foresightBattles > 0) foresightBattles -= 1

        if (rare) {
            val availableMythics = skillCatalog.filter { it.rarity == SkillRarity.MYTHIC && ownedLevel(it.id) < 5 }
            val mythicPool = if (availableMythics.size >= 3) availableMythics else skillCatalog.filter { it.rarity == SkillRarity.MYTHIC }
            mythicChoices = mythicPool.shuffled().take(3)
            completeAfterLevelUp = rollCount >= FINAL_ROLL && currentEncounterRank == EncounterRank.BOSS
            phase = RogPhase.MYTHIC_REWARD
        } else {
            val threshold = xpToNextLevel()
            if (xp >= threshold) {
                xp -= threshold
                level += 1
                levelChoices = createLevelChoices()
                completeAfterLevelUp = false
                phase = RogPhase.LEVEL_UP
            } else {
                message = "Победа над группой: $defeatedEnemyNames. Получено $victoryXp опыта и $victoryGold золота."
                phase = RogPhase.BOARD
            }
        }
        message = "$message ${materialLoot.summary}"
        if (run.victorySeedDropped == true) message = "$message 🌱 Семя отправлено в сад деревни."
        if (!onCheckpoint()) {
            // Economy is already durable, but replaying this local transition is safe:
            // its stable receipts prevent materials or seeds from being duplicated.
            run.restore(before, fromProcess = false)
            run.persistenceNotice.value = "Не удалось сохранить продолжение похода. Повторите получение награды."
        }
    }

    LaunchedEffect(phase, villageRewardGranted, isForeground, run.completionRetry.intValue) {
        if (isForeground && phase == RogPhase.RUN_COMPLETE && !villageRewardGranted) {
            if (onRunCompleted(level, "${run.runId}:complete") != ProgressWriteResult.FAILED) {
                villageRewardGranted = true
                if (!onCheckpoint()) {
                    villageRewardGranted = false
                    run.persistenceNotice.value = "Итоговая награда сохранена. Повторите сохранение результата похода."
                }
            } else {
                run.persistenceNotice.value = "Итоговая награда ожидает сохранения. Повторите попытку."
            }
        }
        if (isForeground && phase == RogPhase.GAME_OVER && !run.fallenRecorded) recordFallenHero()
    }

    fun resetRun() {
        if (phase == RogPhase.GAME_OVER && !run.fallenRecorded) {
            recordFallenHero()
            if (!run.fallenRecorded) return
        }
        run.encounterIndex = 0
        run.victorySeedDropped = null
        run.runId = UUID.randomUUID().toString()
        run.boosts = run.nextRunBoosts
        run.workshopPreparation = null
        run.fallenRecorded = false
        run.activeSeconds.intValue = 0
        villageRewardGranted = false
        phase = RogPhase.START_SKILL
        currentCell = 0
        isBoardMoving = false
        isTurnLocked = false
        moveStepsRemaining = 0
        rollCount = 0
        level = 1
        xp = 0
        maxHp = 100 + run.boosts.maxHpBonus
        hp = maxHp
        lastRoll = 0
        lastDieOne = 0
        lastDieTwo = 0
        ownedSkills = emptyList()
        gold = 0
        consecutiveBattles = 0
        foresightBattles = 0
        deferredEncounterRankName = null
        deferredEncounterCell = -1
        completeAfterLevelUp = false
        boardLayoutCode = encodeBoardLayout(generateBoardLayout(mapLabel))
        startChoices = comboCapableStartingSkills().shuffled().take(3)
        levelChoices = emptyList()
        mythicChoices = emptyList()
        shopChoices = emptyList()
        defeatedEnemyNames = ""
        victoryXp = 0
        victoryHeal = 0
        victoryGold = 0
        exercise = RogExercise.SQUATS
        rewardRarity = SkillRarity.BASIC
        showSkillBook = false
        combatState = null
        run.pendingResolvedTurn = null
        run.pendingEventIndex = 0
        run.pendingEventStarted = false
        run.activeCombatEventElapsedMs.longValue = 0L
        combatPaused = false
        activeCombatEvent = null
        timerRunning = false
        reps = 0
        targetReps = 1
        secondsLeft = 90
        bonusDieRoll = 0
        pendingRewardSkillId = null
        currentEncounterRank = EncounterRank.NORMAL
        lastExerciseName = null
        message = "Выберите основной обычный навык."
        run.workshopPrepared.value = false
    }

    LaunchedEffect(rollCount, isForeground) {
        // A paused transition may have completed its walking part while the turn
        // is still locked for the zoom/landing. Resume both parts as one turn.
        if (!isForeground || !isTurnLocked || phase != RogPhase.BOARD) return@LaunchedEffect

        // Сначала камера плавно отдаляется до широкого обзора (зелёная зона).
        delay(420L)

        while (moveStepsRemaining > 0 && phase == RogPhase.BOARD) {
            currentCell = (currentCell + 1) % boardCellCountForMap(mapLabel)
            moveStepsRemaining -= 1
            message = "Лис идёт: клетка ${currentCell + 1}. Осталось шагов: $moveStepsRemaining."
            // Переход между соседними клетками синхронизирован с анимацией героя и камеры.
            delay(260L)
        }

        if (phase != RogPhase.BOARD) {
            isBoardMoving = false
            isTurnLocked = false
            moveStepsRemaining = 0
            return@LaunchedEffect
        }

        warningEncounterForRoll(rollCount)?.let {
            message = "Предупреждение: ${it.title} появится на контрольной отметке."
        }
        if (warningEncounterForRoll(rollCount) == null) {
            message = "Ход завершён. Клетка ${currentCell + 1}."
        }

        // После остановки камера плавно приближается до красной зоны.
        isBoardMoving = false
        delay(680L)
        resolveLanding(currentCell, guaranteedEncounterForRoll(rollCount))
        isTurnLocked = false
    }

    LaunchedEffect(timerRunning, phase, reps, targetReps, exercise, isForeground) {
        if (isForeground && timerRunning && phase == RogPhase.EXERCISE) {
            if (exercise == RogExercise.PLANK) {
                secondsLeft = (targetReps - reps).coerceAtLeast(0)
                if (reps >= targetReps) {
                    timerRunning = false
                    phase = RogPhase.BONUS_REWARD
                }
            } else {
                while (secondsLeft > 0 && reps < targetReps && timerRunning) {
                    delay(1000)
                    secondsLeft--
                }
                if (reps >= targetReps) {
                    timerRunning = false
                    phase = RogPhase.BONUS_REWARD
                } else if (secondsLeft <= 0) {
                    timerRunning = false
                    message = "Время вышло. Никакого штрафа — путь продолжается."
                    phase = RogPhase.BOARD
                }
            }
        }
    }

    LaunchedEffect(phase, combatState?.serial, combatState?.running, combatForeground, combatPaused) {
        val state = combatState ?: return@LaunchedEffect
        if (!combatForeground || combatPaused || phase != RogPhase.COMBAT || !state.running) return@LaunchedEffect

        if (run.pendingResolvedTurn == null) delay(180L)
        val resolved = run.pendingResolvedTurn ?: (if (state.turn == CombatTurn.HERO) {
            resolveHeroTurn(state, ownedSkills, level, boosts)
        } else {
            resolveEnemyPhase(state, ownedSkills, level, boosts, if (foresightBattles > 0) 0.20f else 0f)
        }).also {
            run.pendingResolvedTurn = it
            run.pendingEventIndex = 0
            // The outcome is durable before the first visible attack. A process
            // restart never rolls the already-presented damage a second time.
            if (!onCheckpoint()) {
                combatPaused = true
                run.persistenceNotice.value = "Не удалось сохранить ход боя. Повторите сохранение и продолжите бой."
            }
        }
        if (combatPaused) return@LaunchedEffect

        val timeline = compactCombatTimeline(resolved.visualEvents)
        while (run.pendingEventIndex < timeline.size) {
            val event = timeline[run.pendingEventIndex]
            if (!run.pendingEventStarted) {
                activeCombatEventToken += 1
                activeCombatEvent = event
                run.activeCombatEventElapsedMs.longValue = 0L
                run.pendingEventStarted = true
            }
            while (run.activeCombatEventElapsedMs.longValue < event.durationMs) {
                val remaining = event.durationMs - run.activeCombatEventElapsedMs.longValue
                val startedAt = SystemClock.uptimeMillis()
                try {
                    delay(minOf(33L, remaining))
                } finally {
                    val elapsed = (SystemClock.uptimeMillis() - startedAt).coerceIn(0L, remaining)
                    run.activeCombatEventElapsedMs.longValue += elapsed
                }
            }
            run.pendingEventIndex += 1
            run.pendingEventStarted = false
            run.activeCombatEventElapsedMs.longValue = 0L
        }
        activeCombatEvent = null
        val next = resolved.copy(visualEvents = emptyList())
        combatState = next
        run.pendingResolvedTurn = null
        run.pendingEventIndex = 0
        run.pendingEventStarted = false
        run.activeCombatEventElapsedMs.longValue = 0L

        if (next.heroHp <= 0) {
            recordFallenHero()
            phase = RogPhase.GAME_OVER
            onCheckpoint()
            return@LaunchedEffect
        }
        if (next.enemies.none { it.hp > 0 }) {
            victoryXp = when (currentEncounterRank) {
                EncounterRank.NORMAL -> (xpToNextLevel() * Random.nextInt(40, 61) / 100f).roundToInt().coerceAtLeast(1)
                else -> xpToNextLevel()
            }
            victoryGold = Random.nextInt(100, 131)
            victoryHeal = when (currentEncounterRank) {
                EncounterRank.NORMAL -> 0
                EncounterRank.ELITE -> (maxHp * 0.08f).roundToInt()
                EncounterRank.EPIC -> (maxHp * 0.10f).roundToInt()
                EncounterRank.MINI_BOSS -> (maxHp * 0.15f).roundToInt()
                EncounterRank.BOSS -> (maxHp * 0.25f).roundToInt()
            }
            val healedHp: Int = (next.heroHp + victoryHeal).coerceAtMost(maxHp)
            combatState = next.copy(heroHp = healedHp, running = false)
            defeatedEnemyNames = next.enemies.joinToString { it.name }
            phase = RogPhase.VICTORY
        }
        onCheckpoint()
    }

    BackHandler(enabled = phase == RogPhase.COMBAT) { combatPaused = !combatPaused }
    var showAbandonConfirmation by remember { mutableStateOf(false) }
    if (showAbandonConfirmation) {
        AlertDialog(
            onDismissRequest = { showAbandonConfirmation = false },
            title = { Text("Завершить этот поход?") },
            text = { Text("Герой и навыки этого похода будут сброшены. Уже полученные ресурсы деревни останутся. Для продолжения позже выберите «Сохранить и в убежище».") },
            confirmButton = { TextButton(onClick = { showAbandonConfirmation = false; onAbandon() }) { Text("Завершить поход") } },
            dismissButton = { TextButton(onClick = { showAbandonConfirmation = false }) { Text("Остаться") } },
        )
    }
    val persistenceNotice by run.persistenceNotice
    if (persistenceNotice.isNotBlank()) {
        AlertDialog(
            onDismissRequest = { run.persistenceNotice.value = "" },
            title = { Text("Сохранение похода") },
            text = { Text(persistenceNotice) },
            confirmButton = {
                TextButton(onClick = {
                    run.persistenceNotice.value = ""
                    when (phase) {
                        RogPhase.VICTORY -> finishVictory()
                        RogPhase.RUN_COMPLETE, RogPhase.GAME_OVER -> run.completionRetry.intValue += 1
                        else -> if (!onCheckpoint()) run.persistenceNotice.value = "Сохранение пока недоступно. Проверьте свободное место."
                    }
                }) { Text("Повторить сохранение") }
            },
            dismissButton = { TextButton(onClick = { run.persistenceNotice.value = "" }) { Text("Позже") } },
        )
    }
    Surface(Modifier.fillMaxSize().semantics { testTagsAsResourceId = true }, color = RogNavyDeep) {
        when (phase) {
            RogPhase.COMBAT -> combatState?.let {
                AutomaticCombatScreen(
                    state = it,
                    rank = currentEncounterRank,
                    skillCount = ownedSkills.size,
                    activeEvent = activeCombatEvent,
                    playbackToken = activeCombatEventToken,
                    presentationActive = combatForeground && !combatPaused,
                    eventElapsedMs = activeCombatEventElapsedMs,
                    paused = combatPaused,
                    onTogglePause = { combatPaused = !combatPaused },
                    onExit = onBack,
                    onAbandon = { showAbandonConfirmation = true },
                    defeatedActorIds = compactCombatTimeline(run.pendingResolvedTurn?.visualEvents.orEmpty())
                        .take(run.pendingEventIndex).filter { event -> event.actor == CombatVisualActor.ENEMY && event.action == RogSpriteAction.DIE }.map { event -> event.actorId }.toSet(),
                    modifier = Modifier.fillMaxSize(),
                )
            }
            RogPhase.EXERCISE -> ExerciseScreen(
                exercise = exercise,
                reps = reps,
                targetReps = targetReps,
                seconds = secondsLeft,
                running = timerRunning,
                rewardRarity = rewardRarity,
                onStart = { timerRunning = true },
                onRepDetected = {
                    reps = (reps + 1).coerceAtMost(targetReps)
                    if (exercise == RogExercise.PLANK) {
                        secondsLeft = (targetReps - reps).coerceAtLeast(0)
                    }
                },
                onFinish = {
                    timerRunning = false
                    phase = if (reps >= targetReps) RogPhase.BONUS_REWARD else RogPhase.BOARD
                    if (reps < targetReps) message = "Испытание завершено без награды и без штрафа."
                },
                modifier = Modifier.fillMaxSize(),
            )
            RogPhase.GAME_OVER -> GameOverScreen(
                stage = currentCell + 1,
                onRestart = ::resetRun,
                modifier = Modifier.fillMaxSize(),
            )
            RogPhase.RUN_COMPLETE -> RunCompleteScreen(
                level = level,
                skillCount = ownedSkills.size,
                onRestart = ::resetRun,
                modifier = Modifier.fillMaxSize(),
            )
            else -> {
                Box(Modifier.fillMaxSize()) {
                    BoardScreen(
                        mapLabel = mapLabel,
                        currentCell = currentCell,
                        isMoving = isBoardMoving,
                        turnLocked = isTurnLocked || phase != RogPhase.BOARD || showSkillBook,
                        rollCount = rollCount,
                        level = level,
                        hp = hp,
                        maxHp = maxHp,
                        xp = xp,
                        xpTarget = xpToNextLevel(),
                        lastDieOne = lastDieOne,
                        lastDieTwo = lastDieTwo,
                        message = message,
                        loadoutSummary = rogWorkshopSummary(run.workshopPreparation),
                        skillCount = ownedSkills.size,
                        gold = gold,
                        boardLayout = boardLayout,
                        onBack = onBack,
                        onRoll = ::rollAndMove,
                        onToggleSkillBook = { showSkillBook = true },
                        modifier = Modifier.fillMaxSize(),
                    )

                    if (showSkillBook) {
                        BoardModalOverlay(visible = true, widthFraction = 0.94f, heightFraction = 0.58f, maxCardWidth = 420.dp) {
                            SkillBookContent(
                                ownedSkills = ownedSkills,
                                onClose = { showSkillBook = false },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }

                    when (phase) {
                        RogPhase.START_SKILL -> BoardModalOverlay(visible = true, widthFraction = 0.94f, heightFraction = 0.52f, maxCardWidth = 420.dp) {
                            SkillChoiceScreen(
                                title = "ОСНОВНОЙ НАВЫК",
                                subtitle = rogWorkshopSummary(run.workshopPreparation) + "\nВыберите основной навык и развивайте его в связках.",
                                choices = startChoices,
                                ownedSkills = ownedSkills,
                                onPick = {
                                    grantSkill(it)
                                    message = "Основной навык: ${it.name}. Экспедиция началась."
                                    phase = RogPhase.BOARD
                                },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        RogPhase.BOARD -> Unit
                        RogPhase.VICTORY -> BoardModalOverlay(visible = true) {
                            VictoryScreen(
                                enemyNames = defeatedEnemyNames,
                                xpReward = victoryXp,
                                healReward = victoryHeal,
                                goldReward = victoryGold,
                                stage = currentCell + 1,
                                onContinue = ::finishVictory,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        RogPhase.LEVEL_UP -> BoardModalOverlay(visible = true, widthFraction = 0.94f, heightFraction = 0.52f, maxCardWidth = 420.dp) {
                            SkillChoiceScreen(
                                title = "УРОВЕНЬ $level",
                                subtitle = "Выберите одну из трёх способностей. Повтор уже взятой способности повышает её уровень.",
                                choices = levelChoices,
                                ownedSkills = ownedSkills,
                                onPick = {
                                    grantSkill(it)
                                    maxHp += 3
                                    hp = (hp + 3).coerceAtMost(maxHp)
                                    consecutiveBattles = 0
                                    message = "${it.name} получена. Уровень героя: $level."
                                    val nextPhase = if (completeAfterLevelUp) RogPhase.RUN_COMPLETE else RogPhase.BOARD
                                    completeAfterLevelUp = false
                                    phase = nextPhase
                                },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        RogPhase.MANDATORY_UPGRADE -> BoardModalOverlay(visible = true, widthFraction = 0.94f, heightFraction = 0.52f, maxCardWidth = 420.dp) {
                            SkillChoiceScreen(
                                title = "ОБЯЗАТЕЛЬНОЕ УЛУЧШЕНИЕ",
                                subtitle = "Три боя подряд завершены. Выберите усиление перед следующей битвой.",
                                choices = levelChoices,
                                ownedSkills = ownedSkills,
                                onPick = {
                                    grantSkill(it)
                                    consecutiveBattles = 0
                                    message = "Передышка завершена: ${it.name} усилена."
                                    val deferredRank = deferredEncounterRankName?.let { rankName -> EncounterRank.valueOf(rankName) }
                                    val deferredCell = deferredEncounterCell
                                    deferredEncounterRankName = null
                                    deferredEncounterCell = -1
                                    if (deferredRank != null && deferredCell >= 0) {
                                        startCombat(deferredCell, deferredRank)
                                    } else {
                                        phase = RogPhase.BOARD
                                    }
                                },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        RogPhase.BONUS_OFFER -> BoardModalOverlay(visible = true) {
                            BonusOfferScreen(
                                onAccept = { phase = RogPhase.BONUS_ROLL },
                                onSkip = {
                                    message = "Испытание пропущено без штрафа."
                                    phase = RogPhase.BOARD
                                },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        RogPhase.BONUS_ROLL -> BoardModalOverlay(visible = true) {
                            BonusRollScreen(
                                dieRoll = bonusDieRoll,
                                exercise = if (bonusDieRoll > 0) exercise else null,
                                skill = pendingRewardSkillId?.let { id -> skillCatalog.firstOrNull { it.id == id } },
                                rarity = rewardRarity,
                                onRoll = ::prepareBonusChallenge,
                                onStart = { phase = RogPhase.EXERCISE },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        RogPhase.BONUS_REWARD -> {
                            val pending = pendingRewardSkillId?.let { id -> skillCatalog.firstOrNull { it.id == id } }
                            if (pending != null) {
                                BoardModalOverlay(visible = true) {
                                    BonusRewardScreen(
                                        skill = pending,
                                        exercise = exercise,
                                        reps = reps,
                                        onCollect = {
                                            grantSkill(pending)
                                            pendingRewardSkillId = null
                                            message = "${pending.name} получена."
                                            phase = RogPhase.BOARD
                                        },
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            } else {
                                LaunchedEffect(Unit) { phase = RogPhase.BOARD }
                            }
                        }
                        RogPhase.PORTAL_OFFER -> BoardModalOverlay(visible = true) {
                            PortalOfferScreen(
                                onEnter = {
                                    val portalRoll = Random.nextInt(100)
                                    val mustImprove = consecutiveBattles >= 3

                                    fun portalHeal() {
                                        val oldHp = hp
                                        hp = (hp + (maxHp * 0.40f).roundToInt()).coerceAtMost(maxHp)
                                        consecutiveBattles = 0
                                        message = "Портал привёл к источнику лечения: +${hp - oldHp} HP."
                                        phase = RogPhase.BOARD
                                    }

                                    fun portalGold(treasure: Boolean) {
                                        val reward = if (treasure) Random.nextInt(300, 401) else Random.nextInt(200, 251)
                                        gold += reward
                                        consecutiveBattles = 0
                                        message = if (treasure) {
                                            "Портал: сундук дал $reward золота."
                                        } else {
                                            "Портал: найдено $reward золота."
                                        }
                                        phase = RogPhase.BOARD
                                    }

                                    if (mustImprove) {
                                        when (portalRoll) {
                                            in 0..19 -> portalHeal()
                                            in 20..39 -> portalGold(treasure = false)
                                            in 40..54 -> portalGold(treasure = true)
                                            in 55..69 -> {
                                                consecutiveBattles = 0
                                                phase = RogPhase.ELIXIR_CHOICE
                                            }
                                            in 70..84 -> {
                                                consecutiveBattles = 0
                                                shopChoices = skillCatalog.filter { ownedLevel(it.id) < 5 }.shuffled().take(3)
                                                phase = RogPhase.SHOP
                                            }
                                            else -> {
                                                consecutiveBattles = 0
                                                foresightBattles = 2
                                                message = "Портал: +20% уклонения на следующие 2 боя."
                                                phase = RogPhase.BOARD
                                            }
                                        }
                                    } else {
                                        when (portalRoll) {
                                            in 0..29 -> startCombat(currentCell, EncounterRank.NORMAL)
                                            in 30..39 -> startCombat(currentCell, EncounterRank.ELITE)
                                            in 40..54 -> {
                                                consecutiveBattles = 0
                                                phase = RogPhase.BONUS_OFFER
                                            }
                                            in 55..64 -> portalHeal()
                                            in 65..74 -> portalGold(treasure = false)
                                            in 75..82 -> portalGold(treasure = true)
                                            in 83..89 -> {
                                                consecutiveBattles = 0
                                                phase = RogPhase.ELIXIR_CHOICE
                                            }
                                            in 90..94 -> {
                                                consecutiveBattles = 0
                                                shopChoices = skillCatalog.filter { ownedLevel(it.id) < 5 }.shuffled().take(3)
                                                phase = RogPhase.SHOP
                                            }
                                            else -> {
                                                consecutiveBattles = 0
                                                foresightBattles = 2
                                                message = "Портал: +20% уклонения на следующие 2 боя."
                                                phase = RogPhase.BOARD
                                            }
                                        }
                                    }
                                },
                                onSkip = {
                                    message = "Игрок отказался входить в неизвестный портал."
                                    phase = RogPhase.BOARD
                                },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        RogPhase.ELIXIR_CHOICE -> BoardModalOverlay(visible = true) {
                            ElixirChoiceScreen(
                                onHeal = {
                                    hp = (hp + (maxHp * .40f).roundToInt()).coerceAtMost(maxHp)
                                    message = "Эликсир восстановил здоровье."
                                    phase = RogPhase.BOARD
                                },
                                onMaxHp = {
                                    maxHp += 12
                                    hp += 12
                                    message = "Максимум HP увеличен на 12."
                                    phase = RogPhase.BOARD
                                },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        RogPhase.SHOP -> BoardModalOverlay(visible = true, widthFraction = 0.94f, heightFraction = 0.50f, maxCardWidth = 420.dp) {
                            ShopScreen(
                                choices = shopChoices,
                                ownedSkills = ownedSkills,
                                gold = gold,
                                onBuy = { skill, price ->
                                    if (gold >= price && ownedLevel(skill.id) < 5) {
                                        gold -= price
                                        grantSkill(skill)
                                        message = "Куплено: ${skill.name}."
                                    }
                                },
                                onClose = { phase = RogPhase.BOARD },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        RogPhase.MYTHIC_REWARD -> BoardModalOverlay(visible = true, widthFraction = 0.94f, heightFraction = 0.52f, maxCardWidth = 420.dp) {
                            SkillChoiceScreen(
                                title = "МИФИЧЕСКАЯ НАГРАДА",
                                subtitle = "Выберите один мифический навык за победу над элитой или боссом.",
                                choices = mythicChoices,
                                ownedSkills = ownedSkills,
                                onPick = {
                                    grantSkill(it)
                                    consecutiveBattles = 0
                                    message = "Получен мифический навык: ${it.name}."
                                    val threshold = xpToNextLevel()
                                    if (xp >= threshold) {
                                        xp -= threshold
                                        level += 1
                                        levelChoices = createLevelChoices()
                                        phase = RogPhase.LEVEL_UP
                                    } else {
                                        val nextPhase = if (completeAfterLevelUp) RogPhase.RUN_COMPLETE else RogPhase.BOARD
                                        completeAfterLevelUp = false
                                        phase = nextPhase
                                    }
                                },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        RogPhase.COMBAT,
                        RogPhase.EXERCISE,
                        RogPhase.GAME_OVER,
                        RogPhase.RUN_COMPLETE -> Unit
                    }
                }
            }
        }
    }

}

internal fun resolveHeroTurn(
    state: CombatState,
    owned: List<OwnedSkill>,
    level: Int,
    boosts: DailyBoosts,
): CombatState {
    var enemies = state.enemies.toMutableList()
    var heroHp = state.heroHp
    var shield = state.shield
    var ultimate = state.ultimate
    var nextBleed = state.nextAttackBleed
    var nextBurn = state.nextAttackBurn
    var nextAoe = state.nextAttackAoe
    var nextCounterBonus = state.nextCounterBonus
    var cataclysmCooldown = state.cataclysmCooldown
    var icePrisonCooldown = state.icePrisonCooldown
    var bleedExplosionRound = state.bleedExplosionRound
    var belowHalfTriggered = state.belowHalfTriggered
    var belowThirtyTriggered = state.belowThirtyTriggered
    val log = state.log.toMutableList()
    val visualEvents = mutableListOf<CombatVisualEvent>()
    val attackCount = state.heroAttackCount + 1
    val baseAttack = 8 + level * 2 + boosts.attackBonus
    val aliveBefore = enemies.filter { it.hp > 0 }.associateBy { it.id }
    var poisonCloudUsed = false
    var ailmentChainUsed = false

    fun ownedLevel(id: String): Int = owned.firstOrNull { it.id == id }?.level ?: 0
    fun has(id: String): Boolean = ownedLevel(id) > 0
    fun activeIndices(): List<Int> = enemies.indices.filter { enemies[it].hp > 0 }
    fun targetIndex(): Int = activeIndices().maxByOrNull { index ->
        val enemy = enemies[index]
        enemy.damage * 1000 - enemy.hp
    } ?: -1
    fun uniqueDebuffs(enemy: EnemyState): Int = listOf(enemy.bleed, enemy.poison, enemy.burn, enemy.frost).count { it > 0 }
    fun berserkMultiplier(): Float {
        if (!has("berserk")) return 1f
        val ratio = heroHp.toFloat() / state.heroMaxHp.coerceAtLeast(1)
        return when {
            ratio < 0.25f -> 1.35f
            ratio < 0.50f -> 1.22f
            ratio < 0.75f -> 1.10f
            else -> 1f
        }
    }
    fun deal(index: Int, damage: Int, label: String? = null) {
        if (index !in enemies.indices || enemies[index].hp <= 0) return
        val finalDamage = if (damage > 0) {
            (damage * boosts.damageMultiplier).roundToInt().coerceAtLeast(1)
        } else 0
        val beforeHp = enemies[index].hp
        enemies[index] = enemies[index].copy(hp = (beforeHp - finalDamage).coerceAtLeast(0))
        if (finalDamage > 0) {
            visualEvents += CombatVisualEvent(
                actor = CombatVisualActor.ENEMY,
                actorId = enemies[index].id,
                action = if (enemies[index].hp <= 0) RogSpriteAction.DIE else RogSpriteAction.HIT,
                amount = finalDamage,
                label = label.orEmpty(),
                durationMs = if (enemies[index].hp <= 0) 460L else 280L,
            )
        }
        if (label != null && finalDamage > 0) log += "$label: ${enemies[index].name} получает $finalDamage урона."
    }
    fun heal(amount: Int, label: String) {
        if (amount <= 0) return
        val before = heroHp
        heroHp = (heroHp + amount).coerceAtMost(state.heroMaxHp)
        val actual = heroHp - before
        val overflow = amount - actual
        if (overflow > 0 && has("excess_armor")) {
            val cap = (state.heroMaxHp * 0.12f).roundToInt()
            shield = (shield + overflow).coerceAtMost(cap)
        }
        if (actual > 0 || overflow > 0) log += "$label: +$actual HP${if (overflow > 0 && has("excess_armor")) ", лишнее лечение стало щитом" else ""}."
    }
    fun applyDebuff(index: Int, type: String, amount: Int, source: String) {
        if (index !in enemies.indices || enemies[index].hp <= 0 || amount <= 0) return
        val beforeUnique = uniqueDebuffs(enemies[index])
        val e = enemies[index]
        enemies[index] = when (type) {
            "bleed" -> e.copy(bleed = (e.bleed + amount).coerceAtMost(5))
            "poison" -> e.copy(poison = (e.poison + amount).coerceAtMost(5))
            "burn" -> e.copy(burn = (e.burn + amount).coerceAtMost(5))
            "frost" -> e.copy(frost = (e.frost + amount).coerceAtMost(4))
            else -> e
        }
        val afterUnique = uniqueDebuffs(enemies[index])
        if (afterUnique > beforeUnique && has("ailment_chain") && !ailmentChainUsed) {
            val old = enemies[index]
            val partialTick = old.bleed + old.poison + ceil(old.burn * 1.5f).toInt()
            if (partialTick > 0) deal(index, partialTick, "🔗 Цепь недугов")
            ailmentChainUsed = true
        }
        if (type == "poison" && has("poison_cloud") && !poisonCloudUsed) {
            activeIndices().filter { it != index }.forEach { other ->
                val target = enemies[other]
                enemies[other] = target.copy(poison = (target.poison + 1).coerceAtMost(5))
            }
            poisonCloudUsed = true
            log += "☁️ Ядовитое облако заражает всю группу."
        }
        log += "$source: ${enemies[index].name} получает $amount ${debuffTitle(type)}."
    }
    fun control(index: Int, source: String) {
        if (index !in enemies.indices || enemies[index].hp <= 0) return
        val e = enemies[index]
        enemies[index] = when (e.rank) {
            EncounterRank.NORMAL -> e.copy(stunnedTurns = 1)
            EncounterRank.ELITE, EncounterRank.EPIC -> if (e.stunImmunityRounds <= 0) {
                e.copy(stunnedTurns = 1, stunImmunityRounds = 2)
            } else e
            EncounterRank.MINI_BOSS, EncounterRank.BOSS -> e.copy(staggeredTurns = 1)
        }
        log += "$source: ${e.name} ${if (e.rank == EncounterRank.BOSS || e.rank == EncounterRank.MINI_BOSS) "ошеломлён" else "оглушён"}."
    }
    fun processThresholds() {
        var bleedExplosionUsed = bleedExplosionRound == state.round

        if (has("ice_prison") && icePrisonCooldown <= 0) {
            val frozenTargets = activeIndices().filter { enemies[it].frost >= 4 }
            if (frozenTargets.size >= 2) {
                frozenTargets.forEach {
                    control(it, "🧊 Ледяная тюрьма")
                    enemies[it] = enemies[it].copy(frost = 1)
                }
                icePrisonCooldown = 3
            }
        }

        activeIndices().toList().forEach { index ->
            var e = enemies[index]
            if (e.frost >= 4 && has("ice_shatter")) {
                control(index, "🧊 Ледяной раскол")
                e = enemies[index]
                enemies[index] = e.copy(frost = 1)
            }
            e = enemies[index]
            if (e.bleed >= 5) {
                if (has("blood_thirst")) heal((state.heroMaxHp * 0.03f).roundToInt().coerceAtLeast(1), "🩸 Жажда крови")
                if (has("infected_wound")) {
                    enemies[index] = enemies[index].copy(poison = (enemies[index].poison + 1).coerceAtMost(5))
                    log += "🦠 Заражённая рана добавляет яд."
                }
                if (has("blood_explosion") && !bleedExplosionUsed) {
                    activeIndices().filter { it != index }.forEach { other ->
                        deal(other, (baseAttack * 0.35f).roundToInt(), "💣 Кровавый взрыв")
                        val otherEnemy = enemies[other]
                        enemies[other] = otherEnemy.copy(bleed = (otherEnemy.bleed + 1).coerceAtMost(5))
                    }
                    bleedExplosionUsed = true
                    bleedExplosionRound = state.round
                }
                if (has("crimson_moon")) {
                    var hitCount = 0
                    activeIndices().forEach { other ->
                        if (enemies[other].bleed > 0) {
                            deal(other, enemies[other].bleed.coerceAtLeast(1), "🌕 Багровая луна")
                            hitCount++
                        }
                    }
                    heal((state.heroMaxHp * (hitCount.coerceAtMost(5) * 0.01f)).roundToInt(), "🌕 Багровая луна")
                }
                enemies[index] = enemies[index].copy(bleed = 2)
            }
        }

        if (has("ailment_cataclysm") && cataclysmCooldown <= 0) {
            val cataclysmTarget = activeIndices().firstOrNull { uniqueDebuffs(enemies[it]) >= 4 }
            if (cataclysmTarget != null) {
                val target = enemies[cataclysmTarget]
                enemies[cataclysmTarget] = target.copy(
                    bleed = (target.bleed - 1).coerceAtLeast(0),
                    poison = (target.poison - 1).coerceAtLeast(0),
                    burn = (target.burn - 1).coerceAtLeast(0),
                    frost = (target.frost - 1).coerceAtLeast(0),
                )
                activeIndices().forEach { deal(it, (baseAttack * 0.90f).roundToInt(), "☄️ Катаклизм недугов") }
                cataclysmCooldown = 2
            }
        }
    }

    val primary = targetIndex()
    if (primary < 0) return state.copy(
        enemies = enemies,
        running = false,
        serial = state.serial + 1,
        visualEvents = emptyList(),
    )

    val target = enemies[primary]
    val weaknessMultiplier = if (has("weakness_hunter")) 1f + (uniqueDebuffs(target).coerceAtMost(4) * 0.04f) else 1f
    val thermal = has("thermal_strike") && target.burn > 0 && target.frost > 0
    if (thermal) {
        enemies[primary] = target.copy(burn = target.burn - 1, frost = target.frost - 1)
    }
    val critChance = ((if (has("keen_eye")) 0.08f else 0f) + 0.05f + boosts.critBonusPercent / 100f).coerceAtMost(0.45f)
    val crit = Random.nextFloat() < critChance
    val critMultiplier = if (crit) 1.5f + if (has("crushing_crit")) 0.30f else 0f else 1f
    var attackDamage = (baseAttack * weaknessMultiplier * berserkMultiplier() * critMultiplier * if (thermal) 1.30f else 1f).roundToInt()

    val usingUltimate = ultimate >= 100
    visualEvents += CombatVisualEvent(
        actor = CombatVisualActor.HERO,
        actorId = target.id,
        action = if (usingUltimate || boosts.mageKit) RogSpriteAction.CAST else RogSpriteAction.ATTACK,
        label = if (usingUltimate) "Ультимативная способность" else if (crit) "Критическая атака" else if (boosts.mageKit) "Лунное заклинание" else "Атака героя",
        durationMs = if (usingUltimate) 620L else 500L,
    )
    if (usingUltimate) {
        val overload = has("overload") && uniqueDebuffs(enemies[primary]) >= 2
        attackDamage = (attackDamage * 1.8f * if (overload) 1.25f else 1f).roundToInt()
        deal(primary, attackDamage, "🌌 Ульта")
        activeIndices().filter { it != primary }.forEach { deal(it, (attackDamage * 0.60f).roundToInt(), "🌌 Волна ульты") }
        ultimate = 0
        if (has("focused_answer")) log += "🔁 Сосредоточенный ответ активен на два раунда."
    } else {
        deal(primary, attackDamage, if (crit) "💥 Критический удар" else "🗡️ Атака")

        if (has("serrated_blade") && Random.nextFloat() < 0.25f) applyDebuff(primary, "bleed", 1, "🩸 Зазубренный клинок")
        if (has("poison_tip") && attackCount % 3 == 0) applyDebuff(primary, "poison", 1, "☠️ Ядовитое острие")
        if (has("burning_edge")) applyDebuff(primary, "burn", 1, "🔥 Пылающая кромка")
        if (has("cold_steel") && attackCount % 3 == 0) applyDebuff(primary, "frost", 1, "❄️ Холодная сталь")
        if (nextBleed) {
            applyDebuff(primary, "bleed", 1, "🗡️ Режущий манёвр")
            nextBleed = false
        }
        if (nextBurn) {
            applyDebuff(primary, "burn", 1, "🔥 Огненный след")
            nextBurn = false
        }
        if (has("stunning_lunge") && attackCount % 5 == 0) control(primary, "💫 Оглушающий выпад")

        val wideAoe = has("wide_swing") && Random.nextFloat() < 0.20f
        val fireWave = has("fire_wave") && attackCount % 3 == 0
        val lastAssault = has("last_assault") && heroHp * 100 < state.heroMaxHp * 30 && attackCount % 3 == 0
        if (wideAoe || nextAoe || lastAssault) {
            val ratio = when {
                lastAssault -> 0.70f
                nextAoe -> 0.55f
                else -> 0.45f
            }
            activeIndices().filter { it != primary }.forEach { deal(it, (attackDamage * ratio).roundToInt(), "🌀 Массовый удар") }
            nextAoe = false
        }
        if (fireWave) {
            activeIndices().forEach {
                deal(it, (baseAttack * 0.50f).roundToInt(), "🌊 Огненная волна")
                applyDebuff(it, "burn", 1, "🔥 Огненная волна")
            }
        }

        val chainChance = (if (has("chain_attack")) 0.10f else 0f) + boosts.chainBonus
        if (Random.nextFloat() < chainChance) {
            val chainTarget = targetIndex()
            if (chainTarget >= 0) deal(chainTarget, (attackDamage * 0.50f).roundToInt(), "⛓️ Цепная атака")
        }
        ultimate = (ultimate + 20 + boosts.ultimateGainBonus).coerceAtMost(100)
    }

    processThresholds()

    activeIndices().toList().forEach { index ->
        val e = enemies[index]
        val dot = e.bleed * 2 + e.poison * 2 + e.burn * 3
        if (dot > 0) deal(index, dot, "⏱️ Дебаффы")
    }

    processThresholds()

    val deadNow = enemies.filter { it.hp <= 0 && aliveBefore.containsKey(it.id) }
    if (deadNow.isNotEmpty()) {
        if (has("pandemic")) {
            deadNow.forEach { dead ->
                val next = activeIndices().randomOrNull()
                if (next != null) {
                    val targetEnemy = enemies[next]
                    enemies[next] = targetEnemy.copy(
                        bleed = (targetEnemy.bleed + ceil(dead.bleed / 2f).toInt()).coerceAtMost(5),
                        poison = (targetEnemy.poison + ceil(dead.poison / 2f).toInt()).coerceAtMost(5),
                        burn = (targetEnemy.burn + ceil(dead.burn / 2f).toInt()).coerceAtMost(5),
                        frost = (targetEnemy.frost + ceil(dead.frost / 2f).toInt()).coerceAtMost(4),
                    )
                    log += "🦠 Пандемия переносит часть дебаффов на ${targetEnemy.name}."
                }
            }
        }
        if (has("formation_fall")) {
            shield += (state.heroMaxHp * 0.05f).roundToInt().coerceAtLeast(1)
            val weakest = activeIndices().minByOrNull { enemies[it].hp }
            if (weakest != null) deal(weakest, (baseAttack * 0.50f).roundToInt(), "🏹 Падение строя")
        }
    }

    if (!belowHalfTriggered && heroHp * 2 < state.heroMaxHp && has("reserve_strength")) {
        heal((state.heroMaxHp * 0.08f).roundToInt(), "🍀 Запас сил")
        belowHalfTriggered = true
    }
    if (!belowThirtyTriggered && heroHp * 100 < state.heroMaxHp * 30 && has("last_reserve")) {
        shield += (state.heroMaxHp * 0.18f).roundToInt()
        belowThirtyTriggered = true
        log += "🛡️ Последний резерв создаёт щит."
    }

    return state.copy(
        heroHp = heroHp,
        shield = shield.coerceAtLeast(0),
        ultimate = ultimate,
        enemies = enemies,
        turn = if (enemies.any { it.hp > 0 }) CombatTurn.ENEMIES else CombatTurn.HERO,
        heroAttackCount = attackCount,
        nextAttackBleed = nextBleed,
        nextAttackBurn = nextBurn,
        nextAttackAoe = nextAoe,
        nextCounterBonus = nextCounterBonus,
        counterBuffRounds = if (usingUltimate && has("focused_answer")) 2 else state.counterBuffRounds,
        belowHalfTriggered = belowHalfTriggered,
        belowThirtyTriggered = belowThirtyTriggered,
        cataclysmCooldown = cataclysmCooldown,
        icePrisonCooldown = icePrisonCooldown,
        bleedExplosionRound = bleedExplosionRound,
        reactionEnergyGranted = false,
        serial = state.serial + 1,
        running = heroHp > 0 && enemies.any { it.hp > 0 },
        visualEvents = visualEvents,
        log = appendCombatLog(log),
    )
}

internal fun resolveEnemyPhase(
    state: CombatState,
    owned: List<OwnedSkill>,
    level: Int,
    boosts: DailyBoosts,
    temporaryDodgeBonus: Float = 0f,
): CombatState {
    var enemies = state.enemies.toMutableList()
    var heroHp = state.heroHp
    var shield = state.shield
    var ultimate = state.ultimate
    var counterCount = state.counterCount
    var dodgeCount = state.dodgeCount
    var parryCount = state.parryCount
    var defenseReactionCount = state.defenseReactionCount
    var nextBleed = state.nextAttackBleed
    var nextBurn = state.nextAttackBurn
    var nextAoe = state.nextAttackAoe
    var nextCounterBonus = state.nextCounterBonus
    var counterBuffRounds = state.counterBuffRounds
    var lowHpDodgeRounds = state.lowHpDodgeRounds
    var belowHalfTriggered = state.belowHalfTriggered
    var belowThirtyTriggered = state.belowThirtyTriggered
    var reactionEnergyGranted = false
    var ghostDanceTriggeredRound = state.ghostDanceTriggeredRound
    var shieldWaveCooldown = state.shieldWaveCooldown
    var icePrisonCooldown = state.icePrisonCooldown
    val log = state.log.toMutableList()
    val visualEvents = mutableListOf<CombatVisualEvent>()
    val baseAttack = 8 + level * 2 + boosts.attackBonus
    var chainCounterUsed = false

    fun ownedLevel(id: String): Int = owned.firstOrNull { it.id == id }?.level ?: 0
    fun has(id: String): Boolean = ownedLevel(id) > 0
    fun activeIndices(): List<Int> = enemies.indices.filter { enemies[it].hp > 0 }
    fun uniqueDebuffs(e: EnemyState): Int = listOf(e.bleed, e.poison, e.burn, e.frost).count { it > 0 }
    fun deal(index: Int, damage: Int, label: String) {
        if (index !in enemies.indices || enemies[index].hp <= 0) return
        val finalDamage = if (damage > 0) {
            (damage * boosts.damageMultiplier).roundToInt().coerceAtLeast(1)
        } else 0
        val beforeHp = enemies[index].hp
        enemies[index] = enemies[index].copy(hp = (beforeHp - finalDamage).coerceAtLeast(0))
        if (finalDamage > 0) {
            visualEvents += CombatVisualEvent(
                actor = CombatVisualActor.ENEMY,
                actorId = enemies[index].id,
                action = if (enemies[index].hp <= 0) RogSpriteAction.DIE else RogSpriteAction.HIT,
                amount = finalDamage,
                label = label,
                durationMs = if (enemies[index].hp <= 0) 460L else 280L,
            )
            log += "$label: ${enemies[index].name} получает $finalDamage урона."
        }
    }
    fun heal(amount: Int, label: String) {
        val before = heroHp
        heroHp = (heroHp + amount).coerceAtMost(state.heroMaxHp)
        val actual = heroHp - before
        val overflow = amount - actual
        if (overflow > 0 && has("excess_armor")) {
            val cap = (state.heroMaxHp * 0.12f).roundToInt()
            shield = (shield + overflow).coerceAtMost(cap)
        }
        if (actual > 0) log += "$label: +$actual HP."
    }
    fun applyDebuff(index: Int, type: String, amount: Int, source: String) {
        if (index !in enemies.indices || enemies[index].hp <= 0) return
        val e = enemies[index]
        enemies[index] = when (type) {
            "bleed" -> e.copy(bleed = (e.bleed + amount).coerceAtMost(5))
            "poison" -> e.copy(poison = (e.poison + amount).coerceAtMost(5))
            "burn" -> e.copy(burn = (e.burn + amount).coerceAtMost(5))
            "frost" -> e.copy(frost = (e.frost + amount).coerceAtMost(4))
            else -> e
        }
        log += "$source: ${e.name} получает $amount ${debuffTitle(type)}."
    }
    fun control(index: Int, source: String) {
        if (index !in enemies.indices || enemies[index].hp <= 0) return
        val e = enemies[index]
        enemies[index] = when (e.rank) {
            EncounterRank.NORMAL -> e.copy(stunnedTurns = 1)
            EncounterRank.ELITE, EncounterRank.EPIC -> if (e.stunImmunityRounds <= 0) e.copy(stunnedTurns = 1, stunImmunityRounds = 2) else e
            EncounterRank.MINI_BOSS, EncounterRank.BOSS -> e.copy(staggeredTurns = 1)
        }
        log += "$source: ${e.name} ${if (e.rank == EncounterRank.BOSS || e.rank == EncounterRank.MINI_BOSS) "ошеломлён" else "оглушён"}."
    }
    fun registerReaction() {
        defenseReactionCount++
        if (has("reaction_energy") && !reactionEnergyGranted) {
            ultimate = (ultimate + 6 + boosts.ultimateGainBonus).coerceAtMost(100)
            reactionEnergyGranted = true
            log += "⚡ Энергия реакции заряжает ульту."
        }
        if (has("time_stopped") && defenseReactionCount >= 3) {
            var eliteControlled = false
            activeIndices().forEach { index ->
                val rank = enemies[index].rank
                if (rank == EncounterRank.NORMAL || (!eliteControlled && (rank == EncounterRank.ELITE || rank == EncounterRank.EPIC))) {
                    control(index, "⏳ Время остановилось")
                    if (rank != EncounterRank.NORMAL) eliteControlled = true
                } else if (rank == EncounterRank.BOSS || rank == EncounterRank.MINI_BOSS) {
                    control(index, "⏳ Время остановилось")
                }
            }
            defenseReactionCount = 0
        }
    }
    fun counterAttack(index: Int, forced: Boolean = false) {
        if (index !in enemies.indices || enemies[index].hp <= 0) return
        val chance = (
            (if (has("answer_instinct")) 0.10f else 0f) +
                (if (shield > 0 && has("guarded_fury")) 0.08f else 0f) +
                (if (counterBuffRounds > 0) 0.15f else 0f) +
                boosts.counterBonus
            ).coerceAtMost(0.45f)
        if (!forced && Random.nextFloat() >= chance) return
        counterCount++
        registerReaction()
        var damage = (baseAttack * 0.70f).roundToInt()
        if (has("frost_retribution") && enemies[index].frost > 0) damage = (damage * 1.20f).roundToInt()
        if (nextCounterBonus) {
            damage = (damage * 1.20f).roundToInt()
            nextCounterBonus = false
        }
        visualEvents += CombatVisualEvent(
            actor = CombatVisualActor.HERO,
            actorId = enemies[index].id,
            action = RogSpriteAction.ATTACK,
            label = "Контратака",
            durationMs = 420L,
        )
        deal(index, damage, "↩️ Контратака")
        if (has("bloody_answer")) applyDebuff(index, "bleed", 1, "🩸 Кровавый ответ")
        if (has("burning_revenge")) applyDebuff(index, "burn", 1, "🔥 Горящее возмездие")
        if (has("toxic_retribution") && counterCount % 2 == 0) applyDebuff(index, "poison", 1, "☠️ Токсичная расплата")
        if (nextBurn) {
            applyDebuff(index, "burn", 1, "🔥 Огненный след")
            nextBurn = false
        }
        if (has("disrupting_answer") && counterCount % 3 == 0) control(index, "💫 Сбивающий ответ")
        if (has("chain_counter") && !chainCounterUsed) {
            val second = activeIndices().firstOrNull { it != index }
            if (second != null) deal(second, (damage * 0.60f).roundToInt(), "↪️ Цепной ответ")
            chainCounterUsed = true
        }
    }
    fun applyLowHpSafeguards() {
        if (!belowHalfTriggered && heroHp * 2 < state.heroMaxHp && has("reserve_strength")) {
            heal((state.heroMaxHp * 0.08f).roundToInt(), "🍀 Запас сил")
            belowHalfTriggered = true
        }
        if (!belowThirtyTriggered && heroHp * 100 < state.heroMaxHp * 30 && has("last_reserve")) {
            shield += (state.heroMaxHp * 0.18f).roundToInt()
            lowHpDodgeRounds = 2
            belowThirtyTriggered = true
            log += "🛡️ Последний резерв создаёт щит и усиливает уклонение."
        }
    }

    val attackers = activeIndices().toList()
    for (index in attackers) {
        if (heroHp <= 0 || enemies.none { it.hp > 0 }) break
        var enemy = enemies[index]
        if (enemy.hp <= 0) continue
        if (enemy.stunnedTurns > 0) {
            enemies[index] = enemy.copy(stunnedTurns = enemy.stunnedTurns - 1)
            visualEvents += CombatVisualEvent(
                actor = CombatVisualActor.ENEMY,
                actorId = enemy.id,
                action = RogSpriteAction.STUN,
                label = "${enemy.name} оглушён",
                durationMs = 300L,
            )
            log += "💫 ${enemy.name} оглушён и пропускает атаку."
            continue
        }

        val usesCast = enemy.visualKind in setOf(RogSpriteKind.ANT, RogSpriteKind.RAT_LORD, RogSpriteKind.WARDEN, RogSpriteKind.LICH) && state.round % 3 == 0
        visualEvents += CombatVisualEvent(
            actor = CombatVisualActor.ENEMY,
            actorId = enemy.id,
            action = if (usesCast) RogSpriteAction.CAST else RogSpriteAction.ATTACK,
            label = if (usesCast) "${enemy.name}: особая способность" else "${enemy.name} атакует",
            durationMs = if (usesCast) 560L else 440L,
        )

        val parryChance = (if (has("duelist_stance")) 0.06f else 0f).coerceAtMost(0.20f)
        val dodgeChance = (
            (if (has("fox_agility")) 0.08f else 0f) +
                boosts.dodgeBonus +
                (if (shield > 0 && has("fragile_maneuver")) 0.07f else 0f) +
                (if (lowHpDodgeRounds > 0) 0.10f else 0f) +
                temporaryDodgeBonus
            ).coerceAtMost(0.70f)

        when {
            Random.nextFloat() < parryChance -> {
                parryCount++
                registerReaction()
                visualEvents += CombatVisualEvent(
                    actor = CombatVisualActor.HERO,
                    actorId = enemy.id,
                    action = RogSpriteAction.PARRY,
                    label = "Парирование",
                    durationMs = 460L,
                )
                log += "⚔️ Парирование отменяет атаку ${enemy.name}."
                if (has("frost_parry")) applyDebuff(index, "frost", if (enemy.rank == EncounterRank.NORMAL) 2 else 1, "❄️ Морозное парирование")
                if (has("burning_parry")) {
                    applyDebuff(index, "burn", 1, "🔥 Пылающее парирование")
                    nextCounterBonus = true
                }
                if (has("frost_ring")) {
                    activeIndices().forEach { applyDebuff(it, "frost", 1, "⭕ Морозное кольцо") }
                }
                if (has("crushing_parry") && parryCount % 2 == 0) control(index, "🔨 Сокрушительное парирование")
                if (has("steel_storm")) {
                    activeIndices().forEach { target ->
                        deal(target, (baseAttack * if (target == index) 0.75f else 0.55f).roundToInt(), "🌪️ Стальная буря")
                    }
                } else {
                    counterAttack(index, forced = true)
                }
            }
            Random.nextFloat() < dodgeChance -> {
                dodgeCount++
                registerReaction()
                visualEvents += CombatVisualEvent(
                    actor = CombatVisualActor.HERO,
                    action = RogSpriteAction.DODGE,
                    label = "Уклонение",
                    durationMs = 420L,
                )
                log += "🦊 Лис уклоняется от атаки ${enemy.name}."
                if (has("poison_trail")) applyDebuff(index, "poison", 1, "🌫️ Ядовитый след")
                if (has("cutting_maneuver")) nextBleed = true
                if (has("frost_step") && dodgeCount % 2 == 0) applyDebuff(index, "frost", 2, "🧊 Морозный шаг")
                if (has("fire_trail")) nextBurn = true
                if (has("flowing_defense")) shield += (state.heroMaxHp * 0.04f).roundToInt().coerceAtLeast(1)
                if (has("shadow_sweep")) nextAoe = true
                if (has("ghost_dance") && ghostDanceTriggeredRound != state.round) {
                    activeIndices().forEach { deal(it, (baseAttack * 0.40f).roundToInt(), "👻 Призрачный танец") }
                    ghostDanceTriggeredRound = state.round
                }
                counterAttack(index)
            }
            else -> {
                enemy = enemies[index]
                var rawDamage = enemy.damage + ((state.round - 1) % 3)
                if (enemy.staggeredTurns > 0) {
                    rawDamage = (rawDamage * 0.65f).roundToInt()
                    enemies[index] = enemy.copy(staggeredTurns = enemy.staggeredTurns - 1)
                    log += "💫 Ошеломление ослабляет атаку ${enemy.name}."
                }
                if (has("tempered_fur")) rawDamage = (rawDamage * 0.92f).roundToInt()
                rawDamage = applyRogWorkshopDefense(rawDamage, boosts.damageReductionPercent)
                val oldShield = shield
                val shieldDamage = if (shield > 0 && has("fragile_maneuver")) (rawDamage * 1.15f).roundToInt() else rawDamage
                val absorbed = minOf(shield, shieldDamage)
                shield = (shield - absorbed).coerceAtLeast(0)
                val hpDamage = (rawDamage - minOf(oldShield, rawDamage)).coerceAtLeast(0)
                heroHp = (heroHp - hpDamage).coerceAtLeast(0)
                visualEvents += CombatVisualEvent(
                    actor = CombatVisualActor.HERO,
                    action = when {
                        heroHp <= 0 -> RogSpriteAction.DIE
                        hpDamage > 0 -> RogSpriteAction.HIT
                        else -> RogSpriteAction.HIT
                    },
                    amount = hpDamage,
                    label = if (absorbed > 0 && hpDamage == 0) "Щит поглощает удар" else "Получение урона",
                    durationMs = if (heroHp <= 0) 700L else 360L,
                )
                log += "${enemy.icon} ${enemy.name} наносит $hpDamage урона${if (absorbed > 0) ", щит поглотил $absorbed" else ""}."

                if (oldShield > 0 && has("ice_shell")) applyDebuff(index, "frost", 1, "🧊 Ледяной панцирь")
                val fullAbsorb = hpDamage == 0 && oldShield > 0
                if (fullAbsorb && has("mirror_barrier") && Random.nextFloat() < 0.35f) counterAttack(index, forced = true)

                if (oldShield > 0 && shield == 0 && has("shockwave") && shieldWaveCooldown <= 0) {
                    activeIndices().forEach { deal(it, (baseAttack * 0.30f).roundToInt(), "🌊 Волна ошеломления") }
                    val normalTarget = activeIndices().firstOrNull { enemies[it].rank == EncounterRank.NORMAL }
                        ?: if (activeIndices().size == 1) activeIndices().firstOrNull() else null
                    if (normalTarget != null) control(normalTarget, "🌊 Волна ошеломления")
                    shieldWaveCooldown = 3
                }
                applyLowHpSafeguards()
                counterAttack(index)
            }
        }

        if (has("ice_shatter") && enemies[index].frost >= 4) {
            control(index, "🧊 Ледяной раскол")
            enemies[index] = enemies[index].copy(frost = 1)
        }
    }

    if (has("ice_prison") && icePrisonCooldown <= 0) {
        val frozen = activeIndices().filter { enemies[it].frost >= 4 }
        if (frozen.size >= 2) {
            frozen.forEach {
                control(it, "🧊 Ледяная тюрьма")
                enemies[it] = enemies[it].copy(frost = 1)
            }
            icePrisonCooldown = 3
        }
    }

    enemies = enemies.map { enemy ->
        enemy.copy(stunImmunityRounds = (enemy.stunImmunityRounds - 1).coerceAtLeast(0))
    }.toMutableList()

    return state.copy(
        heroHp = heroHp,
        shield = shield,
        ultimate = ultimate,
        enemies = enemies,
        round = state.round + 1,
        turn = CombatTurn.HERO,
        counterCount = counterCount,
        dodgeCount = dodgeCount,
        parryCount = parryCount,
        defenseReactionCount = defenseReactionCount,
        nextAttackBleed = nextBleed,
        nextAttackBurn = nextBurn,
        nextAttackAoe = nextAoe,
        nextCounterBonus = nextCounterBonus,
        counterBuffRounds = (counterBuffRounds - 1).coerceAtLeast(0),
        lowHpDodgeRounds = (lowHpDodgeRounds - 1).coerceAtLeast(0),
        belowHalfTriggered = belowHalfTriggered,
        belowThirtyTriggered = belowThirtyTriggered,
        reactionEnergyGranted = reactionEnergyGranted,
        ghostDanceTriggeredRound = ghostDanceTriggeredRound,
        cataclysmCooldown = (state.cataclysmCooldown - 1).coerceAtLeast(0),
        shieldWaveCooldown = (shieldWaveCooldown - 1).coerceAtLeast(0),
        icePrisonCooldown = (icePrisonCooldown - 1).coerceAtLeast(0),
        serial = state.serial + 1,
        running = heroHp > 0 && enemies.any { it.hp > 0 },
        visualEvents = visualEvents,
        log = appendCombatLog(log),
    )
}

private fun enemyGroupFor(
    cell: Int,
    rank: EncounterRank,
    heroLevel: Int,
    rollCount: Int,
    mapLabel: String,
): List<EnemyState> {
    val deadLake = isDeadLakeBoard(mapLabel)
    val normalEnemies = if (deadLake) {
        listOf(
            Triple("Пепельный разбойник", "🧟", RogSpriteKind.ZOMBIE),
            Triple("Безмолвный охотник", "💀", RogSpriteKind.SKELETON),
            Triple("Плакальщица колоколов", "👻", RogSpriteKind.BANSHI),
        )
    } else {
        listOf(
            Triple("Терновый разведчик", "🗡️", RogSpriteKind.GOBLIN),
            Triple("Сумеречный охотник", "🐺", RogSpriteKind.WOLF),
            Triple("Ведьма росы", "💧", RogSpriteKind.SLIME),
            Triple("Терновый разбойник", "⚔️", RogSpriteKind.GOBLIN),
            Triple("Лунный охотник", "🌑", RogSpriteKind.WOLF),
        )
    }
    val baseHp = 24 + heroLevel * 6 + rollCount * 2 + cell / 4
    val baseDamage = 4 + heroLevel / 2 + rollCount / 8
    var nextId = 1

    fun normal(multiplier: Float = 1f): EnemyState {
        val (name, icon, visualKind) = normalEnemies[(cell + nextId) % normalEnemies.size]
        return EnemyState(
            id = nextId++,
            name = name,
            icon = icon,
            rank = EncounterRank.NORMAL,
            visualKind = visualKind,
            hp = (baseHp * multiplier).roundToInt(),
            maxHp = (baseHp * multiplier).roundToInt(),
            damage = (baseDamage * multiplier.coerceAtMost(1.35f)).roundToInt().coerceAtLeast(1),
        )
    }

    fun special(
        name: String,
        icon: String,
        visualKind: RogSpriteKind,
        specialRank: EncounterRank,
        hpMultiplier: Float,
        damageBonus: Int,
    ): EnemyState = EnemyState(
        id = nextId++,
        name = name,
        icon = icon,
        rank = specialRank,
        visualKind = visualKind,
        hp = (baseHp * hpMultiplier).roundToInt(),
        maxHp = (baseHp * hpMultiplier).roundToInt(),
        damage = baseDamage + damageBonus,
    )

    if (deadLake) {
        return when (rank) {
            EncounterRank.NORMAL -> {
                val count = when {
                    rollCount >= 24 && rollCount % 3 == 0 -> 3
                    rollCount >= 8 && rollCount % 2 == 0 -> 2
                    else -> 1
                }
                List(count) { normal(1f + it * 0.08f) }
            }
            // Elite/Epic encounters still use the three regular Dead Lake mob species.
            EncounterRank.ELITE -> listOf(
                special("Плакальщица колоколов", "👻", RogSpriteKind.BANSHI, rank, 1.65f, 3),
                normal(0.85f),
            )
            EncounterRank.EPIC -> listOf(
                special("Безмолвный охотник", "💀", RogSpriteKind.SKELETON, rank, 2.05f, 5),
                normal(0.90f),
                normal(0.90f),
            )
            // The user-defined Dead Lake bosses: Warden first, Lich as the final boss.
            EncounterRank.MINI_BOSS -> listOf(
                special("Страж могил", "🪦", RogSpriteKind.WARDEN, rank, 2.60f, 7),
                normal(0.95f),
                normal(0.95f),
            )
            EncounterRank.BOSS -> listOf(
                special("Ведьма затмения", "☾", RogSpriteKind.LICH, rank, 3.35f, 9),
                normal(1.05f),
                normal(1.05f),
            )
        }
    }

    return when (rank) {
        EncounterRank.NORMAL -> {
            val count = when {
                rollCount >= 24 && rollCount % 3 == 0 -> 3
                rollCount >= 8 && rollCount % 2 == 0 -> 2
                else -> 1
            }
            List(count) { normal(1f + it * 0.08f) }
        }
        EncounterRank.ELITE -> listOf(
            special("Вожак терновников", "🟣", RogSpriteKind.GOBLIN, rank, 1.65f, 3),
            normal(0.85f),
        )
        EncounterRank.EPIC -> listOf(
            special("Ведьма колоколов", "💜", RogSpriteKind.RAT_LORD, rank, 2.05f, 5),
            normal(0.90f),
            normal(0.90f),
        )
        EncounterRank.MINI_BOSS -> listOf(
            special("Древний каменный страж", "🟠", RogSpriteKind.ANT, rank, 2.60f, 7),
            normal(0.95f),
            normal(0.95f),
        )
        EncounterRank.BOSS -> listOf(
            special("Хранительница разлома", "🔴", RogSpriteKind.RAT_LORD, rank, 3.35f, 9),
            normal(1.05f),
            normal(1.05f),
        )
    }
}

private fun debuffTitle(type: String): String = when (type) {
    "bleed" -> "стак кровотечения"
    "poison" -> "стак яда"
    "burn" -> "стак ожога"
    "frost" -> "стак мороза"
    else -> "эффект"
}

private fun appendCombatLog(lines: List<String>): List<String> = lines.takeLast(18)

private fun plankSecondsForDie(roll: Int): Int = when (roll.coerceIn(1, 6)) {
    1 -> 35
    2 -> 40
    3 -> 45
    4 -> 50
    5 -> 55
    else -> 60
}

private fun rarityForDie(roll: Int): SkillRarity = when (roll.coerceIn(1, 6)) {
    1, 2 -> SkillRarity.BASIC
    3, 4 -> SkillRarity.RARE
    5 -> SkillRarity.EPIC
    else -> SkillRarity.MYTHIC
}

private val RogNavy = Color(0xFF24263C)
private val RogNavyDeep = Color(0xFF121726)
private val RogSky = Color(0xFFEAE4D8)
private val RogGrass = Color(0xFF91B9A6)
private val RogStone = Color(0xFF303149)
private val RogStoneDark = Color(0xFF666078)
private val RogGold = Color(0xFFE8AB68)
private val RogLeather = Color(0xFFE8AB68)
private val RogGreen = Color(0xFFE8AB68)
private val RogInk = Color(0xFFEAE4D8)
private val RogWarmSurface = Color(0xFF1B2033)

private fun phaseTitle(phase: RogPhase): String = when (phase) {
    RogPhase.START_SKILL -> "Выбор основного навыка"
    RogPhase.BOARD -> "Карта Разлома"
    RogPhase.COMBAT -> "Автоматический бой"
    RogPhase.VICTORY -> "Награда за победу"
    RogPhase.LEVEL_UP -> "Новая способность"
    RogPhase.MANDATORY_UPGRADE -> "Обязательное улучшение"
    RogPhase.BONUS_OFFER -> "Добровольное испытание"
    RogPhase.BONUS_ROLL -> "Кубик испытания"
    RogPhase.EXERCISE -> "Трекер упражнения"
    RogPhase.BONUS_REWARD -> "Награда испытания"
    RogPhase.PORTAL_OFFER -> "Неизвестный портал"
    RogPhase.ELIXIR_CHOICE -> "Выбор эликсира"
    RogPhase.SHOP -> "Магазин навыков"
    RogPhase.MYTHIC_REWARD -> "Мифическая награда"
    RogPhase.GAME_OVER -> "Итог экспедиции"
    RogPhase.RUN_COMPLETE -> "Разлом побеждён"
}

@Composable
private fun RogScreenHeader(title: String, onBack: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().height(52.dp),
        shape = RoundedCornerShape(18.dp),
        color = RogNavy,
        border = BorderStroke(1.dp, RogGold.copy(alpha = 0.72f)),
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier.size(36.dp),
                shape = CircleShape,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                contentPadding = PaddingValues(0.dp),
            ) {
                Text("‹", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                modifier = Modifier.size(34.dp),
                shape = CircleShape,
                color = RogGold,
                border = BorderStroke(2.dp, Color(0xFFFFE8A4)),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("🐾", fontSize = 17.sp)
                }
            }
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text("PAWHERO ROG", color = Color(0xFFEAE4D8), fontWeight = FontWeight.Black, fontSize = 10.sp)
                Text(title, color = Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp, maxLines = 1)
            }
            Surface(shape = RoundedCornerShape(999.dp), color = Color.White.copy(alpha = 0.12f)) {
                Text(
                    "61 навыков",
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun BoardScreen(
    mapLabel: String,
    currentCell: Int,
    isMoving: Boolean,
    turnLocked: Boolean,
    rollCount: Int,
    level: Int,
    hp: Int,
    maxHp: Int,
    xp: Int,
    xpTarget: Int,
    lastDieOne: Int,
    lastDieTwo: Int,
    message: String,
    loadoutSummary: String,
    skillCount: Int,
    gold: Int,
    boardLayout: List<StageKind>,
    onBack: () -> Unit,
    onRoll: () -> Unit,
    onToggleSkillBook: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val nextSpecial = nextSpecialEncounter(rollCount)
    val activeSpecial = guaranteedEncounterForRoll(rollCount)
    var heroPulseTarget by remember { mutableStateOf(1f) }
    val heroScale by animateFloatAsState(
        targetValue = heroPulseTarget,
        animationSpec = tween(durationMillis = 180),
        label = "hero-token-pulse",
    )
    LaunchedEffect(currentCell) {
        heroPulseTarget = 1.22f
        delay(140)
        heroPulseTarget = 1f
    }
    val diceRotation by animateFloatAsState(
        targetValue = rollCount * 360f,
        animationSpec = tween(durationMillis = 520),
        label = "dice-roll",
    )

    BoxWithConstraints(
        modifier = modifier.background(Color(0xFF080B1D)),
    ) {
        val compact = maxHeight < 700.dp

        LoopBoard(
            mapLabel = mapLabel,
            currentCell = currentCell,
            heroScale = heroScale,
            isMoving = isMoving,
            boardLayout = boardLayout,
            activeSpecial = if (isMoving) null else activeSpecial,
            modifier = Modifier.fillMaxSize(),
        )

        BoardTopBar(
            level = level,
            hp = hp,
            maxHp = maxHp,
            xp = xp,
            xpTarget = xpTarget,
            rollCount = rollCount,
            gold = gold,
            onBack = onBack,
            onOpenSkills = onToggleSkillBook,
            compact = compact,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 10.dp)
                .background(RogNavyDeep.copy(alpha = 0.94f), RoundedCornerShape(22.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (loadoutSummary.isNotBlank()) Text(
                loadoutSummary, color = RogGold.copy(alpha = .92f), fontSize = 10.sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().testTag("rog_workshop_loadout"),
            )
            DiceActionRow(
                dieOne = lastDieOne,
                dieTwo = lastDieTwo,
                diceRotation = diceRotation,
                enabled = rollCount < FINAL_ROLL && !turnLocked,
                onRoll = onRoll,
                compact = compact,
            )
            Text(
                text = message,
                color = Color.White.copy(alpha = 0.84f),
                fontSize = if (compact) 10.sp else 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
    }

}

@Composable
private fun BoardTopBar(
    level: Int,
    hp: Int,
    maxHp: Int,
    xp: Int,
    xpTarget: Int,
    rollCount: Int,
    gold: Int,
    onBack: () -> Unit,
    onOpenSkills: () -> Unit,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(modifier, shape = RoundedCornerShape(21.dp), color = RogNavyDeep.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, RogGold.copy(alpha = 0.22f))) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TopHudCircleButton("‹", onBack, compact)
                Column(Modifier.weight(1f)) {
                    Text("ЛУННАЯ ЭКСПЕДИЦИЯ", color = RogInk, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text("Путь $rollCount / $FINAL_ROLL", color = Color(0xFFB5B3C4), fontSize = 10.sp)
                }
                Text("◈ $gold", color = RogGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                TopHudCircleButton("✧", onOpenSkills, compact)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(shape = RoundedCornerShape(10.dp), color = RogGold.copy(alpha = 0.14f)) {
                    Text("УР. $level", Modifier.padding(horizontal = 9.dp, vertical = 9.dp), color = RogGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    HudProgressLine("♥", "$hp / $maxHp", (hp.toFloat() / maxHp.coerceAtLeast(1)).coerceIn(0f, 1f), Color(0xFFE48D87), compact)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    HudProgressLine("✦", "$xp / $xpTarget ОП", (xp.toFloat() / xpTarget.coerceAtLeast(1)).coerceIn(0f, 1f), RogGold, compact)
                }
            }
        }
    }
}

@Composable
private fun TopHudCircleButton(symbol: String, onClick: () -> Unit, compact: Boolean) {
    Surface(
        modifier = Modifier
            .size(if (compact) 38.dp else 44.dp)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = Color(0xFF1B2033).copy(alpha = 0.78f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
        shadowElevation = 4.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(symbol, color = Color.White, fontSize = if (compact) 18.sp else 20.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun HudProgressLine(
    icon: String,
    label: String,
    progress: Float,
    fillColor: Color,
    compact: Boolean,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(icon, fontSize = if (compact) 13.sp else 15.sp)
        Spacer(Modifier.width(4.dp))
        Column(Modifier.weight(1f)) {
            Text(label, color = Color.White, fontSize = if (compact) 10.sp else 11.sp, fontWeight = FontWeight.Black)
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(if (compact) 5.dp else 6.dp),
                color = fillColor,
                trackColor = Color(0xFF36374F),
            )
        }
    }
}

@Composable
private fun SpecialEncounterCard(
    nextSpecial: Pair<Int, EncounterRank>?,
    rollCount: Int,
    compact: Boolean,
) {
    val (atRoll, rank) = nextSpecial ?: (FINAL_ROLL to EncounterRank.BOSS)
    val remaining = (atRoll - rollCount).coerceAtLeast(0)
    val danger = remaining <= 2
    Surface(
        modifier = Modifier.fillMaxWidth().height(if (compact) 50.dp else 58.dp),
        shape = RoundedCornerShape(17.dp),
        color = if (danger) Color(0xFF3A2638) else Color(0xFF2E2944),
        border = BorderStroke(1.dp, if (danger) Color(0xFFCC5964) else Color(0xFF8B68BC)),
        shadowElevation = 3.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier.size(if (compact) 36.dp else 44.dp),
                shape = CircleShape,
                color = if (danger) Color(0xFFE48D87) else Color(0xFFB9A5D2),
                border = BorderStroke(2.dp, Color.White.copy(alpha = 0.72f)),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(rank.icon, fontSize = if (compact) 18.sp else 22.sp)
                }
            }
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text("СЛЕДУЮЩАЯ ОСОБАЯ ВСТРЕЧА", color = Color(0xFFB5B3C4), fontSize = 10.sp, fontWeight = FontWeight.Black)
                Text(rank.title, color = RogInk, fontSize = if (compact) 12.sp else 14.sp, fontWeight = FontWeight.Black)
                Text(
                    if (remaining == 0) "Сейчас" else "через $remaining брос.",
                    color = if (danger) Color(0xFFE48D87) else Color(0xFFB9A5D2),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text("⚔", color = if (danger) Color(0xFFE48D87) else Color(0xFFB9A5D2), fontSize = 22.sp, fontWeight = FontWeight.Black)
        }
    }
}

private fun stageDrawable(kind: StageKind, mapLabel: String): Int {
    if (isDeadLakeBoard(mapLabel)) {
        return when (kind) {
            StageKind.START -> R.drawable.deadlake_cell_paw
            StageKind.NORMAL -> R.drawable.deadlake_cell_battle
            StageKind.TRAINING -> R.drawable.deadlake_cell_training
            StageKind.CAMP -> R.drawable.deadlake_cell_campfire
            StageKind.TREASURE -> R.drawable.deadlake_cell_treasure
            StageKind.GOLD -> R.drawable.deadlake_cell_gold
            StageKind.PORTAL -> R.drawable.deadlake_cell_portal_purple
            StageKind.ELIXIR -> R.drawable.deadlake_cell_elixir_round
            StageKind.SHOP -> R.drawable.deadlake_cell_magic
            StageKind.MAGIC_ORB -> R.drawable.deadlake_cell_magic_orb
        }
    }
    return when (kind) {
        StageKind.START -> R.drawable.ph_cell_paw
        StageKind.NORMAL -> R.drawable.ph_cell_battle
        StageKind.TRAINING -> R.drawable.ph_cell_training
        StageKind.CAMP -> R.drawable.ph_cell_campfire
        StageKind.TREASURE -> R.drawable.ph_cell_treasure
        StageKind.GOLD -> R.drawable.ph_cell_gold
        StageKind.PORTAL -> R.drawable.ph_cell_portal
        StageKind.ELIXIR -> R.drawable.ph_cell_elixir
        StageKind.SHOP -> R.drawable.ph_cell_shop
        StageKind.MAGIC_ORB -> R.drawable.ph_cell_magic_orb
    }
}

private fun specialCellDrawable(mapLabel: String): Int =
    if (isDeadLakeBoard(mapLabel)) R.drawable.deadlake_cell_crown else R.drawable.ph_cell_crown

@Composable
private fun LoopBoard(
    mapLabel: String,
    currentCell: Int,
    heroScale: Float,
    isMoving: Boolean,
    boardLayout: List<StageKind>,
    activeSpecial: EncounterRank?,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier.background(RogNavyDeep).graphicsLayer {
            clip = true
            shape = RoundedCornerShape(18.dp)
        },
    ) {
        val density = LocalDensity.current
        val boardWidth = maxWidth
        val boardHeight = maxHeight
        val widthPx = with(density) { boardWidth.toPx() }
        val heightPx = with(density) { boardHeight.toPx() }
        val routePoints = boardRoutePointsForMap(mapLabel)
        val targetPoint = routePoints.getOrElse(currentCell) { routePoints.first() }
        val cameraTargetX by animateFloatAsState(targetPoint.first, tween(if (isMoving) 240 else 620), label = "board-camera-x")
        val cameraTargetY by animateFloatAsState(targetPoint.second, tween(if (isMoving) 240 else 620), label = "board-camera-y")
        val cameraZoom by animateFloatAsState(if (isMoving) 1.45f else 1.72f, tween(580), label = "board-camera-zoom")
        val maxTranslationX = widthPx * (cameraZoom - 1f) * 0.5f
        val maxTranslationY = heightPx * (cameraZoom - 1f) * 0.5f
        val cameraTranslationX = (widthPx * 0.5f - (widthPx * 0.5f + (widthPx * cameraTargetX - widthPx * 0.5f) * cameraZoom))
            .coerceIn(-maxTranslationX, maxTranslationX)
        val cameraTranslationY = (heightPx * 0.55f - (heightPx * 0.5f + (heightPx * cameraTargetY - heightPx * 0.5f) * cameraZoom))
            .coerceIn(-maxTranslationY, maxTranslationY)
        Box(Modifier.fillMaxSize().graphicsLayer {
            transformOrigin = TransformOrigin.Center
            scaleX = cameraZoom
            scaleY = cameraZoom
            translationX = cameraTranslationX
            translationY = cameraTranslationY
        }) {
            Image(
                painterResource(R.drawable.moon_world),
                contentDescription = "Лунная карта · $mapLabel",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds,
            )
            // The route is rendered from the actual gameplay coordinates; the illustration contains no baked cells.
            Canvas(Modifier.fillMaxSize()) {
                (routePoints + routePoints.first()).zipWithNext().forEachIndexed { index, (from, to) ->
                    val start = Offset(size.width * from.first, size.height * from.second)
                    val end = Offset(size.width * to.first, size.height * to.second)
                    drawLine(Color(0xEE30394C), start, end, 14.dp.toPx(), StrokeCap.Round)
                    drawLine(Color(0x66575D71), start, end, 16.dp.toPx(), StrokeCap.Round)
                    drawLine(
                        if (index < currentCell) RogGold.copy(alpha = 0.65f) else Color(0x667E8397),
                        start, end, 1.2.dp.toPx(), StrokeCap.Round,
                    )
                }
            }
            val tileSize = (boardWidth * 0.067f).coerceIn(20.dp, 30.dp)
            val heroSize = tileSize * 2.05f
            routePoints.forEachIndexed { index, point ->
                val kind = boardLayout.getOrElse(index) { StageKind.NORMAL }
                val selected = index == currentCell
                val special = selected && activeSpecial != null
                val accent = when {
                    special -> Color(0xFFE48D87)
                    selected || index < currentCell -> RogGold
                    kind == StageKind.NORMAL -> Color(0xFFC18A8C)
                    kind == StageKind.CAMP || kind == StageKind.TRAINING -> Color(0xFF91B9A6)
                    kind == StageKind.PORTAL || kind == StageKind.MAGIC_ORB -> Color(0xFFB3A0D1)
                    else -> Color(0xFFB8AD91)
                }
                val symbol = if (special) "♛" else when (kind) {
                    StageKind.START -> "✦"
                    StageKind.NORMAL -> "⚔"
                    StageKind.TRAINING -> "↑"
                    StageKind.CAMP -> "♧"
                    StageKind.TREASURE -> "◇"
                    StageKind.GOLD -> "◈"
                    StageKind.PORTAL -> "◎"
                    StageKind.ELIXIR -> "+"
                    StageKind.SHOP -> "⌂"
                    StageKind.MAGIC_ORB -> "☽"
                }
                Box(
                    modifier = Modifier.zIndex(point.second)
                        .offset(boardWidth * point.first - tileSize / 2f, boardHeight * point.second - tileSize / 2f)
                        .size(tileSize),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawCircle(Color(0xFF151B2D), radius = size.minDimension * 0.47f)
                        drawCircle(accent.copy(alpha = if (selected) 1f else 0.75f), radius = size.minDimension * 0.45f, style = Stroke(1.1.dp.toPx()))
                        if (selected) drawCircle(accent.copy(alpha = 0.35f), radius = size.minDimension * 0.58f, style = Stroke(1.dp.toPx()))
                    }
                    Text(symbol, color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
            val animatedHeroX by animateFloatAsState(targetPoint.first, tween(240), label = "board-hero-x")
            val animatedHeroY by animateFloatAsState(targetPoint.second, tween(240), label = "board-hero-y")
            RogBoardFox(
                x = animatedHeroX, y = animatedHeroY, moving = isMoving,
                boardWidthPx = widthPx, boardHeightPx = heightPx,
                modifier = Modifier.zIndex(animatedHeroY + 0.2f)
                    .offset(boardWidth * animatedHeroX - heroSize / 2f, boardHeight * animatedHeroY - heroSize * 0.90f)
                    .size(heroSize).graphicsLayer {
                        scaleX = heroScale
                        scaleY = heroScale
                        rotationZ = if (isMoving) 2f else 0f
                    },
            )
        }
        // Soft framing keeps HUD text readable while the central playfield retains its slate colours.
        Spacer(Modifier.fillMaxSize().background(Brush.verticalGradient(
            0f to RogNavyDeep.copy(alpha = 0.72f),
            0.20f to Color.Transparent,
            0.76f to Color.Transparent,
            1f to RogNavyDeep.copy(alpha = 0.94f),
        )))
    }
}


@Composable
private fun DiceActionRow(
    dieOne: Int,
    dieTwo: Int,
    diceRotation: Float,
    enabled: Boolean,
    onRoll: () -> Unit,
    compact: Boolean,
) {
    val height = if (compact) 50.dp else 57.dp
    Row(
        modifier = Modifier.fillMaxWidth().height(height),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DiceFace(value = dieOne, rotation = diceRotation, modifier = Modifier.size(height))
        DiceFace(value = dieTwo, rotation = -diceRotation, modifier = Modifier.size(height))
        Button(
            onClick = onRoll,
            enabled = enabled,
            modifier = Modifier.weight(1f).fillMaxHeight().testTag("rog_board_roll"),
            colors = ButtonDefaults.buttonColors(
                containerColor = RogGold,
                contentColor = RogNavyDeep,
                disabledContainerColor = Color(0xFF45475A),
            ),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(2.dp, Color(0xFFE8AB68)),
        ) {
            Text(
                if (enabled) "БРОСИТЬ 2 КУБИКА" else "ЗАБЕГ ЗАВЕРШЁН",
                fontWeight = FontWeight.Black,
                fontSize = if (compact) 11.sp else 13.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun RogBoardFox(x: Float, y: Float, moving: Boolean, boardWidthPx: Float, boardHeightPx: Float, modifier: Modifier = Modifier) {
    val atlas = rememberMoonAtlas(R.drawable.moon_hero_motion)
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    val active = lifecycleState.isAtLeast(Lifecycle.State.RESUMED)
    val currentX by rememberUpdatedState(x)
    val currentY by rememberUpdatedState(y)
    val currentlyMoving by rememberUpdatedState(moving)
    var distance by remember { mutableFloatStateOf(0f) }
    var direction by remember { mutableIntStateOf(0) }
    var clock by remember { mutableFloatStateOf(0f) }
    var previousX by remember { mutableFloatStateOf(x) }
    var previousY by remember { mutableFloatStateOf(y) }
    LaunchedEffect(active) {
        if (!active) return@LaunchedEffect
        var previousTime = 0L
        while (isActive) {
            withFrameNanos { now ->
                if (previousTime != 0L) clock += ((now - previousTime) / 1_000_000_000f).coerceIn(0f, .2f)
                previousTime = now
                val dx = (currentX - previousX) * boardWidthPx
                val dy = (currentY - previousY) * boardHeightPx
                if (currentlyMoving && abs(dx) + abs(dy) > .05f) {
                    direction = if (abs(dx) > abs(dy)) { if (dx > 0) 1 else 3 } else { if (dy > 0) 0 else 2 }
                    distance += hypot(dx, dy)
                }
                previousX = currentX; previousY = currentY
            }
            delay(16L)
        }
    }
    Canvas(modifier) {
        val h = size.minDimension * .98f
        val foot = Offset(size.width / 2f, size.height * .9f)
        val frame = if (moving && active) PresentationMotion.distanceWalkFrame(distance, (h * 1.3f).coerceAtLeast(1f)) else 0
        drawOval(Color(0x66070B16), topLeft = foot - Offset(h * .23f, h * .035f), size = androidx.compose.ui.geometry.Size(h * .46f, h * .07f))
        drawMoonHero(atlas, foot - Offset(0f, h * .42f), h, direction = direction, frame = frame, columns = 8,
            scaleX = 1f + sin(clock * 2.2f) * .004f, scaleY = 1f + sin(clock * 2.2f) * .009f)
    }
}

@Composable
private fun DiceFace(value: Int, rotation: Float, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.graphicsLayer { rotationZ = rotation },
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFEAE4D8),
        border = BorderStroke(1.dp, RogGold.copy(alpha = 0.7f)),
        shadowElevation = 5.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (value !in 1..6) {
                Text("?", color = RogNavyDeep, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            } else Canvas(Modifier.fillMaxSize().padding(11.dp)) {
                val pips = when (value) {
                    1 -> listOf(0.5f to 0.5f)
                    2 -> listOf(0.18f to 0.18f, 0.82f to 0.82f)
                    3 -> listOf(0.18f to 0.18f, 0.5f to 0.5f, 0.82f to 0.82f)
                    4 -> listOf(0.18f to 0.18f, 0.82f to 0.18f, 0.18f to 0.82f, 0.82f to 0.82f)
                    5 -> listOf(0.18f to 0.18f, 0.82f to 0.18f, 0.5f to 0.5f, 0.18f to 0.82f, 0.82f to 0.82f)
                    else -> listOf(0.18f to 0.18f, 0.82f to 0.18f, 0.18f to 0.5f, 0.82f to 0.5f, 0.18f to 0.82f, 0.82f to 0.82f)
                }
                pips.forEach { (x, y) -> drawCircle(RogNavyDeep, radius = size.minDimension * 0.095f, center = Offset(size.width * x, size.height * y)) }
            }
        }
    }
}

@Composable
private fun BoardBottomNav(skillCount: Int, compact: Boolean) {
    val items = listOf(
        Triple("⚔", "Бой", false),
        Triple("❤", "Лечение", false),
        Triple("🔥", "Костёр", false),
        Triple("✦", "Удача", false),
        Triple("🗺", "Забег", true),
    )
    Surface(
        modifier = Modifier.fillMaxWidth().height(if (compact) 42.dp else 48.dp),
        shape = RoundedCornerShape(17.dp),
        color = RogNavyDeep,
        border = BorderStroke(1.dp, RogGold.copy(alpha = 0.65f)),
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = 3.dp), verticalAlignment = Alignment.CenterVertically) {
            items.forEach { (icon, label, selected) ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(icon, fontSize = if (compact) 13.sp else 15.sp)
                    Text(
                        if (selected) "$label · $skillCount" else label,
                        color = if (selected) Color(0xFF8FE99F) else Color(0xFFC6D7E3),
                        fontSize = if (compact) 10.sp else 11.sp,
                        fontWeight = if (selected) FontWeight.Black else FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun SkillChoiceScreen(
    title: String,
    subtitle: String,
    choices: List<SkillDef>,
    ownedSkills: List<OwnedSkill>,
    onPick: (SkillDef) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    GameCard(modifier = modifier) {
        Text(title, color = RogLeather, fontWeight = FontWeight.Black, fontSize = 16.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Text(subtitle, color = RogInk.copy(alpha = 0.78f), fontSize = 10.sp, textAlign = TextAlign.Center, lineHeight = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            choices.forEachIndexed { choiceIndex, skill ->
                val oldLevel = ownedSkills.firstOrNull { it.id == skill.id }?.level
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rog_skill_pick_$choiceIndex")
                        .clickable { onPick(skill) },
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF292C43),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(skill.icon, fontSize = 21.sp)
                        Spacer(Modifier.width(7.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(skill.name, color = RogInk, fontWeight = FontWeight.Black, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(skill.description, color = Color(0xFFB5B3C4), fontSize = 10.sp, lineHeight = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.width(6.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(skill.rarity.title, color = skill.rarity.color, fontSize = 10.sp, fontWeight = FontWeight.Black, maxLines = 1)
                            Text(
                                oldLevel?.let { "ур. $it → ${(it + 1).coerceAtMost(5)}" } ?: "Взять",
                                color = RogInk.copy(alpha = 0.64f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
        Text("Нажмите на навык, чтобы выбрать", color = RogInk.copy(alpha = 0.46f), fontSize = 10.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
    }
}

@Composable
private fun BonusOfferScreen(onAccept: () -> Unit, onSkip: () -> Unit, modifier: Modifier = Modifier) {
    GameCard(modifier = modifier, centered = true) {
        Text("✨", fontSize = 62.sp)
        Text("БОНУСНОЕ ИСПЫТАНИЕ", color = Color(0xFFB9A5D2), fontSize = 20.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
        Text(
            "Короткое добровольное упражнение может дать способность. Пропуск всегда разрешён и не создаёт штрафов.",
            color = RogInk,
            textAlign = TextAlign.Center,
            fontSize = 11.sp,
            lineHeight = 15.sp,
        )
        Text("Остановитесь при боли, головокружении или дискомфорте.", color = Color(0xFFE1AD8F), fontSize = 10.sp, textAlign = TextAlign.Center)
        Button(onClick = onAccept, modifier = Modifier.fillMaxWidth().height(50.dp), colors = ButtonDefaults.buttonColors(containerColor = RogGreen)) {
            Text("ПРОЙТИ ИСПЫТАНИЕ", fontWeight = FontWeight.Black)
        }
        OutlinedButton(onClick = onSkip, modifier = Modifier.fillMaxWidth().height(46.dp), border = BorderStroke(1.dp, RogLeather)) {
            Text("ПРОПУСТИТЬ БЕЗ ШТРАФА", color = RogLeather, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun BonusRollScreen(
    dieRoll: Int,
    exercise: RogExercise?,
    skill: SkillDef?,
    rarity: SkillRarity,
    onRoll: () -> Unit,
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GameCard(modifier = modifier, centered = true) {
        Text("КУБИК ИСПЫТАНИЯ", color = RogLeather, fontSize = 19.sp, fontWeight = FontWeight.Black)
        if (dieRoll <= 0 || exercise == null || skill == null) {
            DiceFace(value = 0, rotation = 0f, modifier = Modifier.size(90.dp))
            Text("Кубик определяет короткое безопасное испытание и редкость награды. Для планки: 35–60 секунд.", color = RogInk, textAlign = TextAlign.Center, fontSize = 11.sp)
            Button(onClick = onRoll, modifier = Modifier.fillMaxWidth().height(52.dp), colors = ButtonDefaults.buttonColors(containerColor = RogGreen)) {
                Text("БРОСИТЬ 1 КУБИК", fontWeight = FontWeight.Black)
            }
        } else {
            Surface(modifier = Modifier.size(96.dp), shape = RoundedCornerShape(24.dp), color = Color.White, border = BorderStroke(3.dp, rarity.color), shadowElevation = 7.dp) {
                Box(contentAlignment = Alignment.Center) { Text(dieRoll.toString(), color = rarity.color, fontSize = 54.sp, fontWeight = FontWeight.Black) }
            }
            val challengeText = if (exercise == RogExercise.PLANK) {
                "${exercise.icon} ${exercise.title}: ${plankSecondsForDie(dieRoll)} сек."
            } else {
                "${exercise.icon} ${exercise.title}: $dieRoll повтор."
            }
            Text(challengeText, color = RogInk, fontWeight = FontWeight.Black, fontSize = 14.sp)
            Text("Награда: ${skill.icon} ${skill.name}", color = rarity.color, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, maxLines = 2)
            Button(onClick = onStart, modifier = Modifier.fillMaxWidth().height(52.dp), colors = ButtonDefaults.buttonColors(containerColor = rarity.color)) {
                Text("НАЧАТЬ", color = Color(0xFF07111B), fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
private fun ExerciseScreen(
    exercise: RogExercise,
    reps: Int,
    targetReps: Int,
    seconds: Int,
    running: Boolean,
    rewardRarity: SkillRarity,
    onStart: () -> Unit,
    onRepDetected: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GameCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(exercise.icon, fontSize = 31.sp)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(exercise.title, color = RogInk, fontSize = 16.sp, fontWeight = FontWeight.Black)
                Text(
                    if (exercise == RogExercise.PLANK) "Таймер идёт только при правильной позе" else "Локальный камерный трекер · максимум 90 секунд",
                    color = Color(0xFFB5B3C4),
                    fontSize = 10.sp
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(String.format("%02d:%02d", seconds / 60, seconds % 60), color = if (seconds < 15) Color(0xFFE48D87) else Color(0xFFA7BFD0), fontSize = 21.sp, fontWeight = FontWeight.Black)
                Text(
                    if (exercise == RogExercise.PLANK) "$reps / $targetReps сек" else "$reps / $targetReps",
                    color = rewardRarity.color,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
        LinearProgressIndicator(
            progress = { (reps.toFloat() / targetReps.coerceAtLeast(1)).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(7.dp),
            color = rewardRarity.color,
            trackColor = Color(0xFF36374F),
        )
        RogExerciseTracker(
            exercise = exercise,
            running = running,
            onStart = onStart,
            onRepDetected = onRepDetected,
            onFinish = onFinish,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        )
    }
}

@Composable
private fun BonusRewardScreen(skill: SkillDef, exercise: RogExercise, reps: Int, onCollect: () -> Unit, modifier: Modifier = Modifier) {
    GameCard(modifier = modifier, centered = true) {
        Text("${skill.rarity.title.uppercase()} НАВЫК", color = skill.rarity.color, fontSize = 20.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
        Text(skill.icon, fontSize = 70.sp)
        Text(skill.name, color = RogInk, fontSize = 19.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
        Text(skill.description, color = Color(0xFFB5B3C4), textAlign = TextAlign.Center, fontSize = 11.sp, lineHeight = 15.sp)
        Text(
            if (exercise == RogExercise.PLANK) "Испытание выполнено: $reps секунд планки." else "Испытание выполнено: $reps повтор.",
            color = skill.rarity.color,
            fontWeight = FontWeight.Black,
            fontSize = 10.sp
        )
        Button(onClick = onCollect, modifier = Modifier.fillMaxWidth().height(52.dp), colors = ButtonDefaults.buttonColors(containerColor = skill.rarity.color)) {
            Text("ПОЛУЧИТЬ НАВЫК", color = Color(0xFF07111B), fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun VictoryScreen(enemyNames: String, xpReward: Int, healReward: Int, goldReward: Int, stage: Int, onContinue: () -> Unit, modifier: Modifier = Modifier) {
    GameCard(modifier = modifier, centered = true) {
        Text("ПОБЕДА", color = Color(0xFF91B9A6), fontSize = 24.sp, fontWeight = FontWeight.Black)
        MoonFoxArt(Modifier.size(104.dp))
        Text("Группа повержена", color = RogInk, fontWeight = FontWeight.Black, fontSize = 15.sp)
        Text(enemyNames, color = Color(0xFFB5B3C4), textAlign = TextAlign.Center, fontSize = 10.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
        Text("Клетка $stage · +$xpReward опыта · +$goldReward золота${if (healReward > 0) " · +$healReward HP" else ""}", color = RogLeather, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
        Button(onClick = onContinue, modifier = Modifier.fillMaxWidth().height(50.dp), colors = ButtonDefaults.buttonColors(containerColor = RogGreen)) {
            Text("ПРОДОЛЖИТЬ", fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun GameOverScreen(stage: Int, onRestart: () -> Unit, modifier: Modifier = Modifier) {
    GameCard(modifier = modifier, centered = true) {
        Text("ЭКСПЕДИЦИЯ ЗАВЕРШЕНА", color = Color(0xFFE48D87), fontSize = 21.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
        MoonFoxArt(Modifier.size(104.dp), echo = true)
        Text("Забег завершён на клетке $stage.", color = RogInk, textAlign = TextAlign.Center)
        Text("Собранная метапрогрессия PawHero остаётся сохранённой.", color = Color(0xFFB5B3C4), fontSize = 10.sp, textAlign = TextAlign.Center)
        Button(onClick = onRestart, modifier = Modifier.fillMaxWidth().height(50.dp), colors = ButtonDefaults.buttonColors(containerColor = RogGreen)) {
            Text("НОВЫЙ ЗАБЕГ", fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun RunCompleteScreen(level: Int, skillCount: Int, onRestart: () -> Unit, modifier: Modifier = Modifier) {
    GameCard(modifier = modifier, centered = true) {
        Text("РАЗЛОМ ПОБЕЖДЁН", color = Color(0xFFE8AB68), fontSize = 23.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
        MoonFoxArt(Modifier.size(112.dp))
        Text("Главный босс побеждён после $FINAL_ROLL бросков.", color = RogInk, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
        Text("Финальный уровень: $level · способностей: $skillCount", color = Color(0xFFA7BFD0), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
        Button(onClick = onRestart, modifier = Modifier.fillMaxWidth().height(50.dp), colors = ButtonDefaults.buttonColors(containerColor = RogGreen)) {
            Text("НОВАЯ ЭКСПЕДИЦИЯ", fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun BoardModalOverlay(
    visible: Boolean,
    widthFraction: Float = 0.88f,
    heightFraction: Float = 0.68f,
    maxCardWidth: Dp = 360.dp,
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(180)) + scaleIn(initialScale = 0.92f, animationSpec = tween(220)),
        exit = fadeOut(animationSpec = tween(140)) + scaleOut(targetScale = 0.96f, animationSpec = tween(180)),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(RogNavyDeep.copy(alpha = 0.76f))
                // Consume taps on the modal scrim so they never reach the board
                // (especially the dice button underneath the modal card).
                .clickable { },
            contentAlignment = Alignment.Center,
        ) {
            val requestedModalWidth = maxWidth * widthFraction
            val modalWidth = if (requestedModalWidth <= maxCardWidth) requestedModalWidth else maxCardWidth
            val modalHeight = (maxHeight * heightFraction).coerceAtLeast(340.dp).coerceAtMost(maxHeight * 0.88f)
            Box(
                modifier = Modifier
                    .width(modalWidth)
                    .height(modalHeight),
            ) {
                content()
            }
        }
    }
}

@Composable
private fun SkillBookContent(
    ownedSkills: List<OwnedSkill>,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    GameCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("📖 КНИГА СПОСОБНОСТЕЙ", color = RogLeather, fontWeight = FontWeight.Black, fontSize = 16.sp, modifier = Modifier.weight(1f))
            OutlinedButton(onClick = onClose, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)) {
                Text("Закрыть", fontSize = 10.sp)
            }
        }
        if (ownedSkills.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Пока нет изученных навыков.", color = RogInk, textAlign = TextAlign.Center)
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ownedSkills.sortedBy { it.id }.forEach { owned ->
                    val skill = skillCatalog.firstOrNull { it.id == owned.id } ?: return@forEach
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF292C43),
                        border = BorderStroke(1.dp, skill.rarity.color.copy(alpha = 0.85f)),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(skill.icon, fontSize = 22.sp)
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(skill.name, color = RogInk, fontWeight = FontWeight.Black, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${skill.rarity.title} · ур. ${owned.level}", color = skill.rarity.color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text(skill.description, color = Color(0xFFB5B3C4), fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GameCard(
    modifier: Modifier = Modifier,
    centered: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = RogWarmSurface,
        border = BorderStroke(1.dp, RogGold.copy(alpha = 0.3f)),
        shadowElevation = 5.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (centered) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(14.dp),
            horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
            verticalArrangement = if (centered) Arrangement.spacedBy(8.dp, Alignment.CenterVertically) else Arrangement.spacedBy(7.dp),
            content = content,
        )
    }
}

@Composable
private fun CompactStatPill(
    label: String,
    value: String,
    dark: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF292C43),
        border = BorderStroke(1.dp, if (dark) Color.White.copy(alpha = 0.18f) else Color(0xFF55536E)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(label, color = if (dark) Color(0xFFBFD3DF) else Color(0xFFB5B3C4), fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(value, color = if (dark) Color.White else RogInk, fontWeight = FontWeight.Black, fontSize = 10.sp, maxLines = 1)
        }
    }
}

@Composable
private fun PortalOfferScreen(onEnter: () -> Unit, onSkip: () -> Unit, modifier: Modifier = Modifier) {
    GameCard(modifier = modifier, centered = true) {
        Text("🌀", fontSize = 38.sp)
        Text("НЕИЗВЕСТНЫЙ ПОРТАЛ", color = RogInk, fontWeight = FontWeight.Black, fontSize = 16.sp, textAlign = TextAlign.Center)
        Text("Случайное событие. Результат неизвестен.", color = RogInk.copy(alpha = 0.72f), textAlign = TextAlign.Center, fontSize = 10.sp)
        Button(onClick = onEnter, modifier = Modifier.fillMaxWidth().height(40.dp), contentPadding = PaddingValues(vertical = 0.dp)) { Text("ВОЙТИ", fontSize = 10.sp, fontWeight = FontWeight.Black) }
        OutlinedButton(onClick = onSkip, modifier = Modifier.fillMaxWidth().height(38.dp), contentPadding = PaddingValues(vertical = 0.dp)) { Text("ПРОЙТИ МИМО", fontSize = 10.sp) }
    }
}

@Composable
private fun ElixirChoiceScreen(onHeal: () -> Unit, onMaxHp: () -> Unit, modifier: Modifier = Modifier) {
    GameCard(modifier = modifier, centered = true) {
        Text("🧪", fontSize = 38.sp)
        Text("ЭЛИКСИР", color = RogInk, fontWeight = FontWeight.Black, fontSize = 16.sp, textAlign = TextAlign.Center)
        Text("Выберите один эффект", color = RogInk.copy(alpha = 0.66f), fontSize = 10.sp)
        Button(onClick = onHeal, modifier = Modifier.fillMaxWidth().height(40.dp), contentPadding = PaddingValues(vertical = 0.dp)) { Text("❤️ ВОССТАНОВИТЬ 40% HP", fontSize = 10.sp, fontWeight = FontWeight.Black) }
        OutlinedButton(onClick = onMaxHp, modifier = Modifier.fillMaxWidth().height(40.dp), contentPadding = PaddingValues(vertical = 0.dp)) { Text("🛡 +12 MAX HP", fontSize = 10.sp, fontWeight = FontWeight.Black) }
    }
}

private fun shopPrice(skill: SkillDef, owned: Boolean): Int = when (skill.rarity) {
    SkillRarity.BASIC -> if (owned) 150 else 200
    SkillRarity.RARE -> if (owned) 275 else 350
    SkillRarity.EPIC -> if (owned) 425 else 550
    SkillRarity.MYTHIC -> if (owned) 650 else 850
}

@Composable
private fun ShopScreen(
    choices: List<SkillDef>,
    ownedSkills: List<OwnedSkill>,
    gold: Int,
    onBuy: (SkillDef, Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    GameCard(modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("🍀 МАГАЗИН НАВЫКОВ", color = RogInk, fontWeight = FontWeight.Black, fontSize = 16.sp, modifier = Modifier.weight(1f))
            Text("🪙 $gold", color = RogLeather, fontWeight = FontWeight.Black, fontSize = 10.sp)
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            choices.forEach { skill ->
                val currentLevel = ownedSkills.firstOrNull { it.id == skill.id }?.level ?: 0
                val owned = currentLevel > 0
                val maxed = currentLevel >= 5
                val price = shopPrice(skill, owned)
                val canBuy = !maxed && gold >= price
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = canBuy) { onBuy(skill, price) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (canBuy) Color(0xFF292C43) else Color(0xFF202337),
                ) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 9.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(skill.icon, fontSize = 21.sp)
                        Spacer(Modifier.width(7.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(skill.name, color = RogInk, fontWeight = FontWeight.Black, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                when {
                                    maxed -> "Максимальный уровень"
                                    owned -> "${skill.rarity.title} · ур. $currentLevel → ${currentLevel + 1}"
                                    else -> skill.rarity.title
                                },
                                color = skill.rarity.color,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                        Text(
                            if (maxed) "MAX" else "🪙 $price",
                            color = if (canBuy || maxed) RogLeather else RogInk.copy(alpha = 0.42f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        OutlinedButton(
            onClick = onClose,
            modifier = Modifier.fillMaxWidth().height(40.dp),
            contentPadding = PaddingValues(vertical = 0.dp)
        ) { Text("ЗАКРЫТЬ", fontSize = 10.sp, fontWeight = FontWeight.Black) }
    }
}
