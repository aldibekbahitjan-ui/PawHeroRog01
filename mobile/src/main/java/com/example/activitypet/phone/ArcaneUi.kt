package com.example.activitypet.phone

import com.example.activitypet.engine.AppLanguage
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.graphics.Shape

object ArcaneColors {
    val Void = Color(0xFF101525)
    val Night = Color(0xFF161A2C)
    val Deep = Color(0xFF1C2034)
    val Panel = Color(0xFF222238)
    val PanelStrong = Color(0xFF303047)
    val TextPrimary = Color(0xFFE8E3D4)
    val TextSecondary = Color(0xFFC1BED0)
    val TextMuted = Color(0xFFA6A5BD)
    val Outline = Color(0xFF514A6B)
    val Mood = Color(0xFFA3C5B3)
    val Hydration = Color(0xFFA6C6E5)
    val Food = Color(0xFFE7A05A)
    val Energy = Color(0xFFDAB6D2)
    val Rift = Color(0xFFB29ACB)
    val Danger = Color(0xFFEC9297)
    fun screenBrush(): Brush = Brush.verticalGradient(listOf(Void, Color(0xFF1E1C32), Color(0xFF191B30)))
    fun panelBrush(accent: Color = Rift): Brush = Brush.verticalGradient(listOf(Panel.copy(alpha = .97f), Night.copy(alpha = .97f)))
    fun ctaBrush(accent: Color = Rift): Brush = Brush.horizontalGradient(listOf(accent.copy(alpha = .38f), Energy.copy(alpha = .24f)))
}

@Composable
fun ArcaneScreenShell(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ArcaneColors.screenBrush())
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        content = content
    )
}

@Composable
fun ArcanePanel(
    modifier: Modifier = Modifier,
    accent: Color = ArcaneColors.Rift,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    if (LocalStoryEnabled.current) {
        StoryPanel(modifier = modifier, contentPadding = contentPadding, content = content)
        return
    }
    val shape = RoundedCornerShape(30.dp)
    Surface(
        modifier = modifier.shadow(
            elevation = 4.dp,
            shape = shape,
            ambientColor = accent.copy(alpha = 0.03f),
            spotColor = accent.copy(alpha = 0.055f)
        ),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.085f))
    ) {
        Column(
            modifier = Modifier
                .background(ArcaneColors.panelBrush(accent))
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun ArcanePageTitle(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    accent: Color = ArcaneColors.Rift
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(accent.copy(alpha = 0.10f))
                .border(1.dp, accent.copy(alpha = 0.26f), RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text("✦", color = accent, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = ArcaneColors.TextPrimary, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = ArcaneColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun RiftButton(
    text: String,
    modifier: Modifier = Modifier,
    accent: Color = ArcaneColors.Rift,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    Surface(
        onClick = onClick,
        modifier = modifier
            .height(58.dp)
            .shadow(6.dp, shape, spotColor = accent.copy(alpha = 0.04f)),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ArcaneColors.ctaBrush(accent)),
            contentAlignment = Alignment.Center
        ) {
            Text(text, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun ArcaneBottomNavigation(
    selectedTab: PhoneTab,
    onTabSelected: (PhoneTab) -> Unit,
    modifier: Modifier = Modifier,
    language: AppLanguage = AppLanguage.EN,
    themeMode: SpiritPawThemeMode = SpiritPawThemeMode.LIGHT
) {
    // The approved world page retains its original navigation and scene framing.
    if (selectedTab != PhoneTab.CONQUEST) {
        StoryBottomNavigation(selectedTab, onTabSelected, modifier) { shortTabLabel(it, language) }
        return
    }
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(ArcaneColors.Void)
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().height(76.dp),
            shape = shape,
            color = Color(0xFF1C2035),
            border = BorderStroke(1.dp, ArcaneColors.Outline)
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 5.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(PhoneTab.HOME, PhoneTab.AI_ASSISTANT, PhoneTab.CONQUEST, PhoneTab.CALENDAR).forEach { tab ->
                    SpiritPawNavTabItem(
                        tab = tab,
                        selected = selectedTab == tab,
                        onClick = { onTabSelected(tab) },
                        modifier = Modifier.weight(1f),
                        language = language,
                        themeMode = themeMode
                    )
                }
            }
        }
    }
}

@Composable
private fun SpiritPawNavTabItem(
    tab: PhoneTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    language: AppLanguage = AppLanguage.EN,
    themeMode: SpiritPawThemeMode = SpiritPawThemeMode.LIGHT
) {
    val accent = if (tab == PhoneTab.CONQUEST || tab == PhoneTab.HOME) SpiritPawUi.Gold else SpiritPawUi.SleepPurple
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .fillMaxHeight()
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(if (selected) accent.copy(alpha = 0.10f) else Color.Transparent)
            .selectable(selected = selected, onClick = onClick, role = Role.Tab)
            .padding(horizontal = 2.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = moonTabIcon(tab),
            contentDescription = null,
            tint = if (selected) accent else ArcaneColors.TextSecondary,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = shortTabLabel(tab, language),
            color = if (selected) accent else ArcaneColors.TextSecondary,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(3.dp))
        Box(
            modifier = Modifier.width(16.dp).height(2.dp).clip(CircleShape)
                .background(if (selected) accent else Color.Transparent)
        )
    }
}

private fun moonTabIcon(tab: PhoneTab): ImageVector = when (tab) {
    PhoneTab.HOME -> Icons.Outlined.Home
    PhoneTab.AI_ASSISTANT -> Icons.Outlined.AutoAwesome
    PhoneTab.CONQUEST -> Icons.Outlined.Explore
    PhoneTab.CALENDAR -> Icons.Outlined.Insights
    PhoneTab.PROFILE -> Icons.Outlined.PersonOutline
    PhoneTab.PET -> Icons.Outlined.Pets
}

private fun tabIconRes(tab: PhoneTab): Int = when (tab) {
    PhoneTab.HOME -> R.drawable.ic_nav_home
    PhoneTab.AI_ASSISTANT -> R.drawable.ic_nav_ai
    PhoneTab.CONQUEST -> R.drawable.ic_nav_rpg
    PhoneTab.CALENDAR -> R.drawable.ic_nav_stats
    PhoneTab.PROFILE -> R.drawable.ic_nav_profile
    PhoneTab.PET -> R.drawable.ic_nav_pet
}

private fun shortTabLabel(tab: PhoneTab, language: AppLanguage): String = when (language) {
    AppLanguage.EN -> when (tab) {
        PhoneTab.AI_ASSISTANT -> "Coach"
        PhoneTab.CONQUEST -> "World"
        PhoneTab.CALENDAR -> "Stats"
        else -> tab.label
    }
    AppLanguage.RU -> when (tab) {
        PhoneTab.HOME -> "Главная"
        PhoneTab.AI_ASSISTANT -> "Тренер"
        PhoneTab.CONQUEST -> "Мир"
        PhoneTab.CALENDAR -> "Дневник"
        PhoneTab.PROFILE -> "Профиль"
        PhoneTab.PET -> "Питомец"
    }
    AppLanguage.KK -> when (tab) {
        PhoneTab.HOME -> "Басты бет"
        PhoneTab.AI_ASSISTANT -> "AI"
        PhoneTab.CONQUEST -> "RPG"
        PhoneTab.CALENDAR -> "Статистика"
        PhoneTab.PROFILE -> "Профиль"
        PhoneTab.PET -> "Үй жануары"
    }
    AppLanguage.ZH -> when (tab) {
        PhoneTab.HOME -> "主页"
        PhoneTab.AI_ASSISTANT -> "AI"
        PhoneTab.CONQUEST -> "RPG"
        PhoneTab.CALENDAR -> "统计"
        PhoneTab.PROFILE -> "资料"
        PhoneTab.PET -> "宠物"
    }
    AppLanguage.ES -> when (tab) {
        PhoneTab.HOME -> "Inicio"
        PhoneTab.AI_ASSISTANT -> "AI"
        PhoneTab.CONQUEST -> "RPG"
        PhoneTab.CALENDAR -> "Datos"
        PhoneTab.PROFILE -> "Perfil"
        PhoneTab.PET -> "Mascota"
    }
    AppLanguage.JA -> when (tab) {
        PhoneTab.HOME -> "ホーム"
        PhoneTab.AI_ASSISTANT -> "AI"
        PhoneTab.CONQUEST -> "RPG"
        PhoneTab.CALENDAR -> "記録"
        PhoneTab.PROFILE -> "プロフ"
        PhoneTab.PET -> "ペット"
    }
    AppLanguage.FR -> when (tab) {
        PhoneTab.HOME -> "Accueil"
        PhoneTab.AI_ASSISTANT -> "AI"
        PhoneTab.CONQUEST -> "RPG"
        PhoneTab.CALENDAR -> "Stats"
        PhoneTab.PROFILE -> "Profil"
        PhoneTab.PET -> "Animal"
    }
}

fun tabAccent(tab: PhoneTab): Color = when (tab) {
    PhoneTab.HOME -> SpiritPawUi.Gold
    PhoneTab.AI_ASSISTANT -> SpiritPawUi.RiftPurple
    PhoneTab.CONQUEST -> SpiritPawUi.FireOrange
    PhoneTab.CALENDAR -> SpiritPawUi.HealthGreen
    PhoneTab.PROFILE -> SpiritPawUi.GoldSoft
    PhoneTab.PET -> SpiritPawUi.WaterBlue
}

@Composable
fun RealmSwitcher(
    mode: String,
    onModeChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val modes = listOf(
        RealmMode("survival", "Spirit Survival", "One-hand swarm combat", ArcaneColors.Rift),
        RealmMode("dungeon", "Dungeon Raids", "Turn-based relic fights", ArcaneColors.Rift),
        RealmMode("territory", "Territory Map", "Real-world zone control", ArcaneColors.Rift)
    )
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(horizontal = 2.dp)
    ) {
        items(modes) { item ->
            RealmGatewayCard(item, selected = mode == item.key, onClick = { onModeChange(item.key) })
        }
    }
}

private data class RealmMode(
    val key: String,
    val title: String,
    val subtitle: String,
    val accent: Color
)

@Composable
private fun RealmGatewayCard(
    item: RealmMode,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(28.dp)
    Surface(
        modifier = Modifier
            .width(190.dp)
            .height(108.dp)
            .shadow(if (selected) 6.dp else 3.dp, shape, spotColor = item.accent.copy(alpha = if (selected) 0.08f else 0.035f)),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, if (selected) item.accent.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.065f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = onClick)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            item.accent.copy(alpha = if (selected) 0.075f else 0.035f),
                            ArcaneColors.Panel.copy(alpha = 0.96f),
                            ArcaneColors.Night.copy(alpha = 0.98f)
                        )
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(item.accent.copy(alpha = 0.08f))
                    .border(1.dp, item.accent.copy(alpha = 0.16f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(if (selected) "◆" else "◇", color = item.accent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            Column {
                Text(item.title, color = ArcaneColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(item.subtitle, color = ArcaneColors.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}

// -----------------------------------------------------------------------------
// Moonlit SpiritPaw UI Kit
// Shared dark-fairytale surfaces for the full app.
// These components are intentionally generic so Home, Pet, Tribe, Stats,
// Profile, Food Analysis, Inventory and Rift screens can share one style.
// -----------------------------------------------------------------------------


enum class SpiritPawThemeMode {
    DARK,
    LIGHT
}

fun spiritPawAppBackground(themeMode: SpiritPawThemeMode): Brush =
    if (themeMode == SpiritPawThemeMode.DARK) SpiritPawUi.appBackground()
    else Brush.verticalGradient(listOf(Color(0xFF24243B), Color(0xFF302A43), Color(0xFF20263A)))

fun spiritPawNavBackground(themeMode: SpiritPawThemeMode): Brush = Brush.horizontalGradient(listOf(SpiritPawUi.BgDeep, SpiritPawUi.Panel, SpiritPawUi.BgDeep))
fun spiritPawPrimaryText(themeMode: SpiritPawThemeMode): Color = SpiritPawUi.Text
fun spiritPawMutedText(themeMode: SpiritPawThemeMode): Color = SpiritPawUi.TextMuted

object SpiritPawUi {
    val Bg = Color(0xFF101525)
    val BgDeep = Color(0xFF0B1020)
    val Panel = Color(0xFF202239)
    val PanelSoft = Color(0xFF29263F)
    val PanelStrong = Color(0xFF303047)
    val CardWarm = Color(0xFF2C273D)
    val Gold = Color(0xFFE7A05A)
    val GoldSoft = Color(0xFFF2C99C)
    val RiftPurple = Color(0xFFB29ACB)
    val HealthGreen = Color(0xFFA3C5B3)
    val WaterBlue = Color(0xFFA6C6E5)
    val FireOrange = Color(0xFFE7A05A)
    val SleepPurple = Color(0xFFDAB6D2)
    val Text = Color(0xFFE8E3D4)
    val TextMuted = Color(0xFFB6B6C8)
    val TextDark = Color(0xFFE8E3D4)
    val Danger = Color(0xFFEC9297)
    fun appBackground(): Brush = Brush.verticalGradient(listOf(Bg, Color(0xFF211D34), Color(0xFF141A2D)))
    fun panelBrush(accent: Color = Gold): Brush = Brush.verticalGradient(listOf(Panel.copy(alpha = .94f), BgDeep.copy(alpha = .94f)))
    fun warmCardBrush(): Brush = Brush.verticalGradient(listOf(CardWarm, Panel))
    fun riftBrush(): Brush = Brush.horizontalGradient(listOf(Color(0xFF27253F), Color(0xFF42304E), Color(0xFF27253F)))
}

enum class SpiritPawTone {
    Gold,
    Green,
    Water,
    Fire,
    Sleep,
    Rift,
    Danger
}

fun spiritPawAccent(tone: SpiritPawTone): Color = when (tone) {
    SpiritPawTone.Gold -> SpiritPawUi.Gold
    SpiritPawTone.Green -> SpiritPawUi.HealthGreen
    SpiritPawTone.Water -> SpiritPawUi.WaterBlue
    SpiritPawTone.Fire -> SpiritPawUi.FireOrange
    SpiritPawTone.Sleep -> SpiritPawUi.SleepPurple
    SpiritPawTone.Rift -> SpiritPawUi.RiftPurple
    SpiritPawTone.Danger -> SpiritPawUi.Danger
}

@Composable
fun SpiritPawScreen(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    themeMode: SpiritPawThemeMode = SpiritPawThemeMode.DARK,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(spiritPawAppBackground(themeMode))
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content
    )
}

@Composable
fun SpiritPawPanel(
    modifier: Modifier = Modifier,
    tone: SpiritPawTone = SpiritPawTone.Gold,
    cornerRadius: Int = 28,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    if (LocalStoryEnabled.current) {
        StoryPanel(modifier = modifier, contentPadding = contentPadding) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
        }
        return
    }
    val accent = spiritPawAccent(tone)
    val shape = RoundedCornerShape(cornerRadius.dp)
    Surface(
        modifier = modifier.shadow(
            elevation = 8.dp,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = 0.18f),
            spotColor = accent.copy(alpha = 0.08f)
        ),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.18f))
    ) {
        Column(
            modifier = Modifier
                .background(SpiritPawUi.panelBrush(accent))
                .padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
fun SpiritPawWarmCard(
    modifier: Modifier = Modifier,
    cornerRadius: Int = 22,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, SpiritPawUi.Gold.copy(alpha = 0.24f))
    ) {
        Column(
            modifier = Modifier
                .background(SpiritPawUi.warmCardBrush())
                .padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}

@Composable
fun SpiritPawHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    icon: String = "✦",
    tone: SpiritPawTone = SpiritPawTone.Gold,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    val accent = spiritPawAccent(tone)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(accent.copy(alpha = 0.14f))
                .border(1.dp, accent.copy(alpha = 0.32f), RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(icon, color = accent, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = SpiritPawUi.Text, fontSize = 21.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(subtitle, color = SpiritPawUi.TextMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 2)
        }
        if (actionText != null && onAction != null) {
            SpiritPawTinyButton(text = actionText, tone = tone, onClick = onAction)
        }
    }
}

@Composable
fun SpiritPawSectionTitle(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    tone: SpiritPawTone = SpiritPawTone.Gold
) {
    val accent = spiritPawAccent(tone)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(32.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(accent)
        )
        Column(Modifier.weight(1f)) {
            Text(title, color = SpiritPawUi.Text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            if (subtitle != null) {
                Text(subtitle, color = SpiritPawUi.TextMuted, fontSize = 11.sp, maxLines = 2)
            }
        }
    }
}

@Composable
fun SpiritPawPrimaryButton(
    text: String,
    modifier: Modifier = Modifier,
    tone: SpiritPawTone = SpiritPawTone.Gold,
    enabled: Boolean = true,
    icon: String? = null,
    onClick: () -> Unit
) {
    val accent = spiritPawAccent(tone)
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(52.dp),
        shape = RoundedCornerShape(20.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = accent.copy(alpha = 0.92f),
            disabledContainerColor = SpiritPawUi.PanelStrong.copy(alpha = 0.58f),
            contentColor = SpiritPawUi.BgDeep,
            disabledContentColor = SpiritPawUi.TextMuted
        )
    ) {
        if (icon != null) {
            Text(icon, fontSize = 16.sp)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun SpiritPawSecondaryButton(
    text: String,
    modifier: Modifier = Modifier,
    tone: SpiritPawTone = SpiritPawTone.Gold,
    enabled: Boolean = true,
    icon: String? = null,
    onClick: () -> Unit
) {
    val accent = spiritPawAccent(tone)
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = if (enabled) 0.45f else 0.16f)),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = if (enabled) SpiritPawUi.Text else SpiritPawUi.TextMuted
        )
    ) {
        if (icon != null) {
            Text(icon, fontSize = 15.sp)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun SpiritPawTinyButton(
    text: String,
    modifier: Modifier = Modifier,
    tone: SpiritPawTone = SpiritPawTone.Gold,
    onClick: () -> Unit
) {
    val accent = spiritPawAccent(tone)
    Surface(
        modifier = modifier.heightIn(min = 48.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.26f))
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            color = SpiritPawUi.Text,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun SpiritPawMetricCard(
    title: String,
    value: String,
    target: String,
    progress: Float,
    icon: String,
    modifier: Modifier = Modifier,
    tone: SpiritPawTone = SpiritPawTone.Gold
) {
    val accent = spiritPawAccent(tone)
    Surface(
        modifier = modifier.heightIn(min = 116.dp),
        shape = RoundedCornerShape(22.dp),
        color = SpiritPawUi.CardWarm,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.22f))
    ) {
        Column(
            modifier = Modifier.padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(icon, fontSize = 18.sp)
                }
                Column(Modifier.weight(1f)) {
                    Text(title, color = SpiritPawUi.TextDark, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(target, color = SpiritPawUi.TextDark.copy(alpha = 0.62f), fontSize = 11.sp, maxLines = 1)
                }
            }
            Text(value, color = SpiritPawUi.TextDark, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = accent,
                trackColor = SpiritPawUi.TextDark.copy(alpha = 0.12f)
            )
        }
    }
}

@Composable
fun SpiritPawStatRow(
    label: String,
    value: String,
    icon: String,
    progress: Float,
    modifier: Modifier = Modifier,
    tone: SpiritPawTone = SpiritPawTone.Gold
) {
    val accent = spiritPawAccent(tone)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(accent.copy(alpha = 0.13f))
                .border(1.dp, accent.copy(alpha = 0.24f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(icon, fontSize = 18.sp)
        }
        Column(Modifier.weight(1f)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(label, color = SpiritPawUi.Text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(value, color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = accent,
                trackColor = Color.White.copy(alpha = 0.10f)
            )
        }
    }
}

@Composable
fun SpiritPawBuildingCard(
    title: String,
    subtitle: String,
    icon: String,
    modifier: Modifier = Modifier,
    tone: SpiritPawTone = SpiritPawTone.Gold,
    badge: String? = null,
    onClick: () -> Unit
) {
    val accent = spiritPawAccent(tone)
    Surface(
        modifier = modifier
            .heightIn(min = 108.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = SpiritPawUi.Panel,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.32f))
    ) {
        Column(
            modifier = Modifier.padding(13.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Text(icon, fontSize = 26.sp)
                if (badge != null) {
                    Surface(shape = RoundedCornerShape(999.dp), color = accent.copy(alpha = 0.18f)) {
                        Text(
                            text = badge,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            color = SpiritPawUi.TextDark,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Column {
                Text(title, color = SpiritPawUi.TextDark, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(subtitle, color = SpiritPawUi.TextDark.copy(alpha = 0.70f), fontSize = 11.sp, maxLines = 2)
            }
        }
    }
}

@Composable
fun SpiritPawInventoryItemCard(
    title: String,
    subtitle: String,
    icon: String,
    modifier: Modifier = Modifier,
    tone: SpiritPawTone = SpiritPawTone.Gold,
    equipped: Boolean = false,
    onClick: () -> Unit = {}
) {
    val accent = spiritPawAccent(tone)
    Surface(
        modifier = modifier
            .height(142.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = SpiritPawUi.PanelSoft,
        border = BorderStroke(1.dp, accent.copy(alpha = if (equipped) 0.58f else 0.20f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(accent.copy(alpha = 0.13f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(icon, fontSize = 26.sp)
                }
                if (equipped) {
                    Text("✓", color = accent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
            Column {
                Text(title, color = SpiritPawUi.Text, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, color = SpiritPawUi.TextMuted, fontSize = 11.sp, maxLines = 1)
            }
        }
    }
}

@Composable
fun SpiritPawMapCard(
    title: String,
    subtitle: String,
    tags: List<String>,
    modifier: Modifier = Modifier,
    tone: SpiritPawTone = SpiritPawTone.Rift,
    recommended: Boolean = false,
    onClick: () -> Unit
) {
    val accent = spiritPawAccent(tone)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(126.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, accent.copy(alpha = if (recommended) 0.60f else 0.28f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            accent.copy(alpha = 0.18f),
                            SpiritPawUi.Panel.copy(alpha = 0.98f),
                            SpiritPawUi.BgDeep.copy(alpha = 0.98f)
                        )
                    )
                )
                .padding(14.dp)
        ) {
            Column(
                modifier = Modifier.align(Alignment.CenterStart),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(title, color = SpiritPawUi.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    if (recommended) {
                        Text("Recommended", color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Text(subtitle, color = SpiritPawUi.TextMuted, fontSize = 11.sp, maxLines = 1)
                SpiritPawTagRow(tags = tags, tone = tone)
            }
            Text("›", color = accent, fontSize = 32.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterEnd))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpiritPawTagRow(
    tags: List<String>,
    modifier: Modifier = Modifier,
    tone: SpiritPawTone = SpiritPawTone.Gold
) {
    val accent = spiritPawAccent(tone)
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        tags.forEach { tag ->
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = accent.copy(alpha = 0.13f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.20f))
            ) {
                Text(
                    text = tag,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    color = SpiritPawUi.Text,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

data class SpiritPawNavItem(
    val key: String,
    val title: String,
    val icon: String
)

@Composable
fun SpiritPawBottomBar(
    items: List<SpiritPawNavItem>,
    selectedKey: String,
    modifier: Modifier = Modifier,
    onSelect: (String) -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = SpiritPawUi.Panel.copy(alpha = 0.98f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val selected = item.key == selectedKey
                val accent = if (selected) SpiritPawUi.Gold else SpiritPawUi.TextMuted
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .selectable(selected = selected, onClick = { onSelect(item.key) }, role = Role.Tab)
                        .background(if (selected) SpiritPawUi.Gold.copy(alpha = 0.12f) else Color.Transparent)
                        .padding(vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(item.icon, fontSize = 18.sp)
                    Text(item.title, color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun SpiritPawEmptyState(
    title: String,
    subtitle: String,
    icon: String,
    modifier: Modifier = Modifier,
    tone: SpiritPawTone = SpiritPawTone.Gold,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    SpiritPawPanel(modifier = modifier.fillMaxWidth(), tone = tone) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(icon, fontSize = 34.sp)
            Text(title, color = SpiritPawUi.Text, fontSize = 17.sp, fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Text(subtitle, color = SpiritPawUi.TextMuted, fontSize = 12.sp, lineHeight = 17.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            if (actionText != null && onAction != null) {
                SpiritPawPrimaryButton(text = actionText, tone = tone, onClick = onAction)
            }
        }
    }
}
