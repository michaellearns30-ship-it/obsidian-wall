package com.michaellearns.obsidianwall

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Plain help for the editor. No links, no internet: the app has no internet permission. */
class HelpActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(Ui.BG)
        root.setPadding(dp(16), dp(8), dp(16), dp(8))

        val top = LinearLayout(this)
        top.orientation = LinearLayout.HORIZONTAL
        top.gravity = Gravity.CENTER_VERTICAL
        top.addView(Ui.text(this, "HELP", 22f, Ui.CREAM, true), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val close = Ui.button(this, "CLOSE", true, 46)
        close.setOnClickListener { finish() }
        top.addView(close, LinearLayout.LayoutParams(dp(96), ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(top)

        val scroll = ScrollView(this)
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(0, dp(10), 0, dp(36))
        scroll.addView(box)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)

        section(box, "FIRST STEPS")
        body(box, "1. ADD TEXT, ADD ICON, ADD SHAPE, ADD IMAGE or ADD BAR at the bottom of the editor.")
        body(box, "2. Tap a layer to select it. Drag it to move it.")
        body(box, "3. Drag the red corner handle to resize. Twist two fingers to rotate.")
        body(box, "4. Tap EDIT to change words, colors, size and tap action.")
        body(box, "5. Tap SET WALLPAPER and pick Obsidian Wall. Then go home.")
        body(box, "The preview uses the same drawing code as the live wallpaper, so what you see is what you get.")

        section(box, "LAYERS")
        body(box, "Layers are drawn in order. The top of the LAYERS list is in front.")
        body(box, "FWD moves the selected layer one step in front. BACK moves it one step behind.")
        body(box, "The layer list stops at $40 layers.")

        section(box, "TEXT IS A FORMULA")
        body(box, "Type words and $batt$ inside the text. The wallpaper fills in the value.")
        body(box, "time, time12  -  clock. Example: $time$")
        body(box, "date, day  -  date and weekday. Example: $date$")
        body(box, "batt  -  battery percent, 0 to 100. Example: $batt$")
        body(box, "charging  -  true or false. Example: if(charging, CHARGING, ON BATTERY)")
        body(box, "wifi  -  true or false.")

        section(box, "FORMULAS")
        body(box, "Formula words are the same as KLWP: df, tf, mu, tc, mi and if. They sit inside $ marks.")
        body(box, "math: + - * / % ^ and brackets. Example: 2+3*4 = 14")
        body(box, "compare: = != < > <= >=. Logic: & (and), | (or), ! (not).")
        body(box, "if(cond, a, b): picks a when cond is true, else b.")
        body(box, "mu(ceil, floor, sqrt, round, min, max, abs, cos, sin, tan, acos, asin, atan, log, ln, pow, rnd, h2d, d2h, value)")
        body(box, "df(format, seconds): date. Example: df(hh:mm, 0) or df(EEE dd MMM). df() = now.")
        body(box, "tf(seconds, format): time part. h, m, s, HH, mm, ss. Example: tf(90, mm:ss) = 01:30")
        body(box, "tc(up, text), tc(low, text), tc(cap, text), tc(len, text), tc(sub, start, n, text), tc(rep, n, text), tc(ell, n, text), tc(rev, text)")
        body(box, "mi(title), mi(artist), mi(album), mi(state), mi(pos), mi(len), mi(percent), mi(package)")
        body(box, "music words: title, artist, album, state, pos, len. Example: $title$.")
        body(box, "A formula that cannot be read stays as you typed it. It never stops the wallpaper.")
        body(box, "Example: BAT $batt$% - if(batt < 20, LOW, OK)")

        section(box, "SHAPES, ICONS AND RINGS")
        body(box, "SHAPE: RECT, ROUNDED, CIRCLE, TRIANGLE and LINE. LINE is a short thick line with round ends; make it wide for a long line.")
        body(box, "ICON: pick one of 32 built-in symbols. Change its size and color. Font icon packs are not in this version.")
        body(box, "PROGRESS BAR AND RING: BAR fills from the left. RING fills a circle from the top. Set STYLE in the bar screen. Make width and height the same for a full circle.")
        body(box, "The value is a number 0 to 100, a word like $batt$, or a formula.")

        section(box, "ANIMATIONS")
        body(box, "Tap ANIM to give a layer a motion. Choose the motion, the speed, the repeat rule and the trigger.")
        body(box, "Motions: FADE, SLIDE, PULSE, ROTATE, NOD, SHAKE, DRIFT, BLINK, GLOW BREATHE.")
        body(box, "Repeat: ONCE, LOOP, or COUNT (1 to 20 times per trigger).")
        body(box, "A layer with no animation looks the same as in v0.1.0.")

        section(box, "TRIGGERS")
        body(box, "ALWAYS  -  plays while the home screen is visible.")
        body(box, "APP OPEN  -  plays while the chosen app has the newest notification. Choose the app in the animation screen.")
        body(box, "MUSIC  -  plays while any app on the phone is playing music. Works with Spotify and other players.")
        body(box, "BATTERY BELOW  -  plays while the battery is lower than the set percent.")
        body(box, "CHARGING  -  plays while the phone is on charge.")
        body(box, "TIME RANGE  -  plays between two whole hours. It can cross midnight.")
        body(box, "TAP  -  tap the layer on the home screen to start it, tap again to stop it.")
        body(box, "Motions play only while the home screen is visible. They stop when the screen is off.")

        section(box, "TAP ACTIONS")
        body(box, "Tap a layer on the home screen to open an app, open a link, or control music.")
        body(box, "OPEN APP  -  choose any app on the phone. It opens when the layer is tapped.")
        body(box, "OPEN URL  -  type a link that starts with http:// or https://.")
        body(box, "MUSIC  -  play/pause, next, previous or stop the music player. Needs notification access.")
        body(box, "The preview ignores taps. Tap the real home screen to try the action.")

        section(box, "NOTIFICATION ACCESS")
        body(box, "APP OPEN and MUSIC PLAYING need a notification listener. Android asks you to turn it on once on the phone's own settings page.")
        body(box, "Turn on Obsidian Wall in Settings > Notification access. The editor shows the status line and a button for this page.")
        body(box, "No Accessibility service is used.")

        section(box, "PRESETS")
        body(box, "PRESETS lists your designs and two built-in ones (Dark Default and Minimal Clock). Tap a name to open it. Use SAVE NEW to keep the current design under a new name. Built-in presets cannot be deleted.")

        section(box, "NOT IN THIS VERSION")
        body(box, "No internet features: weather and air quality, web requests, remote flows, or downloads. The app has no internet permission.")
        body(box, "No notification text or message reading.")
        body(box, "No root, shell commands, file system access, location, fitness data, or watch data.")
        body(box, "No globals, groups, masks, shaders, SVG paths, scroll or gyro animation, or preset import from storage.")
        body(box, "No read of notification text. No Accessibility service.")
        body(box, "The parity list with the reason for each line is in the project file PARITY.md.")
    }

    private fun dp(v: Int): Int = Ui.dp(this, v)

    private fun section(parent: LinearLayout, title: String) {
        val t = Ui.text(this, title, 13f, Ui.CRIMSON_BRIGHT, true)
        t.setPadding(0, dp(18), 0, dp(4))
        parent.addView(t)
    }

    private fun body(parent: LinearLayout, value: String) {
        val t = Ui.text(this, value, 14f, Ui.TEXT)
        t.setLineSpacing(dp(3).toFloat(), 1f)
        t.setPadding(0, dp(3), 0, dp(3))
        parent.addView(t)
    }
}
