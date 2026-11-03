package com.example.activitypet.phone

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class HealthConnectRationaleActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val density = resources.displayMetrics.density
        fun dp(value: Int): Int = (value * density).toInt()

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(28), dp(24), dp(28))
            setBackgroundColor(0xFF0B111D.toInt())
        }

        val title = TextView(this).apply {
            text = "Activity Pet и Health Connect"
            textSize = 24f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.START
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }

        val body = TextView(this).apply {
            text = "PawHero использует Health Connect для чтения шагов, сна, HRV и пульса в покое.\n\n" +
                "Шаги используются для активности и игрового прогресса. Сон, HRV и пульс в покое помогают PawHealth оценивать сон, восстановление, Paw Energy и готовность к нагрузке. " +
                "Если HRV или пульс в покое недоступны, приложение не выдумывает их и снижает уверенность оценки. Эти показатели предназначены для wellness/fitness, а не медицинской диагностики.\n\n" +
                "Приложение не продаёт ваши данные и не передаёт их рекламодателям. " +
                "Вы можете в любой момент отключить доступ в настройках Health Connect."
            textSize = 16f
            setTextColor(0xFFE5E7EB.toInt())
            setLineSpacing(dp(3).toFloat(), 1.0f)
            setPadding(0, dp(18), 0, 0)
        }

        content.addView(title)
        content.addView(body)

        setContentView(ScrollView(this).apply { addView(content) })
    }
}
