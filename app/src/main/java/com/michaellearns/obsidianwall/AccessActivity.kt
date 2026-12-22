package com.michaellearns.obsidianwall

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.michaellearns.obsidianwall.wall.NotifAccess
import com.michaellearns.obsidianwall.wall.Watch

/**
 * The one-time setup screen for notification access. One big button opens the phone's
 * own settings page. A status line says ON or OFF. Plain words on what the listener
 * can see, why it is needed, and how to turn it off.
 */
class AccessActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var live: TextView
    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            refresh()
            handler.postDelayed(this, TICK_MS)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(buildUi())
    }

    override fun onResume() {
        super.onResume()
        handler.removeCallbacks(tick)
        handler.post(tick)
    }

    override fun onPause() {
        handler.removeCallbacks(tick)
        super.onPause()
    }

    private fun dp(v: Int): Int = Ui.dp(this, v)

    private fun para(parent: LinearLayout, value: String, color: Int = Ui.TEXT, size: Float = 13.5f, bold: Boolean = false) {
        val t = Ui.text(this, value, size, color, bold)
        t.setLineSpacing(dp(3).toFloat(), 1f)
        t.setPadding(0, dp(2), 0, dp(8))
        parent.addView(t)
    }

    private fun refresh() {
        val on = NotifAccess.isGranted(this)
        status.text = if (on) "NOTIFICATION ACCESS: ON" else "NOTIFICATION ACCESS: OFF"
        status.setTextColor(if (on) Ui.OK else Ui.AMBER)
        live.text = if (on && Watch.connected) {
            val music = if (Watch.musicPlaying) "playing" else "off"
            val fg = Watch.foregroundPkg ?: "none"
            "Listener is connected. Right now: music $music · newest notification app: $fg"
        } else if (on) {
            "Turned on. The phone connects the listener in a moment."
        } else {
            "Turned off. APP OPEN and MUSIC PLAYING triggers wait for access; all other triggers work."
        }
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
        top.addView(Ui.text(this, "NOTIFICATION ACCESS", 19f, Ui.CREAM, true), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val done = Ui.button(this, "DONE", true, 50)
        done.setOnClickListener { finish() }
        top.addView(done, LinearLayout.LayoutParams(dp(96), ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(top)

        val scroll = ScrollView(this)
        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(0, dp(10), 0, dp(36))
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        status = Ui.text(this, "NOTIFICATION ACCESS: OFF", 17f, Ui.AMBER, true)
        status.setPadding(0, dp(6), 0, dp(10))
        content.addView(status)

        val open = Ui.button(this, "OPEN NOTIFICATION ACCESS SETTINGS", true, 56)
        open.setOnClickListener {
            try {
                startActivity(NotifAccess.settingsIntent())
            } catch (e: Exception) {
                live.text = "Open Settings > Notification access and turn on Obsidian Wall."
            }
        }
        content.addView(open)
        live = Ui.text(this, "", 12f, Ui.MUTED)
        live.setPadding(0, dp(10), 0, 0)
        content.addView(live)

        content.addView(Ui.section(this, "HOW TO TURN IT ON"))
        para(content, "1. Tap OPEN NOTIFICATION ACCESS SETTINGS above.")
        para(content, "2. Find Obsidian Wall in the list and turn it on. Android may ask you to allow it.")
        para(content, "3. Come back to this app. The status above changes to ON.")
        para(content, "This is a one-time step. Android does not let an app turn this on by itself.", Ui.MUTED)

        content.addView(Ui.section(this, "WHAT IT CAN SEE"))
        para(
            content,
            "A notification listener can read the notifications your phone shows: which app posted one, and its title, text and buttons. Obsidian Wall uses only two facts from it: " +
                "(1) which app posted the newest notification, and (2) if a music or media app is playing. That is how the APP OPEN and MUSIC PLAYING triggers work."
        )
        para(
            content,
            "It does not read the text of your messages, it does not store notifications, and it cannot see other apps' screens or your taps. The app has no internet permission, so nothing can leave the phone.",
            Ui.MUTED
        )

        content.addView(Ui.section(this, "WHY IT IS NEEDED"))
        para(
            content,
            "Without root, this is the only free way Android lets an app know that another app is in use or that music is playing. Android has no other door for this. It is not an Accessibility service and it does not use Accessibility. It needs no payment and no service.",
            Ui.MUTED
        )

        content.addView(Ui.section(this, "HOW TO TURN IT OFF"))
        para(
            content,
            "Open Settings > Notification access again and turn Obsidian Wall off. Or open Settings > Apps > Obsidian Wall and remove or force stop it. When it is off, the APP OPEN and MUSIC PLAYING triggers do nothing and wait; always, battery, charging, time of day and tap triggers still work.",
            Ui.MUTED
        )

        content.addView(Ui.section(this, "PERMISSIONS IN v0.2.0"))
        para(
            content,
            "Permissions asked at install: none. The app has no uses-permission entries: no internet, no storage, no location, no contacts, no wake lock. Notification access is the one thing you turn on yourself, in Settings, and you can turn it off at any time.",
            Ui.MUTED
        )
        return root
    }

    companion object {
        const val TICK_MS = 1000L
    }
}
