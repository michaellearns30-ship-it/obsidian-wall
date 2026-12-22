package com.michaellearns.obsidianwall

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView

/** A short help page: the words you can type, the animations, the triggers, the access and how the editor works. */
class HelpActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(buildUi())
    }

    private fun dp(v: Int): Int = Ui.dp(this, v)

    private fun para(parent: LinearLayout, value: String, color: Int = Ui.TEXT, size: Float = 14f) {
        val t = Ui.text(this, value, size, color)
        t.setLineSpacing(dp(3).toFloat(), 1f)
        t.setPadding(0, dp(2), 0, dp(6))
        parent.addView(t)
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
        top.addView(Ui.text(this, "HELP", 19f, Ui.CREAM, true), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val done = Ui.button(this, "DONE", true, 50)
        done.setOnClickListener { finish() }
        top.addView(done, LinearLayout.LayoutParams(dp(96), ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(top)

        val scroll = ScrollView(this)
        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(0, dp(8), 0, dp(36))
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        content.addView(Ui.section(this, "WORDS YOU CAN TYPE IN TEXT"))
        para(content, "Put a word between two dollar signs. The wallpaper replaces it with the live value.", Ui.MUTED, 13f)
        for (t in com.michaellearns.obsidianwall.core.Formula.TOKENS) {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            val word = Ui.text(this, "\$${t.name}\$", 14f, Ui.CREAM, true)
            row.addView(word, LinearLayout.LayoutParams(dp(112), ViewGroup.LayoutParams.WRAP_CONTENT))
            val what = Ui.text(this, "${t.what}. Example: ${t.example}", 13f, Ui.TEXT)
            row.addView(what, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            row.setPadding(0, dp(5), 0, dp(5))
            content.addView(row)
        }

        content.addView(Ui.section(this, "EXAMPLES"))
        para(content, "\$time\$  shows 20:34")
        para(content, "BAT \$batt\$  shows BAT 82")
        para(content, "WIFI \$wifi\$  shows WIFI ON or WIFI OFF")
        para(content, "\$day\$ \$date\$  shows Monday MON 22 DEC")
        para(content, "You can mix words and tokens in any order. Caps do not matter inside the token: \$BATT\$ works too.")

        content.addView(Ui.section(this, "IF A WORD IS WRONG"))
        para(content, "A word that is not in the list stays as you typed it. If you see \$foo\$ on the screen, check the spelling.")

        content.addView(Ui.section(this, "HOW TO EDIT"))
        para(content, "1. Tap a layer in the preview to select it.")
        para(content, "2. Drag it to move it.")
        para(content, "3. Drag the red corner square to resize it.")
        para(content, "4. Twist two fingers on the preview to rotate it.")
        para(content, "5. Use EDIT for words, color, size, rotation, opacity and tap action.")
        para(content, "6. Use LAYERS to pick a layer from a list. FWD moves it one step to the front. BACK moves it one step behind. DELETE removes it.")
        para(content, "7. Tap SET WALLPAPER, then confirm on the phone's own screen. The home screen then shows the design. Changes you make later show up on the home screen by themselves.")

        content.addView(Ui.section(this, "TAP ACTIONS"))
        para(content, "A layer can open an app or a web link when you tap it on the home screen. Links must start with http:// or https://. A layer with a TAP LAYER animation can do both: it runs the tap action and starts or stops the animation. The editor preview ignores open actions.")

        content.addView(Ui.section(this, "ANIMATION"))
        para(content, "Select a layer, tap ANIM, and pick one motion. No code and no timeline.", Ui.MUTED, 13f)
        para(content, "Motions: FADE IN/OUT (fade in and back out), SLIDE IN (from a side you pick), PULSE (grows a little and back), SPIN (one slow turn), BOB (floats up and down) and GLOW BREATHE (the drifting glow gets brighter and dimmer; needs GLOW ON in the layer screen). OFF removes the animation.")
        para(content, "Speed: seconds for one cycle, 1 to 20. REPEAT: ONCE (plays once when the trigger starts), LOOP (plays again and again while the trigger is on) or COUNT (plays a set number of times, 1 to 20).")
        para(content, "The preview plays the animation while you set it. TAP LAYER animations always play in the preview, because the preview has no home screen tap.")

        content.addView(Ui.section(this, "TRIGGERS"))
        para(content, "ALWAYS ON: the motion plays the whole time while the home screen is visible.")
        para(content, "APP OPEN: pick an app. The motion runs while that app has the newest notification. A music app posts its player notification when it plays, so this is how a music note moves while Spotify plays.")
        para(content, "MUSIC PLAYING: the motion runs while any app on the phone is playing music or other sound. Works with Spotify and other players.")
        para(content, "BATTERY BELOW: pick a percent. The motion runs while the battery is lower than that.")
        para(content, "CHARGING: the motion runs while the phone is on charge.")
        para(content, "TIME OF DAY: pick two hours. The motion runs between them. If the second hour is before the first, it runs past midnight.")
        para(content, "TAP LAYER: tap the layer on the home screen to start the motion, and tap again to stop it.")

        content.addView(Ui.section(this, "NOTIFICATION ACCESS (FOR APP OPEN AND MUSIC PLAYING)"))
        para(content, "Two triggers need a notification listener: APP OPEN and MUSIC PLAYING. Android lets you turn it on once on the phone's own settings page. Tap the notification access bar on the main screen, then OPEN NOTIFICATION ACCESS SETTINGS, find Obsidian Wall in the list and turn it on. Come back to the app; the bar then says NOTIFICATION ACCESS: ON.")
        para(content, "What it can see: a notification listener can read the notifications your phone shows: which app posted one, and its title, text and buttons. Obsidian Wall uses only two facts: which app posted the newest notification, and whether a music or media app is playing. It does not read the text of your messages, does not store notifications, and cannot see other apps' screens or your taps.")
        para(content, "Why it is needed: without root, this is the only free way Android lets an app know that another app is in use or that music is playing. It is not an Accessibility service and it uses no Accessibility. It costs nothing and needs no internet.")
        para(content, "If access is OFF, APP OPEN and MUSIC PLAYING animations do nothing and the animation screen shows a hint that the trigger is waiting for access. All other triggers still work.")
        para(content, "How to turn it off: open Settings > Notification access again and turn Obsidian Wall off. You can also remove the app. The app has no internet permission, so nothing can leave the phone.")

        content.addView(Ui.section(this, "BATTERY"))
        para(content, "Motions run only while the home screen is visible. All motion stops when the home screen is hidden or the screen is off, and starts again from the beginning when you come back. The wallpaper draws about 15 frames a second, uses no wake lock, and needs no busy loop.")

        content.addView(Ui.section(this, "PROGRESS BAR"))
        para(content, "The bar fills from 0 to 100. Set its value to \$batt\$ to show the battery, or to a number like 50.")

        content.addView(Ui.section(this, "PRESETS AND FILES"))
        para(content, "PRESETS can load a built-in design, save the current design under a name, and delete your saved presets. EXPORT CURRENT saves a preset file. IMPORT FILE adds a preset file as a new preset. Built-in presets cannot be deleted. Animations are saved in presets and in preset files, and old preset files load unchanged.")

        content.addView(Ui.section(this, "NOT IN THIS VERSION"))
        para(content, "Math formulas, globals, scripts, timelines with several motions in a row, motion on screen tilt, swipe parallax and more than one animation per layer are left out for later.")
        return root
    }
}
