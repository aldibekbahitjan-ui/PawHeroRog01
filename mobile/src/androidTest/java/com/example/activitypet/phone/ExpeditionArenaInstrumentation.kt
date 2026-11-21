package com.example.activitypet.phone

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Bundle
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import com.example.activitypet.engine.AppLanguage
import com.example.activitypet.engine.EngineResult
import com.example.activitypet.engine.PetState
import com.example.activitypet.engine.ProgressState
import com.example.activitypet.engine.RpgMetaState
import com.example.activitypet.engine.ScoreBreakdown
import com.example.activitypet.engine.Targets
import org.json.JSONObject
import java.io.File
import kotlin.math.abs

/** Drives the real battle view from a test-only checkpoint just outside its gate. */
class ExpeditionArenaInstrumentation : Instrumentation() {
    private lateinit var arguments: Bundle
    private lateinit var output: File

    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        this.arguments = arguments ?: Bundle()
        start()
    }

    override fun onStart() {
        val result = Bundle()
        var host: Activity? = null
        val report = JSONObject().put("success", false)
            .put("checkpoint", "Fixed seed, first three zones cleared, hero at the outdoor boss entrance.")
            .put("scope", "Real boss gate, battle view, controls and attack startup. No full campaign or victory claimed.")
        var code = Activity.RESULT_CANCELED
        try {
            check(BuildConfig.DEBUG) { "The arena fixture requires a debuggable build" }
            val id = arguments.getString("probeId").orEmpty()
            check(Regex("[0-9a-f]{32}").matches(id)) { "Invalid arena proof ID" }
            output = File(targetContext.cacheDir, "arena-ui-check-$id")
            check(output.mkdir()) { "Arena proof output must be new" }
            val automation = uiAutomation
            automation.serviceInfo = automation.serviceInfo.apply {
                flags = flags or AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS or
                    AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS
            }
            val activity = startActivitySync(
                Intent(targetContext, SurvivorPortalActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            ) as SurvivorPortalActivity
            host = activity

            val session = ExpeditionSession(levelId = 1, seed = 42L, previousEcho = null).apply {
                objectives = objectives.copy(zones = objectives.zones.map { zone ->
                    if (zone.id in 0..2) zone.copy(discovered = true, clears = 1) else zone
                })
                initialized = true
            }
            check(session.phase == ExpeditionPhase.OVERWORLD && session.gateOpen)
            val fixture = ExpeditionArenaFixture(session, session.layout.bossEntrance)
            val engine = EngineResult(Targets(), ScoreBreakdown(70, 70, 70, 70, 70), ProgressState(), PetState())
            runOnMainSync {
                activity.setContent {
                    CompositionLocalProvider(LocalAppLanguage provides AppLanguage.RU, LocalExpeditionArenaFixture provides fixture) {
                        MaterialTheme(colorScheme = darkColorScheme(primary = StoryPalette.Gold)) {
                            SpiritSurvivorScreen(
                                engineResult = engine,
                                meta = RpgMetaState(),
                                onSelectSpirit = {},
                                onSaveRun = { _, _, _, _, _, _, _, _, _, _ -> false },
                                startInRun = true,
                                selectedMap = RpgMapSelection.BALANCED,
                                expeditionLevel = 1,
                                expeditionRunId = "arena_ui_fixture",
                            )
                        }
                    }
                }
            }

            val gate = waitFor("enabled outdoor boss gate") {
                node { it.text == "Войти на арену босса" && it.enabled && !it.bounds.isEmpty }
            }
            screenshot("arena-01-outside-gate")
            tap(gate.bounds)

            val start = waitFor("first boss and fitted camera") {
                battleFrame()?.takeIf { frame ->
                    frame.float("clock") >= 600f && frame.allInView()
                }
            }
            report.put("first_frame", start.json())
            screenshot("arena-02-battle")

            val joystick = waitFor("ordinary joystick") {
                node { it.description == "Джойстик движения" && !it.bounds.isEmpty }
            }
            holdSouth(joystick.bounds)
            val after = waitFor("hero moves toward the south gate inside the arena") {
                battleFrame()?.takeIf {
                    it.float("clock") > start.float("clock") && it.float("heroY") > start.float("heroY") + 35f &&
                        it.allInView()
                }
            }
            report.put("after_southward_input", after.json())
            screenshot("arena-03-movement")

            val warning = waitFor("real boss cast and attack telegraph") {
                battleFrame()?.takeIf { it.float("casts") >= 1f && it.float("attackWarnings") >= 1f && it.allInView() }
            }
            report.put("attack_warning_frame", warning.json())
            screenshot("arena-04-attack-warning")
            var active = false
            runOnMainSync {
                active = session.phase == ExpeditionPhase.BOSS &&
                    !session.objectives.bossDefeated && !session.objectives.returnPortalOpen
            }
            check(active) { "Reading the warning must leave the real fight active and the portal closed" }
            report.put("success", true)
            result.putString("arena", "PASS")
            code = Activity.RESULT_OK
        } catch (problem: Throwable) {
            report.put("error", problem.stackTraceToString())
            runCatching { battleFrame()?.let { report.put("last_battle_frame", it.json()) } }
            result.putString("arena", "FAIL: ${problem.message}")
            if (::output.isInitialized) runCatching { screenshot("arena-failure") }
        } finally {
            if (::output.isInitialized) {
                File(output, "report.json").writeText(report.toString(2) + "\n")
            }
            host?.let { activity -> runOnMainSync { activity.finish() } }
            finish(code, result)
        }
    }

    private data class Node(
        val id: String, val text: String, val description: String, val enabled: Boolean, val bounds: Rect,
    )

    private fun node(matches: (Node) -> Boolean): Node? {
        fun visit(element: AccessibilityNodeInfo): Node? {
            val bounds = Rect().also(element::getBoundsInScreen)
            val snapshot = Node(
                element.viewIdResourceName.orEmpty(), element.text?.toString().orEmpty(),
                element.contentDescription?.toString().orEmpty(), element.isEnabled, bounds,
            )
            if (matches(snapshot)) return snapshot
            for (index in 0 until element.childCount) {
                val child = element.getChild(index) ?: continue
                try {
                    visit(child)?.let { return it }
                } finally {
                    @Suppress("DEPRECATION")
                    child.recycle()
                }
            }
            return null
        }
        val root = uiAutomation.rootInActiveWindow ?: return null
        return try {
            visit(root)
        } finally {
            @Suppress("DEPRECATION")
            root.recycle()
        }
    }

    private fun battleFrame(): BattleFrame? {
        val scene = node { it.id.startsWith("survivor_boss:GRAVE_WARDEN;") } ?: return null
        val hud = node { it.id == "expedition_boss_hud" && !it.bounds.isEmpty } ?: return null
        val fields = scene.id.split(';').drop(1).associate { field ->
            field.substringBefore('=') to field.substringAfter('=')
        }
        if (fields["bossFight"] != "true" || "zoom" !in fields) return null
        return BattleFrame(fields, scene.bounds, hud.bounds)
    }

    private data class BattleFrame(
        val fields: Map<String, String>,
        val canvas: Rect,
        val hud: Rect,
    ) {
        fun float(key: String): Float = checkNotNull(fields[key]?.toFloatOrNull()?.takeIf { it.isFinite() }) {
            "Missing actual battle frame value: $key"
        }

        fun allInView(): Boolean {
            val width = float("screenW")
            val height = float("screenH")
            val zoom = float("zoom")
            val safeTop = maxOf(float("safeTop"), (hud.bottom - canvas.top).toFloat())
            val safeBottom = float("safeBottom")
            if (abs(canvas.width() - width) > 2f || abs(canvas.height() - height) > 2f ||
                zoom <= 0f || zoom > 1f || safeTop >= safeBottom || safeBottom > height ||
                float("hp") <= 0f || float("heroHp") <= 0f
            ) return false
            fun projectX(x: Float) = (x - float("cameraX")) * zoom + width * .5f
            fun projectY(y: Float) = (y - float("cameraY")) * zoom + height * .5f
            val left = float("arenaLeft")
            val right = float("arenaRight")
            val top = float("arenaTop")
            val bottom = float("arenaBottom")
            return projectX(left) > 0f && projectX(right) < width &&
                projectY(top) > safeTop && projectY(bottom) < safeBottom &&
                listOf("hero", "boss").all { actor ->
                    val x = float("${actor}X")
                    val y = float("${actor}Y")
                    x in left..right && y in top..bottom &&
                        projectX(x) in 0f..width && projectY(y) in safeTop..safeBottom
                }
        }

        fun json() = JSONObject(fields)
            .put("canvas_screen_bounds", canvas.flattenToString())
            .put("hud_screen_bounds", hud.flattenToString())
    }

    private fun <T : Any> waitFor(description: String, probe: () -> T?): T {
        val deadline = SystemClock.uptimeMillis() + 35_000
        while (SystemClock.uptimeMillis() < deadline) {
            probe()?.let { return it }
            SystemClock.sleep(100)
        }
        error("Timed out waiting for $description")
    }

    private fun tap(bounds: Rect) {
        val down = SystemClock.uptimeMillis()
        input(down, MotionEvent.ACTION_DOWN, bounds.exactCenterX(), bounds.exactCenterY())
        input(down, MotionEvent.ACTION_UP, bounds.exactCenterX(), bounds.exactCenterY())
    }

    private fun holdSouth(bounds: Rect) {
        val x = bounds.exactCenterX()
        val y = bounds.exactCenterY()
        val south = y + bounds.height() * .40f
        val down = SystemClock.uptimeMillis()
        input(down, MotionEvent.ACTION_DOWN, x, y)
        try {
            repeat(16) {
                input(down, MotionEvent.ACTION_MOVE, x, south)
                SystemClock.sleep(95)
            }
        } finally {
            input(down, MotionEvent.ACTION_UP, x, south)
        }
    }

    private fun input(down: Long, action: Int, x: Float, y: Float) {
        val event = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, x, y, 0)
        event.source = InputDevice.SOURCE_TOUCHSCREEN
        try {
            check(uiAutomation.injectInputEvent(event, true)) { "Could not send ordinary touch input" }
        } finally {
            event.recycle()
        }
    }

    private fun screenshot(name: String) {
        val image = checkNotNull(uiAutomation.takeScreenshot()) { "Android did not capture the arena frame" }
        try {
            File(output, "$name.png").outputStream().use { stream ->
                check(image.compress(Bitmap.CompressFormat.PNG, 100, stream))
            }
        } finally {
            image.recycle()
        }
    }
}
