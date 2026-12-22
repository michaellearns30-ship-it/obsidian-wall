package com.michaellearns.obsidianwall.core

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Animations and triggers. Pure Kotlin, so the logic can be unit tested on the JVM.
 *
 * One layer has at most one animation: a motion, a speed (seconds per cycle), a repeat
 * rule and a trigger. No animation (null) means the layer looks like it did in v0.1.0.
 */

/** The motions a layer can do. */
enum class Motion(val label: String) {
    FADE("FADE IN/OUT"),
    SLIDE("SLIDE IN"),
    PULSE("PULSE"),
    SPIN("SPIN"),
    BOB("BOB"),
    GLOW("GLOW BREATHE");

    companion object {
        fun parse(raw: String?): Motion? =
            values().firstOrNull { it.name.equals(raw, ignoreCase = true) }
    }
}

/** The side a slide-in starts from. */
enum class Side(val label: String) {
    LEFT("FROM LEFT"),
    RIGHT("FROM RIGHT"),
    TOP("FROM TOP"),
    BOTTOM("FROM BOTTOM");

    companion object {
        fun parse(raw: String?): Side =
            values().firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: LEFT
    }
}

/** How often a motion runs. */
enum class RepeatKind(val label: String) {
    ONCE("ONCE"),
    LOOP("LOOP"),
    COUNT("COUNT");

    companion object {
        fun parse(raw: String?): RepeatKind =
            values().firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: LOOP
    }
}

/** What starts an animation. */
enum class TriggerKind(val label: String) {
    ALWAYS("ALWAYS ON"),
    APP_OPEN("APP OPEN"),
    MUSIC("MUSIC PLAYING"),
    BATT_BELOW("BATTERY BELOW"),
    CHARGING("CHARGING"),
    TIME_RANGE("TIME OF DAY"),
    TAP("TAP LAYER");

    /** True when this trigger needs the notification listener access. */
    val needsAccess: Boolean get() = this == APP_OPEN || this == MUSIC

    companion object {
        fun parse(raw: String?): TriggerKind =
            values().firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ALWAYS
    }
}

/**
 * A trigger. Only the fields for its [kind] are used:
 * [pkg] for APP_OPEN, [percent] for BATT_BELOW, [startHour] and [endHour] for TIME_RANGE.
 */
data class Trigger(
    val kind: TriggerKind = TriggerKind.ALWAYS,
    val pkg: String = "",
    val percent: Int = 20,
    val startHour: Int = 22,
    val endHour: Int = 6
)

/** One layer animation. */
data class Anim(
    val motion: Motion = Motion.FADE,
    val side: Side = Side.LEFT,
    val durationSec: Float = 4f,
    val repeat: RepeatKind = RepeatKind.LOOP,
    val count: Int = 3,
    val trigger: Trigger = Trigger()
)

/** Limits and cleaning for animation values. */
object Anims {
    const val MIN_DURATION = 1f
    const val MAX_DURATION = 20f
    const val MIN_COUNT = 1
    const val MAX_COUNT = 20
    const val MIN_PERCENT = 5
    const val MAX_PERCENT = 95
    const val DEFAULT_DURATION = 4f
    const val DEFAULT_COUNT = 3
    const val DEFAULT_PERCENT = 20

    fun clean(t: Trigger): Trigger = t.copy(
        pkg = t.pkg.trim(),
        percent = t.percent.coerceIn(MIN_PERCENT, MAX_PERCENT),
        startHour = ((t.startHour % 24) + 24) % 24,
        endHour = ((t.endHour % 24) + 24) % 24
    )

    fun clean(a: Anim): Anim = a.copy(
        durationSec = Wall.round1(a.durationSec.coerceIn(MIN_DURATION, MAX_DURATION)),
        count = a.count.coerceIn(MIN_COUNT, MAX_COUNT),
        trigger = clean(a.trigger)
    )

    private fun hh(h: Int): String = (h % 24).toString().padStart(2, '0') + ":00"

    /** A short plain line for the editor, like "PULSE · when Spotify posts a notification". */
    fun describe(a: Anim, appName: String? = null): String {
        val whenPart = when (a.trigger.kind) {
            TriggerKind.ALWAYS -> "always"
            TriggerKind.APP_OPEN ->
                if (a.trigger.pkg.isBlank()) "when an app opens (no app chosen)"
                else "when " + (appName ?: a.trigger.pkg) + " posts a notification"
            TriggerKind.MUSIC -> "when music plays"
            TriggerKind.BATT_BELOW -> "when battery is below " + a.trigger.percent + "%"
            TriggerKind.CHARGING -> "while charging"
            TriggerKind.TIME_RANGE -> "from " + hh(a.trigger.startHour) + " to " + hh(a.trigger.endHour)
            TriggerKind.TAP -> "on tap"
        }
        val times = when (a.repeat) {
            RepeatKind.ONCE -> "once"
            RepeatKind.LOOP -> "loop"
            RepeatKind.COUNT -> a.count.toString() + " times"
        }
        return a.motion.label + " · " + a.durationSec.toInt() + "s · " + times + " · " + whenPart
    }

    /** True when the animation has all it needs before access is checked. */
    fun isConfigured(a: Anim): Boolean =
        a.trigger.kind != TriggerKind.APP_OPEN || a.trigger.pkg.isNotBlank()

    /**
     * A short hint for the editor, or null when the animation can run.
     * [glowOn] is the design's ambient glow setting.
     */
    fun hint(a: Anim, accessOn: Boolean, glowOn: Boolean): String? = when {
        !isConfigured(a) -> "Choose an app for this trigger."
        a.trigger.kind.needsAccess && !accessOn ->
            "Waiting for notification access. Turn it on below to make this trigger work."
        a.motion == Motion.GLOW && !glowOn ->
            "GLOW BREATHE needs GLOW ON in the layer screen (EDIT > GLOW)."
        else -> null
    }
}

/** What the wallpaper knows about the phone at one moment. */
data class AnimEnv(
    val hour: Int = 0,
    val minute: Int = 0,
    val batt: Int = 100,
    val charging: Boolean = false,
    val foregroundPkg: String? = null,
    val musicPlaying: Boolean = false,
    val accessOn: Boolean = false
)

/** Pure trigger rules. */
object Triggers {
    /**
     * True when the trigger is active now.
     * TAP is not a state, so it always returns false here; the runtime handles taps.
     * APP_OPEN and MUSIC need the notification listener access; without it they are false.
     */
    fun active(t: Trigger, env: AnimEnv): Boolean = when (t.kind) {
        TriggerKind.ALWAYS -> true
        TriggerKind.APP_OPEN -> env.accessOn && t.pkg.isNotBlank() && env.foregroundPkg == t.pkg
        TriggerKind.MUSIC -> env.accessOn && env.musicPlaying
        TriggerKind.BATT_BELOW -> env.batt < t.percent
        TriggerKind.CHARGING -> env.charging
        TriggerKind.TIME_RANGE -> inHours(t.startHour, t.endHour, env.hour)
        TriggerKind.TAP -> false
    }

    /** Hours from start up to (not including) end. When end is before start it runs past midnight. */
    fun inHours(start: Int, end: Int, hour: Int): Boolean {
        val h = ((hour % 24) + 24) % 24
        val s = ((start % 24) + 24) % 24
        val e = ((end % 24) + 24) % 24
        if (s == e) return true
        return if (s < e) h in s until e else (h >= s || h < e)
    }
}

/** The animated change to one layer at one moment. */
data class Look(
    val active: Boolean = false,
    val alphaMul: Float = 1f,
    val scale: Float = 1f,
    val rotDelta: Float = 0f,
    val dxPx: Float = 0f,
    val dyPx: Float = 0f
) {
    companion object {
        val NONE = Look()
    }
}

/** The animated state of a whole design at one moment. */
data class FrameState(
    val looks: Map<String, Look> = emptyMap(),
    val glowMul: Float = 1f
) {
    companion object {
        val NONE = FrameState()
    }
}

/** Motion curves. A phase p runs from 0 to 1 for one cycle. */
object MotionMath {
    /** Gentle pulse grows the layer by up to 12%. */
    const val PULSE_AMOUNT = 0.12f
    /** Floating bob moves the layer up and down by this many dp. */
    const val BOB_DP = 12f

    /** Smooth start and end: 0 at 0, 1 at 1, slow at both ends. */
    fun ease(p: Float): Float {
        val x = p.coerceIn(0f, 1f)
        return x * x * (3f - 2f * x)
    }

    /**
     * Alpha multiplier for FADE.
     * With [cycles] 0 (loop) it fades in and out every cycle.
     * With a finite count, every cycle fades in and out except the last, which fades in and stays.
     */
    fun fadeAlpha(p: Float, cycleIndex: Int, cycles: Int): Float {
        val x = p.coerceIn(0f, 1f)
        if (cycles <= 0) return sin(PI * x).toFloat().coerceIn(0f, 1f)
        if (cycleIndex >= cycles - 1) return ease(x)
        return sin(PI * x).toFloat().coerceIn(0f, 1f)
    }

    /** How far the layer still is from its place: 1 means fully off screen, 0 means at rest. */
    fun slideRemain(p: Float): Float = 1f - ease(p)

    fun pulseScale(p: Float): Float = 1f + PULSE_AMOUNT * sin(PI * p.coerceIn(0f, 1f)).toFloat()

    /** Rotation added by SPIN: one full turn per cycle. */
    fun spinDeg(p: Float): Float = 360f * p

    /** Up and down in pixels. Starts at rest and goes up first. */
    fun bobPx(p: Float, density: Float): Float =
        -BOB_DP * density * sin(2f * PI.toFloat() * p)

    /** Glow brightness: 0.55 at rest, 1.0 at the top of one breath. */
    fun glowMul(p: Float): Float {
        val wave = 0.5f - 0.5f * cos(2.0 * PI * p).toFloat()
        return 0.55f + 0.45f * wave
    }

    /** Pixel distance the layer must move to be fully off screen on [side]. Positive. */
    fun slideDistance(side: Side, x: Float, y: Float, wPx: Float, hPx: Float, halfWPx: Float, halfHPx: Float): Float =
        when (side) {
            Side.LEFT -> x * wPx + halfWPx
            Side.RIGHT -> (wPx - x * wPx) + halfWPx
            Side.TOP -> y * hPx + halfHPx
            Side.BOTTOM -> (hPx - y * hPx) + halfHPx
        }
}

/**
 * Keeps the small state animations need: when a trigger turned on, and which TAP
 * animations are running. The wallpaper engine and the editor preview each hold one.
 * Not thread safe: use it from one thread (the main thread).
 */
class AnimRuntime {
    private val since = HashMap<String, Long>()
    private val tapOn = HashSet<String>()
    private val tapSince = HashMap<String, Long>()

    /** True when the layer's TAP animation is running. */
    fun isTapOn(layerId: String): Boolean = layerId in tapOn

    /**
     * A tap on a layer with a TAP-trigger animation starts it or stops it.
     * Returns true when that layer has such an animation.
     */
    fun toggleTap(layer: Layer, nowMs: Long): Boolean {
        val a = layer.animation ?: return false
        if (a.trigger.kind != TriggerKind.TAP) return false
        if (tapOn.remove(layer.id)) {
            tapSince.remove(layer.id)
        } else {
            tapOn.add(layer.id)
            tapSince[layer.id] = nowMs
        }
        return true
    }

    /** Forgets every run. Called when the home screen is hidden or the screen turns off. */
    fun reset() {
        since.clear()
        tapOn.clear()
        tapSince.clear()
    }

    /**
     * The animated state of the design at [nowMs] (a steady clock in milliseconds).
     * [previewTap] makes TAP animations run from the first frame; the editor preview uses it.
     */
    fun frame(
        design: Design,
        nowMs: Long,
        env: AnimEnv,
        canvasW: Float,
        canvasH: Float,
        density: Float,
        previewTap: Boolean = false
    ): FrameState {
        if (design.layers.none { it.animation != null }) return FrameState.NONE
        val looks = HashMap<String, Look>()
        var glow = 1f
        for (layer in design.layers) {
            val a = layer.animation ?: continue
            val trigger = a.trigger
            val startedAt: Long = if (trigger.kind == TriggerKind.TAP) {
                if (previewTap) {
                    val s = since[layer.id]
                    if (s == null) {
                        since[layer.id] = nowMs
                        nowMs
                    } else s
                } else {
                    if (layer.id !in tapOn) continue
                    tapSince[layer.id] ?: nowMs
                }
            } else {
                if (!Triggers.active(trigger, env)) {
                    since.remove(layer.id)
                    continue
                }
                val s = since[layer.id]
                if (s == null) {
                    since[layer.id] = nowMs
                    nowMs
                } else s
            }
            val durMs = (a.durationSec * 1000f).roundToInt().coerceAtLeast(1).toLong()
            val cycles = when (a.repeat) {
                RepeatKind.LOOP -> 0
                RepeatKind.ONCE -> 1
                RepeatKind.COUNT -> a.count.coerceAtLeast(1)
            }
            val phase: Float
            val cycle: Int
            if (cycles == 0) {
                cycle = 0
                phase = (elapsed(startedAt, nowMs) % durMs).toFloat() / durMs
            } else {
                val total = durMs * cycles
                if (elapsed(startedAt, nowMs) >= total) {
                    if (trigger.kind == TriggerKind.TAP && !previewTap) {
                        tapOn.remove(layer.id)
                        tapSince.remove(layer.id)
                    }
                    continue
                }
                cycle = (elapsed(startedAt, nowMs) / durMs).toInt().coerceAtMost(cycles - 1)
                phase = (elapsed(startedAt, nowMs) % durMs).toFloat() / durMs
            }
            when (a.motion) {
                Motion.GLOW -> {
                    if (design.ambient) glow *= MotionMath.glowMul(phase)
                }
                Motion.FADE -> looks[layer.id] = Look(true, alphaMul = MotionMath.fadeAlpha(phase, cycle, cycles))
                Motion.PULSE -> looks[layer.id] = Look(true, scale = MotionMath.pulseScale(phase))
                Motion.SPIN -> looks[layer.id] = Look(true, rotDelta = MotionMath.spinDeg(phase))
                Motion.BOB -> looks[layer.id] = Look(true, dyPx = MotionMath.bobPx(phase, density))
                Motion.SLIDE -> {
                    val halfW = layer.w * density / 2f
                    val halfH = layer.h * density / 2f
                    val dist = MotionMath.slideDistance(a.side, layer.x, layer.y, canvasW, canvasH, halfW, halfH)
                    val off = dist * MotionMath.slideRemain(phase)
                    val dx = when (a.side) {
                        Side.LEFT -> -off
                        Side.RIGHT -> off
                        else -> 0f
                    }
                    val dy = when (a.side) {
                        Side.TOP -> -off
                        Side.BOTTOM -> off
                        else -> 0f
                    }
                    looks[layer.id] = Look(true, dxPx = dx, dyPx = dy)
                }
            }
        }
        return FrameState(looks, glow)
    }

    private fun elapsed(startedAt: Long, nowMs: Long): Long = (nowMs - startedAt).coerceAtLeast(0L)
}
