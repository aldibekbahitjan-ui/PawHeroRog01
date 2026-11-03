package com.example.activitypet.phone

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
        else -> Surface(modifier = Modifier.fillMaxSize(), color = androidx.compose.ui.graphics.Color(0xff182b29)) {
            Column(Modifier.safeDrawingPadding().padding(24.dp), verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally) {
                Text(map, style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.height(16.dp))
                Text(if (mode == "result") result else if (region.breach) "Прорыв! Следующая победа в экспедиции даст редкие материалы." else "На границе леса")
                Spacer(Modifier.height(16.dp))
                Text(if (region.ward) "Оберег экспедиции даёт дополнительное сердце в Портале." else "Пройди боевой этап экспедиции, чтобы получить оберег для Портала.")
                Spacer(Modifier.height(24.dp))
                Button(onClick = { mode = "expedition" }) { Text("Экспедиция · карта и упражнения") }
                Button(onClick = { mode = "portal" }) { Text("Портал · сдержать волну") }
                TextButton(onClick = leave) { Text("Вернуться") }
            }
        }
    }
}

private class ForestArena(context: Context, region: ForestRegion, val finish: (Boolean, Int) -> Unit) : View(context) {
    private data class Mob(var x: Float, var y: Float, var hp: Int, val echo: Boolean)
    private val foes = mutableListOf<Mob>()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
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
        c.drawColor(Color.rgb(24,48,43))
        fun disc(px:Float,py:Float,r:Float,color:Int) { paint.color=color; c.drawCircle(px*width,py*height,r*width,paint) }
        for(i in 0..54) disc(((i*73)%101)/100f, ((i*37)%97)/100f,.006f,0xff395543.toInt())
        fun actor(px:Float,py:Float,echo:Boolean) {
            val image=if(echo) ghost else fox
            val size=width*.12f
            image.setBounds((px*width-size/2).toInt(),(py*height-size*.8f).toInt(),(px*width+size/2).toInt(),(py*height+size*.2f).toInt())
            image.draw(c)
        }
        for(m in foes) if(m.echo) actor(m.x,m.y,true) else {
            disc(m.x,m.y,.031f,0xff69517b.toInt())
            disc(m.x-.012f,m.y-.002f,.005f,Color.WHITE)
            disc(m.x+.012f,m.y-.002f,.005f,Color.WHITE)
        }
        if(strike>.54f) {
            paint.color=0xffeabd68.toInt(); paint.style=Paint.Style.STROKE; paint.strokeWidth=width*.006f
            val radius=.18f*width
            c.drawArc(x*width-radius,y*height-radius,x*width+radius,y*height+radius,elapsed*160f,255f,false,paint)
            paint.style=Paint.Style.FILL
        }
        if(hurt<=0 || (hurt*9).toInt()%2==0) actor(x,y,false)
        paint.color=Color.WHITE; paint.textSize=width*.046f
        c.drawText("♥ "+hp+"     Клинки "+blades+"     "+max(0,40-elapsed.toInt())+" с",width*.05f,height*.085f,paint)
        paint.textSize=width*.036f
        if(elapsed<5 || elapsed>=40) c.drawText(if(elapsed<5) "Веди пальцем · лис атакует сам" else "Зачисти оставшихся врагов",width*.05f,height*.12f,paint)
        if(!ended && hasWindowFocus()) postInvalidateOnAnimation()
    }
    override fun onWindowFocusChanged(focus:Boolean) { super.onWindowFocusChanged(focus); last=SystemClock.uptimeMillis(); if(focus) invalidate() }
}
