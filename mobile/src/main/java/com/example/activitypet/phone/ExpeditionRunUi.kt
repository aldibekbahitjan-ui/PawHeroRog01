package com.example.activitypet.phone

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun ExpeditionDeliveryOverlay(saved: Boolean?, victory: Boolean, onRetry: () -> Unit, onReturn: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(0xE6101525)), contentAlignment = Alignment.Center) {
        StoryPanel(Modifier.fillMaxWidth().padding(24.dp), contentPadding = PaddingValues(22.dp)) {
            Text(if (victory) "Путь пройден" else "Экспедиция завершена", color = StoryPalette.Gold,
                fontFamily = FontFamily.Serif, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(when (saved) {
                true -> if (victory) "Добыча доставлена в убежище. Следующая карта открыта." else "Можно вернуться в поселение."
                false -> "Не удалось подтвердить сохранение. Повтори доставку — награды не дублируются."
                null -> "Возвращаемся в убежище и сохраняем результат…"
            }, color = StoryPalette.Cream, fontSize = 14.sp, lineHeight = 20.sp)
            if (saved != null) StoryActionButton(if (saved) "В Лунное убежище" else "Повторить сохранение",
                if (saved) onReturn else onRetry, Modifier.fillMaxWidth().testTag("expedition_result_return"))
        }
    }
}
