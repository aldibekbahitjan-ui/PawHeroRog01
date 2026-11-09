package com.example.activitypet.phone

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.activitypet.engine.AppLanguage

/** Artwork frames real controls; the welcome copy is guidance, never an invented AI reply. */
@Composable
internal fun StoryCoachHeader(language: AppLanguage, messageCount: Int, onClearChat: () -> Unit) {
    val ru = language == AppLanguage.RU
    StoryPanel(contentPadding = PaddingValues(0.dp), modifier = Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(142.dp)) {
            StoryBanner(StoryBannerKind.COACH, Modifier.matchParentSize())
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(
                Color.Transparent, Color(0xFF160F21).copy(alpha = .12f), Color(0xFF160F21).copy(alpha = .94f)
            ))))
            Column(Modifier.align(Alignment.BottomStart).padding(14.dp)) {
                Text(if (ru) "Луми · Твой проводник" else "Lumi · Your guide", color = StoryPalette.Cream,
                    fontSize = 20.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
                Text(if (ru) "Сильнее с каждым маленьким шагом" else "Stronger with every little step",
                    color = StoryPalette.Cream.copy(alpha = .85f), fontSize = 12.sp)
            }
            if (messageCount > 0) {
                Surface(onClick = onClearChat, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                    .testTag("coach_clear_chat").semantics { contentDescription = if (ru) "Очистить чат" else "Clear chat" },
                    shape = CircleShape, color = StoryPalette.Ink.copy(alpha = .9f),
                    border = BorderStroke(1.dp, StoryPalette.Gold.copy(alpha = .55f))) {
                    Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                        Text("×", color = StoryPalette.Cream, fontSize = 24.sp)
                    }
                }
            }
        }
    }
}

@Composable
internal fun StoryCoachTool(title: String, kind: StoryIconKind, tag: String,
    modifier: Modifier = Modifier, onClick: () -> Unit) {
    StoryPanel(modifier = modifier.testTag(tag).clickable(role = Role.Button, onClick = onClick),
        contentPadding = PaddingValues(horizontal = 5.dp, vertical = 8.dp)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            StoryIcon(kind, Modifier.size(34.dp))
            Text(title, color = StoryPalette.Cream, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
internal fun StoryCoachModeButton(title: String, selected: Boolean, tag: String,
    modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = modifier.heightIn(min = 46.dp).testTag(tag),
        color = if (selected) StoryPalette.Gold.copy(alpha = .16f) else Color.Transparent,
        shape = RoundedCornerShape(11.dp),
        border = BorderStroke(1.dp, StoryPalette.Gold.copy(alpha = if (selected) .9f else .2f))) {
        Box(Modifier.padding(horizontal = 8.dp, vertical = 11.dp), contentAlignment = Alignment.Center) {
            Text(title, color = if (selected) StoryPalette.Gold else StoryPalette.Muted,
                fontSize = 13.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        }
    }
}

@Composable
internal fun StoryCoachWelcome(language: AppLanguage, onWorkout: () -> Unit, onSuggestion: (String) -> Unit) {
    val ru = language == AppLanguage.RU
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.testTag("coach_empty_state")) {
        StoryPanel(parchment = true, contentPadding = PaddingValues(14.dp)) {
            Text(if (ru) "С чего начнём?" else "Where shall we begin?", color = StoryPalette.Ink,
                fontFamily = FontFamily.Serif, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(5.dp))
            Text(if (ru) "Спроси о тренировке, восстановлении или питании. Для оценки блюда можно приложить фото."
                else "Ask about training, recovery or nutrition. Attach a meal photo for an estimate.",
                color = StoryPalette.Brown, fontSize = 13.sp, lineHeight = 19.sp)
        }
        StoryPanel(contentPadding = PaddingValues(14.dp), modifier = Modifier.testTag("coach_workout_card")) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StoryIcon(StoryIconKind.TRAINER, Modifier.size(46.dp))
                Column(Modifier.weight(1f)) {
                    Text(if (ru) "Мягкий старт" else "A gentle start", color = StoryPalette.Cream,
                        fontFamily = FontFamily.Serif, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text(if (ru) "Упражнения с камерой и йога" else "Camera exercises and yoga",
                        color = StoryPalette.Muted, fontSize = 12.sp, lineHeight = 17.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(if (ru) "Выбери упражнение и удобную нагрузку. Счётчик включится только после твоего старта."
                else "Choose an exercise and a comfortable target. The counter starts only when you do.",
                color = StoryPalette.Muted, fontSize = 12.sp, lineHeight = 18.sp)
            Spacer(Modifier.height(12.dp))
            StoryActionButton(if (ru) "К тренировке" else "Open training", onWorkout,
                modifier = Modifier.fillMaxWidth().testTag("coach_workout"))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            StoryCoachSuggestion(if (ru) "Питание" else "Nutrition", Modifier.weight(1f)) {
                onSuggestion(if (ru) "Как сделать питание более сбалансированным?" else "How can I make my meals more balanced?")
            }
            StoryCoachSuggestion(if (ru) "Восстановление" else "Recovery", Modifier.weight(1f)) {
                onSuggestion(if (ru) "Как восстановиться после тренировки?" else "How can I recover after a workout?")
            }
        }
    }
}

@Composable
private fun StoryCoachSuggestion(text: String, modifier: Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = modifier.heightIn(min = 44.dp),
        shape = RoundedCornerShape(22.dp), color = StoryPalette.Plum,
        border = BorderStroke(1.dp, StoryPalette.Gold.copy(alpha = .45f))) {
        Box(Modifier.padding(horizontal = 10.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
            Text(text, color = StoryPalette.Cream, fontSize = 12.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
internal fun StoryCoachInputDock(inputText: String, onInputChange: (String) -> Unit,
    selectedImage: Bitmap?, onRemoveImage: () -> Unit, onCamera: () -> Unit, onGallery: () -> Unit,
    onSend: () -> Unit, language: AppLanguage, busy: Boolean) {
    val ru = language == AppLanguage.RU
    val canSend = !busy && (inputText.isNotBlank() || selectedImage != null)
    StoryPanel(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(7.dp)) {
        if (selectedImage != null) {
            Row(Modifier.fillMaxWidth().padding(bottom = 7.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Image(bitmap = selectedImage.asImageBitmap(), contentDescription = if (ru) "Прикреплённое фото блюда" else "Attached meal photo",
                    modifier = Modifier.size(46.dp).clip(RoundedCornerShape(9.dp)), contentScale = ContentScale.Crop)
                Text(if (ru) "Фото для анализа" else "Photo to analyze", color = StoryPalette.Cream,
                    fontSize = 12.sp, modifier = Modifier.weight(1f))
                Surface(onClick = onRemoveImage, shape = CircleShape, color = StoryPalette.Plum,
                    modifier = Modifier.testTag("coach_remove_photo").semantics {
                        contentDescription = if (ru) "Убрать фото" else "Remove photo"
                    }) {
                    Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) { Text("×", color = StoryPalette.Cream, fontSize = 22.sp) }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            StoryCoachDockIcon(StoryIconKind.CAMERA, if (ru) "Камера блюда" else "Meal camera", "coach_camera", onCamera)
            StoryCoachDockIcon(StoryIconKind.SCROLL, if (ru) "Выбрать фото" else "Choose photo", "coach_gallery", onGallery)
            OutlinedTextField(value = inputText, onValueChange = onInputChange,
                modifier = Modifier.weight(1f).heightIn(min = 52.dp).testTag("coach_input"),
                placeholder = { Text(if (ru) "Спроси Луми…" else "Ask Lumi…", color = StoryPalette.Brown.copy(alpha = .65f), fontSize = 12.sp) },
                maxLines = 3, shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { if (canSend) onSend() }),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = StoryPalette.Gold,
                    unfocusedBorderColor = StoryPalette.Gold.copy(alpha = .5f),
                    focusedContainerColor = StoryPalette.Parchment, unfocusedContainerColor = StoryPalette.Parchment,
                    focusedTextColor = StoryPalette.Ink, unfocusedTextColor = StoryPalette.Ink, cursorColor = StoryPalette.Brown))
            Surface(onClick = { if (canSend) onSend() }, enabled = canSend,
                modifier = Modifier.size(44.dp).testTag("coach_send").semantics {
                    contentDescription = if (ru) "Отправить сообщение" else "Send message"
                }, shape = CircleShape, color = if (canSend) StoryPalette.Gold else StoryPalette.Plum,
                border = BorderStroke(1.dp, StoryPalette.Gold.copy(alpha = if (canSend) .9f else .3f))) {
                Box(contentAlignment = Alignment.Center) {
                    Text("➤", color = if (canSend) StoryPalette.Ink else StoryPalette.Muted, fontSize = 21.sp)
                }
            }
        }
    }
}

@Composable
private fun StoryCoachDockIcon(icon: StoryIconKind, description: String, tag: String, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = Modifier.size(44.dp).testTag(tag).semantics { contentDescription = description },
        color = StoryPalette.Ink, shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, StoryPalette.Gold.copy(alpha = .4f))) {
        Box(contentAlignment = Alignment.Center) { StoryIcon(icon, Modifier.size(30.dp)) }
    }
}
