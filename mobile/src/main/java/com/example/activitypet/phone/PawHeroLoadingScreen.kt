package com.example.activitypet.phone

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.activitypet.engine.AppLanguage

private data class PawHeroLoadingCopy(
    val title: String,
    val subtitle: String,
    val stages: List<String>,
)

private fun pawHeroLoadingCopy(language: AppLanguage): PawHeroLoadingCopy = when (language) {
    AppLanguage.RU -> PawHeroLoadingCopy(
        title = "PawHero",
        subtitle = "Пробуждаем твоего питомца…",
        stages = listOf(
            "Загружаем профиль…",
            "Проверяем дневной прогресс…",
            "Зажигаем лунные огни…",
            "Готовим питомца…",
            "Питомец почти готов!",
        ),
    )
    AppLanguage.KK -> PawHeroLoadingCopy(
        title = "PawHero",
        subtitle = "Үй жануарыңды оятып жатырмыз…",
        stages = listOf(
            "Профиль жүктелуде…",
            "Күндік прогресс тексерілуде…",
            "Ай шамдары жағылуда…",
            "Үй жануары дайындалуда…",
            "Үй жануары дайын деуге болады!",
        ),
    )
    AppLanguage.ZH -> PawHeroLoadingCopy(
        title = "PawHero",
        subtitle = "正在唤醒你的宠物…",
        stages = listOf(
            "正在加载个人资料…",
            "正在检查每日进度…",
            "正在点亮月光…",
            "正在准备宠物…",
            "宠物马上就绪！",
        ),
    )
    AppLanguage.ES -> PawHeroLoadingCopy(
        title = "PawHero",
        subtitle = "Despertando a tu mascota…",
        stages = listOf(
            "Cargando perfil…",
            "Comprobando el progreso diario…",
            "Encendiendo las luces lunares…",
            "Preparando a tu mascota…",
            "¡Tu mascota casi está lista!",
        ),
    )
    AppLanguage.JA -> PawHeroLoadingCopy(
        title = "PawHero",
        subtitle = "ペットを目覚めさせています…",
        stages = listOf(
            "プロフィールを読み込み中…",
            "今日の進捗を確認中…",
            "月の灯りをともしています…",
            "ペットを準備中…",
            "もうすぐ準備完了！",
        ),
    )
    AppLanguage.FR -> PawHeroLoadingCopy(
        title = "PawHero",
        subtitle = "Réveil de ton compagnon…",
        stages = listOf(
            "Chargement du profil…",
            "Vérification du progrès quotidien…",
            "Allumage des lumières lunaires…",
            "Préparation de ton compagnon…",
            "Ton compagnon est presque prêt !",
        ),
    )
    AppLanguage.EN -> PawHeroLoadingCopy(
        title = "PawHero",
        subtitle = "Waking up your pet…",
        stages = listOf(
            "Loading profile…",
            "Checking daily progress…",
            "Lighting the moon lanterns…",
            "Preparing your pet…",
            "Your pet is almost ready!",
        ),
    )
}

@Composable
fun PawHeroLaunchLoadingScreen(
    language: AppLanguage,
    stage: Int,
    stageCount: Int,
) {
    val copy = pawHeroLoadingCopy(language)
    val safeStage = stage.coerceIn(0, copy.stages.lastIndex)
    val targetProgress = ((safeStage + 1).toFloat() / stageCount.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = androidx.compose.animation.core.tween(
            durationMillis = 420,
            easing = FastOutSlowInEasing,
        ),
        label = "pawhero_launch_progress",
    )

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF101525))) {
        Image(
            painter = painterResource(R.drawable.moon_sanctuary),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF101525).copy(alpha = 0.72f), Color(0xFF101525).copy(alpha = 0.12f), Color(0xFF101525).copy(alpha = 0.94f)))))
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "☾  PAWHERO",
                style = MaterialTheme.typography.headlineLarge,
                letterSpacing = 4.sp,
                color = StoryPalette.Gold,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = copy.subtitle,
                style = MaterialTheme.typography.titleSmall,
                color = Color(0xFFDAB6D2),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(28.dp))
            MoonFoxArt(modifier = Modifier.size(264.dp))
            Spacer(Modifier.height(32.dp))
            StoryGameSurface(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = copy.stages[safeStage],
                        modifier = Modifier.fillMaxWidth(),
                        color = Color(0xFFE8E3D4),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(18.dp))
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(999.dp)),
                        color = StoryPalette.Gold,
                        trackColor = Color(0xFF493249),
                    )
                }
            }
        }
    }
}
