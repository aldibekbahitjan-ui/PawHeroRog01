package com.example.activitypet.phone

import android.content.res.Resources
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.min
import kotlin.math.sin

/** Kept false around the existing world page: its art, controls and layout are unchanged. */
val LocalStoryEnabled = staticCompositionLocalOf { true }

object StoryPalette {
    val Gold = Color(0xFFEABD75)
    val Cream = Color(0xFFFFEBD0)
    val Muted = Color(0xFFC6B6CE)
    val Ink = Color(0xFF201627)
    val Plum = Color(0xFF3C274A)
    val Parchment = Color(0xFFEED4AE)
    val Brown = Color(0xFF442D28)
}

enum class StoryIconKind { HOME, TRAINER, WORLD, JOURNAL, STEPS, WATER, SLEEP, FOOD, CAMERA, SCROLL, CRYSTAL, FLAME }
enum class StoryBannerKind { COACH, JOURNAL }

/** Two decoded atlases shared by every visible widget; never one full sheet per icon. */
private object StoryArtCache {
    private val sheets = mutableMapOf<Int, ImageBitmap>()
    @Synchronized fun load(resources: Resources, resource: Int): ImageBitmap =
        sheets.getOrPut(resource) { ImageBitmap.imageResource(resources, resource) }
}

@Composable
private fun storyAtlas(resource: Int): ImageBitmap {
    val resources = LocalContext.current.resources
    return remember(resources, resource) { StoryArtCache.load(resources, resource) }
}

/** Decoration stays vector based, so frames grow with real text and accessibility font sizes. */
fun Modifier.storyFrame(parchment: Boolean = false, highlighted: Boolean = false): Modifier =
    clip(RoundedCornerShape(16.dp)).drawBehind {
        val gold = StoryPalette.Gold
        val colors = if (parchment) listOf(Color(0xFFF3DDBA), Color(0xFFE3C49B))
            else listOf(Color(0xFF3B2943), Color(0xFF231B30), Color(0xFF302031))
        drawRect(Brush.verticalGradient(colors))
        // Restrained wood/paper grain rather than bitmap backgrounds under labels.
        val grain = if (parchment) StoryPalette.Brown else gold
        for (i in 1..14) {
            val y = size.height * i / 15f
            drawLine(grain.copy(alpha = .035f), Offset(8.dp.toPx(), y),
                Offset(size.width - 8.dp.toPx(), y + sin(i * 2.7f) * 3.dp.toPx()), .7.dp.toPx())
        }
        val inset = 2.dp.toPx()
        drawRoundRect(Color(0xFF090A14).copy(alpha = .65f), Offset(inset, inset),
            Size((size.width - inset * 2).coerceAtLeast(0f), (size.height - inset * 2).coerceAtLeast(0f)),
            CornerRadius(14.dp.toPx()), style = Stroke(3.dp.toPx()))
        drawRoundRect(gold.copy(alpha = if (highlighted) .95f else .55f), Offset(inset, inset),
            Size((size.width - inset * 2).coerceAtLeast(0f), (size.height - inset * 2).coerceAtLeast(0f)),
            CornerRadius(14.dp.toPx()), style = Stroke(if (highlighted) 1.8.dp.toPx() else 1.dp.toPx()))
        val inner = 6.dp.toPx()
        if (size.width > inner * 2 && size.height > inner * 2) drawRoundRect(
            gold.copy(alpha = .14f), Offset(inner, inner), Size(size.width - inner * 2, size.height - inner * 2),
            CornerRadius(10.dp.toPx()), style = Stroke(.6.dp.toPx()))
        val leaf = min(17.dp.toPx(), min(size.width, size.height) * .16f)
        listOf(Offset(10.dp.toPx(), 10.dp.toPx()), Offset(size.width - 10.dp.toPx(), 10.dp.toPx()),
            Offset(10.dp.toPx(), size.height - 10.dp.toPx()), Offset(size.width - 10.dp.toPx(), size.height - 10.dp.toPx())).forEachIndexed { i, p ->
            val dx = if (i % 2 == 0) 1 else -1
            val dy = if (i < 2) 1 else -1
            drawLeaf(p, leaf, dx.toFloat(), dy.toFloat(), gold.copy(alpha = if (parchment) .80f else .72f))
        }
    }

private fun DrawScope.drawLeaf(p: Offset, length: Float, dx: Float, dy: Float, color: Color) {
    val leaf = Path().apply {
        moveTo(p.x, p.y)
        quadraticBezierTo(p.x + length * dx, p.y, p.x + length * dx, p.y + length * .48f * dy)
        quadraticBezierTo(p.x + length * .22f * dx, p.y + length * .68f * dy, p.x, p.y)
    }
    drawPath(leaf, color)
    drawLine(color.copy(alpha = .5f), p, Offset(p.x + length * .9f * dx, p.y + length * .4f * dy), .5.dp.toPx())
}

@Composable
fun StoryPanel(
    modifier: Modifier = Modifier,
    parchment: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.storyFrame(parchment).padding(3.dp).padding(contentPadding), content = content)
}

@Composable
fun StoryTitle(title: String, subtitle: String? = null, trailing: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().storyFrame().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, color = StoryPalette.Cream, fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold, fontSize = 23.sp, modifier = Modifier.semantics { heading() })
            if (!subtitle.isNullOrBlank()) Text(subtitle, color = StoryPalette.Muted, fontSize = 12.sp, lineHeight = 17.sp)
        }
        trailing?.invoke()
    }
}

@Composable
fun StoryIcon(kind: StoryIconKind, modifier: Modifier = Modifier, contentDescription: String? = null) {
    val atlas = storyAtlas(R.drawable.storybook_ui_icons)
    Canvas(modifier.then(if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription } else Modifier)) {
        val col = kind.ordinal % 4
        val row = kind.ordinal / 4
        val left = col * atlas.width / 4
        val top = row * atlas.height / 3
        val w = (col + 1) * atlas.width / 4 - left
        val h = (row + 1) * atlas.height / 3 - top
        val scale = min(size.width / w, size.height / h)
        val dw = (w * scale).toInt().coerceAtLeast(1)
        val dh = (h * scale).toInt().coerceAtLeast(1)
        drawImage(atlas, IntOffset(left, top), IntSize(w, h),
            IntOffset(((size.width - dw) / 2).toInt(), ((size.height - dh) / 2).toInt()), IntSize(dw, dh),
            filterQuality = FilterQuality.Medium)
    }
}

@Composable
fun StoryBanner(kind: StoryBannerKind, modifier: Modifier = Modifier) {
    val atlas = storyAtlas(R.drawable.storybook_banners)
    Canvas(modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(14.dp))) {
        val row = kind.ordinal
        val cellTop = row * atlas.height / 2
        val sh = (row + 1) * atlas.height / 2 - cellTop
        val ratio = size.width / size.height.coerceAtLeast(1f)
        val visibleWidth = min(atlas.width, (sh * ratio).toInt()).coerceAtLeast(1)
        val visibleHeight = min(sh, (atlas.width / ratio.coerceAtLeast(.01f)).toInt()).coerceAtLeast(1)
        val top = cellTop + (sh - visibleHeight) / 2
        val left = if (kind == StoryBannerKind.JOURNAL) 0 else (atlas.width - visibleWidth) / 2
        drawImage(atlas, IntOffset(left, top), IntSize(visibleWidth, visibleHeight), IntOffset.Zero,
            IntSize(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1)), filterQuality = FilterQuality.Medium)
    }
}

@Composable
fun StoryActionButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(onClick = onClick, enabled = enabled,
        modifier = modifier.heightIn(min = 50.dp).clip(RoundedCornerShape(15.dp))
            .background(if (enabled) Brush.verticalGradient(listOf(Color(0xFFFFD492), Color(0xFFE7A64F), Color(0xFFB87131)))
                else Brush.verticalGradient(listOf(Color(0xFF453A49), Color(0xFF302837)))),
        shape = RoundedCornerShape(15.dp),
        border = BorderStroke(1.dp, StoryPalette.Gold.copy(alpha = if (enabled) .95f else .3f)),
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = StoryPalette.Ink,
            disabledContainerColor = Color.Transparent, disabledContentColor = StoryPalette.Muted),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)) {
        Text(text, color = if (enabled) StoryPalette.Ink else StoryPalette.Muted,
            fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 16.sp, textAlign = TextAlign.Center)
    }
}

@Composable
fun StoryBottomNavigation(selectedTab: PhoneTab, onTabSelected: (PhoneTab) -> Unit,
    modifier: Modifier = Modifier, label: (PhoneTab) -> String) {
    Row(modifier.fillMaxWidth().background(Color(0xFF15101F)).navigationBarsPadding()
        .padding(horizontal = 10.dp, vertical = 7.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        val tabs = listOf(PhoneTab.HOME, PhoneTab.AI_ASSISTANT, PhoneTab.CONQUEST, PhoneTab.CALENDAR)
        tabs.forEachIndexed { i, tab ->
            val selected = selectedTab == tab
            Column(Modifier.weight(1f).heightIn(min = 76.dp).storyFrame(highlighted = selected)
                .selectable(selected, onClick = { onTabSelected(tab) }, role = Role.Tab)
                .padding(horizontal = 3.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center) {
                StoryIcon(StoryIconKind.entries[i], Modifier.size(38.dp))
                Text(label(tab), color = if (selected) StoryPalette.Gold else StoryPalette.Cream,
                    fontSize = 11.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
fun StoryChoiceChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.heightIn(min = 48.dp).storyFrame(highlighted = selected)
        .selectable(selected, onClick = onClick, role = Role.RadioButton)
        .padding(horizontal = 8.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
        Text(text, color = if (selected) StoryPalette.Gold else StoryPalette.Cream,
            fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 13.sp,
            textAlign = TextAlign.Center, maxLines = 2)
    }
}
