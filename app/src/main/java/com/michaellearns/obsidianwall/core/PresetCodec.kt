package com.michaellearns.obsidianwall.core

import org.json.JSONArray
import org.json.JSONObject

/**
 * Reads and writes the preset file format and the stored design format.
 *
 * File shape:
 * { "app": "obsidian-wall", "kind": "preset", "version": 1, "name": "Night Clock",
 *   "design": { "name": ..., "ambient": true, "ambientColor": 4280162859, "layers": [ ... ] } }
 *
 * v0.2.0 adds an optional "anim" object to a layer. Files without it (all v0.1.0 files)
 * load the same as before and get no animation.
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
        val anim = l.animation
        if (anim != null) o.put("anim", animToJson(anim))
        return o
    }

    fun animToJson(a: Anim): JSONObject {
        val o = JSONObject()
        o.put("motion", a.motion.name)
        o.put("side", a.side.name)
        o.put("duration", a.durationSec.toDouble())
        o.put("repeat", a.repeat.name)
        o.put("count", a.count)
        val t = JSONObject()
        t.put("kind", a.trigger.kind.name)
        t.put("pkg", a.trigger.pkg)
        t.put("percent", a.trigger.percent)
        t.put("from", a.trigger.startHour)
        t.put("to", a.trigger.endHour)
        o.put("trigger", t)
        return o
    }

    /** Returns null when there is no usable motion. Missing fields take their default values. */
    fun animFromJson(o: JSONObject?): Anim? {
        if (o == null) return null
        val motion = Motion.parse(o.optString("motion", "")) ?: return null
        val t = o.optJSONObject("trigger")
        val trigger = Trigger(
            kind = TriggerKind.parse(t?.optString("kind", "")),
            pkg = t?.optString("pkg", "") ?: "",
            percent = t?.optInt("percent", Anims.DEFAULT_PERCENT) ?: Anims.DEFAULT_PERCENT,
            startHour = t?.optInt("from", 22) ?: 22,
            endHour = t?.optInt("to", 6) ?: 6
        )
        return Anims.clean(
            Anim(
                motion = motion,
                side = Side.parse(o.optString("side", "")),
                durationSec = o.optDouble("duration", Anims.DEFAULT_DURATION.toDouble()).toFloat(),
                repeat = RepeatKind.parse(o.optString("repeat", "")),
                count = o.optInt("count", Anims.DEFAULT_COUNT),
                trigger = trigger
            )
        )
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
            action = action,
            animation = animFromJson(o.optJSONObject("anim"))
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
