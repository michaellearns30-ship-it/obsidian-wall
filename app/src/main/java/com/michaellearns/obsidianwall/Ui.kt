package com.michaellearns.obsidianwall

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView

/** Shared colors and small view builders for the dark, one-hand-friendly editor. */
object Ui {
    val BLACK = Color.parseColor("#000000")
    val BG = Color.parseColor("#050507")
    val SLATE = Color.parseColor("#141418")
    val SLATE_LIGHT = Color.parseColor("#1F1F25")
    val STROKE = Color.parseColor("#3A3A44")
    val CRIMSON = Color.parseColor("#9E2A2B")
    val CRIMSON_BRIGHT = Color.parseColor("#C13B3C")
    val CREAM = Color.parseColor("#FFF6E6")
    val TEXT = Color.parseColor("#E8E1D4")
    val MUTED = Color.parseColor("#9A9488")
    val DIM = Color.parseColor("#6E6A62")
    val AMBER = Color.parseColor("#D4A24C")
    val ERROR = Color.parseColor("#E07A7A")
    val OK = Color.parseColor("#B9D4AE")

    fun dp(context: Context, value: Int): Int =
        (value * context.resources.displayMetrics.density).toInt()

    fun rounded(context: Context, fill: Int, stroke: Int = 0, radiusDp: Int = 10, strokeDp: Int = 1): GradientDrawable {
        val d = GradientDrawable()
        d.shape = GradientDrawable.RECTANGLE
        d.cornerRadius = dp(context, radiusDp).toFloat()
        d.setColor(fill)
        if (stroke != 0) d.setStroke(dp(context, strokeDp), stroke)
        return d
    }

    fun text(context: Context, value: String, sizeSp: Float, color: Int, bold: Boolean = false): TextView {
        val t = TextView(context)
        t.text = value
        t.setTextSize(sizeSp)
        t.setTextColor(color)
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD)
        return t
    }

    /** A flat button with a big touch target. Primary buttons are crimson. */
    fun button(context: Context, label: String, primary: Boolean = false, heightDp: Int = 50): TextView {
        val b = text(context, label, 12.5f, if (primary) CREAM else TEXT, true)
        b.gravity = Gravity.CENTER
        b.isClickable = true
        b.isFocusable = true
        b.minHeight = dp(context, heightDp)
        b.setPadding(dp(context, 4), dp(context, 6), dp(context, 4), dp(context, 6))
        b.background = if (primary) rounded(context, CRIMSON, 0, 10) else rounded(context, SLATE, STROKE, 10)
        return b
    }

    fun styleButton(b: TextView, primary: Boolean, enabled: Boolean = true) {
        b.background = if (primary) rounded(b.context, CRIMSON, 0, 10) else rounded(b.context, SLATE, STROKE, 10)
        b.setTextColor(if (primary) CREAM else TEXT)
        b.alpha = if (enabled) 1f else 0.35f
        b.isEnabled = enabled
    }

    fun input(context: Context, hint: String, value: String, inputType: Int = InputType.TYPE_CLASS_TEXT): EditText {
        val e = EditText(context)
        e.hint = hint
        e.setText(value)
        e.setTextSize(16f)
        e.setTextColor(TEXT)
        e.setHintTextColor(DIM)
        e.inputType = inputType
        e.isSingleLine = true
        e.setPadding(dp(context, 14), dp(context, 12), dp(context, 14), dp(context, 12))
        e.minHeight = dp(context, 52)
        e.background = rounded(context, SLATE, STROKE, 10)
        return e
    }

    fun section(context: Context, label: String): TextView {
        val t = text(context, label, 11.5f, MUTED, true)
        t.setPadding(0, dp(context, 16), 0, dp(context, 6))
        return t
    }

    fun rowParams(weight: Float = 1f, marginDp: Int = 3): LinearLayout.LayoutParams {
        val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight)
        lp.setMargins(marginDp, 0, marginDp, 0)
        return lp
    }

    fun wrapRow(context: Context): LinearLayout {
        val r = LinearLayout(context)
        r.orientation = LinearLayout.HORIZONTAL
        return r
    }

    fun sliderRow(
        context: Context, label: String, min: Int, max: Int, step: Int, value: Int, unit: String,
        onChange: (Int) -> Unit
    ): View {
        val col = LinearLayout(context)
        col.orientation = LinearLayout.VERTICAL
        val head = LinearLayout(context)
        head.orientation = LinearLayout.HORIZONTAL
        val name = text(context, label, 12f, MUTED, true)
        val valueText = text(context, "$value$unit", 13f, CREAM, true)
        head.addView(name, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        head.addView(valueText)
        col.addView(head)
        val bar = SeekBar(context)
        val steps = ((max - min) / step).coerceAtLeast(1)
        bar.max = steps
        bar.progress = ((value - min) / step).coerceIn(0, steps)
        bar.progressTintList = ColorStateList.valueOf(CRIMSON)
        bar.thumbTintList = ColorStateList.valueOf(CRIMSON_BRIGHT)
        bar.minHeight = dp(context, 46)
        bar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, p: Int, fromUser: Boolean) {
                val v = min + p * step
                valueText.text = "$v$unit"
                if (fromUser) onChange(v)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
        col.addView(bar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        return col
    }

    /** A row of toggle buttons. The picked button is crimson. */
    class Segmented(
        context: Context, labels: List<String>, initial: Int, heightDp: Int = 48,
        private val onPick: (Int) -> Unit
    ) : LinearLayout(context) {
        private val buttons = ArrayList<TextView>()
        var selected: Int = initial.coerceIn(0, (labels.size - 1).coerceAtLeast(0))
            private set

        init {
            orientation = HORIZONTAL
            for ((i, label) in labels.withIndex()) {
                val b = button(context, label, false, heightDp)
                b.setTextSize(11.5f)
                b.setOnClickListener {
                    select(i)
                    onPick(i)
                }
                val lp = LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                lp.setMargins(dp(context, 2), 0, dp(context, 2), 0)
                addView(b, lp)
                buttons.add(b)
            }
            paint()
        }

        fun select(i: Int) {
            selected = i
            paint()
        }

        private fun paint() {
            for ((i, b) in buttons.withIndex()) {
                val on = i == selected
                b.background = rounded(context, if (on) CRIMSON else SLATE, if (on) 0 else STROKE, 10)
                b.setTextColor(if (on) CREAM else TEXT)
            }
        }
    }

    /** A grid of choose-one buttons, in rows of [columns]. The picked button is crimson. */
    class Choices(
        context: Context, labels: List<String>, initial: Int, columns: Int = 3, heightDp: Int = 48,
        private val textSizeSp: Float = 11f,
        private val onPick: (Int) -> Unit
    ) : LinearLayout(context) {
        private val buttons = ArrayList<TextView>()
        var selected: Int = initial.coerceIn(0, (labels.size - 1).coerceAtLeast(0))
            private set

        init {
            orientation = VERTICAL
            val rows = (labels.size + columns - 1) / columns
            for (r in 0 until rows) {
                val row = LinearLayout(context)
                row.orientation = HORIZONTAL
                for (c in 0 until columns) {
                    val i = r * columns + c
                    val lp = LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    lp.setMargins(dp(context, 3), dp(context, 3), dp(context, 3), dp(context, 3))
                    if (i >= labels.size) {
                        row.addView(View(context), lp)
                        continue
                    }
                    val b = button(context, labels[i], false, heightDp)
                    b.setTextSize(textSizeSp)
                    b.setOnClickListener {
                        select(i)
                        onPick(i)
                    }
                    row.addView(b, lp)
                    buttons.add(b)
                }
                addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            }
            paint()
        }

        fun select(i: Int) {
            selected = i
            paint()
        }

        private fun paint() {
            for ((i, b) in buttons.withIndex()) {
                val on = i == selected
                b.background = rounded(context, if (on) CRIMSON else SLATE, if (on) 0 else STROKE, 10)
                b.setTextColor(if (on) CREAM else TEXT)
            }
        }
    }

    /** Swatch rows. [selected] is an ARGB Long from the model. */
    fun swatches(context: Context, colors: List<Long>, selected: Long, onPick: (Long) -> Unit): View {
        val wrap = LinearLayout(context)
        wrap.orientation = LinearLayout.VERTICAL
        val views = ArrayList<Pair<Long, View>>()
        fun paint() {
            for ((c, v) in views) {
                val on = c == selected
                v.background = rounded(context, c.toInt(), if (on) CRIMSON_BRIGHT else STROKE, 9, if (on) 3 else 1)
            }
        }
        var row: LinearLayout? = null
        for ((i, c) in colors.withIndex()) {
            if (i % 6 == 0) {
                row = LinearLayout(context)
                row.orientation = LinearLayout.HORIZONTAL
                wrap.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            }
            val v = View(context)
            v.isClickable = true
            val lp = LinearLayout.LayoutParams(0, dp(context, 46), 1f)
            lp.setMargins(dp(context, 3), dp(context, 3), dp(context, 3), dp(context, 3))
            v.setOnClickListener {
                onPick(c)
                paint()
            }
            row?.addView(v, lp)
            views.add(c to v)
        }
        paint()
        return wrap
    }

    fun divider(context: Context): View {
        val v = View(context)
        v.setBackgroundColor(STROKE)
        v.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(context, 1))
        return v
    }
}
