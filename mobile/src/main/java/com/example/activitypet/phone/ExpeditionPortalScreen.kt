package com.example.activitypet.phone

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.activitypet.engine.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

/** One selected map is one attempt. Only settlement state and a terminal result are durable. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun ExpeditionPortalScreen(
    repository: PhoneRepository,
    generation: Long,
    onBack: () -> Unit,
    onSettlement: () -> Unit,
) {
    val context = LocalContext.current
    val state by repository.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val store = remember { ExpeditionResultStore(context) }
    val legacyStore = remember { SurvivorResultStore(context) }
    var stored by remember { mutableStateOf(runCatching { store.load() }) }
    var legacy by remember { mutableStateOf(runCatching { legacyStore.load() }) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var preparationRetry by remember { mutableStateOf<String?>(null) }
    var running by remember { mutableStateOf(false) }
    var practice by remember { mutableStateOf(false) }
    var practiceRunning by remember { mutableStateOf(false) }
    var practiceBoss by remember { mutableStateOf(SurvivorWorldRules.bossIds.first()) }
    var practiceAttempt by remember { mutableIntStateOf(0) }
    var runId by remember { mutableStateOf("") }
    var runLevel by remember { mutableIntStateOf(1) }
    var prepared by remember { mutableStateOf<WorkshopRunPreparation?>(null) }
    var engineSnapshot by remember { mutableStateOf<EngineResult?>(null) }
    var metaSnapshot by remember { mutableStateOf<RpgMetaState?>(null) }
    var echoSnapshot by remember { mutableStateOf<ExpeditionEcho?>(null) }
    val campaign = ExpeditionRules.normalizeCampaign(state.expedition)
    val engine = remember(state.profile, state.stats, state.progress) {
        PetGameEngine.evaluateDay(state.profile, state.stats, state.progress)
    }
    val ru = state.language == AppLanguage.RU

    fun refresh() {
        stored = runCatching { store.load() }
        legacy = runCatching { legacyStore.load() }
    }
    fun commitResult(result: ExpeditionResult, stage: Boolean): Boolean =
        repository.withProgressGeneration(generation) {
            if (result.generation != generation || stage && !store.stage(result)) return@withProgressGeneration false
            repository.finishExpedition(result) != ProgressWriteResult.FAILED && store.clear(result.runId)
        }
    // A previous version's terminal reward is recovered, never silently discarded on upgrade.
    fun commitLegacy(result: SurvivorPendingResult): Boolean = repository.withProgressGeneration(generation) {
        if (result.generation != generation) return@withProgressGeneration false
        val m = result.resources
        val applied = repository.saveRpgRun(result.bestTimeSeconds, result.kills, result.crystals, result.wave,
            wood = m[0], slime = m[1], stone = m[2], ironScrap = m[3], runeDust = m[4],
            spiritShard = m[5], toxicSpores = m[6], graveBone = m[7], wardenSeal = m[8],
            swampHeart = m[9], lichSigil = m[10], ratLordDefeated = result.ratLordDefeated,
            moonfangHunterDefeated = result.moonfangHunterDefeated,
            consumedPotionIds = result.consumedPotionIds, rewardId = "${result.runId}:complete",
            fallenHero = result.fallenHero, defeatedEchoId = result.defeatedEchoId)
        applied != ProgressWriteResult.FAILED && legacyStore.clear(result.runId)
    }
    val pending = stored.getOrNull()?.pending
    val oldPending = legacy.getOrNull()?.pending
    LaunchedEffect(pending?.runId, oldPending?.runId) {
        if (pending == null && oldPending == null) return@LaunchedEffect
        saving = true
        val success = withContext(Dispatchers.IO) {
            runCatching { if (pending != null) commitResult(pending, false) else commitLegacy(oldPending!!) }.getOrDefault(false)
        }
        saving = false
        refresh()
        if (success && pending != null) onSettlement()
        else message = if (success) {
            if (ru) "Результат предыдущего путешествия сохранён." else "The previous adventure result was recovered."
        } else if (ru) "Результат ждёт сохранения. Освободи место и повтори попытку." else "The result is pending. Free some storage and retry."
    }

    if (practiceRunning) {
        key(practiceAttempt) {
            val practiceEngine = remember { engine }
            val practiceMeta = remember { WorkshopRules.normalize(state.rpgMeta) }
            SpiritSurvivorScreen(practiceEngine, practiceMeta,
                onSelectSpirit = {}, onSaveRun = { _, _, _, _, _, _, _, _, _, _ -> false },
                onRunActiveChange = { if (!it) practiceRunning = false }, startInRun = true,
                selectedMap = when (practiceBoss) {
                    "BANSHI", "RUNE_LICH" -> RpgMapSelection.DEAD_LAKE
                    "SWAMP_MATRIARCH" -> RpgMapSelection.SWAMP
                    "GRAVE_WARDEN" -> RpgMapSelection.HOLLOW
                    "RAT_LORD" -> RpgMapSelection.NIGHTMARE
                    else -> RpgMapSelection.BALANCED
                }, practiceBossId = practiceBoss)
        }
    } else if (practice) {
        SurvivorPracticeRoster(practiceBoss, { practiceBoss = it },
            { practiceAttempt++; practiceRunning = true }, { practice = false })
    } else if (running && prepared != null) {
        key(runId) {
            SpiritSurvivorScreen(engineSnapshot ?: engine, metaSnapshot ?: state.rpgMeta,
                workshopPreparation = prepared, onSelectSpirit = repository::selectSpirit,
                onSaveRun = { _, _, _, _, _, _, _, _, _, _ -> false },
                onRunActiveChange = { active -> if (!active) { running = false; refresh() } },
                startInRun = true,
                selectedMap = RpgMapSelection.entries.firstOrNull { it.name == ExpeditionRules.level(runLevel).biomeId }
                    ?: RpgMapSelection.BALANCED,
                expeditionLevel = runLevel, expeditionEcho = echoSnapshot,
                expeditionRunId = runId, expeditionGeneration = generation,
                onExpeditionFinished = { result ->
                    val success = withContext(Dispatchers.IO) { runCatching { commitResult(result, true) }.getOrDefault(false) }
                    if (success) refresh()
                    success
                },
                onReturnToSettlement = onSettlement,
            )
        }
    } else {
        BackHandler(onBack = onBack)
        val interrupted = stored.getOrNull()?.takeIf { it.pending == null }?.activeRunId
        val oldInterrupted = legacy.getOrNull()?.takeIf { it.pending == null }?.activeRunId
        val canStart = !saving && stored.isSuccess && legacy.isSuccess && interrupted == null &&
            oldInterrupted == null && pending == null && oldPending == null
        fun start(retry: Boolean) {
            if (saving) return
            if (!retry && !canStart) return
            val id = if (retry) preparationRetry ?: return else UUID.randomUUID().toString()
            val level = if (retry) stored.getOrNull()?.levelId ?: campaign.selectedLevelId else campaign.selectedLevelId
            saving = true
            scope.launch {
                val snapshotEngine = engine
                val snapshotMeta = WorkshopRules.normalize(state.rpgMeta)
                val snapshotEcho = campaign.latestEcho
                val next = withContext(Dispatchers.IO) {
                    runCatching {
                        var value: WorkshopRunPreparation? = null
                        val accepted = repository.withProgressGeneration(generation) {
                            if (!retry && !store.start(id, generation, level)) return@withProgressGeneration false
                            val marker = store.load()
                            if (marker.activeRunId != id || marker.generation != generation || marker.levelId != level || marker.pending != null)
                                return@withProgressGeneration false
                            value = repository.beginWorkshopRun(id)
                            value != null
                        }
                        value.takeIf { accepted }
                    }.getOrNull()
                }
                saving = false
                if (next != null) {
                    runId = id; runLevel = level; prepared = next
                    engineSnapshot = snapshotEngine; metaSnapshot = snapshotMeta; echoSnapshot = snapshotEcho
                    preparationRetry = null; message = null; running = true
                } else {
                    refresh()
                    preparationRetry = id.takeIf { stored.getOrNull()?.activeRunId == id }
                    message = if (ru) "Подготовка не сохранена. Повтор не спишет зелье дважды." else "Preparation was not saved. A retry will not charge the potion twice."
                }
            }
        }
        ExpeditionLevelLobby(campaign, state.rpgMeta, engine.scores.dailyScore, canStart,
            onSelect = { level -> if (!saving && repository.selectExpeditionLevel(level) == ProgressWriteResult.FAILED)
                message = if (ru) "Не удалось сохранить выбор уровня." else "Could not save the selected level." },
            onStart = { start(false) }, onPractice = { practice = true }, onBack = onBack)
        if (stored.isFailure || legacy.isFailure || interrupted != null || oldInterrupted != null || pending != null || oldPending != null || message != null) {
            val retry = preparationRetry != null && preparationRetry == interrupted
            AlertDialog(
                modifier = Modifier.semantics { testTagsAsResourceId = true },
                onDismissRequest = { if (canStart) message = null },
                title = { Text(if (ru) when {
                    stored.isFailure || legacy.isFailure -> "Не удалось прочитать результат"
                    pending != null || oldPending != null -> "Сохранение результата"
                    retry -> "Подготовка путешествия"
                    interrupted != null || oldInterrupted != null -> "Карта прервана"
                    else -> "Путешествие"
                } else "Adventure") },
                text = { Text(message ?: if (ru)
                    "Продолжить незавершённую карту нельзя: сохранение — только в поселении. Начни этот уровень заново. Уже завершённые уровни и прежнее снаряжение сохранены. Находки закрытой незавершённой карты не начисляются."
                    else "Maps save only at the settlement. Restart this level; completed maps and permanent equipment are retained. Unfinished closed-map finds are not awarded.") },
                confirmButton = { TextButton(enabled = !saving, modifier = Modifier.testTag("expedition_interrupted_ack"), onClick = {
                    when {
                        stored.isFailure || legacy.isFailure -> onBack()
                        pending != null || oldPending != null -> {
                            saving = true
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) { runCatching {
                                    if (pending != null) commitResult(pending, false) else commitLegacy(oldPending!!)
                                }.getOrDefault(false) }
                                saving = false; refresh()
                                if (ok && pending != null) onSettlement()
                                else message = if (ok) null else if (ru) "Сохранение не выполнено. Повтори попытку." else "Save failed. Retry."
                            }
                        }
                        retry -> start(true)
                        interrupted != null || oldInterrupted != null -> {
                            val ok = repository.withProgressGeneration(generation) {
                                (interrupted == null || store.clear(interrupted)) &&
                                    (oldInterrupted == null || legacyStore.clear(oldInterrupted))
                            }
                            refresh(); message = if (ok) null else if (ru) "Не удалось закрыть прерванную карту." else "Could not close the interrupted map."
                        }
                        else -> message = null
                    }
                }) { Text(if (ru) if (retry || pending != null || oldPending != null) "Повторить" else "Понятно" else "Continue") } },
                dismissButton = { TextButton(onClick = onBack) { Text(if (ru) "В поселение" else "Settlement") } },
            )
        }
    }
}

@Composable
private fun ExpeditionLevelLobby(campaign: ExpeditionCampaignState, meta: RpgMetaState, dailyScore: Int,
    canStart: Boolean, onSelect: (Int) -> Unit, onStart: () -> Unit, onPractice: () -> Unit, onBack: () -> Unit) {
    val ru = LocalAppLanguage.current == AppLanguage.RU
    val chosen = ExpeditionRules.level(campaign.selectedLevelId)
    LazyColumn(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF171321), Color(0xFF2C203A), Color(0xFF171321))))
        .statusBarsPadding().navigationBarsPadding().testTag("expedition_lobby"),
        contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = onBack, modifier = Modifier.testTag("expedition_back")) {
                    Text(if (ru) "‹ Поселение" else "‹ Settlement", color = StoryPalette.Cream)
                }
                Text("PAWHERO", color = StoryPalette.Gold, fontFamily = FontFamily.Serif, letterSpacing = 3.sp)
            }
        }
        item {
            StoryGameSurface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                Box(Modifier.fillMaxWidth().height(170.dp)) {
                    Image(painterResource(R.drawable.moon_world), null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
                    Box(Modifier.matchParentSize().background(Brush.horizontalGradient(listOf(StoryPalette.Ink, StoryPalette.Ink.copy(alpha = .28f)))))
                    MoonFoxArt(Modifier.align(Alignment.BottomEnd).size(140.dp), animated = true)
                    Column(Modifier.padding(18.dp).fillMaxWidth(.70f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(if (ru) "ПО ТУ СТОРОНУ ПОРТАЛА" else "BEYOND THE PORTAL", color = StoryPalette.Gold, fontSize = 10.sp)
                        Text(if (ru) chosen.titleRu else chosen.titleEn, color = StoryPalette.Cream, fontFamily = FontFamily.Serif,
                            fontSize = 25.sp, lineHeight = 29.sp, fontWeight = FontWeight.Bold)
                        Text(if (ru) "Сила духа: $dailyScore" else "Spirit strength: $dailyScore", color = StoryPalette.Muted, fontSize = 12.sp)
                    }
                }
            }
        }
        item {
            StoryActionButton(if (ru) "Открыть портал · Уровень ${chosen.id}" else "Open portal · Level ${chosen.id}", onStart,
                Modifier.fillMaxWidth().testTag("expedition_start"), enabled = canStart)
        }
        item {
            StoryGameSurface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(if (ru) "Одна карта — один забег" else "One map — one expedition", color = StoryPalette.Gold, fontWeight = FontWeight.Bold)
                    Text(if (ru) "Исследуй шесть входов. Собери ${chosen.sealQuota} печати из разных зон, победи стража и войди в обратный портал, когда будешь готов."
                        else "Discover six entrances. Earn ${chosen.sealQuota} seals from different zones, defeat the guardian and enter the return portal when ready.",
                        color = StoryPalette.Cream, fontSize = 12.sp, lineHeight = 18.sp)
                    Text(if (ru) "Без лимита времени · одна повторная зачистка каждой зоны · сохранение в поселении"
                        else "No time limit · one zone replay · saves at the settlement", color = StoryPalette.Muted, fontSize = 11.sp, lineHeight = 16.sp)
                }
            }
        }
        item {
            StoryGameSurface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(if (ru) "Снаряжение и зелье" else "Equipment and potion", color = StoryPalette.Gold, fontWeight = FontWeight.Bold)
                    Text(survivorWorkshopPreview(meta), color = StoryPalette.Cream, fontSize = 12.sp, lineHeight = 18.sp)
                    Text(if (ru) "Собранные материалы сохраняются после поражения. Печати и временные умения начинаются заново на каждой карте."
                        else "Collected materials survive defeat. Seals and temporary abilities reset for each map.", color = StoryPalette.Muted, fontSize = 11.sp, lineHeight = 16.sp)
                }
            }
        }
        campaign.latestEcho?.let { echo -> item {
            StoryGameSurface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MoonFoxArt(Modifier.size(70.dp), echo = true, animated = false)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(if (ru) "Твой прежний герой" else "Your former self", color = StoryPalette.Gold, fontWeight = FontWeight.Bold)
                        Text(if (ru) "Ждёт на уровне ${echo.levelId}. Половина здоровья, прежние способности и урон. Победа открывает путь к стражу."
                            else "Waiting on level ${echo.levelId}. Half health, original abilities and damage. Defeat it to reach the guardian.",
                            color = StoryPalette.Cream, fontSize = 12.sp, lineHeight = 18.sp)
                    }
                }
            }
        } }
        item { StoryTitle(if (ru) "Выбери путь" else "Choose your path", if (ru) "Следующий уровень открывается после победы" else "Defeat each guardian to unlock the next level") }
        items(ExpeditionRules.levels, key = { it.id }) { level ->
            val unlocked = level.id <= campaign.unlockedLevelId
            val selected = level.id == campaign.selectedLevelId
            Surface(Modifier.fillMaxWidth().testTag("expedition_level_${level.id}")
                .semantics {
                    contentDescription = if (ru) "Уровень ${level.id} · ${if (unlocked) "открыт" else "закрыт"}" else "Level ${level.id} · ${if (unlocked) "unlocked" else "locked"}"
                    stateDescription = "level=${level.id};selected=$selected;unlocked=$unlocked"
                    if (!unlocked || !canStart) disabled()
                }.selectable(selected, enabled = unlocked && canStart, role = Role.RadioButton, onClick = { onSelect(level.id) }),
                shape = RoundedCornerShape(20.dp), color = StoryPalette.Ink.copy(alpha = if (unlocked) 1f else .6f),
                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) StoryPalette.Gold else StoryPalette.Gold.copy(alpha = .2f))) {
                Row(Modifier.padding(13.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    SurvivorBossPortrait(level.bossId, Modifier.size(58.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${level.id}. ${if (ru) level.titleRu else level.titleEn}", color = if (unlocked) StoryPalette.Cream else StoryPalette.Muted,
                            fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(if (!unlocked) { if (ru) "Победи стража уровня ${level.id - 1}" else "Defeat level ${level.id - 1}'s guardian" }
                            else if (level.id in campaign.completedLevelIds) { if (ru) "Пройден · можно вернуться" else "Completed · replay available" }
                            else if (ru) "Шесть зон · ${level.sealQuota} печати" else "Six zones · ${level.sealQuota} seals",
                            color = StoryPalette.Muted, fontSize = 11.sp, lineHeight = 16.sp)
                    }
                    Text(if (selected) "◈" else if (unlocked) "◇" else "·", color = StoryPalette.Gold, fontSize = 24.sp)
                }
            }
        }
        item {
            StoryActionButton(if (ru) "Стражи порталов · тренировка" else "Portal guardians · practice", onPractice,
                Modifier.fillMaxWidth().testTag("survivor_practice_open"), enabled = canStart)
        }
    }
}
