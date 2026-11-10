package com.example.activitypet.phone

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.activitypet.engine.AppLanguage

/** UI chrome only. World assets, transforms and navigation remain owned by the scene. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun StoryWorldResourcesHeader(
    level: String, wave: String, crystals: String, materials: String, modifier: Modifier = Modifier,
) {
    val ru = LocalAppLanguage.current == AppLanguage.RU
    StoryPanel(modifier.fillMaxWidth().testTag("world_resources").semantics { testTagsAsResourceId = true },
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)) {
        Row(Modifier.fillMaxWidth().height(54.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(Modifier.size(44.dp).storyFrame(), contentAlignment = Alignment.Center) {
                MoonFoxArt(Modifier.size(40.dp), animated = false)
            }
            WorldResource(if (ru) "УР." else "LV", level, StoryIconKind.FLAME, Modifier.weight(.7f))
            WorldResource(if (ru) "ВОЛНА" else "WAVE", wave, StoryIconKind.WORLD, Modifier.weight(.9f))
            WorldResource(if (ru) "КРИСТ." else "CRYST.", crystals, StoryIconKind.CRYSTAL, Modifier.weight(1f))
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                WorkshopItemIcon("wood", Modifier.size(18.dp))
                WorldResourceText(if (ru) "МАТЕР." else "MATER.", materials)
            }
        }
    }
}

@Composable
private fun WorldResource(label: String, value: String, icon: StoryIconKind, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        StoryIcon(icon, Modifier.size(18.dp))
        WorldResourceText(label, value)
    }
}

@Composable
private fun WorldResourceText(label: String, value: String) {
    Text(label, color = StoryPalette.Muted, fontSize = 8.sp, lineHeight = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    Text(value, color = StoryPalette.Gold, fontFamily = FontFamily.Serif, fontSize = 15.sp,
        lineHeight = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1)
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun StoryWorldAdventureBar(stage: Int, onEnter: () -> Unit, modifier: Modifier = Modifier) {
    val ru = LocalAppLanguage.current == AppLanguage.RU
    StoryPanel(modifier.fillMaxWidth().testTag("world_adventure").semantics { testTagsAsResourceId = true },
        contentPadding = PaddingValues(7.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 54.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Box(Modifier.size(50.dp).storyFrame().padding(3.dp)) {
                Image(painterResource(R.drawable.moon_world), null, Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(if (ru) "Лес шёпотов" else "Whispering woods", color = StoryPalette.Cream,
                    fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 16.sp, maxLines = 2)
                Text(if (ru) "Этап $stage / 10" else "Stage $stage / 10", color = StoryPalette.Muted, fontSize = 10.sp, lineHeight = 13.sp)
            }
            StoryActionButton(if (ru) "В путь →" else "Begin →", onEnter,
                Modifier.widthIn(min = 98.dp).testTag("world_begin"))
        }
    }
}
