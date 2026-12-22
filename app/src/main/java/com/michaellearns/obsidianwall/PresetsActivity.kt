package com.michaellearns.obsidianwall

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Presets: load, save, delete, export and import. */
class PresetsActivity : Activity() {
    companion object {
        private const val REQ_EXPORT = 61
        private const val REQ_IMPORT = 62
    }

    private lateinit var store: DesignStore
    private lateinit var statusView: TextView
    private lateinit var listBox: LinearLayout
    private lateinit var nameInput: EditText
    private var pendingExport: String? = null
    private var exportName: String = ""
    private var appCopyName: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = DesignStore(this)
        setContentView(buildUi())
        refreshLists()
    }

    private fun dp(v: Int): Int = Ui.dp(this, v)

    private fun status(msg: String, color: Int) {
        statusView.text = msg
        statusView.setTextColor(color)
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
        top.addView(Ui.text(this, "PRESETS", 19f, Ui.CREAM, true), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val done = Ui.button(this, "DONE", true, 50)
        done.setOnClickListener { finish() }
        top.addView(done, LinearLayout.LayoutParams(dp(96), ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(top)

        statusView = Ui.text(this, "Pick a preset to load it, or save the current design.", 13f, Ui.MUTED)
        statusView.setPadding(0, dp(8), 0, dp(4))
        root.addView(statusView)

        val scroll = ScrollView(this)
        scroll.isFillViewport = true
        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(0, 0, 0, dp(32))
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        // Save current design
        content.addView(Ui.section(this, "SAVE THE CURRENT DESIGN"))
        nameInput = Ui.input(this, "Preset name, like My Night", "")
        content.addView(nameInput)
        val save = Ui.button(this, "SAVE AS PRESET", true, 52)
        save.setOnClickListener { saveCurrent() }
        val slp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        slp.setMargins(0, dp(6), 0, 0)
        content.addView(save, slp)

        // Preset lists
        listBox = LinearLayout(this)
        listBox.orientation = LinearLayout.VERTICAL
        content.addView(listBox)

        // Preset files
        content.addView(Ui.section(this, "PRESET FILE"))
        val fileRow = LinearLayout(this)
        fileRow.orientation = LinearLayout.HORIZONTAL
        val export = Ui.button(this, "EXPORT CURRENT", false, 52)
        val import = Ui.button(this, "IMPORT FILE", false, 52)
        export.setOnClickListener { exportCurrent() }
        import.setOnClickListener { importFile() }
        fileRow.addView(export, Ui.rowParams(1f))
        fileRow.addView(import, Ui.rowParams(1f))
        content.addView(fileRow)
        val note = Ui.text(
            this,
            "Export saves a copy in the app's own storage and opens the phone's save picker. " +
                "Import opens the phone's file picker. No storage permission is needed.",
            11.5f, Ui.DIM
        )
        note.setPadding(0, dp(8), 0, 0)
        content.addView(note)

        return root
    }

    private fun refreshLists() {
        listBox.removeAllViews()
        val presets = store.allPresets()
        val builtins = presets.filter { it.builtin }
        val mine = presets.filterNot { it.builtin }

        listBox.addView(Ui.section(this, "BUILT-IN"))
        for (p in builtins) listBox.addView(presetRow(p))

        listBox.addView(Ui.section(this, "MY PRESETS"))
        if (mine.isEmpty()) {
            val t = Ui.text(this, "No saved presets yet. Type a name above and tap SAVE AS PRESET.", 12f, Ui.DIM)
            t.setPadding(0, dp(4), 0, dp(4))
            listBox.addView(t)
        } else {
            for (p in mine) listBox.addView(presetRow(p))
        }
    }

    private fun presetRow(p: com.michaellearns.obsidianwall.core.Preset): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(0, dp(3), 0, dp(3))

        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.addView(Ui.text(this, p.name, 15f, Ui.TEXT, true))
        val sub = Ui.text(
            this,
            if (p.builtin) "BUILT-IN" else "${p.design.layers.size} layers",
            11f, if (p.builtin) Ui.CRIMSON_BRIGHT else Ui.DIM, true
        )
        col.addView(sub)
        row.addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val load = Ui.button(this, "LOAD", false, 48)
        load.setOnClickListener { loadPreset(p) }
        row.addView(load, LinearLayout.LayoutParams(dp(72), ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            setMargins(dp(4), 0, dp(4), 0)
        })
        if (!p.builtin) {
            val del = Ui.button(this, "DELETE", false, 48)
            del.setOnClickListener { confirmDelete(p) }
            row.addView(del, LinearLayout.LayoutParams(dp(84), ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        return row
    }

    private fun loadPreset(p: com.michaellearns.obsidianwall.core.Preset) {
        store.setCurrent(p.design.copy(name = p.name))
        status("Loaded \"${p.name}\". The editor and the home screen now show it.", Ui.OK)
    }

    private fun saveCurrent() {
        val raw = nameInput.text.toString()
        val saved = store.savePreset(raw, store.current())
        if (saved == null) {
            status("Type a name first (40 letters at most). If the list is full (30), delete one preset.", Ui.AMBER)
            return
        }
        nameInput.setText("")
        refreshLists()
        status("Saved preset \"${saved.name}\".", Ui.OK)
    }

    private fun confirmDelete(p: com.michaellearns.obsidianwall.core.Preset) {
        AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
            .setTitle("Delete preset?")
            .setMessage(p.name)
            .setPositiveButton("DELETE") { _, _ ->
                store.deletePreset(p.name)
                refreshLists()
                status("Deleted \"${p.name}\".", Ui.OK)
            }
            .setNegativeButton("CANCEL", null)
            .show()
    }

    private fun slug(name: String): String =
        name.replace(Regex("[^A-Za-z0-9_-]+"), "-").trim('-').ifEmpty { "preset" }

    private fun exportCurrent() {
        val cur = store.current()
        val name = com.michaellearns.obsidianwall.core.Presets.cleanName(cur.name) ?: "Untitled"
        val text = store.exportText(cur, name)
        val copy = store.exportToAppStorage(cur, name)
        pendingExport = text
        exportName = name
        appCopyName = copy?.name
        status(
            if (copy != null) "Copy saved in app storage as ${copy.name}. Choose where to save your file."
            else "Choose where to save your preset file.",
            Ui.MUTED
        )
        val i = Intent(Intent.ACTION_CREATE_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType("application/json")
            .putExtra(Intent.EXTRA_TITLE, "${slug(name)}.obsidianwall.json")
        try {
            startActivityForResult(i, REQ_EXPORT)
        } catch (e: Exception) {
            status("No file picker found. The copy is in app storage.", Ui.AMBER)
        }
    }

    private fun importFile() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType("*/*")
        try {
            startActivityForResult(i, REQ_IMPORT)
        } catch (e: Exception) {
            status("No file picker found on this phone.", Ui.AMBER)
        }
    }

    private fun writeUri(uri: Uri, text: String): Boolean {
        val bytes = text.toByteArray(Charsets.UTF_8)
        return try {
            val out = contentResolver.openOutputStream(uri, "wt") ?: contentResolver.openOutputStream(uri)
            out?.use { it.write(bytes) } != null
        } catch (e: Exception) {
            false
        }
    }

    private fun readUri(uri: Uri): String? = try {
        val input = contentResolver.openInputStream(uri) ?: return null
        val sb = StringBuilder()
        input.bufferedReader(Charsets.UTF_8).use { r ->
            val buf = CharArray(8192)
            var total = 0
            while (total < 400_000) {
                val n = r.read(buf)
                if (n < 0) break
                sb.append(buf, 0, n)
                total += n
            }
        }
        sb.toString()
    } catch (e: Exception) {
        null
    }

    @Deprecated("Plain Activity result handling; no AndroidX in this app.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        when (requestCode) {
            REQ_EXPORT -> {
                val uri = data?.data
                val text = pendingExport
                pendingExport = null
                if (resultCode == RESULT_OK && uri != null && text != null) {
                    if (writeUri(uri, text)) {
                        status("Exported \"$exportName\".", Ui.OK)
                    } else {
                        status("Could not write that file. A copy is in app storage.", Ui.ERROR)
                    }
                } else {
                    status(
                        if (appCopyName != null) "Save canceled. A copy is in app storage as $appCopyName."
                        else "Save canceled.",
                        Ui.AMBER
                    )
                }
            }
            REQ_IMPORT -> {
                if (resultCode != RESULT_OK) return
                val uri = data?.data ?: return
                val raw = readUri(uri)
                if (raw == null) {
                    status("Could not read that file.", Ui.ERROR)
                    return
                }
                val stored = store.importPreset(raw)
                if (stored == null) {
                    status("That file is not an Obsidian Wall preset, or the preset list is full (30).", Ui.ERROR)
                } else {
                    refreshLists()
                    status("Imported preset \"${stored.name}\". Tap LOAD to use it.", Ui.OK)
                }
            }
        }
    }
}
