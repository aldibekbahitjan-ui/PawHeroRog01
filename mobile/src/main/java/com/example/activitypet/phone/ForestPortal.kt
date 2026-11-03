package com.example.activitypet.phone

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color as Ink
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlin.math.*
import kotlin.random.Random

internal class ForestRegion(context: Context, map: String) {
    private val data = context.getSharedPreferences("forest_region_" + map, Context.MODE_PRIVATE)
    val ward get() = data.getBoolean("ward", false)
    val echo get() = data.getInt("echo", 0)
    val breach get() = data.getBoolean("breach", false)
    fun trained() { data.edit().putBoolean("ward", true).putBoolean("breach", false).apply() }
    fun finish(won: Boolean, blades: Int) {
        data.edit().putBoolean("breach", !won).putInt("echo", if (won) 0 else blades).apply()
    }
}

@Composable
internal fun ForestGate(region: ForestRegion, map: String, leave: () -> Unit, expedition: @Composable () -> Unit) {
    var mode by rememberSaveable { mutableStateOf("gate") }
    var result by rememberSaveable { mutableStateOf("") }
    BackHandler(mode != "gate" && mode != "expedition") { mode = "gate" }
    when (mode) {
        "expedition" -> expedition()
        "portal" -> AndroidView(factory = { ctx -> ForestArena(ctx, region) { won, blades ->
            region.finish(won, blades)
            result = if (won) "Разрыв запечатан" else "Разрыв запомнил тебя. Твоё Эхо ждёт внутри."
            mode = "result"
        } }, modifier = Modifier.fillMaxSize())
        else -> Box(Modifier.fillMaxSize()) {
            Image(painterResource(R.drawable.forest_clearing), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Ink.Transparent, Ink(0xA0172624), Ink(0xFF11221F)))))
            Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp)) {
                Text("P A W H E R O    /    ЛЕСНОЙ РУБЕЖ", color = Ink(0xFFF0C97F), style = MaterialTheme.typography.labelMedium)
                Text(map, color = Ink(0xFFFFF2D8), fontFamily = FontFamily.Serif, style = MaterialTheme.typography.displaySmall)
                Spacer(Modifier.height(10.dp))
                Text(if (mode == "result") result else if (region.breach) "След Эха · в экспедиции ждёт редкая добыча" else "У старого камня расходятся две тропы.", color = Ink.White)
                Spacer(Modifier.height(20.dp))
                ForestRoute("I", "Экспедиция", "Карта · упражнения · добыча", Ink(0xFFF3CD89)) { mode = "expedition" }
                Spacer(Modifier.height(8.dp))
                ForestRoute("II", "Портал", if (region.ward) "Оберег активен · +1 сердце" else "Оборона разрыва · 40 секунд", Ink(0xFFB6D9ED)) { mode = "portal" }
                TextButton(onClick = leave) { Text("Вернуться", color = Ink.White) }
            }
        }
    }
}

@Composable
private fun ForestRoute(index: String, title: String, detail: String, accent: Ink, enter: () -> Unit) {
    Surface(onClick = enter, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
        color = Ink(0xF51D302D), border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = .55f))) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(index, color = accent, fontFamily = FontFamily.Serif)
            Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
                Text(title, color = Ink.White, style = MaterialTheme.typography.titleLarge, fontFamily = FontFamily.Serif)
                Text(detail, color = accent, style = MaterialTheme.typography.bodySmall)
            }
            Text("›", color = accent, style = MaterialTheme.typography.headlineSmall)
        }
    }
}

private class ForestArena(context: Context, region: ForestRegion, val finish: (Boolean, Int) -> Unit) : View(context) {
    private data class Mob(var x: Float, var y: Float, var hp: Int, val echo: Boolean)
    private val foes = mutableListOf<Mob>()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val backdrop = requireNotNull(context.getDrawable(R.drawable.forest_clearing))
    private val wisp = requireNotNull(context.getDrawable(R.drawable.forest_wisp))
    private val stride = requireNotNull(context.getDrawable(R.drawable.paw_fox_step))
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        val scale = max(w.toFloat()/backdrop.intrinsicWidth, h.toFloat()/backdrop.intrinsicHeight)
        val dx = (w - backdrop.intrinsicWidth * scale).toInt()/2
        val dy = (h - backdrop.intrinsicHeight * scale).toInt()/2
        backdrop.setBounds(dx,dy,w-dx,h-dy)
    }
    private val fox = requireNotNull(context.getDrawable(R.drawable.paw_fox_ready)).mutate()
    private val ghost = requireNotNull(context.getDrawable(R.drawable.paw_fox_ready)).mutate().apply {
        colorFilter = android.graphics.LightingColorFilter(0xff99ccff.toInt(), 0x00203850)
    }
    private var x = .5f
    private var y = .6f
    private var tx = x
    private var ty = y
    private var hp = if (region.ward) 5 else 4
    private val oldBlades = region.echo
    private var kills = 0
    private var elapsed = 0f
    private var spawn = 0f
    private var strike = 0f
    private var hurt = 0f
    private var last = 0L
    private var ended = false
    private var echoSpawned = false
    private val blades get() = 1 + min(2, kills / 6)
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN || event.action == MotionEvent.ACTION_MOVE) {
            tx = (event.x / width).coerceIn(.055f,.945f)
            ty = (event.y / height).coerceIn(.14f,.94f)
        }
        return true
    }
    private fun distance(dx: Float, dy: Float) = hypot(dx, dy * height / width)
    private fun update(dt: Float) {
        elapsed += dt
        val d = distance(tx-x,ty-y)
        val step = min(1f, dt * .47f / max(.001f,d))
        x += (tx-x)*step
        y += (ty-y)*step
        spawn -= dt
        if (spawn <= 0f && elapsed < 40f) {
            val side = Random.nextBoolean()
            foes.add(Mob(if(side) 0f else 1f, Random.nextFloat()*.78f+.15f, 1,false))
            spawn = max(.55f,1.45f-elapsed*.019f)
        }
        if (oldBlades > 0 && elapsed >= 18 && !echoSpawned) {
            echoSpawned = true
            foes.add(Mob(.5f,.15f,4+oldBlades,true))
        }
        hurt -= dt
        strike -= dt
        for (mob in foes) {
            val gap = distance(x-mob.x,y-mob.y)
            val pace = min(1f, dt*(if(mob.echo) .20f else .13f)/max(.001f,gap))
            mob.x += (x-mob.x)*pace
            mob.y += (y-mob.y)*pace
            val reach = if(mob.echo) .055f+.018f*oldBlades else .048f
            if (gap < reach && hurt <= 0f) { hp--; hurt = 1.25f }
        }
        if (strike <= 0f) {
            val near = foes.filter { distance(it.x-x,it.y-y)<.18f }.sortedBy { distance(it.x-x,it.y-y) }.take(blades)
            near.forEach { it.hp-- }
            kills += foes.count { it.hp <= 0 }
            foes.removeAll { it.hp <= 0 }
            strike = .7f
        }
        if (hp <= 0 || (elapsed >= 40 && foes.isEmpty())) {
            ended = true
            finish(hp > 0, blades)
        }
    }
    override fun onDraw(c: Canvas) {
        val now = SystemClock.uptimeMillis()
        if (!ended && hasWindowFocus()) update(min(.05f,(now-last)/1000f))
        last = now
        backdrop.draw(c)
        fun actor(px:Float,py:Float,echo:Boolean) {
            val image=if(echo) ghost else if(distance(tx-x,ty-y)>.01f && (elapsed*8).toInt()%2==0) stride else fox
            val size=width*.12f
            image.setBounds((px*width-size/2).toInt(),(py*height-size*.8f).toInt(),(px*width+size/2).toInt(),(py*height+size*.2f).toInt())
            image.draw(c)
        }
        for(m in foes) if(m.echo) actor(m.x,m.y,true) else {
            val size = width*.046f
            val cx = m.x*width
            val cy = m.y*height + sin(elapsed*5f+m.x*8f)*size*.14f
            wisp.setBounds((cx-size).toInt(),(cy-size).toInt(),(cx+size).toInt(),(cy+size).toInt())
            wisp.draw(c)
        }
        if(strike>.54f) {
            paint.color=0xffeabd68.toInt(); paint.style=Paint.Style.STROKE; paint.strokeWidth=width*.006f
            val radius=.18f*width
            c.drawArc(x*width-radius,y*height-radius,x*width+radius,y*height+radius,elapsed*160f,255f,false,paint)
            paint.style=Paint.Style.FILL
        }
        if(hurt<=0 || (hurt*9).toInt()%2==0) actor(x,y,false)
        paint.color=0xe0152524.toInt()
        val bottom = if(elapsed<5 || elapsed>=40) .14f else .102f
        c.drawRoundRect(width*.025f,height*.038f,width*.975f,height*bottom,width*.026f,width*.026f,paint)
        paint.color=0xffdda959.toInt()
        c.drawRect(width*.05f,height*(bottom-.006f), width*(.05f+.9f*(1f-elapsed/40f).coerceIn(0f,1f)),height*(bottom-.003f),paint)
        paint.color=Color.WHITE; paint.textSize=width*.046f
        c.drawText("♥ "+hp+"     Клинки "+blades+"     "+max(0,40-elapsed.toInt())+" с",width*.05f,height*.085f,paint)
        paint.textSize=width*.036f
        if(elapsed<5 || elapsed>=40) c.drawText(if(elapsed<5) "Веди пальцем · лис атакует сам" else "Зачисти оставшихся врагов",width*.05f,height*.12f,paint)
        if(!ended && hasWindowFocus()) postInvalidateOnAnimation()
    }
    override fun onWindowFocusChanged(focus:Boolean) { super.onWindowFocusChanged(focus); last=SystemClock.uptimeMillis(); if(focus) invalidate() }
}
