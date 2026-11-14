package com.example.activitypet.phone

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** Native entry point for the restored real-time mode; both games use PhoneRepository. */
class SurvivorPortalActivity : ComponentActivity() {
    private var openedGeneration: Long? = null

    override fun onResume() {
        super.onResume()
        val expected = openedGeneration ?: return
        if (PhoneRepository.get(this).progressGeneration != expected) finish()
    }

    @OptIn(ExperimentalComposeUiApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = PhoneRepository.get(this)
        val generation = repository.progressGeneration
        openedGeneration = generation
        setContent {
            val state by repository.state.collectAsStateWithLifecycle()
            CompositionLocalProvider(LocalAppLanguage provides state.language) {
                MaterialTheme(colorScheme = darkColorScheme(primary = StoryPalette.Gold,
                    background = StoryPalette.Ink, surface = Color(0xFF281D35),
                    onBackground = StoryPalette.Cream, onSurface = StoryPalette.Cream)) {
                    Surface(Modifier.fillMaxSize().semantics { testTagsAsResourceId = true }, color = StoryPalette.Ink) {
                        ExpeditionPortalScreen(repository, generation, onBack = { finish() }, onSettlement = {
                            startActivity(android.content.Intent(this, MainActivity::class.java)
                                .addFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP or android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                .putExtra(MainActivity.EXTRA_RETURN_TO_SETTLEMENT, true))
                            finish()
                            @Suppress("DEPRECATION")
                            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
                        })
                    }
                }
            }
        }
    }
}


@Composable
internal fun SurvivorPracticeRoster(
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
