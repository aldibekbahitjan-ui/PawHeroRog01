package com.example.activitypet.phone

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.activitypet.engine.PetGameEngine
import com.example.activitypet.engine.EngineResult
import com.example.activitypet.engine.RpgMetaState
import com.example.activitypet.engine.WorkshopRules
import com.example.activitypet.engine.WorkshopRunPreparation
import com.example.activitypet.engine.FallenHeroSnapshot
import com.example.activitypet.engine.ProgressWriteResult
import com.example.activitypet.engine.SurvivorPendingResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

/** Native entry point for the restored real-time mode; both games use PhoneRepository. */
class SurvivorPortalActivity : ComponentActivity() {
    private var openedGeneration: Long? = null

    override fun onResume() {
        super.onResume()
        val generation = openedGeneration ?: return
        if (PhoneRepository.get(this).progressGeneration != generation) finish()
    }

    @OptIn(ExperimentalComposeUiApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = PhoneRepository.get(this)
        val generation = repository.progressGeneration
        openedGeneration = generation
        val resultStore = SurvivorResultStore(this)
        val legacyStore = SurvivorLegacyStore(this)

        fun deliver(result: SurvivorPendingResult): Boolean = runCatching { repository.withProgressGeneration(generation) {
            if (result.generation != generation) return@withProgressGeneration false
            // The result is already durable before either of these writes. A failed step
            // leaves it pending; the economy receipt makes a retry safe after process death.
            val material = result.resources
            val applied = repository.saveRpgRun(
                bestTimeSeconds = result.bestTimeSeconds, kills = result.kills,
                crystals = result.crystals, highestWave = result.wave,
                wood = material[0], slime = material[1], stone = material[2],
                ironScrap = material[3], runeDust = material[4], spiritShard = material[5],
                toxicSpores = material[6], graveBone = material[7], wardenSeal = material[8],
                swampHeart = material[9], lichSigil = material[10],
                ratLordDefeated = result.ratLordDefeated,
                moonfangHunterDefeated = result.moonfangHunterDefeated,
                consumedPotionIds = result.consumedPotionIds,
                rewardId = "${result.runId}:complete",
                fallenHero = result.fallenHero,
                defeatedEchoId = result.defeatedEchoId,
            )
            if (applied == ProgressWriteResult.FAILED) return@withProgressGeneration false
            resultStore.clear(result.runId)
        } }.getOrDefault(false)

        setContent {
            val state by repository.state.collectAsStateWithLifecycle()
            val scope = rememberCoroutineScope()
            CompositionLocalProvider(LocalAppLanguage provides state.language) {
                MaterialTheme(colorScheme = darkColorScheme(
                    primary = Color(0xFFE7A05A), background = Color(0xFF101525),
                    surface = Color(0xFF1C2035), onBackground = Color(0xFFE8E3D4),
                    onSurface = Color(0xFFE8E3D4), onPrimary = Color(0xFF101525),
                )) {
                    Surface(modifier = Modifier.fillMaxSize().semantics { testTagsAsResourceId = true }, color = MaterialTheme.colorScheme.background) {
                        val engine = remember(state.profile, state.stats, state.progress) {
                            PetGameEngine.evaluateDay(state.profile, state.stats, state.progress)
                        }
                        var running by remember { mutableStateOf(false) }
                        var showPractice by rememberSaveable { mutableStateOf(false) }
                        var selectedPracticeBoss by rememberSaveable { mutableStateOf(SurvivorWorldRules.bossIds.first()) }
                        var practiceRunning by rememberSaveable { mutableStateOf(false) }
                        var practiceAttempt by rememberSaveable { mutableIntStateOf(0) }
                        var runPreparation by remember { mutableStateOf<WorkshopRunPreparation?>(null) }
                        var runMetaSnapshot by remember { mutableStateOf<RpgMetaState?>(null) }
                        var runEngineSnapshot by remember { mutableStateOf<EngineResult?>(null) }
                        var preparationRetryId by remember { mutableStateOf<String?>(null) }
                        var selectedMapName by rememberSaveable { mutableStateOf(RpgMapSelection.BALANCED.name) }
                        var runId by rememberSaveable { mutableStateOf(UUID.randomUUID().toString()) }
                        var stored by remember { mutableStateOf(runCatching { resultStore.load() }) }
                        var saving by remember { mutableStateOf(false) }
                        var saveMessage by remember { mutableStateOf<String?>(null) }
                        val selectedMap = RpgMapSelection.entries.firstOrNull { it.name == selectedMapName } ?: RpgMapSelection.BALANCED
                        val pending = stored.getOrNull()?.pending
                        LaunchedEffect(pending) {
                            if (pending == null) return@LaunchedEffect
                            saving = true
                            val success = withContext(Dispatchers.IO) { deliver(pending) }
                            saving = false
                            saveMessage = if (success) "Результат предыдущего путешествия сохранён." else "Не удалось сохранить результат. Освободи место и повтори попытку."
                            stored = runCatching { resultStore.load() }
                        }
                        if (practiceRunning) {
                            // This public training route never creates a result marker or
                            // prepares/charges a potion. Normal equipped gear is retained.
                            key(practiceAttempt) {
                                val practiceEngine = remember { engine }
                                val practiceMeta = remember { WorkshopRules.normalize(state.rpgMeta) }
                                SpiritSurvivorScreen(
                                    engineResult = practiceEngine,
                                    meta = practiceMeta,
                                    workshopPreparation = null,
                                    onSelectSpirit = {},
                                    onSaveRun = { _, _, _, _, _, _, _, _, _, _ -> false },
                                    onAbandonRun = {},
                                    onRunActiveChange = { active -> if (!active) practiceRunning = false },
                                    startInRun = true,
                                    selectedMap = when (selectedPracticeBoss) {
                                        "BANSHI", "RUNE_LICH" -> RpgMapSelection.DEAD_LAKE
                                        "SWAMP_MATRIARCH" -> RpgMapSelection.SWAMP
                                        "RAT_LORD" -> RpgMapSelection.NIGHTMARE
                                        "GRAVE_WARDEN" -> RpgMapSelection.HOLLOW
                                        else -> RpgMapSelection.BALANCED
                                    },
                                    testLabMode = false,
                                    practiceBossId = selectedPracticeBoss,
                                )
                            }
                        } else if (showPractice) {
                            SurvivorPracticeRoster(
                                selectedBoss = selectedPracticeBoss,
                                onSelect = { selectedPracticeBoss = it },
                                onStart = { practiceAttempt += 1; practiceRunning = true },
                                onBack = { showPractice = false },
                            )
                        } else if (running && runPreparation != null) {
                            SpiritSurvivorScreen(
                                engineResult = runEngineSnapshot ?: engine,
                                meta = runMetaSnapshot ?: state.rpgMeta,
                                workshopPreparation = runPreparation,
                                onSelectSpirit = repository::selectSpirit,
                                onSaveRun = { time, kills, crystals, wave, resources, ratLord, moonfang, potions, defeatedEchoId, fallenHero ->
                                    val result = SurvivorPendingResult(
                                        runId = runId, generation = generation,
                                        bestTimeSeconds = time, kills = kills, crystals = crystals, wave = wave,
                                        resources = listOf(resources.wood, resources.slime, resources.stone,
                                            resources.ironScrap, resources.runeDust, resources.spiritShard,
                                            resources.toxicSpores, resources.graveBone, resources.wardenSeal,
                                            resources.swampHeart, resources.lichSigil),
                                        ratLordDefeated = ratLord, moonfangHunterDefeated = moonfang,
                                        consumedPotionIds = potions, defeatedEchoId = defeatedEchoId,
                                        fallenHero = fallenHero,
                                    )
                                    withContext(Dispatchers.IO) {
                                        repository.withProgressGeneration(generation) {
                                            resultStore.stage(result) && deliver(result)
                                        }
                                    }
                                },
                                onAbandonRun = {
                                    repository.withProgressGeneration(generation) { resultStore.clear(runId) }
                                    stored = runCatching { resultStore.load() }
                                },
                                onRunActiveChange = { active ->
                                    if (!active) {
                                        running = false
                                        stored = runCatching { resultStore.load() }
                                    }
                                },
                                startInRun = true,
                                selectedMap = selectedMap,
                            )
                        } else {
                            BackHandler { finish() }
                            val previousHero = legacyStore.load()
                            Box(Modifier.fillMaxSize()) {
                                MoonPortalLobby(
                                    dailyScore = engine.scores.dailyScore,
                                    highestWave = state.rpgMeta.highestWave,
                                    totalRuns = state.rpgMeta.totalRuns,
                                    previousHero = previousHero,
                                    selectedMap = selectedMap,
                                    workshopPreview = survivorWorkshopPreview(state.rpgMeta),
                                    onMapSelected = { selectedMapName = it.name },
                                    onPractice = { showPractice = true },
                                    onStart = {
                                        if (!saving && stored.getOrNull()?.activeRunId == null && stored.isSuccess) {
                                            saving = true
                                            val nextId = UUID.randomUUID().toString()
                                            runMetaSnapshot = WorkshopRules.normalize(state.rpgMeta)
                                            runEngineSnapshot = engine
                                            scope.launch {
                                                val prepared = withContext(Dispatchers.IO) {
                                                    prepareSurvivorWorkshopRun(repository, resultStore, nextId, generation, createMarker = true)
                                                }
                                                saving = false
                                                if (prepared != null) {
                                                    runId = nextId
                                                    runPreparation = prepared
                                                    preparationRetryId = null
                                                    saveMessage = null
                                                    running = true
                                                } else {
                                                    // Keep the durable active ID: retrying preparation must never
                                                    // create another run or charge the selected potion twice.
                                                    stored = runCatching { resultStore.load() }
                                                    preparationRetryId = nextId.takeIf { stored.getOrNull()?.activeRunId == it }
                                                    saveMessage = "Не удалось сохранить подготовку. Проверь свободное место и повтори попытку."
                                                }
                                            }
                                        }
                                    },
                                    onBack = { finish() },
                                )
                                val unfinished = stored.getOrNull()?.takeIf { it.pending == null }?.activeRunId
                                val retryPreparation = unfinished != null && unfinished == preparationRetryId
                                if (stored.isFailure || pending != null || unfinished != null || saveMessage != null) {
                                    AlertDialog(
                                        onDismissRequest = { if (pending == null && unfinished == null && stored.isSuccess) saveMessage = null },
                                        title = { Text(when {
                                            stored.isFailure -> "Не удалось прочитать результат"
                                            pending != null -> "Сохранение путешествия"
                                            retryPreparation -> "Подготовка путешествия"
                                            unfinished != null -> "Путешествие прервано"
                                            else -> "Путешествие сохранено"
                                        }) },
                                        text = { Text(when {
                                            stored.isFailure -> "Файл результата повреждён или недоступен. Игровой прогресс в святилище сохранён. Проверь место на устройстве или восстанови резервную копию в настройках."
                                            pending != null -> if (saving) "Восстанавливаем завершённый результат…" else saveMessage ?: "Результат сохранён отдельно и ожидает начисления наград. Повтор не начислит их дважды."
                                            retryPreparation -> saveMessage ?: "Не удалось сохранить подготовку. Повтори попытку: выбранное зелье не будет списано повторно."
                                            unfinished != null -> "Незавершённый забег был закрыт. Находки этого забега не начислены. Выбранное при старте зелье уже использовано. Снаряжение и остальной прогресс сохранены."
                                            else -> saveMessage.orEmpty()
                                        }) },
                                        confirmButton = {
                                            TextButton(enabled = !saving, onClick = {
                                                when {
                                                    stored.isFailure -> finish()
                                                    pending != null -> {
                                                        saving = true
                                                        scope.launch {
                                                            val success = withContext(Dispatchers.IO) { deliver(pending) }
                                                            saving = false
                                                            saveMessage = if (success) "Результат путешествия сохранён." else "Не удалось сохранить результат. Освободи место и повтори попытку."
                                                            stored = runCatching { resultStore.load() }
                                                        }
                                                    }
                                                    retryPreparation -> {
                                                        val retryId = unfinished ?: return@TextButton
                                                        saving = true
                                                        scope.launch {
                                                            val prepared = withContext(Dispatchers.IO) {
                                                                prepareSurvivorWorkshopRun(repository, resultStore, retryId, generation, createMarker = false)
                                                            }
                                                            saving = false
                                                            if (prepared != null) {
                                                                runId = retryId
                                                                runPreparation = prepared
                                                                preparationRetryId = null
                                                                saveMessage = null
                                                                running = true
                                                            } else {
                                                                saveMessage = "Подготовку не удалось сохранить. Освободи место и повтори попытку."
                                                            }
                                                        }
                                                    }
                                                    unfinished != null -> {
                                                        val success = repository.withProgressGeneration(generation) { resultStore.clear(unfinished) }
                                                        stored = runCatching { resultStore.load() }
                                                        saveMessage = if (success) null else "Не удалось закрыть прерванный забег. Проверь свободное место."
                                                    }
                                                    else -> saveMessage = null
                                                }
                                            }) { Text(when { stored.isFailure -> "К святилищу"; pending != null || retryPreparation -> "Повторить"; else -> "Понятно" }) }
                                        },
                                        dismissButton = if (pending != null) {
                                            { TextButton(onClick = { finish() }) { Text("К святилищу") } }
                                        } else null,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


/** The active marker precedes potion reservation; retries retain both run ID and snapshot. */
private fun prepareSurvivorWorkshopRun(
    repository: PhoneRepository,
    resultStore: SurvivorResultStore,
    runId: String,
    generation: Long,
    createMarker: Boolean,
): WorkshopRunPreparation? = runCatching {
    var preparation: WorkshopRunPreparation? = null
    val accepted = repository.withProgressGeneration(generation) {
        if (createMarker && !resultStore.start(runId, generation)) return@withProgressGeneration false
        val stored = resultStore.load()
        if (stored.activeRunId != runId || stored.generation != generation || stored.pending != null) return@withProgressGeneration false
        preparation = repository.beginWorkshopRun(runId)
        preparation != null
    }
    preparation.takeIf { accepted }
}.getOrNull()

private data class MoonPortalMap(val selection: RpgMapSelection, val title: String, val subtitle: String, val tint: Color)

@Composable
private fun MoonPortalLobby(
    dailyScore: Int,
    highestWave: Int,
    totalRuns: Int,
    previousHero: FallenHeroSnapshot?,
    selectedMap: RpgMapSelection,
    workshopPreview: String,
    onMapSelected: (RpgMapSelection) -> Unit,
    onPractice: () -> Unit,
    onStart: () -> Unit,
    onBack: () -> Unit,
) {
    val ink = StoryPalette.Cream
    val amber = StoryPalette.Gold
    val panel = Color(0xFF281D35)
    val maps = remember {
        listOf(
            MoonPortalMap(RpgMapSelection.BALANCED, "Лунный лес", "Начало пути", Color(0xFF75958D)),
            MoonPortalMap(RpgMapSelection.NIGHTMARE, "Сумрачный разлом", "Шёпот в кронах", Color(0xFF807198)),
            MoonPortalMap(RpgMapSelection.DESERT, "Янтарные руины", "Забытые огни", Color(0xFFB28A6B)),
            MoonPortalMap(RpgMapSelection.DEAD_LAKE, "Зеркальное озеро", "По ту сторону сна", Color(0xFF6B88A7)),
            MoonPortalMap(RpgMapSelection.SWAMP, "Туманная чаща", "Следы в тумане", Color(0xFF6A8E88)),
            MoonPortalMap(RpgMapSelection.HOLLOW, "Безмолвный сад", "Память лунных камней", Color(0xFF9B8AAB)),
        )
    }
    Column(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF171321), panel, Color(0xFF171321)))).statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack, contentPadding = PaddingValues(horizontal = 0.dp, vertical = 12.dp)) { Text("‹  Святилище", color = ink.copy(alpha = 0.78f)) }
            Text("PAWHERO", color = amber, fontFamily = FontFamily.Serif, letterSpacing = 3.sp, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
        StoryGameSurface(Modifier.fillMaxWidth().testTag("survivor_practice_open").clickable(onClick = onPractice), shape = RoundedCornerShape(20.dp)) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SurvivorBossPortrait("GRAVE_WARDEN", Modifier.size(62.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Стражи порталов", color = ink, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 23.sp)
                    Text("Шесть учебных дуэлей · без наград и расхода зелий", color = ink.copy(alpha = .67f), fontSize = 11.sp, lineHeight = 16.sp)
                }
                Text("›", color = amber, fontSize = 28.sp)
            }
        }
        StoryGameSurface(shape = RoundedCornerShape(24.dp)) {
            Box(Modifier.fillMaxWidth().height(276.dp)) {
                Image(painterResource(R.drawable.moon_world), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color(0xFF101525).copy(alpha = 0.95f), Color(0xFF101525).copy(alpha = 0.25f)))))
                MoonFoxArt(modifier = Modifier.size(202.dp).align(Alignment.BottomEnd).padding(bottom = 10.dp), animated = true)
                Column(Modifier.align(Alignment.TopStart).padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("ЛУННАЯ ХРОНИКА", color = amber, fontSize = 9.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                    Text("По ту сторону\nпортала", color = ink, fontFamily = FontFamily.Serif, fontSize = 30.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold)
                    Text("Каждый шаг\nзажигает твой свет.", color = ink.copy(alpha = 0.68f), fontSize = 13.sp, lineHeight = 19.sp)
                }
                Text("SURVIVOR · ГЛАВА I", color = ink.copy(alpha = 0.55f), fontSize = 9.sp, letterSpacing = 1.sp, modifier = Modifier.align(Alignment.BottomStart).padding(22.dp))
            }
        }
        StoryGameSurface(shape = RoundedCornerShape(18.dp)) {
            Row(Modifier.padding(17.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(57.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawCircle(ink.copy(alpha = 0.08f), size.minDimension * 0.44f, style = Stroke(3.dp.toPx()))
                        drawArc(amber, -90f, dailyScore.coerceIn(0, 100) * 3.6f, false, topLeft = androidx.compose.ui.geometry.Offset(3.dp.toPx(), 3.dp.toPx()), size = androidx.compose.ui.geometry.Size(size.width - 6.dp.toPx(), size.height - 6.dp.toPx()), style = Stroke(3.dp.toPx()))
                    }
                    Text("$dailyScore", color = amber, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                }
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("Сила твоего духа", color = ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("Вода, движение, питание и сон\nделают лиса сильнее в бою.", color = ink.copy(alpha = 0.58f), fontSize = 12.sp, lineHeight = 17.sp)
                }
            }
        }
        StoryGameSurface(shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(17.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StoryIcon(StoryIconKind.SCROLL, Modifier.size(30.dp))
                    Text("СНАРЯЖЕНИЕ И ЗЕЛЬЕ", color = amber, fontSize = 10.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Bold)
                }
                Text(workshopPreview, color = ink, fontSize = 13.sp, lineHeight = 19.sp)
                Text("Одно выбранное зелье расходуется при старте. Добыча из монстров переносится в хранилище после завершения забега.", color = ink.copy(alpha = .58f), fontSize = 11.sp, lineHeight = 16.sp)
            }
        }
        previousHero?.let { hero ->
            StoryGameSurface(shape = RoundedCornerShape(18.dp)) {
                Row(Modifier.padding(13.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MoonFoxArt(Modifier.size(76.dp), echo = true, animated = false)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("ТВОЁ ЭХО ЖДЁТ", color = Color(0xFFCEB0DB), letterSpacing = 1.sp, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(hero.name, color = ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("Прошлая версия тебя вернётся в начале забега. Победи её и забери осколки духа.", color = ink.copy(alpha = 0.62f), fontSize = 11.sp, lineHeight = 16.sp)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Куда зовёт луна?", color = ink, fontFamily = FontFamily.Serif, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("Выбери настроение путешествия", color = ink.copy(alpha = 0.48f), fontSize = 11.sp)
            }
            Text("6 МИРОВ", color = amber.copy(alpha = 0.7f), fontSize = 9.sp, letterSpacing = 1.sp)
        }
        maps.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { map ->
                    val selected = selectedMap == map.selection
                    Surface(
                        modifier = Modifier.weight(1f).height(119.dp).clickable { onMapSelected(map.selection) },
                        shape = RoundedCornerShape(14.dp), color = panel,
                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) amber else amber.copy(alpha = 0.28f)),
                    ) {
                        Box(Modifier.fillMaxSize()) {
                            Image(painterResource(R.drawable.moon_world), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alpha = if (selected) 0.60f else 0.26f)
                            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(map.tint.copy(alpha = 0.28f), panel.copy(alpha = 0.98f)))))
                            Text(if (selected) "◈" else "◇", color = if (selected) amber else ink.copy(alpha = 0.38f), fontSize = 18.sp, modifier = Modifier.align(Alignment.TopEnd).padding(11.dp))
                            Column(Modifier.align(Alignment.BottomStart).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(map.title, color = ink, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 17.sp)
                                Text(map.subtitle, color = ink.copy(alpha = 0.46f), fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }
        StoryActionButton(text = "Открыть портал  →", onClick = onStart, modifier = Modifier.fillMaxWidth().height(58.dp))
        Text("Рекорд: $highestWave волна  ·  Путешествий: $totalRuns", color = ink.copy(alpha = 0.54f), fontSize = 12.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
        StoryGameSurface(shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("ТВОЙ ПЕРВЫЙ БОЙ", color = amber.copy(alpha = 0.80f), letterSpacing = 1.sp, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Text("Двигайся джойстиком слева. Клинки атакуют сами. Способности — справа; для искры укажи цель на арене.", color = ink.copy(alpha = 0.63f), fontSize = 12.sp, lineHeight = 18.sp)
                Text("Заверши забег, чтобы забрать награды в святилище.", color = ink.copy(alpha = 0.42f), fontSize = 11.sp, lineHeight = 16.sp)
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SurvivorPracticeRoster(
    selectedBoss: String,
    onSelect: (String) -> Unit,
    onStart: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().background(StoryPalette.Ink).statusBarsPadding().navigationBarsPadding()
        .verticalScroll(rememberScrollState()).padding(16.dp).testTag("survivor_practice_roster"),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = onBack, modifier = Modifier.testTag("survivor_practice_roster_back")) {
            Text("‹ К порталам", color = StoryPalette.Cream)
        }
        StoryTitle("Стражи порталов", "Учись читать атаки и выбирать момент для рывка")
        StoryPanel(contentPadding = PaddingValues(13.dp)) {
            Text("Короткие учебные дуэли: у стража меньше здоровья, но те же атаки. Здоровье героя и экипировка — твои. Зелья не расходуются, добыча и прогресс не меняются.",
                color = StoryPalette.Muted, fontSize = 12.sp, lineHeight = 17.sp)
        }
        SurvivorWorldRules.bossIds.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { id ->
                    val selected = id == selectedBoss
                    Surface(onClick = { onSelect(id) }, modifier = Modifier.weight(1f)
                        .testTag("survivor_practice_boss_$id").storyFrame(highlighted = selected),
                        color = Color.Transparent, shape = RoundedCornerShape(16.dp)) {
                        Column(Modifier.fillMaxWidth().padding(9.dp), horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            SurvivorBossPortrait(id, Modifier.size(86.dp))
                            Text(survivorBossTitle(id), color = if (selected) StoryPalette.Gold else StoryPalette.Cream,
                                fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 2)
                        }
                    }
                }
            }
        }
        StoryPanel(contentPadding = PaddingValues(13.dp)) {
            Text(survivorBossTitle(selectedBoss), color = StoryPalette.Gold, fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold)
            Text(survivorBossHint(selectedBoss), color = StoryPalette.Cream, fontSize = 13.sp, lineHeight = 18.sp)
        }
        StoryActionButton("Начать тренировку", onStart, Modifier.fillMaxWidth().testTag("survivor_practice_start"))
        Spacer(Modifier.height(12.dp))
    }
}
