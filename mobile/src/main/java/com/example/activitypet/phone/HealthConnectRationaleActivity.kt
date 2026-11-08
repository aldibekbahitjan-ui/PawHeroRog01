package com.example.activitypet.phone

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.example.activitypet.engine.AppLanguage

/** Offline privacy details, also opened from Android health permission rationale. */
class HealthConnectRationaleActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val russian = PhoneRepository.get(applicationContext).state.value.language == AppLanguage.RU
        fun copy(ru: String, en: String) = if (russian) ru else en
        fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(28), dp(24), dp(28))
            setBackgroundColor(0xFF101525.toInt())
        }
        fun paragraph(heading: String, body: String) {
            content.addView(TextView(this).apply {
                text = heading
                textSize = 20f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(0xFFE9B36A.toInt())
                setPadding(0, dp(24), 0, dp(8))
                if (android.os.Build.VERSION.SDK_INT >= 28) isAccessibilityHeading = true
            })
            content.addView(TextView(this).apply {
                text = body
                textSize = 16f
                setTextColor(0xFFE8E3D4.toInt())
                setLineSpacing(dp(3).toFloat(), 1f)
            })
        }
        content.addView(TextView(this).apply {
            text = copy("PawHero · Твои данные", "PawHero · Your data")
            textSize = 26f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(0xFFE8E3D4.toInt())
        })
        paragraph("Health Connect", copy(
            "С твоего разрешения PawHero читает шаги, сон, вариабельность пульса (HRV) и пульс в покое. Они используются для дневника, состояния духа и оценки восстановления. Можно разрешить только часть данных. Отсутствующие показатели не заменяются выдуманными. Эти оценки предназначены для фитнеса и самонаблюдения, не для диагностики или назначения нагрузки.",
            "With your permission, PawHero reads steps, sleep, heart-rate variability (HRV) and resting heart rate for your diary, spirit and recovery estimate. You can grant individual permissions. Missing readings are not fabricated. These estimates are for fitness and personal tracking, not diagnosis or exercise prescriptions."
        ))
        paragraph(copy("Что хранится на телефоне", "What stays on your phone"), copy(
            "Профиль, привычки, история питания и тренировок, фотографии сохранённых блюд и игровой прогресс хранятся в закрытом каталоге приложения. Автоматическая облачная копия Android отключена. При подключении Wear OS состояние духа и доступные показатели передаются сопряжённым часам через Google Data Layer. PawHero не отправляет эти записи рекламодателям.",
            "Your profile, habits, food and workout history, saved meal photos and game progress are stored in the app's private directory. Automatic Android cloud backup is disabled. When Wear OS is connected, spirit status and available metrics are sent to your paired watch through Google Data Layer. PawHero does not send these records to advertisers."
        ))
        paragraph(copy("Камера и питание", "Camera and food"), copy(
            "Распознавание упражнений и поз йоги работает на устройстве; видеопоток тренировки не отправляется AI-сервису. Для анализа еды выбранная фотография или введённый текст отправляются настроенному AI-сервису только после твоего действия. Без подключения можно вести дневник вручную. Отправляй только сведения, которыми хочешь поделиться с оператором сервиса.",
            "Exercise and yoga pose detection runs on the device; workout video is not sent to the AI service. Food analysis sends your selected photo or entered text to the configured AI service only when you request analysis. The manual diary works without it. Only send information you want to share with its operator."
        ))
        paragraph(copy("AI и сеть", "AI and network"), copy(
            "AI требует отдельно настроенного HTTPS-сервера и действующего доступа. Без них приложение сообщает об отсутствии подключения. Сервер анализа еды может обращаться к Gemini; обработка отправленного содержимого также зависит от политики оператора и провайдера. История и показатели Health Connect не загружаются автоматически для анализа еды. Ключ провайдера не включается в APK.",
            "AI requires a separately configured HTTPS gateway and valid access. Without them the app reports that it is not connected. The food gateway may call Gemini; processing of submitted content also depends on the operator's and provider's policies. Your diary and Health Connect readings are not automatically uploaded for food analysis. The provider key is not bundled in the APK."
        ))
        paragraph(copy("Копия и удаление", "Backup and deletion"), copy(
            "В настройках можно экспортировать прогресс в выбранный файл и восстановить его с подтверждением. Копия содержит личные записи и не является зашифрованным хранилищем; место хранения выбираешь ты. При удалении приложения локальные данные теряются, если не сохранена копия. Доступ к Health Connect можно отозвать в системных настройках; это не удаляет исходные записи Health Connect.",
            "Settings let you export progress to a file you choose and restore it after confirmation. The backup contains personal records and is not an encrypted vault; you choose where to keep it. Uninstalling removes local app data unless you made a backup. You can revoke Health Connect access in system settings; this does not delete the source Health Connect records."
        ))
        content.addView(Button(this).apply {
            text = copy("Разрешения Health Connect", "Health Connect permissions")
            minHeight = dp(48)
            setOnClickListener {
                try {
                    startActivity(Intent("androidx.health.ACTION_HEALTH_CONNECT_SETTINGS"))
                } catch (_: ActivityNotFoundException) {
                    Toast.makeText(this@HealthConnectRationaleActivity,
                        copy("Health Connect недоступен на этом устройстве", "Health Connect is unavailable on this device"), Toast.LENGTH_LONG).show()
                }
            }
        })
        content.addView(Button(this).apply {
            text = copy("Готово", "Done")
            minHeight = dp(48)
            setOnClickListener { finish() }
        })
        setContentView(ScrollView(this).apply {
            setBackgroundColor(0xFF101525.toInt())
            addView(content)
        })
    }
}
