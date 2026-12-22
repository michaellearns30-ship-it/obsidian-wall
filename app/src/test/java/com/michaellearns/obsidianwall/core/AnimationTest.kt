package com.michaellearns.obsidianwall.core

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AnimationTest {

    private val on = AnimEnv(accessOn = true)

    private fun layer(anim: Anim?, x: Float = 0.5f, y: Float = 0.5f, rot: Float = 0f) = Layer(
        id = "a", type = LayerType.SHAPE, x = x, y = y, w = 100f, h = 50f, rotation = rot, animation = anim
    )

    private fun design(l: Layer, ambient: Boolean = true) = Design(layers = listOf(l), ambient = ambient)

    // ---- trigger rules ----

    @Test
    fun alwaysTriggerIsAlwaysActive() {
        assertTrue(Triggers.active(Trigger(TriggerKind.ALWAYS), AnimEnv(accessOn = false)))
        assertTrue(Triggers.active(Trigger(TriggerKind.ALWAYS), on))
    }

    @Test
    fun appOpenNeedsAccessTheRightAppAndANonBlankPackage() {
        val t = Trigger(TriggerKind.APP_OPEN, pkg = "com.spotify.music")
        assertTrue(Triggers.active(t, AnimEnv(accessOn = true, foregroundPkg = "com.spotify.music")))
        // Access off: never active, even when the app is there.
        assertFalse(Triggers.active(t, AnimEnv(accessOn = false, foregroundPkg = "com.spotify.music")))
        // Another app is the newest notification.
        assertFalse(Triggers.active(t, AnimEnv(accessOn = true, foregroundPkg = "com.other.app")))
        assertFalse(Triggers.active(t, AnimEnv(accessOn = true, foregroundPkg = null)))
        // No app chosen: never active.
        assertFalse(Triggers.active(Trigger(TriggerKind.APP_OPEN, pkg = ""), on.copy(foregroundPkg = "")))
        assertFalse(Triggers.active(Trigger(TriggerKind.APP_OPEN, pkg = ""), on.copy(foregroundPkg = null)))
    }

    @Test
    fun musicTriggerNeedsAccessAndPlaying() {
        val t = Trigger(TriggerKind.MUSIC)
        assertTrue(Triggers.active(t, AnimEnv(accessOn = true, musicPlaying = true)))
        assertFalse(Triggers.active(t, AnimEnv(accessOn = true, musicPlaying = false)))
        assertFalse(Triggers.active(t, AnimEnv(accessOn = false, musicPlaying = true)))
    }

    @Test
    fun batteryBelowIsStrictAndChargingIsAFlag() {
        val t = Trigger(TriggerKind.BATT_BELOW, percent = 20)
        assertTrue(Triggers.active(t, AnimEnv(batt = 19)))
        assertTrue(Triggers.active(t, AnimEnv(batt = 0)))
        assertFalse(Triggers.active(t, AnimEnv(batt = 20)))
        assertFalse(Triggers.active(t, AnimEnv(batt = 21)))
        val c = Trigger(TriggerKind.CHARGING)
        assertTrue(Triggers.active(c, AnimEnv(charging = true)))
        assertFalse(Triggers.active(c, AnimEnv(charging = false)))
    }

    @Test
    fun timeRangeIncludesStartAndExcludesEnd() {
        val day = Trigger(TriggerKind.TIME_RANGE, startHour = 9, endHour = 17)
        assertFalse(Triggers.active(day, AnimEnv(hour = 8, minute = 59)))
        assertTrue(Triggers.active(day, AnimEnv(hour = 9, minute = 0)))
        assertTrue(Triggers.active(day, AnimEnv(hour = 16, minute = 59)))
        assertFalse(Triggers.active(day, AnimEnv(hour = 17, minute = 0)))
        assertFalse(Triggers.active(day, AnimEnv(hour = 23)))
    }

    @Test
    fun timeRangePastMidnightWrapsAround() {
        val night = Trigger(TriggerKind.TIME_RANGE, startHour = 22, endHour = 6)
        assertTrue(Triggers.active(night, AnimEnv(hour = 22)))
        assertTrue(Triggers.active(night, AnimEnv(hour = 23)))
        assertTrue(Triggers.active(night, AnimEnv(hour = 0)))
        assertTrue(Triggers.active(night, AnimEnv(hour = 5)))
        assertFalse(Triggers.active(night, AnimEnv(hour = 6)))
        assertFalse(Triggers.active(night, AnimEnv(hour = 12)))
        assertFalse(Triggers.active(night, AnimEnv(hour = 21)))
    }

    @Test
    fun timeRangeHelpers() {
        assertTrue(Triggers.inHours(9, 9, 0))
        assertTrue(Triggers.inHours(9, 9, 23))
        assertFalse(Triggers.inHours(9, 17, 9 - 1))
        assertTrue(Triggers.inHours(0, 23, 22))
        assertFalse(Triggers.inHours(0, 23, 23))
        assertTrue(Triggers.inHours(24, 26, 1))
        // Out-of-range hours wrap around the clock: -1 is 23:00, which is in 22:00 to 06:00.
        assertTrue(Triggers.inHours(22, 6, -1))
        assertFalse(Triggers.inHours(22, 6, 6 + 24))
    }

    @Test
    fun tapTriggerIsNeverAState() {
        assertFalse(Triggers.active(Trigger(TriggerKind.TAP), AnimEnv(musicPlaying = true, foregroundPkg = "x", accessOn = true)))
        assertFalse(Triggers.active(Trigger(TriggerKind.TAP), AnimEnv()))
        assertTrue(TriggerKind.APP_OPEN.needsAccess)
        assertTrue(TriggerKind.MUSIC.needsAccess)
        assertFalse(TriggerKind.ALWAYS.needsAccess)
        assertFalse(TriggerKind.BATT_BELOW.needsAccess)
        assertFalse(TriggerKind.CHARGING.needsAccess)
        assertFalse(TriggerKind.TIME_RANGE.needsAccess)
        assertFalse(TriggerKind.TAP.needsAccess)
    }

    // ---- motion curves ----

    @Test
    fun easeIsSmoothFromZeroToOne() {
        assertEquals(0f, MotionMath.ease(0f), 0.0001f)
        assertEquals(1f, MotionMath.ease(1f), 0.0001f)
        assertEquals(0.5f, MotionMath.ease(0.5f), 0.0001f)
        assertEquals(MotionMath.ease(-3f), 0f, 0.0001f)
        assertEquals(MotionMath.ease(9f), 1f, 0.0001f)
    }

    @Test
    fun fadeLoopFadesInAndOut() {
        assertEquals(0f, MotionMath.fadeAlpha(0f, 0, 0), 0.0001f)
        assertEquals(0.7071f, MotionMath.fadeAlpha(0.25f, 0, 0), 0.001f)
        assertEquals(1f, MotionMath.fadeAlpha(0.5f, 0, 0), 0.0001f)
        assertEquals(0.7071f, MotionMath.fadeAlpha(0.75f, 0, 0), 0.001f)
        assertEquals(0f, MotionMath.fadeAlpha(1f, 0, 0), 0.0001f)
    }

    @Test
    fun fadeWithAFiniteCountStaysVisibleAfterTheLastCycle() {
        // One cycle: fades in and stays.
        assertEquals(0.5f, MotionMath.fadeAlpha(0.5f, 0, 1), 0.01f)
        assertEquals(1f, MotionMath.fadeAlpha(1f, 0, 1), 0.0001f)
        // Three cycles: the first two fade in and out; the last fades in and ends at 1.
        assertEquals(1f, MotionMath.fadeAlpha(0.5f, 0, 3), 0.0001f)
        assertEquals(0f, MotionMath.fadeAlpha(0f, 0, 3), 0.0001f)
        assertEquals(1f, MotionMath.fadeAlpha(0.5f, 1, 3), 0.0001f)
        assertEquals(0.5f, MotionMath.fadeAlpha(0.5f, 2, 3), 0.01f)
        assertEquals(1f, MotionMath.fadeAlpha(1f, 2, 3), 0.0001f)
    }

    @Test
    fun slidePulseSpinBobAndGlowCurves() {
        assertEquals(1f, MotionMath.slideRemain(0f), 0.0001f)
        assertEquals(0f, MotionMath.slideRemain(1f), 0.0001f)
        assertEquals(0.5f, MotionMath.slideRemain(0.5f), 0.0001f)

        assertEquals(1f, MotionMath.pulseScale(0f), 0.0001f)
        assertEquals(1.12f, MotionMath.pulseScale(0.5f), 0.0001f)
        assertEquals(1f, MotionMath.pulseScale(1f), 0.0001f)

        assertEquals(0f, MotionMath.spinDeg(0f), 0.0001f)
        assertEquals(90f, MotionMath.spinDeg(0.25f), 0.0001f)
        assertEquals(360f, MotionMath.spinDeg(1f), 0.0001f)

        assertEquals(0f, MotionMath.bobPx(0f, 2f), 0.0001f)
        assertEquals(-24f, MotionMath.bobPx(0.25f, 2f), 0.001f)
        assertEquals(0f, MotionMath.bobPx(0.5f, 2f), 0.001f)
        assertEquals(24f, MotionMath.bobPx(0.75f, 2f), 0.001f)

        assertEquals(0.55f, MotionMath.glowMul(0f), 0.0001f)
        assertEquals(1f, MotionMath.glowMul(0.5f), 0.0001f)
        assertEquals(0.55f, MotionMath.glowMul(1f), 0.0001f)
        for (i in 0..20) {
            val g = MotionMath.glowMul(i / 20f)
            assertTrue(g in 0.55f..1.0001f)
        }
    }

    @Test
    fun slideDistanceReachesOffScreenFromEachSide() {
        // Canvas 400 x 800 px, layer at the middle, box 200 x 100 px.
        assertEquals(300f, MotionMath.slideDistance(Side.LEFT, 0.5f, 0.5f, 400f, 800f, 100f, 50f), 0.001f)
        assertEquals(300f, MotionMath.slideDistance(Side.RIGHT, 0.5f, 0.5f, 400f, 800f, 100f, 50f), 0.001f)
        assertEquals(450f, MotionMath.slideDistance(Side.TOP, 0.5f, 0.5f, 400f, 800f, 100f, 50f), 0.001f)
        assertEquals(450f, MotionMath.slideDistance(Side.BOTTOM, 0.5f, 0.5f, 400f, 800f, 100f, 50f), 0.001f)
    }

    // ---- the runtime ----

    @Test
    fun noAnimationsMeansAnEmptyFrame() {
        val r = AnimRuntime()
        val f = r.frame(Design(layers = listOf(Layer(id = "x", type = LayerType.TEXT))), 1000L, on, 400f, 800f, 2f)
        assertTrue(f.looks.isEmpty())
        assertEquals(1f, f.glowMul, 0.0001f)
    }

    @Test
    fun alwaysLoopRunsEachCycle() {
        val r = AnimRuntime()
        val d = design(layer(Anim(motion = Motion.PULSE, durationSec = 4f, repeat = RepeatKind.LOOP, trigger = Trigger(TriggerKind.ALWAYS))))
        assertEquals(1f, r.frame(d, 1000L, on, 400f, 800f, 2f).looks["a"]!!.scale, 0.0001f)
        assertEquals(1.12f, r.frame(d, 3000L, on, 400f, 800f, 2f).looks["a"]!!.scale, 0.001f)
        assertEquals(1f, r.frame(d, 5000L, on, 400f, 800f, 2f).looks["a"]!!.scale, 0.001f)
        assertEquals(1.12f, r.frame(d, 7000L, on, 400f, 800f, 2f).looks["a"]!!.scale, 0.001f)
    }

    @Test
    fun onceRunsOneCycleThenRests() {
        val r = AnimRuntime()
        val d = design(layer(Anim(motion = Motion.PULSE, durationSec = 4f, repeat = RepeatKind.ONCE, trigger = Trigger(TriggerKind.ALWAYS))))
        val first = r.frame(d, 1000L, on, 400f, 800f, 2f)
        assertTrue(first.looks.containsKey("a"))
        val late = r.frame(d, 4999L, on, 400f, 800f, 2f)
        assertEquals(1f, late.looks["a"]!!.scale, 0.001f)
        val done = r.frame(d, 5000L, on, 400f, 800f, 2f)
        assertFalse(done.looks.containsKey("a"))
        assertFalse(r.frame(d, 9000L, on, 400f, 800f, 2f).looks.containsKey("a"))
    }

    @Test
    fun countRunsExactlyThatManyCycles() {
        val r = AnimRuntime()
        val d = design(layer(Anim(motion = Motion.SPIN, durationSec = 2f, repeat = RepeatKind.COUNT, count = 3, trigger = Trigger(TriggerKind.ALWAYS))))
        assertEquals(0f, r.frame(d, 0L, on, 400f, 800f, 2f).looks["a"]!!.rotDelta, 0.001f)
        assertEquals(90f, r.frame(d, 500L, on, 400f, 800f, 2f).looks["a"]!!.rotDelta, 0.001f)
        // Third cycle is under way at 5 s.
        assertEquals(180f, r.frame(d, 5000L, on, 400f, 800f, 2f).looks["a"]!!.rotDelta, 0.001f)
        // 3 cycles x 2 s = 6 s, then it rests.
        assertFalse(r.frame(d, 6000L, on, 400f, 800f, 2f).looks.containsKey("a"))
    }

    @Test
    fun onceFadeEndsFullyVisible() {
        val r = AnimRuntime()
        val d = design(layer(Anim(motion = Motion.FADE, durationSec = 2f, repeat = RepeatKind.ONCE, trigger = Trigger(TriggerKind.ALWAYS))))
        assertEquals(0f, r.frame(d, 0L, on, 400f, 800f, 2f).looks["a"]!!.alphaMul, 0.001f)
        assertEquals(0.5f, r.frame(d, 1000L, on, 400f, 800f, 2f).looks["a"]!!.alphaMul, 0.01f)
        assertEquals(1f, r.frame(d, 1999L, on, 400f, 800f, 2f).looks["a"]!!.alphaMul, 0.001f)
        assertFalse(r.frame(d, 2000L, on, 400f, 800f, 2f).looks.containsKey("a"))
    }

    @Test
    fun loopFadeGoesInAndOut() {
        val r = AnimRuntime()
        val d = design(layer(Anim(motion = Motion.FADE, durationSec = 4f, repeat = RepeatKind.LOOP, trigger = Trigger(TriggerKind.ALWAYS))))
        assertEquals(0f, r.frame(d, 0L, on, 400f, 800f, 2f).looks["a"]!!.alphaMul, 0.001f)
        assertEquals(1f, r.frame(d, 2000L, on, 400f, 800f, 2f).looks["a"]!!.alphaMul, 0.001f)
        assertEquals(0f, r.frame(d, 4000L, on, 400f, 800f, 2f).looks["a"]!!.alphaMul, 0.001f)
        assertEquals(1f, r.frame(d, 6000L, on, 400f, 800f, 2f).looks["a"]!!.alphaMul, 0.001f)
    }

    @Test
    fun appOpenTriggerStartsWhenTheAppAppearsAndResetsWhenItGoes() {
        val r = AnimRuntime()
        val t = Trigger(TriggerKind.APP_OPEN, pkg = "com.spotify.music")
        val d = design(layer(Anim(motion = Motion.SPIN, durationSec = 4f, repeat = RepeatKind.LOOP, trigger = t)))
        val away = AnimEnv(accessOn = true, foregroundPkg = "com.other")
        val here = AnimEnv(accessOn = true, foregroundPkg = "com.spotify.music")

        assertFalse(r.frame(d, 0L, away, 400f, 800f, 2f).looks.containsKey("a"))
        assertEquals(0f, r.frame(d, 1000L, here, 400f, 800f, 2f).looks["a"]!!.rotDelta, 0.001f)
        assertEquals(90f, r.frame(d, 2000L, here, 400f, 800f, 2f).looks["a"]!!.rotDelta, 0.001f)
        // Spotify goes away: back to the normal look.
        assertFalse(r.frame(d, 2500L, away, 400f, 800f, 2f).looks.containsKey("a"))
        // Comes back: the spin starts again from zero.
        assertEquals(0f, r.frame(d, 3000L, here, 400f, 800f, 2f).looks["a"]!!.rotDelta, 0.001f)
        assertEquals(45f, r.frame(d, 3500L, here, 400f, 800f, 2f).looks["a"]!!.rotDelta, 0.001f)
    }

    @Test
    fun musicTriggerRunsWhileMusicPlays() {
        val r = AnimRuntime()
        val d = design(layer(Anim(motion = Motion.BOB, durationSec = 2f, repeat = RepeatKind.LOOP, trigger = Trigger(TriggerKind.MUSIC))))
        val playing = AnimEnv(accessOn = true, musicPlaying = true)
        val silent = AnimEnv(accessOn = true, musicPlaying = false)
        assertFalse(r.frame(d, 0L, silent, 400f, 800f, 2f).looks.containsKey("a"))
        assertEquals(0f, r.frame(d, 100L, playing, 400f, 800f, 2f).looks["a"]!!.dyPx, 0.001f)
        assertEquals(-24f, r.frame(d, 600L, playing, 400f, 800f, 2f).looks["a"]!!.dyPx, 0.001f)
        assertEquals(24f, r.frame(d, 1600L, playing, 400f, 800f, 2f).looks["a"]!!.dyPx, 0.001f)
        assertFalse(r.frame(d, 1700L, silent, 400f, 800f, 2f).looks.containsKey("a"))
    }

    @Test
    fun appAndMusicTriggersDoNothingWithoutAccess() {
        val r = AnimRuntime()
        val app = design(layer(Anim(trigger = Trigger(TriggerKind.APP_OPEN, pkg = "com.spotify.music"))))
        val music = design(layer(Anim(trigger = Trigger(TriggerKind.MUSIC))))
        val off = AnimEnv(accessOn = false, foregroundPkg = "com.spotify.music", musicPlaying = true)
        assertFalse(r.frame(app, 1000L, off, 400f, 800f, 2f).looks.containsKey("a"))
        assertFalse(r.frame(music, 1000L, off, 400f, 800f, 2f).looks.containsKey("a"))
        // No access also means no timer starts; with access the motion starts from zero.
        assertTrue(r.frame(app, 2000L, on.copy(foregroundPkg = "com.spotify.music"), 400f, 800f, 2f).looks.containsKey("a"))
    }

    @Test
    fun batteryChargingAndTimeTriggersDriveTheRuntime() {
        val r = AnimRuntime()
        val low = design(layer(Anim(motion = Motion.PULSE, durationSec = 4f, trigger = Trigger(TriggerKind.BATT_BELOW, percent = 20))))
        assertFalse(r.frame(low, 0L, AnimEnv(batt = 50), 400f, 800f, 2f).looks.containsKey("a"))
        // First active frame starts the clock at zero, 2 s later it is at the top of the pulse.
        assertEquals(1f, r.frame(low, 2000L, AnimEnv(batt = 10), 400f, 800f, 2f).looks["a"]!!.scale, 0.001f)
        assertEquals(1.12f, r.frame(low, 4000L, AnimEnv(batt = 10), 400f, 800f, 2f).looks["a"]!!.scale, 0.001f)
        // Battery back above the limit: rest look.
        assertFalse(r.frame(low, 5000L, AnimEnv(batt = 50), 400f, 800f, 2f).looks.containsKey("a"))

        val charge = design(layer(Anim(motion = Motion.SPIN, durationSec = 4f, trigger = Trigger(TriggerKind.CHARGING))))
        assertEquals(0f, r.frame(charge, 0L, AnimEnv(charging = true), 400f, 800f, 2f).looks["a"]!!.rotDelta, 0.001f)
        assertEquals(90f, r.frame(charge, 1000L, AnimEnv(charging = true), 400f, 800f, 2f).looks["a"]!!.rotDelta, 0.001f)
        assertFalse(r.frame(charge, 2000L, AnimEnv(charging = false), 400f, 800f, 2f).looks.containsKey("a"))

        val night = design(layer(Anim(motion = Motion.FADE, durationSec = 4f, trigger = Trigger(TriggerKind.TIME_RANGE, startHour = 22, endHour = 6))))
        assertEquals(0f, r.frame(night, 0L, AnimEnv(hour = 23), 400f, 800f, 2f).looks["a"]!!.alphaMul, 0.001f)
        assertEquals(1f, r.frame(night, 2000L, AnimEnv(hour = 23), 400f, 800f, 2f).looks["a"]!!.alphaMul, 0.001f)
        assertFalse(r.frame(night, 3000L, AnimEnv(hour = 12), 400f, 800f, 2f).looks.containsKey("a"))
    }

    @Test
    fun slideStartsOffScreenOnThePickedSideAndEndsInPlace() {
        for ((side, ex, ey) in listOf(
            Triple(Side.LEFT, -300f, 0f), Triple(Side.RIGHT, 300f, 0f),
            Triple(Side.TOP, 0f, -450f), Triple(Side.BOTTOM, 0f, 450f)
        )) {
            val rr = AnimRuntime()
            val d = design(layer(Anim(motion = Motion.SLIDE, side = side, durationSec = 2f, repeat = RepeatKind.ONCE, trigger = Trigger(TriggerKind.ALWAYS))))
            val start = rr.frame(d, 0L, on, 400f, 800f, 2f).looks["a"]!!
            assertEquals(ex, start.dxPx, 0.01f)
            assertEquals(ey, start.dyPx, 0.01f)
            // Half way through the eased slide the layer is half way in.
            val mid = rr.frame(d, 1000L, on, 400f, 800f, 2f).looks["a"]!!
            assertEquals(ex / 2f, mid.dxPx, 0.01f)
            assertEquals(ey / 2f, mid.dyPx, 0.01f)
            assertEquals(1f, mid.alphaMul, 0.0001f)
            assertFalse(rr.frame(d, 2000L, on, 400f, 800f, 2f).looks.containsKey("a"))
        }
    }

    @Test
    fun tapAnimationStartsAndStops() {
        val r = AnimRuntime()
        val tap = layer(Anim(motion = Motion.SPIN, durationSec = 4f, repeat = RepeatKind.LOOP, trigger = Trigger(TriggerKind.TAP)))
        val plain = layer(Anim(motion = Motion.SPIN, durationSec = 4f, trigger = Trigger(TriggerKind.ALWAYS)), x = 0.2f)
        val d = design(tap)
        // No tap yet: the layer sits at rest and no timer runs.
        assertFalse(r.frame(d, 1000L, on, 400f, 800f, 2f).looks.containsKey("a"))
        assertTrue(r.toggleTap(tap, 2000L))
        assertTrue(r.isTapOn("a"))
        assertEquals(0f, r.frame(d, 2000L, on, 400f, 800f, 2f).looks["a"]!!.rotDelta, 0.001f)
        assertEquals(180f, r.frame(d, 4000L, on, 400f, 800f, 2f).looks["a"]!!.rotDelta, 0.001f)
        // Second tap stops it.
        assertTrue(r.toggleTap(tap, 4500L))
        assertFalse(r.isTapOn("a"))
        assertFalse(r.frame(d, 4600L, on, 400f, 800f, 2f).looks.containsKey("a"))
        // A layer without a TAP animation ignores the tap.
        assertFalse(r.toggleTap(plain, 5000L))
        assertFalse(r.toggleTap(Layer(id = "n", type = LayerType.TEXT), 5000L))
        // Reset stops everything.
        r.toggleTap(tap, 6000L)
        assertTrue(r.isTapOn("a"))
        r.reset()
        assertFalse(r.isTapOn("a"))
        assertFalse(r.frame(d, 6100L, on, 400f, 800f, 2f).looks.containsKey("a"))
    }

    @Test
    fun tapOnceStopsItselfAfterTheCycle() {
        val r = AnimRuntime()
        val tap = layer(Anim(motion = Motion.SPIN, durationSec = 2f, repeat = RepeatKind.ONCE, trigger = Trigger(TriggerKind.TAP)))
        val d = design(tap)
        assertTrue(r.toggleTap(tap, 1000L))
        assertEquals(36f, r.frame(d, 1200L, on, 400f, 800f, 2f).looks["a"]!!.rotDelta, 0.001f)
        assertFalse(r.frame(d, 3000L, on, 400f, 800f, 2f).looks.containsKey("a"))
        assertFalse(r.isTapOn("a"))
        // A new tap starts it again.
        assertTrue(r.toggleTap(tap, 3000L))
        assertEquals(36f, r.frame(d, 3200L, on, 400f, 800f, 2f).looks["a"]!!.rotDelta, 0.001f)
    }

    @Test
    fun previewPlaysTapAnimationsFromTheFirstFrame() {
        val r = AnimRuntime()
        val d = design(layer(Anim(motion = Motion.SPIN, durationSec = 4f, repeat = RepeatKind.LOOP, trigger = Trigger(TriggerKind.TAP))))
        assertEquals(0f, r.frame(d, 500L, on, 400f, 800f, 2f, previewTap = true).looks["a"]!!.rotDelta, 0.001f)
        assertEquals(90f, r.frame(d, 1500L, on, 400f, 800f, 2f, previewTap = true).looks["a"]!!.rotDelta, 0.001f)
        // It does not touch the real tap state.
        assertFalse(r.isTapOn("a"))
    }

    @Test
    fun glowBreatheMovesTheGlowOnlyWhenGlowIsOn() {
        val r = AnimRuntime()
        val a = layer(Anim(motion = Motion.GLOW, durationSec = 4f, repeat = RepeatKind.LOOP, trigger = Trigger(TriggerKind.ALWAYS)))
        val d = design(a, ambient = true)
        val f0 = r.frame(d, 0L, on, 400f, 800f, 2f)
        assertEquals(0.55f, f0.glowMul, 0.001f)
        assertTrue(f0.looks.isEmpty())
        assertEquals(1f, r.frame(d, 2000L, on, 400f, 800f, 2f).glowMul, 0.001f)
        assertEquals(0.55f, r.frame(d, 4000L, on, 400f, 800f, 2f).glowMul, 0.001f)
        // Glow off in the design: nothing to breathe.
        val off = AnimRuntime()
        val dOff = design(a, ambient = false)
        assertEquals(1f, off.frame(dOff, 0L, on, 400f, 800f, 2f).glowMul, 0.0001f)
        assertTrue(off.frame(dOff, 0L, on, 400f, 800f, 2f).looks.isEmpty())
    }

    @Test
    fun layersWithoutAnimationsKeepTheirNormalLook() {
        val r = AnimRuntime()
        val plain = Layer(id = "plain", type = LayerType.TEXT, text = "hi")
        val moving = layer(Anim(motion = Motion.PULSE, durationSec = 4f, trigger = Trigger(TriggerKind.ALWAYS)))
        val d = Design(layers = listOf(plain, moving))
        val f = r.frame(d, 2000L, on, 400f, 800f, 2f)
        assertFalse(f.looks.containsKey("plain"))
        assertTrue(f.looks.containsKey("a"))
    }

    // ---- cleaning, hints and words ----

    @Test
    fun cleanClampsEveryValue() {
        val a = Anims.clean(
            Anim(
                motion = Motion.SLIDE, side = Side.RIGHT, durationSec = 500f, repeat = RepeatKind.COUNT, count = 99,
                trigger = Trigger(TriggerKind.APP_OPEN, pkg = "  com.spotify.music  ", percent = 500, startHour = 25, endHour = -1)
            )
        )
        assertEquals(Anims.MAX_DURATION, a.durationSec, 0.001f)
        assertEquals(Anims.MAX_COUNT, a.count)
        assertEquals(Anims.MAX_PERCENT, a.trigger.percent)
        assertEquals(1, a.trigger.startHour)
        assertEquals(23, a.trigger.endHour)
        assertEquals("com.spotify.music", a.trigger.pkg)
        val low = Anims.clean(Anim(durationSec = 0f, count = 0, trigger = Trigger(TriggerKind.BATT_BELOW, percent = 0)))
        assertEquals(Anims.MIN_DURATION, low.durationSec, 0.001f)
        assertEquals(Anims.MIN_COUNT, low.count)
        assertEquals(Anims.MIN_PERCENT, low.trigger.percent)
    }

    @Test
    fun cleanLayerCleansTheAnimationToo() {
        val messy = Layer(id = "m", type = LayerType.TEXT, animation = Anim(durationSec = 99f, count = 0, trigger = Trigger(TriggerKind.BATT_BELOW, percent = 300)))
        val clean = Wall.cleanLayer(messy)
        assertEquals(Anims.MAX_DURATION, clean.animation!!.durationSec, 0.001f)
        assertEquals(1, clean.animation!!.count)
        assertEquals(95, clean.animation!!.trigger.percent)
        // A layer without an animation stays without one.
        assertNull(Wall.cleanLayer(Layer(id = "n", type = LayerType.TEXT)).animation)
    }

    @Test
    fun hintsExplainWhatIsMissing() {
        val open = Anim(trigger = Trigger(TriggerKind.APP_OPEN, pkg = ""))
        assertTrue(Anims.hint(open, accessOn = true, glowOn = true)!!.contains("Choose an app"))
        val openSet = Anim(trigger = Trigger(TriggerKind.APP_OPEN, pkg = "com.spotify.music"))
        assertTrue(Anims.hint(openSet, accessOn = false, glowOn = true)!!.contains("Waiting for notification access"))
        assertNull(Anims.hint(openSet, accessOn = true, glowOn = true))
        val music = Anim(trigger = Trigger(TriggerKind.MUSIC))
        assertTrue(Anims.hint(music, accessOn = false, glowOn = true)!!.contains("Waiting"))
        assertNull(Anims.hint(music, accessOn = true, glowOn = true))
        // Other triggers never wait for access.
        assertNull(Anims.hint(Anim(motion = Motion.PULSE), accessOn = false, glowOn = true))
        assertNull(Anims.hint(Anim(motion = Motion.SPIN, trigger = Trigger(TriggerKind.TAP)), accessOn = false, glowOn = true))
        // Glow breathe needs glow on.
        val glow = Anim(motion = Motion.GLOW)
        assertTrue(Anims.hint(glow, accessOn = true, glowOn = false)!!.contains("GLOW ON"))
        assertNull(Anims.hint(glow, accessOn = true, glowOn = true))
    }

    @Test
    fun describeGivesAShortPlainLine() {
        val a = Anim(motion = Motion.PULSE, durationSec = 4f, repeat = RepeatKind.LOOP, trigger = Trigger(TriggerKind.APP_OPEN, pkg = "com.spotify.music"))
        val text = Anims.describe(a, "Spotify")
        assertTrue(text.contains("PULSE"))
        assertTrue(text.contains("4s"))
        assertTrue(text.contains("loop"))
        assertTrue(text.contains("Spotify"))
        assertTrue(Anims.describe(Anim(motion = Motion.GLOW, repeat = RepeatKind.COUNT, count = 5, trigger = Trigger(TriggerKind.BATT_BELOW, percent = 30))).contains("30%"))
        assertTrue(Anims.describe(Anim(trigger = Trigger(TriggerKind.TIME_RANGE, startHour = 22, endHour = 6))).contains("22:00"))
        assertTrue(Anims.describe(Anim(trigger = Trigger(TriggerKind.MUSIC))).contains("music"))
        assertTrue(Anims.describe(Anim(trigger = Trigger(TriggerKind.TAP))).contains("tap"))
        assertTrue(Anims.describe(Anim(trigger = Trigger(TriggerKind.CHARGING))).contains("charging"))
        assertTrue(Anims.describe(Anim(trigger = Trigger(TriggerKind.APP_OPEN, pkg = ""))).contains("no app chosen"))
    }

    // ---- preset files ----

    private fun fullAnim() = Anim(
        motion = Motion.SLIDE, side = Side.RIGHT, durationSec = 7.5f, repeat = RepeatKind.COUNT, count = 5,
        trigger = Trigger(TriggerKind.APP_OPEN, pkg = "com.spotify.music", percent = 30, startHour = 21, endHour = 7)
    )

    @Test
    fun animationSurvivesARoundTrip() {
        val l = Layer(id = "s1", type = LayerType.SHAPE, shape = ShapeKind.CIRCLE, animation = fullAnim())
        val back = PresetCodec.layerFromJson(PresetCodec.layerToJson(l))
        assertNotNull(back)
        assertEquals(l, back)
        assertEquals(fullAnim(), back!!.animation)
    }

    @Test
    fun layersWithoutAnAnimationWriteNoAnimKey() {
        val l = Layer(id = "t", type = LayerType.TEXT, text = "hi")
        val o = PresetCodec.layerToJson(l)
        assertFalse(o.has("anim"))
        val p = Preset("P", Design(layers = listOf(l)))
        val text = PresetCodec.toJsonText(p)
        assertFalse(text.contains("\"anim\""))
    }

    @Test
    fun animationIsSavedInThePreset() {
        val p = Preset("Music", Design(layers = listOf(Layer(id = "a", type = LayerType.TEXT, text = "\$time\$", animation = fullAnim()))))
        val back = PresetCodec.parse(PresetCodec.toJsonText(p))
        assertNotNull(back)
        assertEquals(fullAnim(), back!!.design.layers[0].animation)
        assertEquals("Music", back.name)
    }

    @Test
    fun everyMotionAndTriggerSurvivesTheCodec() {
        for (m in Motion.values()) {
            for (t in TriggerKind.values()) {
                val a = Anim(motion = m, side = Side.BOTTOM, durationSec = 3f, repeat = RepeatKind.LOOP, count = 2, trigger = Trigger(t, pkg = "com.example.app", percent = 40, startHour = 8, endHour = 16))
                val back = PresetCodec.animFromJson(PresetCodec.animToJson(a))
                assertEquals(a, back)
            }
        }
        for (r in RepeatKind.values()) {
            val a = Anim(motion = Motion.FADE, repeat = r, count = 4)
            assertEquals(a, PresetCodec.animFromJson(PresetCodec.animToJson(a)))
        }
        for (s in Side.values()) {
            val a = Anim(motion = Motion.SLIDE, side = s)
            assertEquals(a, PresetCodec.animFromJson(PresetCodec.animToJson(a)))
        }
    }

    @Test
    fun aV01PresetFileLoadsUnchangedWithNoAnimations() {
        // The exact shape that v0.1.0 wrote: no "anim" key anywhere, version 1.
        val old = """
            {
              "app": "obsidian-wall",
              "kind": "preset",
              "version": 1,
              "name": "My Night",
              "design": {
                "name": "My Night",
                "ambient": true,
                "ambientColor": 4280162859,
                "layers": [
                  {
                    "id": "l1", "type": "TEXT",
                    "x": 0.5, "y": 0.3, "w": 320.0, "h": 100.0,
                    "rotation": 0.0, "opacity": 1.0, "color": 4294962406,
                    "text": "${'$'}time${'$'}", "fontSize": 96.0, "bold": true,
                    "shape": "RECT", "imageUri": "", "value": "${'$'}batt${'$'}",
                    "trackColor": 4280953394,
                    "action": { "kind": "APP", "value": "com.spotify.music" }
                  },
                  {
                    "id": "l2", "type": "PROGRESS",
                    "x": 0.5, "y": 0.5, "w": 180.0, "h": 6.0,
                    "value": "${'$'}batt${'$'}", "color": 4280162859,
                    "action": { "kind": "NONE", "value": "" }
                  }
                ]
              }
            }
        """.trimIndent()
        val p = PresetCodec.parse(old)
        assertNotNull(p)
        assertEquals("My Night", p!!.name)
        assertEquals(2, p.design.layers.size)
        assertEquals("\$time\$", p.design.layers[0].text)
        assertEquals(96f, p.design.layers[0].fontSize, 0.001f)
        assertEquals(TapKind.APP, p.design.layers[0].action.kind)
        assertEquals("com.spotify.music", p.design.layers[0].action.value)
        assertNull(p.design.layers[0].animation)
        assertNull(p.design.layers[1].animation)
        // Saving it again writes the same version 1 file, now with animations if any were added.
        val again = PresetCodec.toJson(p)
        assertEquals(1, again.getInt("version"))
        assertFalse(again.getJSONObject("design").getJSONArray("layers").getJSONObject(0).has("anim"))
    }

    @Test
    fun badAnimationIsIgnoredAndTheLayerStillLoads() {
        val o = PresetCodec.layerToJson(Layer(id = "x", type = LayerType.TEXT, text = "keep me"))
        o.put("anim", JSONObject().put("motion", "WIGGLE"))
        val l = PresetCodec.layerFromJson(o)
        assertNotNull(l)
        assertEquals("keep me", l!!.text)
        assertNull(l.animation)
        // Missing motion is not an animation.
        o.put("anim", JSONObject().put("duration", 3.0))
        assertNull(PresetCodec.layerFromJson(o)!!.animation)
        // Not an object at all.
        o.put("anim", "fast")
        assertNotNull(PresetCodec.layerFromJson(o))
        assertNull(PresetCodec.layerFromJson(o)!!.animation)
        assertNull(PresetCodec.animFromJson(null))
    }

    @Test
    fun animationDefaultsAndClampsOnLoad() {
        // Only a motion: everything else takes a sensible default.
        val bare = PresetCodec.animFromJson(JSONObject().put("motion", "BOB"))
        assertNotNull(bare)
        assertEquals(Motion.BOB, bare!!.motion)
        assertEquals(Side.LEFT, bare.side)
        assertEquals(Anims.DEFAULT_DURATION, bare.durationSec, 0.001f)
        assertEquals(RepeatKind.LOOP, bare.repeat)
        assertEquals(Anims.DEFAULT_COUNT, bare.count)
        assertEquals(TriggerKind.ALWAYS, bare.trigger.kind)
        assertEquals("", bare.trigger.pkg)
        assertEquals(Anims.DEFAULT_PERCENT, bare.trigger.percent)
        assertEquals(22, bare.trigger.startHour)
        assertEquals(6, bare.trigger.endHour)

        // Wild values are pulled into range.
        val wild = JSONObject()
            .put("motion", "pulse")
            .put("side", "sideways")
            .put("duration", 999.0)
            .put("repeat", "sometimes")
            .put("count", -4)
            .put("trigger", JSONObject().put("kind", "WEIRD").put("percent", 1000).put("from", 30).put("to", -3))
        val a = PresetCodec.animFromJson(wild)!!
        assertEquals(Motion.PULSE, a.motion)
        assertEquals(Side.LEFT, a.side)
        assertEquals(Anims.MAX_DURATION, a.durationSec, 0.001f)
        assertEquals(RepeatKind.LOOP, a.repeat)
        assertEquals(Anims.MIN_COUNT, a.count)
        assertEquals(TriggerKind.ALWAYS, a.trigger.kind)
        assertEquals(Anims.MAX_PERCENT, a.trigger.percent)
        assertEquals(6, a.trigger.startHour)
        assertEquals(21, a.trigger.endHour)
    }
}
