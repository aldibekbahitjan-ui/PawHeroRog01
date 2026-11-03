package com.example.activitypet.phone

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.annotation.RawRes

/**
 * Stable identifiers for the bundled Russian voice pack. Detection code emits
 * these identifiers instead of matching localized UI strings, so a correction
 * can never be routed to the wrong recording after copy or translation changes.
 */
internal enum class PawHeroVoiceCue(
    @RawRes val rawResId: Int,
    val repeatCooldownMs: Long = 8_000L,
) {
    ENTER_FRAME(R.raw.voice_01_enter_frame),
    MOVE_BACK_FULL_BODY(R.raw.voice_02_move_back_full_body),
    KEEP_TORSO_STRAIGHT(R.raw.voice_03_keep_torso_straight),
    ADJUST_POSITION(R.raw.voice_04_adjust_position),
    POSE_RECOGNIZED_HOLD_POSITION(R.raw.voice_05_pose_recognized_hold_position, 12_000L),
    GREAT_KEEP_HOLDING_POSE(R.raw.voice_06_great_keep_holding_pose, 18_000L),
    STRAIGHTEN_LEFT_LEG(R.raw.voice_07_straighten_left_leg),
    STRAIGHTEN_RIGHT_LEG(R.raw.voice_08_straighten_right_leg),
    STRAIGHTEN_BOTH_LEGS(R.raw.voice_09_straighten_both_legs),
    MOVE_FEET_CLOSER(R.raw.voice_10_move_feet_closer),
    WIDEN_STANCE(R.raw.voice_11_widen_stance),
    BEND_BOTH_LEGS_MORE(R.raw.voice_12_bend_both_legs_more),
    MOVE_KNEES_OUTWARD(R.raw.voice_13_move_knees_outward),
    BEND_LEFT_KNEE_MORE(R.raw.voice_14_bend_left_knee_more),
    BEND_RIGHT_KNEE_MORE(R.raw.voice_15_bend_right_knee_more),
    STRAIGHTEN_OPPOSITE_LEG(R.raw.voice_16_straighten_opposite_leg),
    LOWER_ARMS_ALONG_BODY(R.raw.voice_17_lower_arms_along_body),
    SPREAD_ARMS_WIDER(R.raw.voice_18_spread_arms_wider),
    STRAIGHTEN_BOTH_ELBOWS(R.raw.voice_19_straighten_both_elbows),
    RAISE_ARMS_SHOULDER_LEVEL(R.raw.voice_20_raise_arms_shoulder_level),
    RAISE_WRISTS_ABOVE_ELBOWS(R.raw.voice_21_raise_wrists_above_elbows),
    BEND_ELBOWS_90_DEGREES(R.raw.voice_22_bend_elbows_90_degrees),
    TURN_SIDEWAYS_TO_CAMERA(R.raw.voice_23_turn_sideways_to_camera),
    SHOW_SHOULDER_ELBOW_WRIST(R.raw.voice_24_show_shoulder_elbow_wrist),
    SHOW_WRIST_AND_FEET_FLOOR_LINE(R.raw.voice_25_show_wrist_and_feet_floor_line),
    GET_INTO_PUSHUP_POSITION(R.raw.voice_26_get_into_pushup_position),
    BEND_ARMS_LOWER_DOWN(R.raw.voice_27_bend_arms_lower_down, 6_000L),
    BOTTOM_POSITION_STRAIGHTEN_ARMS(R.raw.voice_28_bottom_position_straighten_arms, 6_000L),
    RETURN_TOP_POSITION(R.raw.voice_29_return_top_position, 6_000L),
    REP_COUNTED(R.raw.voice_30_rep_counted, 1_400L),
    REP_INCOMPLETE(R.raw.voice_31_rep_incomplete, 4_000L),
    DO_NOT_ARCH_LOWER_BACK(R.raw.voice_32_do_not_arch_lower_back),
    RAISE_HIPS_SLIGHTLY(R.raw.voice_33_raise_hips_slightly),
    LOWER_HIPS_SLIGHTLY(R.raw.voice_34_lower_hips_slightly),
    KEEP_BODY_STRAIGHT_LINE(R.raw.voice_35_keep_body_straight_line),
    DO_NOT_FLARE_ELBOWS(R.raw.voice_36_do_not_flare_elbows),
    MOVE_HANDS_CLOSER_SHOULDERS(R.raw.voice_37_move_hands_closer_shoulders),
    LOWER_SHOULDERS_HIPS_TOGETHER(R.raw.voice_38_lower_shoulders_hips_together),
    DO_NOT_LOWER_HEAD(R.raw.voice_39_do_not_lower_head),
    REP_NOT_COUNTED_INSUFFICIENT_DEPTH(R.raw.voice_40_rep_not_counted_insufficient_depth, 4_000L),
    REP_NOT_COUNTED_ARMS_NOT_STRAIGHT(R.raw.voice_41_rep_not_counted_arms_not_straight, 4_000L),
    REP_NOT_COUNTED_TORSO_POSITION_LOST(R.raw.voice_42_rep_not_counted_torso_position_lost, 4_000L),
    STARTING_WORKOUT(R.raw.voice_43_starting_workout, 2_000L),
    GET_READY(R.raw.voice_44_get_ready, 3_000L),
    POSITION_RECOGNIZED(R.raw.voice_45_position_recognized, 8_000L),
    HOLD_POSITION(R.raw.voice_46_hold_position, 12_000L),
    POSE_LOST_ADJUST_POSITION(R.raw.voice_47_pose_lost_adjust_position, 5_000L),
    GREAT(R.raw.voice_48_great, 3_000L),
    GOOD_TECHNIQUE(R.raw.voice_49_good_technique, 8_000L),
    CONTINUE(R.raw.voice_50_continue, 8_000L),
    THIRTY_SECONDS_REMAINING(R.raw.voice_51_thirty_seconds_remaining, Long.MAX_VALUE),
    TEN_SECONDS_REMAINING(R.raw.voice_52_ten_seconds_remaining, Long.MAX_VALUE),
    EXERCISE_COMPLETE(R.raw.voice_53_exercise_complete, 2_000L),
    WORKOUT_STOPPED(R.raw.voice_54_workout_stopped, 2_000L),
}

/** Plays the bundled coach recordings one at a time and briefly ducks music. */
internal class PawHeroVoiceCoach(context: Context) : AutoCloseable {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val audioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()
    private val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        .setAudioAttributes(audioAttributes)
        .setAcceptsDelayedFocusGain(false)
        .build()
    private val lastPlayedAt = mutableMapOf<PawHeroVoiceCue, Long>()

    private var player: MediaPlayer? = null
    private var lastAnyPlayedAtMs = 0L
    @Volatile private var closed = false

    fun play(cue: PawHeroVoiceCue, force: Boolean = false) {
        if (closed) return
        if (Looper.myLooper() == Looper.getMainLooper()) playOnMain(cue, force)
        else mainHandler.post { playOnMain(cue, force) }
    }

    fun stop() {
        if (Looper.myLooper() == Looper.getMainLooper()) stopOnMain()
        else mainHandler.post(::stopOnMain)
    }

    private fun playOnMain(cue: PawHeroVoiceCue, force: Boolean) {
        if (closed) return
        val now = SystemClock.elapsedRealtime()
        val lastCueAt = lastPlayedAt[cue]
        if (!force && lastCueAt != null && now - lastCueAt < cue.repeatCooldownMs) return
        if (!force && now - lastAnyPlayedAtMs < 1_800L) return

        if (player != null) {
            if (!force) return
            releasePlayer(abandonFocus = false)
        }

        runCatching { audioManager.requestAudioFocus(focusRequest) }
        val next = MediaPlayer()
        player = next
        runCatching {
            appContext.resources.openRawResourceFd(cue.rawResId).use { descriptor ->
                next.setAudioAttributes(audioAttributes)
                next.setDataSource(
                    descriptor.fileDescriptor,
                    descriptor.startOffset,
                    descriptor.length,
                )
            }
            next.setOnPreparedListener { prepared ->
                if (closed || player !== prepared) {
                    runCatching { prepared.release() }
                } else {
                    lastPlayedAt[cue] = SystemClock.elapsedRealtime()
                    lastAnyPlayedAtMs = SystemClock.elapsedRealtime()
                    prepared.start()
                }
            }
            next.setOnCompletionListener { completed ->
                if (player === completed) releasePlayer(abandonFocus = true)
                else runCatching { completed.release() }
            }
            next.setOnErrorListener { failed, _, _ ->
                if (player === failed) releasePlayer(abandonFocus = true)
                else runCatching { failed.release() }
                true
            }
            next.prepareAsync()
        }.onFailure {
            if (player === next) releasePlayer(abandonFocus = true)
            else runCatching { next.release() }
        }
    }

    private fun stopOnMain() {
        releasePlayer(abandonFocus = true)
    }

    private fun releasePlayer(abandonFocus: Boolean) {
        val current = player
        player = null
        if (current != null) {
            runCatching { current.setOnPreparedListener(null) }
            runCatching { current.setOnCompletionListener(null) }
            runCatching { current.setOnErrorListener(null) }
            runCatching { current.stop() }
            runCatching { current.release() }
        }
        if (abandonFocus) runCatching { audioManager.abandonAudioFocusRequest(focusRequest) }
    }

    override fun close() {
        if (closed) return
        if (Looper.myLooper() == Looper.getMainLooper()) {
            closed = true
            mainHandler.removeCallbacksAndMessages(null)
            stopOnMain()
        } else {
            mainHandler.post {
                if (!closed) {
                    closed = true
                    mainHandler.removeCallbacksAndMessages(null)
                    stopOnMain()
                }
            }
        }
    }
}

/** Requires the same correction to remain active before it is spoken. */
internal class StableVoiceCueGate(private val stableForMs: Long = 900L) {
    private var candidate: PawHeroVoiceCue? = null
    private var candidateSinceMs: Long = 0L

    fun observe(cue: PawHeroVoiceCue?, nowMs: Long = SystemClock.elapsedRealtime()): PawHeroVoiceCue? {
        if (cue == null) {
            reset()
            return null
        }
        if (candidate != cue) {
            candidate = cue
            candidateSinceMs = nowMs
            return null
        }
        return cue.takeIf { nowMs - candidateSinceMs >= stableForMs }
    }

    fun reset() {
        candidate = null
        candidateSinceMs = 0L
    }
}
