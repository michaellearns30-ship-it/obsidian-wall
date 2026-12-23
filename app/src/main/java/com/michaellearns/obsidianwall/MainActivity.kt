package com.michaellearns.obsidianwall

import android.app.Activity
import android.app.AlertDialog
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.michaellearns.obsidianwall.core.Anims
import com.michaellearns.obsidianwall.core.Design
import com.michaellearns.obsidianwall.core.MAX_LAYERS
import com.michaellearns.obsidianwall.core.Wall
import com.michaellearns.obsidianwall.wall.NotifAccess
import com.michaellearns.obsidianwall.wall.ObsidianWallService

/** The editor: a live preview of the design, layer tools and the Add buttons. */
class MainActivity : Activity() {
    private lateinit var store: DesignStore
    private lateinit var editor: EditorView
    private var design: Design = Design()
    private var selectedId: String? = null

    private lateinit var selLabel: TextView
    private lateinit var wallBadge: TextView
    private lateinit var btnEdit: TextView
    private lateinit var btnAnim: TextView
    private lateinit var btnFwd: TextView
    private lateinit var btnBack: TextView
    private lateinit var btnDel: TextView
    private lateinit var accessBar: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = DesignStore(this)
        design = store.current()
        setContentView(buildUi())
        editor.setScreenAspect(screenAspect())
        editor.setDesign(design, null)
        refreshSelection()
    }

    override fun onResume() {
        super.onResume()
        val fresh = store.current()
        if (fresh != design) {
            design = fresh
            if (Wall.find(design, selectedId) == null) selectedId = null
            editor.setDesign(design, selectedId)
            refreshSelection()
        }
        refreshWallBadge()
        refreshAccessBar()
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

    private fun buildUi(): View {
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(Ui.BG)
        root.setPadding(dp(12), dp(8), dp(12), dp(8))
        root.setOnApplyWindowInsetsListener { v, insets ->
            @Suppress("DEPRECATION")
            v.setPadding(dp(12), dp(8) + insets.systemWindowInsetTop, dp(12), dp(8) + insets.systemWindowInsetBottom)
            insets
        }

        // Title and wallpaper badge
        val top = LinearLayout(this)
        top.orientation = LinearLayout.HORIZONTAL
        top.gravity = Gravity.CENTER_VERTICAL
        top.addView(Ui.text(this, "OBSIDIAN WALL", 19f, Ui.CREAM, true), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        wallBadge = Ui.text(this, "NOT SET", 11f, Ui.AMBER, true)
        top.addView(wallBadge)
        root.addView(top)

        // Notification access strip: a clear status line, and a tap opens the setup screen.
        accessBar = Ui.text(this, "", 11.5f, Ui.AMBER, true)
        accessBar.setPadding(dp(10), dp(7), dp(10), dp(7))
        accessBar.setBackground(Ui.rounded(this, Ui.SLATE, Ui.STROKE, 8))
        accessBar.isClickable = true
        accessBar.setOnClickListener { startActivity(Intent(this, AccessActivity::class.java)) }
        val accessLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        accessLp.setMargins(0, dp(6), 0, 0)
        root.addView(accessBar, accessLp)

        // Top buttons
        val nav = LinearLayout(this)
        nav.orientation = LinearLayout.HORIZONTAL
        nav.setPadding(0, dp(8), 0, dp(8))
        val btnWall = Ui.button(this, "SET WALLPAPER", true, 52)
        val btnPresets = Ui.button(this, "PRESETS", false, 52)
        val btnHelp = Ui.button(this, "HELP", false, 52)
        nav.addView(btnWall, Ui.rowParams(1.5f))
        nav.addView(btnPresets, Ui.rowParams(1.0f))
        nav.addView(btnHelp, Ui.rowParams(0.8f))
        root.addView(nav)

        // Preview
        editor = EditorView(this)
        editor.listener = object : EditorView.Listener {
            override fun onSelection(id: String?) {
                selectedId = id
                refreshSelection()
            }

            override fun onDesignChanged(d: Design) {
                design = d
                store.setCurrent(d)
                refreshSelection()
            }
        }
        val editorLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        editorLp.setMargins(0, dp(2), 0, dp(2))
        root.addView(editor, editorLp)

        // Hint
        val hint = Ui.text(
            this,
            "Tap a layer to select. Drag to move. Drag the red corner to resize. Twist two fingers to rotate.",
            11f, Ui.DIM
        )
        hint.setPadding(0, dp(4), 0, dp(4))
        root.addView(hint)

        // Selected layer line
        selLabel = Ui.text(this, "No layer selected", 12f, Ui.MUTED, true)
        selLabel.setSingleLine(true)
        selLabel.ellipsize = android.text.TextUtils.TruncateAt.END
        root.addView(selLabel)

        // Selected layer actions
        val actions = LinearLayout(this)
        actions.orientation = LinearLayout.HORIZONTAL
        btnEdit = Ui.button(this, "EDIT", false, 48)
        btnAnim = Ui.button(this, "ANIM", false, 48)
        val btnLayers = Ui.button(this, "LAYERS", false, 48)
        btnFwd = Ui.button(this, "FWD", false, 48)
        btnBack = Ui.button(this, "BACK", false, 48)
        btnDel = Ui.button(this, "DELETE", false, 48)
        for (b in listOf(btnEdit, btnAnim, btnLayers, btnFwd, btnBack, btnDel)) b.setTextSize(10.5f)
        actions.addView(btnEdit, Ui.rowParams(0.85f, 2))
        actions.addView(btnAnim, Ui.rowParams(0.85f, 2))
        actions.addView(btnLayers, Ui.rowParams(1.05f, 2))
        actions.addView(btnFwd, Ui.rowParams(0.75f, 2))
        actions.addView(btnBack, Ui.rowParams(0.85f, 2))
        actions.addView(btnDel, Ui.rowParams(1.05f, 2))
        root.addView(actions)

        // Add layer buttons
        val adds = LinearLayout(this)
        adds.orientation = LinearLayout.HORIZONTAL
        adds.setPadding(0, dp(4), 0, 0)
        val btnAddText = Ui.button(this, "ADD TEXT", true, 54)
        val btnAddIcon = Ui.button(this, "ADD ICON", false, 54)
        val btnAddShape = Ui.button(this, "ADD SHAPE", false, 54)
        val btnAddImage = Ui.button(this, "ADD IMAGE", false, 54)
        val btnAddBar = Ui.button(this, "ADD BAR", false, 54)
        for (b in listOf(btnAddText, btnAddIcon, btnAddShape, btnAddImage, btnAddBar)) b.setTextSize(10f)
        adds.addView(btnAddText, Ui.rowParams(1f, 2))
        adds.addView(btnAddIcon, Ui.rowParams(1f, 2))
        adds.addView(btnAddShape, Ui.rowParams(1f, 2))
        adds.addView(btnAddImage, Ui.rowParams(1f, 2))
        adds.addView(btnAddBar, Ui.rowParams(1f, 2))
        root.addView(adds)

        // Click handlers
        btnWall.setOnClickListener { openWallpaperSetter() }
        btnPresets.setOnClickListener { startActivity(Intent(this, PresetsActivity::class.java)) }
        btnHelp.setOnClickListener { startActivity(Intent(this, HelpActivity::class.java)) }
        btnEdit.setOnClickListener {
            val id = selectedId ?: return@setOnClickListener
            startActivity(Intent(this, LayerActivity::class.java).putExtra(LayerActivity.EXTRA_ID, id))
        }
        btnAnim.setOnClickListener {
            val id = selectedId ?: return@setOnClickListener
            startActivity(Intent(this, AnimActivity::class.java).putExtra(AnimActivity.EXTRA_ID, id))
        }
        btnLayers.setOnClickListener { showLayersDialog() }
        btnFwd.setOnClickListener {
            val id = selectedId ?: return@setOnClickListener
            design = Wall.bringForward(design, id)
            store.setCurrent(design)
            editor.setDesign(design, selectedId)
            refreshSelection()
        }
        btnBack.setOnClickListener {
            val id = selectedId ?: return@setOnClickListener
            design = Wall.sendBack(design, id)
            store.setCurrent(design)
            editor.setDesign(design, selectedId)
            refreshSelection()
        }
        btnDel.setOnClickListener { confirmDelete() }
        btnAddText.setOnClickListener {
            val (x, y) = Wall.nextSpot(design, 0.32f)
            addLayer(Wall.newText(y).copy(x = x))
        }
        btnAddIcon.setOnClickListener {
            val (x, y) = Wall.nextSpot(design, 0.42f)
            addLayer(Wall.newIcon(x, y))
        }
        btnAddShape.setOnClickListener {
            val (x, y) = Wall.nextSpot(design, 0.5f)
            addLayer(Wall.newShape(x, y))
        }
        btnAddImage.setOnClickListener {
            val (x, y) = Wall.nextSpot(design, 0.5f)
            addLayer(Wall.newImage(x, y))
        }
        btnAddBar.setOnClickListener {
            val (x, y) = Wall.nextSpot(design, 0.58f)
            addLayer(Wall.newBar(y).copy(x = x))
        }
        return root
    }

    private fun addLayer(layer: com.michaellearns.obsidianwall.core.Layer) {
        if (design.layers.size >= MAX_LAYERS) {
            toast("Layer limit is $MAX_LAYERS.")
            return
        }
        design = Wall.add(design, layer)
        store.setCurrent(design)
        selectedId = layer.id
        editor.setDesign(design, selectedId)
        refreshSelection()
    }

    private fun refreshSelection() {
        if (Wall.find(design, selectedId) == null) selectedId = null
        val l = Wall.find(design, selectedId)
        if (l == null) {
            selLabel.text = "No layer selected"
        } else {
            val a = l.animation
            val animText = if (a == null) "no animation" else Anims.describe(a, appLabel(a.trigger.pkg))
            selLabel.text = "SELECTED: ${l.title()}  ·  $animText"
        }
        for (b in listOf(btnEdit, btnAnim, btnFwd, btnBack, btnDel)) {
            b.isEnabled = l != null
            b.alpha = if (l != null) 1f else 0.35f
        }
    }

    private fun appLabel(pkg: String): String? {
        if (pkg.isBlank()) return null
        return try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
        } catch (e: Exception) {
            pkg
        }
    }

    private fun refreshAccessBar() {
        val on = NotifAccess.isGranted(this)
        accessBar.text = if (on) "NOTIFICATION ACCESS: ON" else "NOTIFICATION ACCESS: OFF · TAP TO SET UP ANIMATION TRIGGERS"
        accessBar.setTextColor(if (on) Ui.OK else Ui.AMBER)
    }

    private fun refreshWallBadge() {
        val isSet = try {
            val info = WallpaperManager.getInstance(this).wallpaperInfo
            info != null && info.packageName == packageName &&
                info.serviceName?.endsWith("ObsidianWallService") == true
        } catch (e: Exception) {
            false
        }
        wallBadge.text = if (isSet) "LIVE ON HOME SCREEN" else "NOT SET"
        wallBadge.setTextColor(if (isSet) Ui.OK else Ui.AMBER)
    }

    private fun showLayersDialog() {
        val layers = design.layers.reversed()
        if (layers.isEmpty()) {
            toast("No layers yet. Add one below.")
            return
        }
        val labels = layers.map { (if (it.id == selectedId) "\u25CF  " else "     ") + it.title() }.toTypedArray()
        AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
            .setTitle("LAYERS (top to bottom)")
            .setItems(labels) { _, which ->
                selectedId = layers[which].id
                editor.setDesign(design, selectedId)
                refreshSelection()
            }
            .setPositiveButton("CLOSE", null)
            .show()
    }

    private fun confirmDelete() {
        val l = Wall.find(design, selectedId) ?: return
        AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
            .setTitle("Delete this layer?")
            .setMessage(l.title())
            .setPositiveButton("DELETE") { _, _ -> deleteSelected() }
            .setNegativeButton("CANCEL", null)
            .show()
    }

    private fun deleteSelected() {
        val id = selectedId ?: return
        design = Wall.remove(design, id)
        store.setCurrent(design)
        selectedId = null
        editor.setDesign(design, selectedId)
        refreshSelection()
    }

    private fun openWallpaperSetter() {
        val direct = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
            .putExtra(
                WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                ComponentName(this, ObsidianWallService::class.java)
            )
        try {
            startActivity(direct)
            return
        } catch (e: Exception) {
            // Fall through to the chooser.
        }
        try {
            startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER))
        } catch (e: Exception) {
            toast("Open Settings > Wallpaper to pick Obsidian Wall.")
        }
    }
}
