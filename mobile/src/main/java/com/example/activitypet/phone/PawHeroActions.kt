package com.example.activitypet.phone

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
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
        putExtra(PawHeroRogActivity.EXTRA_VILLAGE_ATTACK_BONUS, if ("iron_sword" in state.rpgMeta.craftedForgeItemIds) 2 else 0)
        putExtra(PawHeroRogActivity.EXTRA_VILLAGE_HP_BONUS, if ("scout_armor" in state.rpgMeta.craftedForgeItemIds) 10 else 0)
    })
}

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
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Дневник питания") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Запишите данные с упаковки или свою оценку порции. Запись сохранится в истории дня.")
                OutlinedTextField(mealName, { mealName = it.take(80) }, label = { Text("Название блюда") }, singleLine = true)
                OutlinedTextField(kcal, { kcal = it.filter(Char::isDigit).take(4) }, label = { Text("Энергия, ккал") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(protein, { protein = it.filter(Char::isDigit).take(3) }, label = { Text("Белки, г") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(carbs, { carbs = it.filter(Char::isDigit).take(3) }, label = { Text("Углеводы, г") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(fat, { fat = it.filter(Char::isDigit).take(3) }, label = { Text("Жиры, г") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                TextButton(onClick = onPhoto) { Text("Открыть AI‑анализ фото и описания") }
                Text("Облачный анализ требует настроенного AI‑сервиса. Камера упражнений работает отдельно, на устройстве.", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(onClick = { onSave(mealName, calories ?: 0, p, c, f) }, enabled = calories != null && calories in 1..5000) { Text("Сохранить") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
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
