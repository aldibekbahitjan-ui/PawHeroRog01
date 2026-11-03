package com.example.activitypet.phone

import com.example.activitypet.engine.AppLanguage
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
    val Void = Color(0xFF090D16)
    val Night = Color(0xFF101622)
    val Deep = Color(0xFF151E2D)
    val Panel = Color(0xFF182233)
    val PanelStrong = Color(0xFF202C40)
    val TextPrimary = Color(0xFFF8FAFF)
    val TextSecondary = Color(0xFFAEB8CC)
    val TextMuted = Color(0xFF778397)
    val Outline = Color(0x33FFFFFF)
    val Mood = Color(0xFF8EB8A8)
    val Hydration = Color(0xFF83AFC0)
    val Food = Color(0xFFB79070)
    val Energy = Color(0xFF9A91B9)
    val Rift = Color(0xFF7D8EBA)
    val Danger = Color(0xFFA86F7B)

    fun screenBrush(): Brush = Brush.verticalGradient(
        listOf(
            Color(0xFF090D16),
            Color(0xFF101622),
            Color(0xFF131B29)
        )
    )

    fun panelBrush(accent: Color = Rift): Brush = Brush.verticalGradient(
        listOf(
            accent.copy(alpha = 0.035f),
            Panel.copy(alpha = 0.97f),
            Night.copy(alpha = 0.98f)
        )
    )

    fun ctaBrush(accent: Color = Rift): Brush = Brush.horizontalGradient(
        listOf(
            Rift.copy(alpha = 0.72f),
            Energy.copy(alpha = 0.54f)
        )
    )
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
            Text("✦", color = accent, fontSize = 22.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = ArcaneColors.TextPrimary, fontSize = 25.sp, fontWeight = FontWeight.Black)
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
            Text(text, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black)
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
    val shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 8.dp, bottomEnd = 8.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 7.dp, vertical = 5.dp)
            .height(72.dp)
            .shadow(
                elevation = 4.dp,
                shape = shape,
                ambientColor = FriendlyUi.Shadow.copy(alpha = 0.16f),
                spotColor = FriendlyUi.Shadow.copy(alpha = 0.20f)
            ),
        shape = shape,
        color = FriendlyUi.InkPanel,
        border = BorderStroke(2.dp, FriendlyUi.Outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.horizontalGradient(listOf(FriendlyUi.InkPanel, FriendlyUi.InkPanelSoft, FriendlyUi.InkPanel)))
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                PhoneTab.HOME,
                PhoneTab.AI_ASSISTANT,
                PhoneTab.CONQUEST,
                PhoneTab.CALENDAR,
            ).forEach { tab ->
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

@Composable
private fun SpiritPawNavTabItem(
    tab: PhoneTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    language: AppLanguage = AppLanguage.EN,
    themeMode: SpiritPawThemeMode = SpiritPawThemeMode.LIGHT
) {
    val accent = FriendlyUi.Cyan
    val shape = RoundedCornerShape(7.dp)

    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(shape)
            .clickable(onClick = onClick)
            .background(
                if (selected) {
                    Brush.verticalGradient(
                        listOf(accent.copy(alpha = 0.19f), accent.copy(alpha = 0.07f), Color.Transparent)
                    )
                } else {
                    Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                }
            )
            .padding(horizontal = 2.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = tabIconRes(tab)),
            contentDescription = shortTabLabel(tab, language),
            modifier = Modifier
                .size(if (selected) 24.dp else 22.dp)
                .alpha(if (selected) 1f else 0.56f)
        )

        Spacer(Modifier.height(3.dp))

        Text(
            text = shortTabLabel(tab, language),
            color = if (selected) accent else FriendlyUi.CreamText.copy(alpha = 0.66f),
            fontSize = if (selected) 9.sp else 8.5.sp,
            fontWeight = if (selected) FontWeight.Black else FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(Modifier.height(2.dp))

        Box(
            modifier = Modifier
                .width(if (selected) 20.dp else 4.dp)
                .height(2.5.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(if (selected) accent else Color.Transparent)
        )
    }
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
        PhoneTab.AI_ASSISTANT -> "AI"
        PhoneTab.CONQUEST -> "RPG"
        PhoneTab.CALENDAR -> "Stats"
        else -> tab.label
    }
    AppLanguage.RU -> when (tab) {
        PhoneTab.HOME -> "Главная"
        PhoneTab.AI_ASSISTANT -> "AI"
        PhoneTab.CONQUEST -> "RPG"
        PhoneTab.CALENDAR -> "Статистика"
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
                Text(if (selected) "◆" else "◇", color = item.accent, fontSize = 15.sp, fontWeight = FontWeight.Black)
            }
            Column {
                Text(item.title, color = ArcaneColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Black, maxLines = 1)
                Text(item.subtitle, color = ArcaneColors.TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}

// -----------------------------------------------------------------------------
// Step 159 — SpiritPaw UI Kit
// Neutral dark-fantasy / cozy RPG visual system for the full app.
// These components are intentionally generic so Home, Pet, Tribe, Stats,
// Profile, Food Analysis, Inventory and Rift screens can share one style.
// -----------------------------------------------------------------------------


enum class SpiritPawThemeMode {
    DARK,
    LIGHT
}

fun spiritPawAppBackground(themeMode: SpiritPawThemeMode): Brush = when (themeMode) {
    SpiritPawThemeMode.DARK -> SpiritPawUi.appBackground()
    SpiritPawThemeMode.LIGHT -> Brush.verticalGradient(
        listOf(
            Color(0xFFF7F7F4),
            Color(0xFFF0EEE8),
            Color(0xFFE7E4DB)
        )
    )
}

fun spiritPawNavBackground(themeMode: SpiritPawThemeMode): Brush = when (themeMode) {
    SpiritPawThemeMode.DARK -> Brush.horizontalGradient(
        listOf(
            SpiritPawUi.BgDeep.copy(alpha = 0.92f),
            SpiritPawUi.Panel.copy(alpha = 0.88f),
            SpiritPawUi.BgDeep.copy(alpha = 0.92f)
        )
    )
    SpiritPawThemeMode.LIGHT -> Brush.horizontalGradient(
        listOf(
            Color(0xFFFDFBF7).copy(alpha = 0.98f),
            Color(0xFFF4F0E8).copy(alpha = 0.98f),
            Color(0xFFFDFBF7).copy(alpha = 0.98f)
        )
    )
}

fun spiritPawPrimaryText(themeMode: SpiritPawThemeMode): Color = when (themeMode) {
    SpiritPawThemeMode.DARK -> SpiritPawUi.Text
    SpiritPawThemeMode.LIGHT -> SpiritPawUi.TextDark
}

fun spiritPawMutedText(themeMode: SpiritPawThemeMode): Color = when (themeMode) {
    SpiritPawThemeMode.DARK -> SpiritPawUi.TextMuted
    SpiritPawThemeMode.LIGHT -> Color(0xFF5E6470)
}

object SpiritPawUi {
    val Bg = Color(0xFF07111F)
    val BgDeep = Color(0xFF050A12)
    val Panel = Color(0xFF101A2A)
    val PanelSoft = Color(0xFF182234)
    val PanelStrong = Color(0xFF202C40)
    val CardWarm = Color(0xFFE8DCC5)
    val Gold = Color(0xFFC6A15B)
    val GoldSoft = Color(0xFFE0C58A)
    val RiftPurple = Color(0xFF7C4DFF)
    val HealthGreen = Color(0xFF8FBF5A)
    val WaterBlue = Color(0xFF6CA7C8)
    val FireOrange = Color(0xFFD9823B)
    val SleepPurple = Color(0xFF9A84C8)
    val Text = Color(0xFFF4EBD8)
    val TextMuted = Color(0xFF9CA8B8)
    val TextDark = Color(0xFF172033)
    val Danger = Color(0xFFC85656)

    fun appBackground(): Brush = Brush.verticalGradient(
        listOf(
            Color(0xFF06101B),
            Color(0xFF091421),
            Color(0xFF0E1726)
        )
    )

    fun panelBrush(accent: Color = Gold): Brush = Brush.verticalGradient(
        listOf(
            accent.copy(alpha = 0.045f),
            Panel.copy(alpha = 0.76f),
            BgDeep.copy(alpha = 0.84f)
        )
    )

    fun warmCardBrush(): Brush = Brush.verticalGradient(
        listOf(
            Color(0xFFF0E2C9),
            Color(0xFFE3D2B6)
        )
    )

    fun riftBrush(): Brush = Brush.horizontalGradient(
        listOf(
            Color(0xFF1D1B3A),
            Color(0xFF3A245E),
            Color(0xFF1D1B3A)
        )
    )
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
            Text(icon, color = accent, fontSize = 22.sp, fontWeight = FontWeight.Black)
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = SpiritPawUi.Text, fontSize = 21.sp, fontWeight = FontWeight.Black, maxLines = 1)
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
            Text(title, color = SpiritPawUi.Text, fontSize = 17.sp, fontWeight = FontWeight.Black)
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
            contentColor = Color.White,
            disabledContentColor = SpiritPawUi.TextMuted
        )
    ) {
        if (icon != null) {
            Text(icon, fontSize = 16.sp)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.Black)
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
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.Black)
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
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.26f))
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            color = SpiritPawUi.Text,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black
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
                    Text(title, color = SpiritPawUi.TextDark, fontSize = 12.sp, fontWeight = FontWeight.Black)
                    Text(target, color = SpiritPawUi.TextDark.copy(alpha = 0.62f), fontSize = 10.sp, maxLines = 1)
                }
            }
            Text(value, color = SpiritPawUi.TextDark, fontSize = 22.sp, fontWeight = FontWeight.Black)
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
                Text(value, color = accent, fontSize = 12.sp, fontWeight = FontWeight.Black)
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
        color = Color(0xFFE6D8BE),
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
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
            Column {
                Text(title, color = SpiritPawUi.TextDark, fontSize = 15.sp, fontWeight = FontWeight.Black, maxLines = 1)
                Text(subtitle, color = SpiritPawUi.TextDark.copy(alpha = 0.70f), fontSize = 10.sp, maxLines = 2)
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
                    Text("✓", color = accent, fontSize = 18.sp, fontWeight = FontWeight.Black)
                }
            }
            Column {
                Text(title, color = SpiritPawUi.Text, fontSize = 13.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, color = SpiritPawUi.TextMuted, fontSize = 10.sp, maxLines = 1)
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
                    Text(title, color = SpiritPawUi.Text, fontSize = 18.sp, fontWeight = FontWeight.Black)
                    if (recommended) {
                        Text("Recommended", color = accent, fontSize = 10.sp, fontWeight = FontWeight.Black)
                    }
                }
                Text(subtitle, color = SpiritPawUi.TextMuted, fontSize = 11.sp, maxLines = 1)
                SpiritPawTagRow(tags = tags, tone = tone)
            }
            Text("›", color = accent, fontSize = 32.sp, fontWeight = FontWeight.Black, modifier = Modifier.align(Alignment.CenterEnd))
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
                    fontSize = 10.sp,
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
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onSelect(item.key) }
                        .background(if (selected) SpiritPawUi.Gold.copy(alpha = 0.12f) else Color.Transparent)
                        .padding(vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(item.icon, fontSize = 18.sp)
                    Text(item.title, color = accent, fontSize = 10.sp, fontWeight = FontWeight.Black, maxLines = 1)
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
            Text(title, color = SpiritPawUi.Text, fontSize = 17.sp, fontWeight = FontWeight.Black, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Text(subtitle, color = SpiritPawUi.TextMuted, fontSize = 12.sp, lineHeight = 17.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            if (actionText != null && onAction != null) {
                SpiritPawPrimaryButton(text = actionText, tone = tone, onClick = onAction)
            }
        }
    }
}
