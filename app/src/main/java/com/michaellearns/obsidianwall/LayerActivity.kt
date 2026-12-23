package com.michaellearns.obsidianwall

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.michaellearns.obsidianwall.core.Design
import com.michaellearns.obsidianwall.core.ICON_GLYPHS
import com.michaellearns.obsidianwall.core.Layer
import com.michaellearns.obsidianwall.core.LayerType
import com.michaellearns.obsidianwall.core.SWATCHES
import com.michaellearns.obsidianwall.core.ShapeKind
import com.michaellearns.obsidianwall.core.TapAction
import com.michaellearns.obsidianwall.core.TapKind
import com.michaellearns.obsidianwall.core.TapRules
import com.michaellearns.obsidianwall.core.Wall

/** Edits one layer: words, colors, size, rotation, opacity and tap action. Saves as you go. */
class LayerActivity : Activity() {
    companion object {
        const val EXTRA_ID = "layer_id"
        private const val REQ_IMAGE = 41
        private const val REQ_APP = 42
    }

    private lateinit var store: DesignStore
    private lateinit var preview: EditorView
    private var design: Design = Design()
    private var current: Layer = Layer(id = "", type = LayerType.TEXT)
    private var urlWarn: TextView? = null
    private var imageStatus: TextView? = null
    private var actionBox: LinearLayout? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = DesignStore(this)
        design = store.current()
        val id = intent.getStringExtra(EXTRA_ID) ?: ""
        val found = Wall.find(design, id)
        if (found == null) {
            finish()
            return
        }
        current = found
        setContentView(buildUi())
        preview.interactive = false
        preview.setScreenAspect(screenAspect())
        preview.setDesign(design, null)
    }

    private fun dp(v: Int): Int = Ui.dp(this, v)

    private fun screenAspect(): Float {
        val dm = resources.displayMetrics
        if (dm.widthPixels <= 0) return 2.2f
        return dm.heightPixels.toFloat() / dm.widthPixels.toFloat()
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }

    private fun titleFor(l: Layer): String = when (l.type) {
        LayerType.TEXT -> "EDIT TEXT"
        LayerType.SHAPE -> "EDIT SHAPE"
        LayerType.IMAGE -> "EDIT IMAGE"
        LayerType.PROGRESS -> if (l.shape == ShapeKind.CIRCLE) "EDIT RING" else "EDIT BAR"
        LayerType.ICON -> "EDIT ICON"
    }

    /** Applies an edit to the selected layer and saves at once, so the preview and wallpaper follow. */
    private fun change(next: Layer) {
        val clean = Wall.cleanLayer(next)
        current = clean
        design = Wall.replace(design, clean)
        store.setCurrent(design)
        preview.setDesign(design, null)
    }

    private fun changeDesign(next: Design) {
        design = Wall.cleanDesign(next)
        store.setCurrent(design)
        preview.setDesign(design, null)
    }

    private fun onText(e: EditText, onChange: (String) -> Unit) {
        e.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                onChange(s?.toString() ?: "")
            }
        })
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

        // Top bar
        val top = LinearLayout(this)
        top.orientation = LinearLayout.HORIZONTAL
        top.gravity = Gravity.CENTER_VERTICAL
        top.addView(
            Ui.text(this, titleFor(current), 18f, Ui.CREAM, true),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        val done = Ui.button(this, "DONE", true, 50)
        done.setOnClickListener { finish() }
        top.addView(done, LinearLayout.LayoutParams(dp(104), ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(top)

        // Live preview thumbnail
        preview = EditorView(this)
        val previewH = (resources.displayMetrics.heightPixels * 0.26f).toInt().coerceAtLeast(dp(130))
        val previewLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, previewH)
        previewLp.setMargins(0, dp(6), 0, dp(6))
        root.addView(preview, previewLp)

        // Scrollable controls
        val scroll = ScrollView(this)
        scroll.isFillViewport = true
        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(0, 0, 0, dp(32))
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        when (current.type) {
            LayerType.TEXT -> buildTextControls(content)
            LayerType.SHAPE -> buildShapeControls(content)
            LayerType.IMAGE -> buildImageControls(content)
            LayerType.PROGRESS -> buildProgressControls(content)
            LayerType.ICON -> buildIconControls(content)
        }
        buildCommonControls(content)
        return root
    }

    private fun addSection(parent: LinearLayout, label: String) {
        parent.addView(Ui.section(this, label))
    }

    private fun buildTextControls(parent: LinearLayout) {
        addSection(parent, "TEXT OR WORDS")
        val e = Ui.input(this, "\$time\$ or BAT \$batt\$", current.text)
        onText(e) { s -> change(current.copy(text = s)) }
        parent.addView(e)

        addSection(parent, "FONT SIZE")
        parent.addView(
            Ui.sliderRow(this, "Font size", 10, 160, 2, current.fontSize.toInt().coerceIn(10, 160), " sp") { v ->
                change(current.copy(fontSize = v.toFloat()))
            }
        )

        addSection(parent, "WEIGHT")
        parent.addView(
            Ui.Segmented(this, listOf("NORMAL", "BOLD"), if (current.bold) 1 else 0) { i ->
                change(current.copy(bold = i == 1))
            }
        )

        addSection(parent, "COLOR")
        parent.addView(Ui.swatches(this, SWATCHES, current.color) { c -> change(current.copy(color = c)) })
    }

    private fun buildIconControls(parent: LinearLayout) {
        addSection(parent, "SYMBOL")
        val idx = ICON_GLYPHS.indexOf(current.text).let { if (it < 0) 0 else it }
        parent.addView(
            Ui.Choices(this, ICON_GLYPHS, idx, columns = 8, heightDp = 46, textSizeSp = 20f) { i ->
                change(current.copy(text = ICON_GLYPHS[i]))
            }
        )
        val note = Ui.text(this, "Built-in symbols. Font icon packs are not in this version.", 11f, Ui.DIM)
        note.setPadding(0, dp(6), 0, 0)
        parent.addView(note)

        addSection(parent, "SIZE")
        parent.addView(
            Ui.sliderRow(this, "Icon size", 16, 140, 2, current.fontSize.toInt().coerceIn(16, 140), " sp") { v ->
                change(current.copy(fontSize = v.toFloat()))
            }
        )

        addSection(parent, "COLOR")
        parent.addView(Ui.swatches(this, SWATCHES, current.color) { c -> change(current.copy(color = c)) })
    }

    private fun buildShapeControls(parent: LinearLayout) {
        addSection(parent, "SHAPE")
        parent.addView(
            Ui.Choices(
                this, listOf("RECT", "ROUNDED", "CIRCLE", "TRIANGLE", "LINE"),
                current.shape.ordinal, columns = 3, heightDp = 46
            ) { i ->
                change(current.copy(shape = ShapeKind.values()[i]))
            }
        )

        addSection(parent, "COLOR")
        parent.addView(Ui.swatches(this, SWATCHES, current.color) { c -> change(current.copy(color = c)) })
    }

    private fun buildImageControls(parent: LinearLayout) {
        addSection(parent, "PICTURE")
        val pick = Ui.button(this, "PICK IMAGE FROM GALLERY", true, 54)
        pick.setOnClickListener { pickImage() }
        parent.addView(pick)
        val st = Ui.text(
            this,
            if (current.imageUri.isBlank()) "No image picked yet." else "Image picked. Tap to change.",
            12f, if (current.imageUri.isBlank()) Ui.AMBER else Ui.OK
        )
        st.setPadding(0, dp(8), 0, 0)
        imageStatus = st
        parent.addView(st)
        val note = Ui.text(
            this,
            "The phone's own file picker is used. No storage permission is needed.",
            11f, Ui.DIM
        )
        note.setPadding(0, dp(6), 0, 0)
        parent.addView(note)
    }

    private fun buildProgressControls(parent: LinearLayout) {
        addSection(parent, "VALUE")
        val e = Ui.input(this, "\$batt\$", current.value)
        onText(e) { s -> change(current.copy(value = s)) }
        parent.addView(e)
        val note = Ui.text(this, "Type a word like \$batt\$ or a number like 50. The bar fills 0 to 100.", 11f, Ui.DIM)
        note.setPadding(0, dp(6), 0, 0)
        parent.addView(note)

        addSection(parent, "STYLE")
        parent.addView(
            Ui.Segmented(this, listOf("BAR", "RING"), if (current.shape == ShapeKind.CIRCLE) 1 else 0, 46) { i ->
                change(current.copy(shape = if (i == 1) ShapeKind.CIRCLE else ShapeKind.RECT))
            }
        )
        val styleNote = Ui.text(this, "BAR fills from the left. RING fills a circle from the top; make width and height the same for a full circle.", 11f, Ui.DIM)
        styleNote.setPadding(0, dp(6), 0, 0)
        parent.addView(styleNote)

        addSection(parent, "FILL COLOR")
        parent.addView(Ui.swatches(this, SWATCHES, current.color) { c -> change(current.copy(color = c)) })

        addSection(parent, "TRACK COLOR")
        parent.addView(Ui.swatches(this, SWATCHES, current.trackColor) { c -> change(current.copy(trackColor = c)) })
    }

    private fun buildCommonControls(parent: LinearLayout) {
        addSection(parent, "SIZE")
        parent.addView(
            Ui.sliderRow(this, "Width", 10, 800, 5, current.w.toInt().coerceIn(10, 800), " dp") { v ->
                change(current.copy(w = v.toFloat()))
            }
        )
        parent.addView(
            Ui.sliderRow(this, "Height", 4, 800, 2, current.h.toInt().coerceIn(4, 800), " dp") { v ->
                change(current.copy(h = v.toFloat()))
            }
        )

        addSection(parent, "ROTATION")
        parent.addView(
            Ui.sliderRow(this, "Rotation", -180, 180, 1, current.rotation.toInt().coerceIn(-180, 180), "\u00B0") { v ->
                change(current.copy(rotation = v.toFloat()))
            }
        )

        addSection(parent, "OPACITY")
        parent.addView(
            Ui.sliderRow(this, "Opacity", 10, 100, 1, Math.round(current.opacity * 100f).coerceIn(10, 100), "%") { v ->
                change(current.copy(opacity = v / 100f))
            }
        )

        addSection(parent, "TAP ACTION")
        parent.addView(
            Ui.Segmented(this, listOf("NONE", "OPEN APP", "OPEN URL", "MUSIC"), current.action.kind.ordinal) { i ->
                val kind = TapKind.values()[i]
                if (kind != current.action.kind) {
                    val nextValue = when (kind) {
                        TapKind.NONE -> ""
                        TapKind.APP, TapKind.URL -> ""
                        TapKind.MUSIC -> "TOGGLE"
                    }
                    change(current.copy(action = TapAction(kind, nextValue)))
                }
                renderActionDetail()
            }
        )
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(0, dp(8), 0, 0)
        actionBox = box
        parent.addView(box)
        renderActionDetail()

        val tapNote = Ui.text(this, "A tap action runs when you tap the layer on the home screen. The preview here ignores taps. MUSIC needs notification access.", 11f, Ui.DIM)
        tapNote.setPadding(0, dp(6), 0, 0)
        parent.addView(tapNote)

        addSection(parent, "GLOW")
        parent.addView(
            Ui.Segmented(this, listOf("GLOW ON", "GLOW OFF"), if (design.ambient) 0 else 1) { i ->
                changeDesign(design.copy(ambient = i == 0))
            }
        )
        val glowNote = Ui.text(this, "The slow drifting glow behind all layers. It moves at about 15 frames a second.", 11f, Ui.DIM)
        glowNote.setPadding(0, dp(6), 0, 0)
        parent.addView(glowNote)
    }

    private fun appLabel(pkg: String): String = try {
        val info = packageManager.getApplicationInfo(pkg, 0)
        packageManager.getApplicationLabel(info).toString()
    } catch (e: Exception) {
        pkg
    }

    private fun renderActionDetail() {
        val box = actionBox ?: return
        box.removeAllViews()
        urlWarn = null
        when (current.action.kind) {
            TapKind.NONE -> {
                box.addView(Ui.text(this, "This layer does nothing when tapped.", 12f, Ui.DIM))
            }
            TapKind.APP -> {
                val pkg = current.action.value
                box.addView(
                    Ui.text(
                        this,
                        if (pkg.isBlank()) "No app chosen yet." else "Opens: ${appLabel(pkg)}",
                        13f, if (pkg.isBlank()) Ui.AMBER else Ui.TEXT, true
                    )
                )
                val b = Ui.button(this, "CHOOSE APP", false, 52)
                b.setOnClickListener {
                    startActivityForResult(Intent(this, PickerActivity::class.java), REQ_APP)
                }
                val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                lp.setMargins(0, dp(8), 0, 0)
                box.addView(b, lp)
            }
            TapKind.URL -> {
                val e = Ui.input(this, "https://example.com", current.action.value, InputType.TYPE_TEXT_VARIATION_URI or InputType.TYPE_CLASS_TEXT)
                onText(e) { s ->
                    change(current.copy(action = TapAction(TapKind.URL, s.trim())))
                    showUrlWarn(s)
                }
                box.addView(e)
                val warn = Ui.text(this, "", 12f, Ui.AMBER)
                warn.setPadding(0, dp(6), 0, 0)
                urlWarn = warn
                box.addView(warn)
                showUrlWarn(current.action.value)
            }
            TapKind.MUSIC -> {
                val cmds = listOf("PLAY/PAUSE", "NEXT", "PREVIOUS", "STOP")
                val vals = listOf("TOGGLE", "NEXT", "PREVIOUS", "STOP")
                val cur = vals.indexOf(TapRules.validMusicCommand(current.action.value) ?: "TOGGLE")
                box.addView(
                    Ui.Segmented(this, cmds, if (cur < 0) 0 else cur, 46) { i ->
                        change(current.copy(action = TapAction(TapKind.MUSIC, vals[i])))
                    }
                )
                val note = Ui.text(
                    this,
                    "Controls the music app that is playing or paused. Needs notification access; with access off nothing happens.",
                    11f, Ui.DIM
                )
                note.setPadding(0, dp(6), 0, 0)
                box.addView(note)
            }
        }
    }

    private fun showUrlWarn(raw: String) {
        val w = urlWarn ?: return
        if (raw.isBlank()) {
            w.text = "Type a link that starts with http:// or https://"
            w.setTextColor(Ui.AMBER)
        } else if (TapRules.validUrl(raw) == null) {
            w.text = "That is not a full link. It must start with http:// or https:// and have no spaces."
            w.setTextColor(Ui.ERROR)
        } else {
            w.text = "Link looks good."
            w.setTextColor(Ui.OK)
        }
    }

    private fun pickImage() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType("image/*")
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        try {
            startActivityForResult(i, REQ_IMAGE)
        } catch (e: Exception) {
            toast("No file picker found on this phone.")
        }
    }

    @Deprecated("Plain Activity result handling; no AndroidX in this app.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        when (requestCode) {
            REQ_APP -> {
                val pkg = data?.getStringExtra(PickerActivity.EXTRA_PACKAGE) ?: return
                if (TapRules.validPackage(pkg) == null) return
                change(current.copy(action = TapAction(TapKind.APP, pkg)))
                renderActionDetail()
            }
            REQ_IMAGE -> {
                val uri = data?.data ?: return
                try {
                    contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } catch (e: Exception) {
                    // Some pickers give a short-lived grant. The image still shows this session.
                }
                change(current.copy(imageUri = uri.toString()))
                imageStatus?.text = "Image picked. Tap to change."
                imageStatus?.setTextColor(Ui.OK)
            }
        }
    }
}
