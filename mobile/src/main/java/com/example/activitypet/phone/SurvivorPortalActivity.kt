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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.activitypet.engine.PetGameEngine
import com.example.activitypet.engine.FallenHeroSnapshot
import java.util.UUID

/** Native entry point for the restored real-time mode; both games use PhoneRepository. */
class SurvivorPortalActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val repository = remember { PhoneRepository.get(this) }
            val state by repository.state.collectAsStateWithLifecycle()
            CompositionLocalProvider(LocalAppLanguage provides state.language) {
                MaterialTheme(colorScheme = darkColorScheme(
                    primary = Color(0xFFE7A05A), background = Color(0xFF101525),
                    surface = Color(0xFF1C2035), onBackground = Color(0xFFE8E3D4),
                    onSurface = Color(0xFFE8E3D4), onPrimary = Color(0xFF101525),
                )) {
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        val engine = remember(state.profile, state.stats, state.progress) {
                            PetGameEngine.evaluateDay(state.profile, state.stats, state.progress)
                        }
                        val legacyStore = remember { SurvivorLegacyStore(this) }
                        var running by remember { mutableStateOf(false) }
                        var selectedMapName by rememberSaveable { mutableStateOf(RpgMapSelection.BALANCED.name) }
                        var runId by rememberSaveable { mutableStateOf(UUID.randomUUID().toString()) }
                        val selectedMap = RpgMapSelection.valueOf(selectedMapName)
                        if (running) {
                            SpiritSurvivorScreen(
                                engineResult = engine,
                                meta = state.rpgMeta,
                                onSelectSpirit = repository::selectSpirit,
                                onSaveRun = { time, kills, crystals, wave, resources, ratLord, moonfang, potions, defeatedEchoId ->
                                    legacyStore.deliverRunOnce(runId) {
                                        repository.saveRpgRun(
                                            bestTimeSeconds = time, kills = kills, crystals = crystals, highestWave = wave,
                                            wood = resources.wood, slime = resources.slime, stone = resources.stone,
                                            ironScrap = resources.ironScrap, runeDust = resources.runeDust,
                                            spiritShard = resources.spiritShard, toxicSpores = resources.toxicSpores,
                                            graveBone = resources.graveBone, wardenSeal = resources.wardenSeal,
                                            swampHeart = resources.swampHeart, lichSigil = resources.lichSigil,
                                            ratLordDefeated = ratLord, moonfangHunterDefeated = moonfang,
                                            consumedPotionIds = potions,
                                        )
                                        // The old echo retires only after its loot is committed.
                                        defeatedEchoId?.let(legacyStore::markDefeated)
                                    }
                                },
                                onRunActiveChange = { active -> if (!active) running = false },
                                startInRun = true,
                                selectedMap = selectedMap,
                            )
                        } else {
                            BackHandler { finish() }
                            val previousHero = legacyStore.load()
                            MoonPortalLobby(
                                dailyScore = engine.scores.dailyScore,
                                highestWave = state.rpgMeta.highestWave,
                                totalRuns = state.rpgMeta.totalRuns,
                                previousHero = previousHero,
                                selectedMap = selectedMap,
                                onMapSelected = { selectedMapName = it.name },
                                onStart = { runId = UUID.randomUUID().toString(); running = true },
                                onBack = { finish() },
                            )
                        }
                    }
                }
            }
        }
    }
}


private data class MoonPortalMap(val selection: RpgMapSelection, val title: String, val subtitle: String, val tint: Color)

@Composable
private fun MoonPortalLobby(
    dailyScore: Int,
    highestWave: Int,
    totalRuns: Int,
    previousHero: FallenHeroSnapshot?,
    selectedMap: RpgMapSelection,
    onMapSelected: (RpgMapSelection) -> Unit,
    onStart: () -> Unit,
    onBack: () -> Unit,
) {
    val ink = Color(0xFFE8E3D4)
    val amber = Color(0xFFE7A05A)
    val panel = Color(0xFF1C2035)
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
        Modifier.fillMaxSize().background(Color(0xFF101525)).statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack, contentPadding = PaddingValues(horizontal = 0.dp, vertical = 12.dp)) { Text("‹  Святилище", color = ink.copy(alpha = 0.78f)) }
            Text("PAWHERO", color = amber, letterSpacing = 3.sp, fontWeight = FontWeight.Bold, fontSize = 11.sp)
        }
        Surface(shape = RoundedCornerShape(28.dp), border = BorderStroke(1.dp, ink.copy(alpha = 0.12f)), color = panel) {
            Box(Modifier.fillMaxWidth().height(276.dp)) {
                Image(painterResource(R.drawable.moon_world), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color(0xFF101525).copy(alpha = 0.95f), Color(0xFF101525).copy(alpha = 0.25f)))))
                MoonFoxArt(modifier = Modifier.size(202.dp).align(Alignment.BottomEnd).padding(bottom = 10.dp), animated = true)
                Column(Modifier.align(Alignment.TopStart).padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("ЛУННАЯ ХРОНИКА", color = amber, fontSize = 9.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                    Text("По ту сторону\nпортала", color = ink, fontSize = 30.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold)
                    Text("Каждый шаг\nзажигает твой свет.", color = ink.copy(alpha = 0.68f), fontSize = 13.sp, lineHeight = 19.sp)
                }
                Text("SURVIVOR · ГЛАВА I", color = ink.copy(alpha = 0.55f), fontSize = 9.sp, letterSpacing = 1.sp, modifier = Modifier.align(Alignment.BottomStart).padding(22.dp))
            }
        }
        Surface(shape = RoundedCornerShape(22.dp), color = panel, border = BorderStroke(1.dp, ink.copy(alpha = 0.08f))) {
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
        previousHero?.let { hero ->
            Surface(shape = RoundedCornerShape(22.dp), color = Color(0xFF302643), border = BorderStroke(1.dp, Color(0xFFBFA2CC).copy(alpha = 0.22f))) {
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
                Text("Куда зовёт луна?", color = ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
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
                        shape = RoundedCornerShape(19.dp), color = panel,
                        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) amber else ink.copy(alpha = 0.08f)),
                    ) {
                        Box(Modifier.fillMaxSize()) {
                            Image(painterResource(R.drawable.moon_world), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alpha = if (selected) 0.60f else 0.26f)
                            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(map.tint.copy(alpha = 0.28f), panel.copy(alpha = 0.98f)))))
                            Text(if (selected) "◈" else "◇", color = if (selected) amber else ink.copy(alpha = 0.38f), fontSize = 18.sp, modifier = Modifier.align(Alignment.TopEnd).padding(11.dp))
                            Column(Modifier.align(Alignment.BottomStart).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(map.title, color = ink, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 16.sp)
                                Text(map.subtitle, color = ink.copy(alpha = 0.46f), fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }
        Button(onClick = onStart, modifier = Modifier.fillMaxWidth().height(58.dp), shape = RoundedCornerShape(18.dp), colors = ButtonDefaults.buttonColors(containerColor = amber, contentColor = Color(0xFF101525))) {
            Text("Открыть портал  →", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
        Text("Рекорд: $highestWave волна  ·  Путешествий: $totalRuns", color = ink.copy(alpha = 0.54f), fontSize = 12.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
        Surface(color = ink.copy(alpha = 0.03f), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("ТВОЙ ПЕРВЫЙ БОЙ", color = amber.copy(alpha = 0.80f), letterSpacing = 1.sp, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Text("Двигайся джойстиком слева. Клинки атакуют сами. Способности — справа; для искры укажи цель на арене.", color = ink.copy(alpha = 0.63f), fontSize = 12.sp, lineHeight = 18.sp)
                Text("Заверши забег, чтобы забрать награды в святилище.", color = ink.copy(alpha = 0.42f), fontSize = 11.sp, lineHeight = 16.sp)
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
