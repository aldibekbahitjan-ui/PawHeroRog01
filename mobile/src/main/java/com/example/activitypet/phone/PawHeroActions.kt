package com.example.activitypet.phone

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.activitypet.engine.EngineResult
import com.example.activitypet.engine.PhoneAppState

/** Both entries read the same daily state and award the same village inventory. */
fun launchPawHeroRog(context: Context, state: PhoneAppState, result: EngineResult) {
    context.startActivity(Intent(context, PawHeroRogActivity::class.java).apply {
        putExtra(PawHeroRogActivity.EXTRA_ACTIVITY_SCORE, result.scores.activityScore)
        putExtra(PawHeroRogActivity.EXTRA_HYDRATION_SCORE, result.scores.hydrationScore)
        putExtra(PawHeroRogActivity.EXTRA_NUTRITION_SCORE, result.scores.nutritionScore)
        putExtra(PawHeroRogActivity.EXTRA_ENERGY_SCORE, result.petState.energy)
        putExtra(PawHeroRogActivity.EXTRA_MAP_LABEL, "Древний замок")
        putExtra(PawHeroRogActivity.EXTRA_DRUID_BLESSING, state.rpgMeta.druidBlessingId)
    })
}

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun PawHeroMealEntry(
    onDismiss: () -> Unit,
    onSave: (String, Int, Int, Int, Int) -> Unit,
    onPhoto: () -> Unit,
) {
    var mealName by rememberSaveable { mutableStateOf("") }
    var kcal by rememberSaveable { mutableStateOf("") }
    var protein by rememberSaveable { mutableStateOf("") }
    var carbs by rememberSaveable { mutableStateOf("") }
    var fat by rememberSaveable { mutableStateOf("") }
    val calories = kcal.toIntOrNull()
    val p = protein.toIntOrNull() ?: 0
    val c = carbs.toIntOrNull() ?: 0
    val f = fat.toIntOrNull() ?: 0
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = StoryPalette.Cream,
        unfocusedTextColor = StoryPalette.Cream,
        focusedLabelColor = StoryPalette.Gold,
        unfocusedLabelColor = StoryPalette.Muted,
        focusedContainerColor = StoryPalette.Ink,
        unfocusedContainerColor = StoryPalette.Ink.copy(alpha = .65f),
        focusedBorderColor = StoryPalette.Gold,
        unfocusedBorderColor = StoryPalette.Gold.copy(alpha = .4f),
        cursorColor = StoryPalette.Gold,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true }.testTag("storybook_meal_entry"),
        shape = RoundedCornerShape(20.dp),
        containerColor = StoryPalette.Plum,
        titleContentColor = StoryPalette.Cream,
        textContentColor = StoryPalette.Cream,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StoryIcon(StoryIconKind.FOOD, Modifier.size(42.dp))
                Text("Дневник питания", fontFamily = FontFamily.Serif, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            }
        },
        text = {
            Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()).imePadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                StoryPanel(modifier = Modifier.fillMaxWidth(), parchment = true, contentPadding = PaddingValues(12.dp)) {
                    Text("Запишите данные с упаковки или свою оценку порции. Запись сохранится в истории дня.", color = StoryPalette.Ink, fontSize = 12.sp, lineHeight = 17.sp)
                }
                OutlinedTextField(mealName, { mealName = it.take(80) }, label = { Text("Название блюда") }, singleLine = true,
                    colors = fieldColors, shape = RoundedCornerShape(13.dp), leadingIcon = { StoryIcon(StoryIconKind.FOOD, Modifier.size(28.dp)) },
                    modifier = Modifier.fillMaxWidth().testTag("storybook_meal_name"))
                OutlinedTextField(kcal, { kcal = it.filter(Char::isDigit).take(4) }, label = { Text("Энергия, ккал") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = fieldColors, shape = RoundedCornerShape(13.dp), leadingIcon = { StoryIcon(StoryIconKind.FLAME, Modifier.size(28.dp)) },
                    modifier = Modifier.fillMaxWidth().testTag("storybook_meal_calories"))
                OutlinedTextField(protein, { protein = it.filter(Char::isDigit).take(3) }, label = { Text("Белки, г") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = fieldColors, shape = RoundedCornerShape(13.dp), modifier = Modifier.fillMaxWidth().testTag("storybook_meal_protein"))
                OutlinedTextField(carbs, { carbs = it.filter(Char::isDigit).take(3) }, label = { Text("Углеводы, г") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = fieldColors, shape = RoundedCornerShape(13.dp), modifier = Modifier.fillMaxWidth().testTag("storybook_meal_carbs"))
                OutlinedTextField(fat, { fat = it.filter(Char::isDigit).take(3) }, label = { Text("Жиры, г") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = fieldColors, shape = RoundedCornerShape(13.dp), modifier = Modifier.fillMaxWidth().testTag("storybook_meal_fat"))
                OutlinedButton(onClick = onPhoto, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("storybook_meal_photo"),
                    shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, StoryPalette.Gold.copy(alpha = .55f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StoryPalette.Cream, containerColor = StoryPalette.Ink.copy(alpha = .5f))) {
                    StoryIcon(StoryIconKind.CAMERA, Modifier.size(28.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Открыть AI‑анализ фото и описания")
                }
                Text("Не знаешь точный состав? Добавь фото или описание блюда в чате с Луми.", color = StoryPalette.Muted, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { StoryActionButton(text = "Сохранить", onClick = { onSave(mealName, calories ?: 0, p, c, f) }, enabled = calories != null && calories in 1..5000, modifier = Modifier.testTag("storybook_meal_save")) },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена", color = StoryPalette.Cream) } },
    )
}

/** Decode gallery photographs to a bounded size before keeping them in Compose state. */
fun readMealPhoto(context: Context, uri: android.net.Uri): android.graphics.Bitmap? {
    val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var scale = 1
    while (bounds.outWidth / scale > 1280 || bounds.outHeight / scale > 1280) scale *= 2
    val options = android.graphics.BitmapFactory.Options().apply { inSampleSize = scale }
    return context.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, options) }
}
