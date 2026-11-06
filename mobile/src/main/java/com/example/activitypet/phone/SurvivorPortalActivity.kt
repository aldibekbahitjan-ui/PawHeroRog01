package com.example.activitypet.phone

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.activitypet.engine.PetGameEngine
import java.util.UUID

/** Native entry point for the restored real-time mode; both games use PhoneRepository. */
class SurvivorPortalActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Color(0xFFA7E4CD), background = Color(0xFF101B20),
                surface = Color(0xFF1B2B31), onBackground = Color(0xFFE8F3EF),
            )) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val repository = remember { PhoneRepository.get(this) }
                    val state by repository.state.collectAsStateWithLifecycle()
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
                        Column(
                            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
                                .statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState())
                                .padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            TextButton(onClick = { finish() }) { Text("← PawHero") }
                            Text("ПОРТАЛЫ", color = MaterialTheme.colorScheme.primary, letterSpacing = 4.sp)
                            Text("Стань сильнее\nпрежнего себя", fontSize = 32.sp, lineHeight = 37.sp, fontWeight = FontWeight.Bold)
                            Text("Survivor · волны монстров · способности · общий инвентарь", color = Color(0xFF9CB5B4))
                            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
                                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Сила духа: ${engine.scores.dailyScore}/100", fontWeight = FontWeight.Bold)
                                    Text("Вода, активность, питание и восстановление влияют на здоровье, урон и защиту лиса.")
                                    Text("Рекорд: ${state.rpgMeta.highestWave} волна · ${state.rpgMeta.totalRuns} забегов")
                                }
                            }
                            previousHero?.let { hero ->
                                Surface(shape = RoundedCornerShape(20.dp), color = Color(0xFF352A46)) {
                                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("ТВОЁ ЭХО ЖДЁТ", color = Color(0xFFD3B6FF), fontWeight = FontWeight.Bold)
                                        Text("${hero.name} · ${hero.survivedSeconds} сек.")
                                        Text("После 18 секунд появится твоя прошлая сборка. У неё сохранены здоровье, урон и способности. Победи её и получи осколки духа.")
                                    }
                                }
                            }
                            Text("Выбери мир", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            listOf(
                                RpgMapSelection.BALANCED to "Изумрудный лес",
                                RpgMapSelection.NIGHTMARE to "Сумрачный разлом",
                                RpgMapSelection.DESERT to "Песчаные руины",
                                RpgMapSelection.DEAD_LAKE to "Мёртвое озеро",
                                RpgMapSelection.SWAMP to "Забытые болота",
                                RpgMapSelection.HOLLOW to "Пустошь",
                            ).forEach { (map, name) ->
                                FilterChip(
                                    selected = selectedMap == map,
                                    onClick = { selectedMapName = map.name },
                                    label = { Text(name, modifier = Modifier.padding(vertical = 8.dp)) },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            Button(
                                onClick = { runId = UUID.randomUUID().toString(); running = true },
                                modifier = Modifier.fillMaxWidth().height(56.dp),
                                shape = RoundedCornerShape(18.dp),
                            ) { Text("ВОЙТИ В ПОРТАЛ", fontWeight = FontWeight.Bold) }
                            Text("Управление: джойстик слева, способности справа. Клинки атакуют автоматически. Огонь — нажми способность и укажи цель. Выход из незавершённого забега не приносит наград.", color = Color(0xFF9CB5B4), fontSize = 13.sp)
                            Spacer(Modifier.height(16.dp))
                        }
                    }
                }
            }
        }
    }
}
