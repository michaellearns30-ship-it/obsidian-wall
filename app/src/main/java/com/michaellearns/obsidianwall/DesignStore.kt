package com.michaellearns.obsidianwall

import android.content.Context
import android.content.SharedPreferences
import com.michaellearns.obsidianwall.core.Design
import com.michaellearns.obsidianwall.core.Preset
import com.michaellearns.obsidianwall.core.PresetCodec
import com.michaellearns.obsidianwall.core.Presets
import com.michaellearns.obsidianwall.core.Wall
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * On-phone storage for the current design and the user's presets.
 * Everything stays in this app's private storage. No permission, no network.
 */
class DesignStore(context: Context) {
    private val sp: SharedPreferences =
        context.applicationContext.getSharedPreferences("obsidian_wall", Context.MODE_PRIVATE)
    private val appContext = context.applicationContext

    /** The design on screen now. Falls back to the first built-in when nothing is stored. */
    fun current(): Design {
        val raw = sp.getString(KEY_CURRENT, null) ?: return Presets.builtins[0].design
        val parsed = try {
            PresetCodec.designFromJson(JSONObject(raw))
        } catch (e: Exception) {
            null
        }
        return parsed ?: Presets.builtins[0].design
    }

    fun setCurrent(design: Design) {
        val clean = Wall.cleanDesign(design)
        sp.edit().putString(KEY_CURRENT, PresetCodec.designToJson(clean).toString()).apply()
    }

    fun userPresets(): List<Preset> {
        val raw = sp.getString(KEY_PRESETS, null) ?: return emptyList()
        val out = ArrayList<Preset>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val p = PresetCodec.parse(arr.optJSONObject(i)?.toString()) ?: continue
                out.add(p.copy(builtin = false))
            }
        } catch (e: Exception) {
            // Broken storage reads as no saved presets.
        }
        return out
    }

    fun allPresets(): List<Preset> = Presets.all(userPresets())

    private fun writeUserPresets(list: List<Preset>) {
        val arr = JSONArray()
        for (p in list.take(Presets.MAX_USER_PRESETS)) arr.put(PresetCodec.toJson(p))
        sp.edit().putString(KEY_PRESETS, arr.toString()).apply()
    }

    /** Saves the design under a name. A user preset with the same name is replaced. */
    fun savePreset(rawName: String?, design: Design): Preset? {
        val name = Presets.cleanName(rawName) ?: return null
        val before = userPresets()
        val next = Presets.save(before, name, design)
        if (next == before) return null
        writeUserPresets(next)
        return next.firstOrNull { it.name.equals(name, ignoreCase = true) }
    }

    fun deletePreset(name: String?) {
        val clean = Presets.cleanName(name) ?: return
        writeUserPresets(Presets.delete(userPresets(), clean))
    }

    /** Imports a preset file. Returns the stored preset with its final name, or null. */
    fun importPreset(json: String?): Preset? {
        val parsed = PresetCodec.parse(json) ?: return null
        val before = userPresets()
        val next = Presets.import(before, parsed)
        if (next.size == before.size) return null
        writeUserPresets(next)
        return next.last()
    }

    /** The text of a preset file for export. */
    fun exportText(design: Design, name: String): String {
        val clean = Presets.cleanName(name) ?: "Untitled"
        return PresetCodec.toJsonText(Preset(clean, Wall.cleanDesign(design.copy(name = clean)), builtin = false))
    }

    /** Writes a copy in app storage: filesDir/presets/<name>.obsidianwall.json */
    fun exportToAppStorage(design: Design, name: String): File? = try {
        val clean = Presets.cleanName(name) ?: "preset"
        val dir = File(appContext.filesDir, "presets")
        if (!dir.exists()) dir.mkdirs()
        val slug = clean.replace(Regex("[^A-Za-z0-9_-]+"), "-").trim('-').ifEmpty { "preset" }
        val file = File(dir, "$slug.obsidianwall.json")
        file.writeText(exportText(design, clean), Charsets.UTF_8)
        file
    } catch (e: Exception) {
        null
    }

    fun register(l: SharedPreferences.OnSharedPreferenceChangeListener) {
        sp.registerOnSharedPreferenceChangeListener(l)
    }

    fun unregister(l: SharedPreferences.OnSharedPreferenceChangeListener) {
        sp.unregisterOnSharedPreferenceChangeListener(l)
    }

    companion object {
        const val KEY_CURRENT = "current"
        const val KEY_PRESETS = "presets"
    }
}
