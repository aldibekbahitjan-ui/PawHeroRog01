package com.example.activitypet.phone

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.activitypet.engine.ExpeditionPoint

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


/** Compact pause survey. Undiscovered doors and all resources/secrets stay hidden. */
@Composable
internal fun ExpeditionSurveyMap(session: ExpeditionSession, hero: ExpeditionPoint, altar: ExpeditionPoint?) {
    val known = session.objectives.zones.filter { it.discovered }
    val labels = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER; color = android.graphics.Color.rgb(243, 231, 206)
        isFakeBoldText = true; setShadowLayer(2f, 0f, 1f, android.graphics.Color.BLACK)
    } }
    Row(Modifier.fillMaxWidth().heightIn(max = 140.dp).testTag("expedition_survey_map")
        .semantics { contentDescription = "Карта исследования. Найдено входов: ${known.size} из 6." },
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.width(105.dp).height(140.dp).background(Color(0xFF101B26))) {
            fun point(p: ExpeditionPoint) = Offset(p.x / session.layout.worldWidth * size.width,
                p.y / session.layout.worldHeight * size.height)
            session.layout.paths.forEach { path -> path.zipWithNext().forEach { (a, b) ->
                drawLine(Color(0xFF829388).copy(alpha = .38f), point(a), point(b), 2.dp.toPx(), StrokeCap.Round)
            } }
            session.layout.river.zipWithNext().forEach { (a, b) ->
                drawLine(Color(0xFF527D9D).copy(alpha = .8f), point(a), point(b), 5.dp.toPx(), StrokeCap.Round)
            }
            session.layout.bridges.forEach { bridge ->
                val p = point(bridge)
                drawLine(Color(0xFFB9A073), p - Offset(5.dp.toPx(), 0f), p + Offset(5.dp.toPx(), 0f), 3.dp.toPx())
            }
            altar?.let { drawCircle(Color(0xFFF0D6A6), 2.5.dp.toPx(), point(it)) }
            labels.textSize = 9.sp.toPx()
            known.forEach { progress ->
                val zone = session.layout.zones.first { it.id == progress.id }
                val p = point(zone.entry)
                val color = when (progress.clears) { 0 -> Color(0xFFE7A05A); 1 -> Color(0xFF9CC9AC); else -> Color(0xFF84929F) }
                drawCircle(Color(0xFF121727), 5.5.dp.toPx(), p)
                drawCircle(color, 5.dp.toPx(), p, style = Stroke(1.3.dp.toPx()))
                drawIntoCanvas { it.nativeCanvas.drawText((zone.id + 1).toString(), p.x, p.y + 3.sp.toPx(), labels) }
            }
            val gate = point(session.layout.bossEntrance)
            drawCircle(if (session.gateOpen) Color(0xFF9CC9AC) else Color(0xFFBB8794), 3.5.dp.toPx(), gate,
                style = Stroke(1.2.dp.toPx()))
            if (session.objectives.returnPortalOpen) drawCircle(Color(0xFFC9A0EB), 4.dp.toPx(), point(session.layout.returnPortal), style = Stroke(1.5.dp.toPx()))
            session.echo?.takeIf { !session.objectives.echoDefeated }?.let { shadow ->
                val shadowZone = shadow.zoneId?.let { id -> session.layout.zones.firstOrNull { it.id == id && known.any { progress -> progress.id == id } } }
                val location = shadowZone?.entry ?: if (shadow.zoneId == null && session.echoSpawned) ExpeditionPoint(shadow.x, shadow.y) else null
                location?.let { drawCircle(Color(0xFFC9A0EB), 7.dp.toPx(), point(it), style = Stroke(1.dp.toPx())) }
            }
            val position = if (session.phase == ExpeditionPhase.ROOM) session.currentZone?.entry ?: hero else hero
            val player = point(position)
            drawCircle(Color(0xFF101B26), 4.dp.toPx(), player)
            drawCircle(Color.White, 2.7.dp.toPx(), player)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("Входы: ${known.size}/6", color = StoryPalette.Gold, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            if (known.isEmpty()) Text("Исследуй тропы: найденные входы останутся здесь до конца забега.",
                color = StoryPalette.Muted, fontSize = 10.sp, lineHeight = 13.sp)
            known.forEach { progress ->
                val zone = session.layout.zones.first { it.id == progress.id }
                val state = when (progress.clears) { 0 -> "без печати"; 1 -> "повтор 1/1"; else -> "повторов 0" }
                Text("${zone.id + 1} · $state · ${zone.titleRu}", color = if (progress.clears == 0) StoryPalette.Cream else StoryPalette.Muted,
                    fontSize = 9.sp, lineHeight = 12.sp, maxLines = 1)
            }
            Text("● ты  ·  ○ вход  ·  ◉ страж", color = StoryPalette.Muted, fontSize = 9.sp, lineHeight = 12.sp)
        }
    }
}
