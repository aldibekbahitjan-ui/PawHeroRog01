package com.example.activitypet.phone

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * PawHero Pixel Fitness UI kit.
 *
 * The light fitness surfaces and dark RPG assets deliberately share one palette:
 * warm cream, ink-blue panels, brown pixel-like borders, cyan progress, muted
 * green actions and small copper reward accents.
 */
object FriendlyUi {
    val CanvasTop = Color(0xFFF4E5C7)
    val CanvasBottom = Color(0xFFDCC59B)
    val Surface = Color(0xFFF4E2BA)
    val SurfaceWarm = Color(0xFFEAD3A7)
    val SurfaceMuted = Color(0xFFD6BE91)
    val Text = Color(0xFF18182A)
    val TextSecondary = Color(0xFF554B49)
    val TextMuted = Color(0xFF786B5D)
    val Outline = Color(0xFF5B402C)
    val Green = Color(0xFF4D8738)
    val GreenDark = Color(0xFF315D2B)
    val Mint = Color(0xFFD5E0B2)
    val Blue = Color(0xFF22BFD3)
    val BlueSoft = Color(0xFFC5E4DC)
    val Purple = Color(0xFF29263F)
    val PurpleSoft = Color(0xFFCFC2A5)
    val Gold = Color(0xFFD68A35)
    val GoldSoft = Color(0xFFF0C98E)
    val Orange = Color(0xFFD16931)
    val OrangeSoft = Color(0xFFF1BE93)
    val Red = Color(0xFFB84F4C)
    val Shadow = Color(0xFF211824)
    val InkPanel = Color(0xFF171827)
    val InkPanelSoft = Color(0xFF24243A)
    val CreamText = Color(0xFFF5E8C9)
    val Cyan = Color(0xFF26C6D9)
    val Copper = Color(0xFFD47731)

    fun appBackground(): Brush = Brush.verticalGradient(
        listOf(CanvasTop, Color(0xFFEAD6AE), CanvasBottom)
    )

    fun greenButton(): Brush = Brush.verticalGradient(
        listOf(Color(0xFF5A963E), GreenDark)
    )

    fun purpleButton(): Brush = Brush.horizontalGradient(
        listOf(InkPanelSoft, Purple)
    )
}

@Composable
fun FriendlyCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 10.dp,
    color: Color = FriendlyUi.Surface,
    borderColor: Color = FriendlyUi.Outline,
    padding: PaddingValues = PaddingValues(14.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier.shadow(
            elevation = 3.dp,
            shape = shape,
            ambientColor = FriendlyUi.Shadow.copy(alpha = 0.07f),
            spotColor = FriendlyUi.Shadow.copy(alpha = 0.09f)
        ),
        shape = shape,
        color = color,
        border = BorderStroke(2.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(padding),
            content = content
        )
    }
}

@Composable
fun FriendlyHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        if (leading != null) leading()
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = FriendlyUi.Text,
                fontSize = 21.sp,
                lineHeight = 25.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = FriendlyUi.TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailing != null) trailing()
    }
}

@Composable
fun FriendlyIconButton(
    text: String? = null,
    iconRes: Int? = null,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
    accent: Color = FriendlyUi.Green,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .size(42.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = FriendlyUi.InkPanel,
        border = BorderStroke(2.dp, FriendlyUi.Outline),
        shadowElevation = 2.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (iconRes != null) {
                Image(
                    painter = painterResource(id = iconRes),
                    contentDescription = contentDescription ?: text,
                    modifier = Modifier.size(25.dp)
                )
            } else {
                Text(text.orEmpty(), color = accent, fontSize = 18.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
fun FriendlyPrimaryButton(
    text: String,
    modifier: Modifier = Modifier,
    icon: String? = null,
    purple: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(8.dp)
    Surface(
        modifier = modifier
            .height(54.dp)
            .shadow(4.dp, shape, spotColor = (if (purple) FriendlyUi.Purple else FriendlyUi.Green).copy(alpha = 0.18f))
            .clickable(enabled = enabled, onClick = onClick),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(2.dp, FriendlyUi.Outline)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (!enabled) Brush.linearGradient(listOf(Color(0xFFC9CDC9), Color(0xFFB7BBB7)))
                    else if (purple) FriendlyUi.purpleButton()
                    else FriendlyUi.greenButton()
                ),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Text(icon, color = Color.White, fontSize = 17.sp)
                    Spacer(Modifier.width(8.dp))
                }
                Text(text, color = FriendlyUi.CreamText, fontSize = 15.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
            }
        }
    }
}

@Composable
fun FriendlyQuickAction(
    title: String,
    icon: String? = null,
    iconRes: Int? = null,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
    accent: Color = FriendlyUi.Green,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .height(54.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = FriendlyUi.InkPanel,
        border = BorderStroke(2.dp, FriendlyUi.Outline),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (iconRes != null) {
                Image(
                    painter = painterResource(id = iconRes),
                    contentDescription = contentDescription ?: title,
                    modifier = Modifier.size(24.dp)
                )
            } else {
                Text(icon.orEmpty(), fontSize = 16.sp)
            }
            Spacer(Modifier.width(6.dp))
            Text(
                title,
                color = FriendlyUi.CreamText,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun FriendlyMetricTile(
    label: String,
    value: String,
    helper: String,
    icon: String? = null,
    iconRes: Int? = null,
    contentDescription: String? = null,
    accent: Color,
    progress: Float,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    FriendlyCard(
        modifier = modifier.height(104.dp),
        cornerRadius = 18.dp,
        padding = PaddingValues(10.dp),
        borderColor = FriendlyUi.Outline,
        onClick = onClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                if (iconRes != null) {
                    Image(
                        painter = painterResource(id = iconRes),
                        contentDescription = contentDescription ?: label,
                        modifier = Modifier.size(21.dp)
                    )
                } else {
                    Text(icon.orEmpty(), fontSize = 14.sp)
                }
            }
            Spacer(Modifier.width(7.dp))
            Text(
                label,
                color = FriendlyUi.TextSecondary,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(5.dp))
        Text(
            value,
            color = FriendlyUi.Text,
            fontSize = 17.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            helper,
            color = FriendlyUi.TextMuted,
            fontSize = 8.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.weight(1f))
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = accent,
            trackColor = accent.copy(alpha = 0.13f)
        )
    }
}

@Composable
fun FriendlySectionTitle(
    title: String,
    action: String? = null,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = FriendlyUi.Text, fontSize = 14.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f))
        if (action != null) {
            Text(action, color = FriendlyUi.TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun FriendlyLandscapeBackdrop(modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFFDDF4FB),
                        Color(0xFFF2F7E8),
                        Color(0xFFE8E3C8)
                    )
                )
            )
    ) {
        drawFriendlyLandscape()
    }
}

private fun DrawScope.drawFriendlyLandscape() {
    val w = size.width
    val h = size.height

    drawCircle(
        color = Color(0xFFFFE7A5).copy(alpha = 0.78f),
        radius = w * 0.12f,
        center = Offset(w * 0.82f, h * 0.18f)
    )

    drawOval(
        color = Color.White.copy(alpha = 0.62f),
        topLeft = Offset(w * 0.08f, h * 0.12f),
        size = Size(w * 0.28f, h * 0.10f)
    )
    drawOval(
        color = Color.White.copy(alpha = 0.52f),
        topLeft = Offset(w * 0.50f, h * 0.10f),
        size = Size(w * 0.24f, h * 0.08f)
    )

    drawOval(
        color = Color(0xFFAED9C0).copy(alpha = 0.75f),
        topLeft = Offset(-w * 0.18f, h * 0.44f),
        size = Size(w * 0.78f, h * 0.50f)
    )
    drawOval(
        color = Color(0xFF91C9AF).copy(alpha = 0.65f),
        topLeft = Offset(w * 0.34f, h * 0.47f),
        size = Size(w * 0.86f, h * 0.48f)
    )
    drawOval(
        color = Color(0xFF7EB69D).copy(alpha = 0.34f),
        topLeft = Offset(w * 0.12f, h * 0.62f),
        size = Size(w * 0.90f, h * 0.38f)
    )
}

@Composable
fun FriendlyChartBars(
    values: List<Int>,
    modifier: Modifier = Modifier,
    accent: Color = FriendlyUi.Green,
    maxValue: Int? = null,
) {
    val normalizedValues = if (values.size >= 7) values.take(7) else values + List(7 - values.size) { 0 }
    val actualMax = normalizedValues.maxOrNull()?.coerceAtLeast(1) ?: 1
    val scaleMax = maxOf(maxValue ?: 0, actualMax, 1)
    val dayLabels = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        normalizedValues.forEachIndexed { index, value ->
            val ratio = (value.toFloat() / scaleMax).coerceIn(0f, 1f)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    if (value > 0) {
                        Box(
                            modifier = Modifier
                                .width(15.dp)
                                .fillMaxHeight(ratio.coerceAtLeast(0.035f))
                                .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(accent.copy(alpha = 0.68f), accent)
                                    )
                                )
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .width(15.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(accent.copy(alpha = 0.16f))
                        )
                    }
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    dayLabels[index],
                    color = FriendlyUi.CreamText.copy(alpha = 0.72f),
                    fontSize = 8.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }
    }
}
