package com.michaellearns.obsidianwall

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView

/** A searchable list of installed apps. Returns the picked package name. */
class PickerActivity : Activity() {
    companion object {
        const val EXTRA_PACKAGE = "pkg"
        const val EXTRA_LABEL = "label"
    }

    data class Entry(val label: String, val pkg: String)

    private var all: List<Entry> = emptyList()
    private lateinit var listView: ListView
    private lateinit var emptyText: TextView

    private inner class Adapter(private val items: List<Entry>) : BaseAdapter() {
        override fun getCount(): Int = items.size
        override fun getItem(position: Int): Any = items[position]
        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val e = items[position]
            val col = LinearLayout(this@PickerActivity)
            col.orientation = LinearLayout.VERTICAL
            col.setPadding(Ui.dp(this@PickerActivity, 16), Ui.dp(this@PickerActivity, 10), Ui.dp(this@PickerActivity, 16), Ui.dp(this@PickerActivity, 10))
            col.setBackgroundColor(Ui.BG)
            col.addView(Ui.text(this@PickerActivity, e.label, 16f, Ui.TEXT, true))
            col.addView(Ui.text(this@PickerActivity, e.pkg, 11f, Ui.DIM))
            return col
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        all = loadApps()
        setContentView(buildUi())
        showFiltered("")
    }

    private fun loadApps(): List<Entry> {
        val out = ArrayList<Entry>()
        try {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val found = packageManager.queryIntentActivities(intent, 0)
            for (ri in found) {
                val pkg = ri.activityInfo?.packageName ?: continue
                val label = try {
                    ri.loadLabel(packageManager).toString()
                } catch (e: Exception) {
                    pkg
                }
                out.add(Entry(label, pkg))
            }
        } catch (e: Exception) {
            // Empty list is fine; the screen says so.
        }
        return out.distinctBy { it.pkg }.sortedBy { it.label.lowercase() }
    }

    private fun dp(v: Int): Int = Ui.dp(this, v)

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

        val top = LinearLayout(this)
        top.orientation = LinearLayout.HORIZONTAL
        top.gravity = Gravity.CENTER_VERTICAL
        top.addView(Ui.text(this, "CHOOSE APP", 18f, Ui.CREAM, true), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val cancel = Ui.button(this, "CANCEL", false, 48)
        cancel.setOnClickListener { finish() }
        top.addView(cancel, LinearLayout.LayoutParams(dp(96), ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(top)

        val filter = Ui.input(this, "Search apps", "")
        filter.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                showFiltered(s?.toString() ?: "")
            }
        })
        val flp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        flp.setMargins(0, dp(8), 0, dp(8))
        root.addView(filter, flp)

        listView = ListView(this)
        listView.divider = null
        listView.dividerHeight = 0
        listView.setBackgroundColor(Ui.BG)
        listView.setOnItemClickListener { _, _, position, _ ->
            val e = listView.adapter.getItem(position) as? Entry ?: return@setOnItemClickListener
            val result = Intent()
                .putExtra(EXTRA_PACKAGE, e.pkg)
                .putExtra(EXTRA_LABEL, e.label)
            setResult(RESULT_OK, result)
            finish()
        }
        root.addView(listView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        emptyText = Ui.text(this, "No app matches.", 13f, Ui.MUTED)
        emptyText.setPadding(dp(8), dp(10), dp(8), dp(4))
        root.addView(emptyText)
        return root
    }

    private fun showFiltered(query: String) {
        val q = query.trim().lowercase()
        val list = if (q.isEmpty()) all else all.filter {
            it.label.lowercase().contains(q) || it.pkg.lowercase().contains(q)
        }
        listView.adapter = Adapter(list)
        emptyText.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        if (list.isEmpty() && all.isEmpty()) emptyText.text = "No apps found on this phone."
        else emptyText.text = "No app matches."
    }
}
