package com.example.activitypet.phone

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text as MaterialText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Screen chrome only: these components never own navigation, camera or simulation state. */
@Composable
private fun WorldSceneText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = StoryPalette.Cream,
    fontSize: TextUnit = 13.sp,
    fontWeight: FontWeight = FontWeight.Normal,
    serif: Boolean = false,
    maxLines: Int = Int.MAX_VALUE,
) {
    val language = LocalAppLanguage.current
    // The live scene recomposes with its clock; do not translate again every frame.
    val translated = remember(language, text) { uiTranslate(language, text) }
    MaterialText(translated, modifier, color = color, fontSize = fontSize, lineHeight = fontSize * 1.35f,
        fontWeight = fontWeight, fontFamily = if (serif) FontFamily.Serif else FontFamily.SansSerif,
        maxLines = maxLines, overflow = TextOverflow.Ellipsis)
}

@Composable
internal fun WorldSceneHeading(hint: String, ru: Boolean, onDestinations: () -> Unit) {
    StoryPanel(Modifier.fillMaxWidth().padding(horizontal = 12.dp).testTag("world_title"),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                WorldSceneText(if (ru) "Лунное убежище" else "Moonlit sanctuary",
                    fontSize = 18.sp, fontWeight = FontWeight.Bold, serif = true)
                WorldSceneText(hint, color = StoryPalette.Muted, fontSize = 10.sp, maxLines = 1)
            }
            WorldSceneToolButton(Icons.Outlined.Apps,
                if (ru) "Все места деревни" else "Village destinations", onDestinations,
                Modifier.testTag("world_destinations"), highlighted = true)
        }
    }
}

@Composable
internal fun WorldSceneToolButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
) {
    Surface(onClick = onClick, modifier = modifier.size(48.dp).storyFrame(highlighted = highlighted),
        color = Color.Transparent, shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, StoryPalette.Gold.copy(alpha = .6f))) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, description, tint = StoryPalette.Gold, modifier = Modifier.size(25.dp))
        }
    }
}

@Composable
internal fun WorldSceneDialogue(
    title: String,
    speech: String,
    visitLabel: String?,
    ru: Boolean,
    onVisit: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    StoryPanel(modifier.testTag("world_resident_dialogue"), parchment = true,
        contentPadding = PaddingValues(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            StoryIcon(StoryIconKind.SCROLL, Modifier.size(32.dp))
            WorldSceneText(title, Modifier.weight(1f).padding(start = 7.dp).testTag("haven_npc_dialogue"),
                color = StoryPalette.Brown, fontSize = 17.sp, fontWeight = FontWeight.Bold, serif = true)
            Surface(onClick = onDismiss, color = Color.Transparent,
                modifier = Modifier.size(48.dp).testTag("haven_npc_dialogue_close"),
                shape = RoundedCornerShape(12.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Close, if (ru) "Закончить разговор" else "End conversation",
                        tint = StoryPalette.Brown, modifier = Modifier.size(22.dp))
                }
            }
        }
        WorldSceneText(speech, Modifier.padding(end = 7.dp, top = 3.dp),
            color = StoryPalette.Ink, fontSize = 12.sp)
        if (visitLabel != null) StoryActionButton(visitLabel, onVisit,
            Modifier.padding(top = 10.dp, end = 6.dp).fillMaxWidth().testTag("world_npc_visit"))
    }
}

@Composable
internal fun WorldSceneSheetTitle(title: String, modifier: Modifier = Modifier) {
    StoryPanel(modifier.fillMaxWidth().padding(bottom = 10.dp), contentPadding = PaddingValues(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            StoryIcon(StoryIconKind.WORLD, Modifier.size(38.dp))
            WorldSceneText(title, Modifier.weight(1f), fontSize = 21.sp,
                fontWeight = FontWeight.Bold, serif = true)
        }
    }
}

@Composable
internal fun WorldSceneDestinationRow(destination: MoonVillageDestination, onClick: () -> Unit) {
    Surface(onClick = onClick, color = Color.Transparent,
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
            .testTag("world_destination_list_${destination.id}").storyFrame(),
        shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            val item = when (destination.id) {
                "forge" -> "iron_sword"
                "alchemy" -> "moonstep_potion"
                "storage" -> "wood"
                "enchanter" -> "lunar_wand"
                "garden" -> "moonHerb"
                "hunter" -> "hunters_brew"
                "druid" -> "spiritShard"
                "guild" -> "wardenSeal"
                "recruit" -> "scout_armor"
                else -> null
            }
            if (item != null) WorkshopItemIcon(item, Modifier.size(40.dp))
            else StoryIcon(StoryIconKind.WORLD, Modifier.size(40.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                WorldSceneText(destination.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, serif = true)
                WorldSceneText(destination.status, color = StoryPalette.Muted, fontSize = 11.sp, maxLines = 2)
            }
            Icon(Icons.Outlined.ChevronRight, null, tint = StoryPalette.Gold, modifier = Modifier.size(23.dp))
        }
    }
}

@Composable
internal fun WorldSceneResidentRow(id: String, title: String, onClick: () -> Unit) {
    Surface(onClick = onClick, color = Color.Transparent,
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
            .testTag("haven_resident_list_$id").storyFrame(), shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            val icon = when (id) {
                "rabbit" -> StoryIconKind.FOOD
                "badger" -> StoryIconKind.TRAINER
                "owl" -> StoryIconKind.JOURNAL
                else -> StoryIconKind.HOME
            }
            StoryIcon(icon, Modifier.size(36.dp))
            WorldSceneText(title, Modifier.weight(1f), fontSize = 14.sp, fontWeight = FontWeight.Bold, serif = true)
            Icon(Icons.Outlined.ChevronRight, null, tint = StoryPalette.Gold, modifier = Modifier.size(23.dp))
        }
    }
}
