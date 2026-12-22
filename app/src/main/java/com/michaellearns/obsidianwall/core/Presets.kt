package com.michaellearns.obsidianwall.core

/** Built-in presets and the rules for the user's own presets. */
object Presets {
    const val MAX_NAME = 40
    const val MAX_USER_PRESETS = 30

    /** Trims a preset name. Returns null when it is empty after trimming. */
    fun cleanName(raw: String?): String? {
        val s = (raw ?: "").replace(Regex("\\s+"), " ").trim()
        if (s.isEmpty()) return null
        return if (s.length <= MAX_NAME) s else s.substring(0, MAX_NAME).trim()
    }

    private val builtinList: List<Preset> = listOf(nightClock(), crimsonDrift())

    val builtins: List<Preset> get() = builtinList

    fun all(user: List<Preset>): List<Preset> = builtinList + user

    /** Adds or replaces a user preset with the same name (ignoring case). */
    fun save(user: List<Preset>, rawName: String?, design: Design): List<Preset> {
        val name = cleanName(rawName) ?: return user
        val item = Preset(name, Wall.cleanDesign(design.copy(name = name)), builtin = false)
        val out = ArrayList<Preset>()
        var replaced = false
        for (p in user) {
            if (p.name.equals(name, ignoreCase = true)) {
                if (!replaced) {
                    out.add(item)
                    replaced = true
                }
            } else {
                out.add(p)
            }
        }
        if (!replaced) {
            if (out.size >= MAX_USER_PRESETS) return user
            out.add(item)
        }
        return out
    }

    fun delete(user: List<Preset>, rawName: String?): List<Preset> {
        val name = cleanName(rawName) ?: return user
        return user.filterNot { it.name.equals(name, ignoreCase = true) }
    }

    /** Adds an imported preset. A name that is already used gets " (2)", " (3)" and so on. */
    fun import(user: List<Preset>, preset: Preset): List<Preset> {
        if (user.size >= MAX_USER_PRESETS) return user
        val name = uniqueName(user, preset.name)
        val item = Preset(name, preset.design.copy(name = name), builtin = false)
        return user + item
    }

    fun uniqueName(user: List<Preset>, rawName: String?): String {
        val base = cleanName(rawName) ?: "Imported"
        fun taken(n: String): Boolean =
            user.any { it.name.equals(n, ignoreCase = true) } ||
                builtinList.any { it.name.equals(n, ignoreCase = true) }
        if (!taken(base)) return base
        var n = 2
        while (true) {
            val suffix = " ($n)"
            val stem = base.take(MAX_NAME - suffix.length).trim()
            val candidate = stem + suffix
            if (!taken(candidate)) return candidate
            n++
            if (n > 999) return candidate
        }
    }

    /** A built-in that works on its own: big clock, date, battery. Dark and simple. */
    fun nightClock(): Preset = Preset(
        name = "Night Clock",
        builtin = true,
        design = Design(
            name = "Night Clock",
            ambient = true,
            ambientColor = COLOR_CRIMSON,
            layers = listOf(
                Layer(
                    id = "nc-accent", type = LayerType.SHAPE, shape = ShapeKind.ROUNDED,
                    x = 0.5f, y = 0.372f, w = 96f, h = 5f, color = COLOR_CRIMSON
                ),
                Layer(
                    id = "nc-clock", type = LayerType.TEXT,
                    x = 0.5f, y = 0.30f, w = 320f, h = 100f,
                    text = "\$time\$", fontSize = 96f, bold = true, color = COLOR_CREAM
                ),
                Layer(
                    id = "nc-date", type = LayerType.TEXT,
                    x = 0.5f, y = 0.42f, w = 260f, h = 36f,
                    text = "\$date\$", fontSize = 22f, color = COLOR_MUTED
                ),
                Layer(
                    id = "nc-batt", type = LayerType.TEXT,
                    x = 0.5f, y = 0.472f, w = 220f, h = 30f,
                    text = "BAT \$batt\$", fontSize = 16f, color = COLOR_MUTED
                ),
                Layer(
                    id = "nc-bar", type = LayerType.PROGRESS,
                    x = 0.5f, y = 0.512f, w = 180f, h = 6f,
                    value = "\$batt\$", color = COLOR_CRIMSON, trackColor = COLOR_TRACK
                )
            )
        )
    )

    /** A second built-in that shows shapes and live words together. */
    fun crimsonDrift(): Preset = Preset(
        name = "Crimson Drift",
        builtin = true,
        design = Design(
            name = "Crimson Drift",
            ambient = true,
            ambientColor = COLOR_CRIMSON,
            layers = listOf(
                Layer(
                    id = "cd-glow1", type = LayerType.SHAPE, shape = ShapeKind.CIRCLE,
                    x = 0.82f, y = 0.16f, w = 240f, h = 240f, color = COLOR_CRIMSON, opacity = 0.22f
                ),
                Layer(
                    id = "cd-glow2", type = LayerType.SHAPE, shape = ShapeKind.CIRCLE,
                    x = 0.12f, y = 0.84f, w = 200f, h = 200f, color = COLOR_BLUE, opacity = 0.16f
                ),
                Layer(
                    id = "cd-card", type = LayerType.SHAPE, shape = ShapeKind.ROUNDED,
                    x = 0.5f, y = 0.68f, w = 280f, h = 150f, color = COLOR_SLATE, opacity = 0.9f
                ),
                Layer(
                    id = "cd-wifi", type = LayerType.TEXT,
                    x = 0.5f, y = 0.30f, w = 220f, h = 34f,
                    text = "WIFI \$wifi\$", fontSize = 16f, color = COLOR_MUTED
                ),
                Layer(
                    id = "cd-bar", type = LayerType.PROGRESS,
                    x = 0.5f, y = 0.635f, w = 200f, h = 8f,
                    value = "\$batt\$", color = COLOR_CRIMSON, trackColor = COLOR_TRACK
                ),
                Layer(
                    id = "cd-time", type = LayerType.TEXT,
                    x = 0.5f, y = 0.687f, w = 260f, h = 80f,
                    text = "\$time\$", fontSize = 60f, bold = true, color = COLOR_CREAM
                ),
                Layer(
                    id = "cd-day", type = LayerType.TEXT,
                    x = 0.5f, y = 0.73f, w = 220f, h = 30f,
                    text = "\$day\$", fontSize = 16f, color = COLOR_MUTED
                )
            )
        )
    )
}
