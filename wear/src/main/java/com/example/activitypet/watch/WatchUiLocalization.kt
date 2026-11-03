package com.example.activitypet.watch

import com.example.activitypet.engine.AppLanguage

fun watchUiText(language: AppLanguage, raw: String): String {
    val exact = when (raw) {
        "Fox Cat" -> listOf("Fox Cat", "Лис-дух", "Түлкі рухы", "灵狐", "Zorro espíritu", "フォックススピリット", "Esprit renard")
        "No sync yet" -> listOf("No sync yet", "Синхронизации ещё нет", "Синхрондау әлі жоқ", "尚未同步", "Aún no hay sincronización", "まだ同期されていません", "Pas encore de synchronisation")
        "Open phone app once" -> listOf("Open phone app once", "Откройте приложение на телефоне", "Телефондағы қолданбаны бір рет ашыңыз", "请先打开手机应用", "Abre la app del teléfono", "スマホアプリを一度開いてください", "Ouvrez l’application mobile")
        "Meal plan (AI)" -> listOf("Meal plan (AI)", "План питания (ИИ)", "Тамақтану жоспары (AI)", "饮食计划（AI）", "Plan de alimentación (IA)", "食事プラン（AI）", "Plan alimentaire (IA)")
        "Sync" -> listOf("Sync", "Синхронизировать", "Синхрондау", "同步", "Sincronizar", "同期", "Synchroniser")
        else -> null
    }
    if (exact != null) return exact[languageIndex(language)]

    var result = raw
    val replacements = when (language) {
        AppLanguage.EN -> listOf("г" to "g", "ч" to "h", "ккал" to "kcal")
        AppLanguage.RU -> listOf("Meal plan (AI)" to "План питания (ИИ)", "Sync" to "Синхронизировать", "h" to "ч", "kcal" to "ккал", "g" to "г")
        AppLanguage.KK -> listOf("Meal plan (AI)" to "Тамақтану жоспары (AI)", "Sync" to "Синхрондау", "h" to "сағ", "kcal" to "ккал", "g" to "г")
        AppLanguage.ZH -> listOf("Meal plan (AI)" to "饮食计划（AI）", "Sync" to "同步", "h" to "小时", "kcal" to "千卡", "g" to "克")
        AppLanguage.ES -> listOf("Meal plan (AI)" to "Plan de alimentación (IA)", "Sync" to "Sincronizar", "h" to "h", "kcal" to "kcal", "g" to "g")
        AppLanguage.JA -> listOf("Meal plan (AI)" to "食事プラン（AI）", "Sync" to "同期", "h" to "時間", "kcal" to "kcal", "g" to "g")
        AppLanguage.FR -> listOf("Meal plan (AI)" to "Plan alimentaire (IA)", "Sync" to "Synchroniser", "h" to "h", "kcal" to "kcal", "g" to "g")
    }
    replacements.forEach { (from, to) -> result = result.replace(from, to, ignoreCase = false) }
    return result
}

private fun languageIndex(language: AppLanguage): Int = when (language) {
    AppLanguage.EN -> 0
    AppLanguage.RU -> 1
    AppLanguage.KK -> 2
    AppLanguage.ZH -> 3
    AppLanguage.ES -> 4
    AppLanguage.JA -> 5
    AppLanguage.FR -> 6
}
