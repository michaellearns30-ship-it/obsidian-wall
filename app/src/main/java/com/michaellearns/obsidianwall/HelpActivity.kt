package com.michaellearns.obsidianwall

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView

/** A short help page: the words you can type, and how the editor works. */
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
        para(content, "A layer can open an app or a web link when you tap it on the home screen. Links must start with http:// or https://. The editor preview ignores taps.")

        content.addView(Ui.section(this, "PROGRESS BAR"))
        para(content, "The bar fills from 0 to 100. Set its value to \$batt\$ to show the battery, or to a number like 50.")

        content.addView(Ui.section(this, "PRESETS AND FILES"))
        para(content, "PRESETS can load a built-in design, save the current design under a name, and delete your saved presets. EXPORT CURRENT saves a preset file. IMPORT FILE adds a preset file as a new preset. Built-in presets cannot be deleted.")

        content.addView(Ui.section(this, "NOT IN THIS VERSION"))
        para(content, "Math formulas, globals, scripts, an animation editor and rotating on screen tilt are left out for later. The only motion is the slow drifting glow.")
        return root
    }
}
