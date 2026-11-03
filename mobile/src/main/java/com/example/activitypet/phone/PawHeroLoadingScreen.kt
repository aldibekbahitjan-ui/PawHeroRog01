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
            "Синхронизируем данные…",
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
            "Деректер синхрондалуда…",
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
            "正在同步数据…",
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
            "Sincronizando datos…",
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
            "データを同期中…",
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
            "Synchronisation des données…",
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
            "Synchronizing data…",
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFFFFCF5),
                        Color(0xFFFFF8E9),
                        Color(0xFFF3F8E9),
                    ),
                ),
            )
            .padding(horizontal = 28.dp, vertical = 32.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "🐾",
                fontSize = 30.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = copy.title,
                style = MaterialTheme.typography.headlineLarge,
                color = Color(0xFF176F51),
                fontWeight = FontWeight.ExtraBold,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = copy.subtitle,
                style = MaterialTheme.typography.titleMedium,
                color = Color(0xFF2D705A),
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(22.dp))
            Image(
                painter = painterResource(R.drawable.pet_fox_tail_1),
                contentDescription = null,
                modifier = Modifier.size(238.dp),
                contentScale = ContentScale.Fit,
            )
            Spacer(Modifier.height(28.dp))

            // Deliberately transparent: only the changing stage label and the persistent bar remain.
            Text(
                text = copy.stages[safeStage],
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFF30443B),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = Color(0xFF20A66A),
                trackColor = Color(0xFFDCEADF),
            )
        }
    }
}
