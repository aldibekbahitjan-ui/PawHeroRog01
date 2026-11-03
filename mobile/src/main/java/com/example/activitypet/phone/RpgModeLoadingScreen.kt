package com.example.activitypet.phone

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.activitypet.engine.AppLanguage
import kotlin.math.roundToInt

private data class RpgLoadingCopy(
    val modeLabel: String,
    val stages: List<String>,
)

private fun rpgLoadingCopy(language: AppLanguage): RpgLoadingCopy = when (language) {
    AppLanguage.RU -> RpgLoadingCopy(
        modeLabel = "РЕЖИМ RPG",
        stages = listOf(
            "Пробуждаем портал…",
            "Собираем путь в Разлом…",
            "Синхронизируем героя…",
            "Разлом искажает лес…",
            "Открываем Разлом…",
        ),
    )
    AppLanguage.KK -> RpgLoadingCopy(
        modeLabel = "RPG РЕЖИМІ",
        stages = listOf(
            "Портал оянуда…",
            "Жарыққа жол салынуда…",
            "Кейіпкер синхрондалуда…",
            "Жарық орманды өзгертуде…",
            "Жарық ашылуда…",
        ),
    )
    AppLanguage.ZH -> RpgLoadingCopy(
        modeLabel = "RPG 模式",
        stages = listOf(
            "正在唤醒传送门…",
            "正在构筑裂隙之路…",
            "正在同步英雄…",
            "裂隙正在侵蚀森林…",
            "正在开启裂隙…",
        ),
    )
    AppLanguage.ES -> RpgLoadingCopy(
        modeLabel = "MODO RPG",
        stages = listOf(
            "Despertando el portal…",
            "Trazando el camino a la Grieta…",
            "Sincronizando al héroe…",
            "La Grieta distorsiona el bosque…",
            "Abriendo la Grieta…",
        ),
    )
    AppLanguage.JA -> RpgLoadingCopy(
        modeLabel = "RPG モード",
        stages = listOf(
            "ポータルを起動中…",
            "裂け目への道を構築中…",
            "ヒーローを同期中…",
            "裂け目が森を侵食中…",
            "裂け目を開いています…",
        ),
    )
    AppLanguage.FR -> RpgLoadingCopy(
        modeLabel = "MODE RPG",
        stages = listOf(
            "Réveil du portail…",
            "Ouverture du chemin vers la Faille…",
            "Synchronisation du héros…",
            "La Faille déforme la forêt…",
            "Ouverture de la Faille…",
        ),
    )
    AppLanguage.EN -> RpgLoadingCopy(
        modeLabel = "RPG MODE",
        stages = listOf(
            "Awakening the portal…",
            "Building the path to the Rift…",
            "Synchronizing the hero…",
            "The Rift is distorting the forest…",
            "Opening the Rift…",
        ),
    )
}

private val rpgLoadingProgress = listOf(0.12f, 0.32f, 0.54f, 0.78f, 1f)

@Composable
fun RpgModeLoadingScreen(
    language: AppLanguage,
    stage: Int,
) {
    val copy = rpgLoadingCopy(language)
    val safeStage = stage.coerceIn(0, copy.stages.lastIndex)
    val animatedProgress by animateFloatAsState(
        targetValue = rpgLoadingProgress[safeStage],
        animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing),
        label = "rpg_mode_loading_progress",
    )

    // Resolve all five resources on the first composition. Keeping every frame mounted
    // prevents a blank flash while Android decodes the next frame.
    val backgroundPainters = listOf(
        painterResource(R.drawable.rpg_splashscreen_1),
        painterResource(R.drawable.rpg_splashscreen_2),
        painterResource(R.drawable.rpg_splashscreen_3),
        painterResource(R.drawable.rpg_splashscreen_4),
        painterResource(R.drawable.rpg_splashscreen_5),
    )
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {},
            ),
    ) {
        backgroundPainters.forEachIndexed { index, painter ->
            Image(
                painter = painter,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(if (index == safeStage) 1f else 0f),
                contentScale = ContentScale.Crop,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to Color.Black.copy(alpha = 0.36f),
                            0.24f to Color.Transparent,
                            0.62f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.66f),
                        ),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 52.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "PawHero",
                color = Color(0xFFF1E6FF),
                fontSize = 42.sp,
                lineHeight = 44.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "◇  ${copy.modeLabel}  ◇",
                color = Color(0xFFD99AFF),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 2.sp,
                textAlign = TextAlign.Center,
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 28.dp, vertical = 44.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xB3121020))
                .border(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color(0xFF8A5BD1).copy(alpha = 0.28f),
                            Color(0xFFDFA8FF).copy(alpha = 0.76f),
                            Color(0xFF8A5BD1).copy(alpha = 0.28f),
                        ),
                    ),
                    shape = RoundedCornerShape(22.dp),
                )
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = copy.stages[safeStage],
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFFF5EEFF),
                fontSize = 16.sp,
                lineHeight = 21.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(15.dp))
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = Color(0xFF9B55F5),
                trackColor = Color(0xFF211735).copy(alpha = 0.88f),
            )
            Spacer(Modifier.height(9.dp))
            Text(
                text = "${(animatedProgress * 100).roundToInt()}%",
                color = Color(0xFFD8C6EE),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                textAlign = TextAlign.Center,
            )
        }
    }
}
