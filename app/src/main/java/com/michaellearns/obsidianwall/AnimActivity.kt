package com.michaellearns.obsidianwall

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.michaellearns.obsidianwall.core.Anim
import com.michaellearns.obsidianwall.core.Anims
import com.michaellearns.obsidianwall.core.Design
import com.michaellearns.obsidianwall.core.Layer
import com.michaellearns.obsidianwall.core.LayerType
import com.michaellearns.obsidianwall.core.Motion
import com.michaellearns.obsidianwall.core.RepeatKind
import com.michaellearns.obsidianwall.core.Side
import com.michaellearns.obsidianwall.core.Trigger
import com.michaellearns.obsidianwall.core.TriggerKind
import com.michaellearns.obsidianwall.core.Wall
import com.michaellearns.obsidianwall.wall.NotifAccess
import com.michaellearns.obsidianwall.wall.Watch

/**
 * The animation editor for one layer: pick a motion, its speed, a repeat rule and a trigger.
 * No code, no timeline. Every change saves at once and shows in the preview and the wallpaper.
 */
class AnimActivity : Activity() {
    companion object {
        const val EXTRA_ID = "layer_id"
        private const val REQ_APP = 43
        private const val LIVE_MS = 1000L
    }

    private lateinit var store: DesignStore
    private lateinit var preview: EditorView
    private var design: Design = Design()
    private var current: Layer = Layer(id = "", type = LayerType.TEXT)
    private lateinit var content: LinearLayout
    private var detailBox: LinearLayout? = null
    private var hintView: TextView? = null
    private var accessStatus: TextView? = null
    private var accessLive: TextView? = null
    private var tagTime: TextView? = null
    private val handler = Handler(Looper.getMainLooper())
    private val liveTick = object : Runnable {
        override fun run() {
            updateAccessViews()
            handler.postDelayed(this, LIVE_MS)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = DesignStore(this)
        design = store.current()
        val found = Wall.find(design, intent.getStringExtra(EXTRA_ID) ?: "")
        if (found == null) {
            finish()
            return
        }
        current = found
        setContentView(buildUi())
        preview.interactive = false
        preview.setScreenAspect(screenAspect())
        preview.setDesign(design, null)
        renderContent()
        updateAccessViews()
    }

    override fun onResume() {
        super.onResume()
        handler.removeCallbacks(liveTick)
        handler.post(liveTick)
    }

    override fun onPause() {
        handler.removeCallbacks(liveTick)
        super.onPause()
    }

    private fun dp(v: Int): Int = Ui.dp(this, v)

    private fun screenAspect(): Float {
        val dm = resources.displayMetrics
        if (dm.widthPixels <= 0) return 2.2f
        return dm.heightPixels.toFloat() / dm.widthPixels.toFloat()
    }

    private fun titleFor(t: LayerType): String = "ANIMATION · " + when (t) {
        LayerType.TEXT -> "TEXT"
        LayerType.SHAPE -> "SHAPE"
        LayerType.IMAGE -> "IMAGE"
        LayerType.PROGRESS -> "BAR"
        LayerType.ICON -> "ICON"
    }

    private fun appLabel(pkg: String): String = try {
        val info = packageManager.getApplicationInfo(pkg, 0)
        packageManager.getApplicationLabel(info).toString()
    } catch (e: Exception) {
        pkg
    }

    private fun setAnimation(next: Anim?) {
        val clean = next?.let { Anims.clean(it) }
        current = Wall.cleanLayer(current.copy(animation = clean))
        design = Wall.replace(design, current)
        store.setCurrent(design)
        preview.setDesign(design, null)
        updateHint()
    }

    private fun buildUi(): View {
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(Ui.BG)
        root.setPadding(dp(14), dp(8), dp(14), dp(8))
        root.setOnApplyWindowInsetsListener { v, insets ->
            @Suppress("DEPRECATION")
            v.setPadding(dp(14), dp(8) + insets.systemWindowInsetTop, dp(14), dp(8) + insets.systemWindowInsetBottom)
            insets
        }

        val top = LinearLayout(this)
        top.orientation = LinearLayout.HORIZONTAL
        top.gravity = Gravity.CENTER_VERTICAL
        top.addView(
            Ui.text(this, titleFor(current.type), 18f, Ui.CREAM, true),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        val done = Ui.button(this, "DONE", true, 50)
        done.setOnClickListener { finish() }
        top.addView(done, LinearLayout.LayoutParams(dp(96), ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(top)

        val sub = Ui.text(this, "Layer: " + current.title(), 12f, Ui.MUTED, true)
        sub.setSingleLine(true)
        sub.ellipsize = android.text.TextUtils.TruncateAt.END
        sub.setPadding(0, dp(4), 0, 0)
        root.addView(sub)

        // Live preview: plays the animation the same way the home screen will.
        preview = EditorView(this)
        val previewH = (resources.displayMetrics.heightPixels * 0.24f).toInt().coerceAtLeast(dp(120))
        val previewLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, previewH)
        previewLp.setMargins(0, dp(6), 0, dp(6))
        root.addView(preview, previewLp)

        val scroll = ScrollView(this)
        scroll.isFillViewport = true
        content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(0, 0, 0, dp(36))
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        return root
    }

    private fun note(parent: LinearLayout, value: String, color: Int = Ui.DIM, top: Int = 6): TextView {
        val t = Ui.text(this, value, 11.5f, color)
        t.setLineSpacing(dp(2).toFloat(), 1f)
        t.setPadding(0, dp(top), 0, 0)
        parent.addView(t)
        return t
    }

    /** Rebuilds the controls under the preview. Called on start and when a choice changes the layout. */
    private fun renderContent() {
        content.removeAllViews()
        detailBox = null
        hintView = null
        accessStatus = null
        accessLive = null
        tagTime = null
        val a = current.animation

        // ---- motion ----
        content.addView(Ui.section(this, "MOTION"))
        val motionLabels = listOf("OFF") + Motion.values().map { it.label }
        val picked = if (a == null) 0 else a.motion.ordinal + 1
        content.addView(Ui.Choices(this, motionLabels, picked, columns = 3, heightDp = 48) { i ->
            val old = current.animation
            setAnimation(
                if (i == 0) null
                else Anim(
                    motion = Motion.values()[i - 1],
                    side = old?.side ?: Side.LEFT,
                    durationSec = old?.durationSec ?: Anims.DEFAULT_DURATION,
                    repeat = old?.repeat ?: RepeatKind.LOOP,
                    count = old?.count ?: Anims.DEFAULT_COUNT,
                    trigger = old?.trigger ?: Trigger()
                )
            )
            renderContent()
        })

        val anim = current.animation
        if (anim == null) {
            note(content, "No animation on this layer. Pick a motion above. With no motion the layer looks the same as in v0.1.0.", Ui.MUTED, 10)
        } else {
            // ---- speed ----
            content.addView(Ui.section(this, "SPEED"))
            content.addView(
                Ui.sliderRow(this, "Seconds for one cycle", 1, 20, 1, Math.round(anim.durationSec).coerceIn(1, 20), " s") { v ->
                    setAnimation(current.animation?.copy(durationSec = v.toFloat()))
                }
            )
            note(content, "Smaller is faster. The motion moves a little at a time, about 15 steps a second.")

            // ---- repeat ----
            content.addView(Ui.section(this, "REPEAT"))
            content.addView(
                Ui.Segmented(this, listOf("ONCE", "LOOP", "COUNT"), anim.repeat.ordinal, 48) { i ->
                    setAnimation(current.animation?.copy(repeat = RepeatKind.values()[i]))
                    renderContent()
                }
            )
            if (anim.repeat == RepeatKind.COUNT) {
                content.addView(
                    Ui.sliderRow(this, "How many times", 1, 20, 1, anim.count.coerceIn(1, 20), " times") { v ->
                        setAnimation(current.animation?.copy(count = v))
                    }
                )
            }
            val repeatNote = when (anim.repeat) {
                RepeatKind.ONCE -> "Plays one time when the trigger starts, then the layer rests."
                RepeatKind.LOOP -> "Plays again and again while the trigger is on."
                RepeatKind.COUNT -> "Plays this many times each time the trigger starts."
            }
            note(content, repeatNote)

            // ---- slide side ----
            if (anim.motion == Motion.SLIDE) {
                content.addView(Ui.section(this, "SLIDE IN FROM"))
                content.addView(
                    Ui.Segmented(this, listOf("LEFT", "RIGHT", "TOP", "BOTTOM"), anim.side.ordinal, 48) { i ->
                        setAnimation(current.animation?.copy(side = Side.values()[i]))
                    }
                )
            }
            if (anim.motion == Motion.GLOW && !design.ambient) {
                note(content, "GLOW is OFF in the layer screen. GLOW BREATHE needs GLOW ON (EDIT > GLOW).", Ui.AMBER, 8)
            }

            // ---- trigger ----
            content.addView(Ui.section(this, "TRIGGER"))
            content.addView(
                Ui.Choices(this, TriggerKind.values().map { it.label }, anim.trigger.kind.ordinal, columns = 3, heightDp = 48) { i ->
                    setAnimation(current.animation?.copy(trigger = (current.animation?.trigger ?: Trigger()).copy(kind = TriggerKind.values()[i])))
                    renderTriggerDetail()
                    updateHint()
                }
            )
            val box = LinearLayout(this)
            box.orientation = LinearLayout.VERTICAL
            box.setPadding(0, dp(6), 0, 0)
            detailBox = box
            content.addView(box)
            renderTriggerDetail()

            val hint = Ui.text(this, "", 12f, Ui.AMBER, true)
            hint.setPadding(0, dp(8), 0, 0)
            hintView = hint
            content.addView(hint)
        }

        // ---- notification access ----
        content.addView(Ui.section(this, "NOTIFICATION ACCESS"))
        val status = Ui.text(this, "ACCESS: OFF", 14f, Ui.AMBER, true)
        accessStatus = status
        content.addView(status)
        note(
            content,
            "APP OPEN and MUSIC PLAYING need a notification listener. Android asks you to turn it on once on the phone's own settings page. No Accessibility service is used.",
            Ui.DIM, 6
        )
        val open = Ui.button(this, "OPEN NOTIFICATION ACCESS SETTINGS", true, 52)
        open.setOnClickListener {
            try {
                startActivity(NotifAccess.settingsIntent())
            } catch (e: Exception) {
                note(content, "Open Settings > Notification access and turn on Obsidian Wall.", Ui.AMBER)
            }
        }
        val olp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        olp.setMargins(0, dp(10), 0, 0)
        content.addView(open, olp)
        val live = Ui.text(this, "", 11.5f, Ui.MUTED)
        live.setPadding(0, dp(8), 0, 0)
        accessLive = live
        content.addView(live)

        content.addView(Ui.section(this, "WHERE MOTIONS PLAY"))
        note(
            content,
            "Motions play only while the home screen is visible. They stop when the home screen is hidden or the screen is off, and start again when you come back. No wake lock is used. The preview here always plays them, so you can see the motion now.",
            Ui.DIM, 0
        )
        updateAccessViews()
    }

    /** The small area under the trigger choice: the options for that trigger only. */
    private fun renderTriggerDetail() {
        val box = detailBox ?: return
        val a = current.animation ?: return
        val t = a.trigger
        box.removeAllViews()
        tagTime = null
        when (t.kind) {
            TriggerKind.ALWAYS -> {
                note(box, "Plays the whole time while the home screen is visible.", Ui.MUTED, 0)
            }
            TriggerKind.APP_OPEN -> {
                val pkg = t.pkg
                val line = Ui.text(
                    this,
                    if (pkg.isBlank()) "No app chosen yet." else "App: ${appLabel(pkg)}",
                    13f, if (pkg.isBlank()) Ui.AMBER else Ui.TEXT, true
                )
                box.addView(line)
                val choose = Ui.button(this, "CHOOSE APP", false, 52)
                choose.setOnClickListener {
                    startActivityForResult(Intent(this, PickerActivity::class.java), REQ_APP)
                }
                val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                lp.setMargins(0, dp(8), 0, 0)
                box.addView(choose, lp)
                note(
                    box,
                    "The motion runs while this app has the newest notification. A music app posts its player notification when it plays. An app that posts no notification cannot be seen.",
                    Ui.DIM, 8
                )
            }
            TriggerKind.MUSIC -> {
                note(box, "Runs while any app on the phone is playing music or other sound. Works with Spotify and other players.", Ui.MUTED, 0)
            }
            TriggerKind.BATT_BELOW -> {
                box.addView(
                    Ui.sliderRow(this, "Battery below", Anims.MIN_PERCENT, Anims.MAX_PERCENT, 5, t.percent, "%") { v ->
                        setAnimation(current.animation?.copy(trigger = (current.animation?.trigger ?: t).copy(percent = v)))
                    }
                )
                note(box, "Runs while the battery is lower than this.", Ui.DIM, 2)
            }
            TriggerKind.CHARGING -> {
                note(box, "Runs while the phone is on charge.", Ui.MUTED, 0)
            }
            TriggerKind.TIME_RANGE -> {
                box.addView(
                    Ui.sliderRow(this, "From hour", 0, 23, 1, t.startHour, ":00") { v ->
                        setAnimation(current.animation?.copy(trigger = (current.animation?.trigger ?: t).copy(startHour = v)))
                        updateTimeLine()
                    }
                )
                box.addView(
                    Ui.sliderRow(this, "To hour", 0, 23, 1, t.endHour, ":00") { v ->
                        setAnimation(current.animation?.copy(trigger = (current.animation?.trigger ?: t).copy(endHour = v)))
                        updateTimeLine()
                    }
                )
                val range = Ui.text(this, "", 12.5f, Ui.TEXT, true)
                range.setPadding(0, dp(4), 0, 0)
                tagTime = range
                box.addView(range)
                note(box, "Runs from the first hour up to the second hour. If the second hour is before the first, it runs past midnight.", Ui.DIM, 6)
                updateTimeLine()
            }
            TriggerKind.TAP -> {
                note(
                    box,
                    "Tap the layer on the home screen to start the animation. Tap again to stop. The layer keeps its open app or open URL tap action too. The preview here always plays a TAP animation.",
                    Ui.MUTED, 0
                )
            }
        }
    }

    private fun updateTimeLine() {
        val t = current.animation?.trigger ?: return
        val hh = { h: Int -> (h % 24).toString().padStart(2, '0') + ":00" }
        tagTime?.text = "From ${hh(t.startHour)} to ${hh(t.endHour)}"
    }

    private fun updateAccessViews() {
        val granted = NotifAccess.isGranted(this)
        accessStatus?.let {
            it.text = if (granted) "ACCESS: ON" else "ACCESS: OFF"
            it.setTextColor(if (granted) Ui.OK else Ui.AMBER)
        }
        accessLive?.let {
            val music = if (Watch.connected && Watch.musicPlaying) {
                "playing" + (Watch.musicPkg?.let { p -> " (${appLabel(p)})" } ?: "")
            } else "off"
            val fg = if (Watch.connected) (Watch.foregroundPkg?.let { p -> appLabel(p) } ?: "none") else "waiting for access"
            it.text = "Right now: music $music · newest notification app: $fg"
        }
        updateHint()
    }

    private fun updateHint() {
        val h = hintView ?: return
        val a = current.animation
        val text = if (a == null) null else Anims.hint(a, NotifAccess.isGranted(this), design.ambient)
        h.text = text ?: ""
        h.visibility = if (text == null) View.GONE else View.VISIBLE
    }

    @Deprecated("Plain Activity result handling; no AndroidX in this app.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        if (requestCode == REQ_APP) {
            val pkg = data?.getStringExtra(PickerActivity.EXTRA_PACKAGE) ?: return
            if (com.michaellearns.obsidianwall.core.TapRules.validPackage(pkg) == null) return
            val a = current.animation ?: return
            setAnimation(a.copy(trigger = a.trigger.copy(pkg = pkg)))
            renderTriggerDetail()
            updateHint()
        }
    }
}
