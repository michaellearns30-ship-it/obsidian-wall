package com.michaellearns.obsidianwall.core

import org.json.JSONArray
import org.json.JSONObject

/**
 * Reads and writes the preset file format and the stored design format.
 *
 * File shape:
 * { "app": "obsidian-wall", "kind": "preset", "version": 1, "name": "Night Clock",
 *   "design": { "name": ..., "ambient": true, "ambientColor": 4280162859, "layers": [ ... ] } }
 */
object PresetCodec {
    const val APP = "obsidian-wall"
    const val KIND = "preset"
    const val VERSION = 1

    fun designToJson(d: Design): JSONObject {
        val o = JSONObject()
        o.put("name", d.name)
        o.put("ambient", d.ambient)
        o.put("ambientColor", d.ambientColor and 0xFFFFFFFFL)
        val arr = JSONArray()
        for (l in d.layers) arr.put(layerToJson(l))
        o.put("layers", arr)
        return o
    }

    fun layerToJson(l: Layer): JSONObject {
        val o = JSONObject()
        o.put("id", l.id)
        o.put("type", l.type.name)
        o.put("x", l.x.toDouble())
        o.put("y", l.y.toDouble())
        o.put("w", l.w.toDouble())
        o.put("h", l.h.toDouble())
        o.put("rotation", l.rotation.toDouble())
        o.put("opacity", l.opacity.toDouble())
        o.put("color", l.color and 0xFFFFFFFFL)
        o.put("text", l.text)
        o.put("fontSize", l.fontSize.toDouble())
        o.put("bold", l.bold)
        o.put("shape", l.shape.name)
        o.put("imageUri", l.imageUri)
        o.put("value", l.value)
        o.put("trackColor", l.trackColor and 0xFFFFFFFFL)
        val a = JSONObject()
        a.put("kind", l.action.kind.name)
        a.put("value", l.action.value)
        o.put("action", a)
        return o
    }

    /** Returns null when the object has no layer list. Bad single layers are skipped. */
    fun designFromJson(o: JSONObject?): Design? {
        if (o == null) return null
        val arr = o.optJSONArray("layers") ?: return null
        val layers = ArrayList<Layer>()
        val seen = HashSet<String>()
        for (i in 0 until arr.length()) {
            val lo = arr.optJSONObject(i) ?: continue
            var l = layerFromJson(lo) ?: continue
            if (l.id.isBlank() || seen.contains(l.id)) l = l.copy(id = Wall.newId())
            if (seen.contains(l.id)) continue
            seen.add(l.id)
            layers.add(Wall.cleanLayer(l))
        }
        val ambient = if (o.has("ambient")) o.optBoolean("ambient", true) else true
        val ambientColor = o.optLong("ambientColor", COLOR_CRIMSON) and 0xFFFFFFFFL
        return Design(
            name = o.optString("name", "Untitled").ifBlank { "Untitled" },
            layers = layers.take(MAX_LAYERS),
            ambient = ambient,
            ambientColor = ambientColor
        )
    }

    fun layerFromJson(o: JSONObject): Layer? {
        val type = LayerType.parse(o.optString("type", "")) ?: return null
        val actionObj = o.optJSONObject("action")
        val action = TapAction(
            kind = TapKind.parse(actionObj?.optString("kind", "")),
            value = actionObj?.optString("value", "") ?: ""
        )
        return Layer(
            id = o.optString("id", ""),
            type = type,
            x = o.optDouble("x", 0.5).toFloat(),
            y = o.optDouble("y", 0.5).toFloat(),
            w = o.optDouble("w", Wall.DEFAULT_W.toDouble()).toFloat(),
            h = o.optDouble("h", Wall.DEFAULT_H.toDouble()).toFloat(),
            rotation = o.optDouble("rotation", 0.0).toFloat(),
            opacity = o.optDouble("opacity", 1.0).toFloat(),
            color = o.optLong("color", COLOR_CREAM) and 0xFFFFFFFFL,
            text = o.optString("text", ""),
            fontSize = o.optDouble("fontSize", 32.0).toFloat(),
            bold = o.optBoolean("bold", false),
            shape = ShapeKind.parse(o.optString("shape", "")),
            imageUri = o.optString("imageUri", ""),
            value = o.optString("value", "\$batt\$"),
            trackColor = o.optLong("trackColor", COLOR_TRACK) and 0xFFFFFFFFL,
            action = action
        )
    }

    fun toJson(p: Preset): JSONObject {
        val o = JSONObject()
        o.put("app", APP)
        o.put("kind", KIND)
        o.put("version", VERSION)
        o.put("name", p.name)
        o.put("design", designToJson(p.design.copy(name = p.name)))
        return o
    }

    fun toJsonText(p: Preset): String = toJson(p).toString(2)

    /**
     * Parses a preset file. Returns null for a foreign, broken or empty file.
     * Layers with a bad type are skipped; the rest of the preset still loads.
     */
    fun parse(json: String?): Preset? {
        if (json.isNullOrBlank()) return null
        val o = try {
            JSONObject(json)
        } catch (e: Exception) {
            return null
        }
        if (o.optString("app", "") != APP) return null
        if (o.optString("kind", "") != KIND) return null
        val version = o.optInt("version", -1)
        if (version < 1 || version > VERSION) return null
        val name = Presets.cleanName(o.optString("name", "")) ?: return null
        val design = designFromJson(o.optJSONObject("design")) ?: return null
        return Preset(name = name, design = design.copy(name = name), builtin = false)
    }
}
