package com.example.activitypet.phone

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.activitypet.engine.AppLanguage

/** A portal chooses an adventure; opening or dismissing it never prepares a run. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun PortalModeChooserDialog(
    onRoguelike: () -> Unit,
    onSurvivor: () -> Unit,
    onDismiss: () -> Unit,
) {
    val ru = LocalAppLanguage.current == AppLanguage.RU
    PortalDialogFrame("portal_mode_selector", onDismiss) {
        TextButton(onClick = onDismiss, modifier = Modifier.testTag("portal_mode_back")) {
            Text(if (ru) "‹  В убежище" else "‹  To the haven", color = StoryPalette.Cream)
        }
        StoryTitle(if (ru) "Куда ведёт портал?" else "Beyond the portal",
            if (ru) "Два пути. Один герой. Твой прогресс." else "Two paths. One hero. Your progress.")
        PortalModeCard(
            title = "Roguelike",
            subtitle = if (ru) "Путь приключений" else "The adventure path",
            description = if (ru) "Исследуй маршрут, проходи испытания и собирай ресурсы для убежища." else "Explore a route, face trials and bring resources back to the haven.",
            artwork = R.drawable.moon_world,
            tag = "portal_mode_roguelike",
            accent = StoryPalette.Gold,
            onClick = onRoguelike,
        )
        PortalModeCard(
            title = "Survivor-like",
            subtitle = if (ru) "Арены разлома" else "The rift arenas",
            description = if (ru) "Выдержи волны монстров, победи стражей и встреться со своим прежним героем." else "Survive monster waves, defeat the guardians and face your former hero.",
            artwork = R.drawable.moon_arena,
            tag = "portal_mode_survivor",
            accent = Color(0xFFC7AEDB),
            onClick = onSurvivor,
        )
        Text(if (ru) "Снаряжение и награды связаны с твоим убежищем в обоих режимах." else "Both modes share the haven's equipment and rewards.",
            color = StoryPalette.Muted, fontSize = 12.sp, lineHeight = 18.sp,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
    }
}

internal data class PortalJourneyMapOption(
    val map: RpgMapSelection,
    val title: String,
    val subtitle: String,
    val artwork: Int,
)

/** Keeps map selection, but replaces the old Rift Gate window with the same story chrome. */
@Composable
internal fun PortalRogPreparationDialog(
    selected: RpgMapSelection,
    maps: List<PortalJourneyMapOption>,
    blessingLabel: String,
    onOpenDruid: () -> Unit,
    onBack: () -> Unit,
    onStart: (RpgMapSelection) -> Unit,
) {
    val ru = LocalAppLanguage.current == AppLanguage.RU
    var chosenMap by rememberSaveable(selected) { mutableStateOf(selected) }
    PortalDialogFrame("rog_journey_preparation", onBack) {
        TextButton(onClick = onBack, modifier = Modifier.testTag("rog_journey_back")) {
            Text(if (ru) "‹  Выбор режима" else "‹  Game modes", color = StoryPalette.Cream)
        }
        StoryTitle(if (ru) "Подготовка приключения" else "Prepare your adventure", "ROGUELIKE")
        Text(if (ru) "Выбери маршрут" else "Choose a route", color = StoryPalette.Gold,
            fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp))
        maps.forEach { option ->
            val selectedMap = option.map == chosenMap
            Surface(
                modifier = Modifier.fillMaxWidth().testTag("rog_map_${option.map.name}")
                    .selectable(selected = selectedMap, role = Role.RadioButton, onClick = { chosenMap = option.map }),
                shape = RoundedCornerShape(18.dp), color = StoryPalette.Ink,
                border = BorderStroke(if (selectedMap) 2.dp else 1.dp,
                    if (selectedMap) StoryPalette.Gold else StoryPalette.Gold.copy(alpha = .28f)),
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                    Image(painterResource(option.artwork), contentDescription = null,
                        contentScale = ContentScale.Crop, modifier = Modifier.size(68.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(option.title, color = StoryPalette.Cream, fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = 22.sp)
                        Text(option.subtitle, color = StoryPalette.Muted, fontSize = 12.sp, lineHeight = 17.sp)
                    }
                    Text(if (selectedMap) "◈" else "◇", color = StoryPalette.Gold, fontSize = 23.sp)
                }
            }
        }
        StoryGameSurface(Modifier.fillMaxWidth().testTag("rog_journey_druid").clickable(onClick = onOpenDruid)) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                StoryIcon(StoryIconKind.FLAME, Modifier.size(34.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(if (ru) "Благословение друида" else "Druid blessing", color = StoryPalette.Cream,
                        fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(blessingLabel, color = StoryPalette.Muted, fontSize = 12.sp)
                }
                Text("›", color = StoryPalette.Gold, fontSize = 26.sp)
            }
        }
        StoryActionButton(if (ru) "Отправиться в приключение  →" else "Begin the adventure  →",
            onClick = { onStart(chosenMap) }, modifier = Modifier.fillMaxWidth().testTag("rog_journey_start"))
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun PortalDialogFrame(tag: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        StoryGameSurface(Modifier.fillMaxWidth(.94f).heightIn(max = 760.dp).navigationBarsPadding()
            .semantics { testTagsAsResourceId = true }.testTag(tag), shape = RoundedCornerShape(26.dp)) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp), content = content)
        }
    }
}

@Composable
private fun PortalModeCard(title: String, subtitle: String, description: String, artwork: Int,
                           tag: String, accent: Color, onClick: () -> Unit) {
    Surface(Modifier.fillMaxWidth().testTag(tag).clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(20.dp), color = StoryPalette.Ink,
        border = BorderStroke(1.dp, accent.copy(alpha = .65f))) {
        Box {
            Image(painterResource(artwork), contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(), alpha = .35f)
            Box(Modifier.matchParentSize().background(Brush.horizontalGradient(
                listOf(StoryPalette.Ink.copy(alpha = .96f), StoryPalette.Ink.copy(alpha = .65f)))))
            Column(Modifier.fillMaxWidth().padding(21.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(subtitle, color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(title, modifier = Modifier.weight(1f), color = StoryPalette.Cream,
                        fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 25.sp)
                    Text("›", color = accent, fontSize = 30.sp)
                }
                Text(description, color = StoryPalette.Muted, fontSize = 12.sp, lineHeight = 18.sp)
            }
        }
    }
}
