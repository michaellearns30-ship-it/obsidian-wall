package com.michaellearns.obsidianwall.core

import java.util.UUID
import kotlin.math.abs

/** What a layer draws. */
enum class LayerType {
    TEXT, SHAPE, IMAGE, PROGRESS, ICON;

    companion object {
        fun parse(raw: String?): LayerType? =
            values().firstOrNull { it.name.equals(raw, ignoreCase = true) }
    }
}

enum class ShapeKind {
    RECT, ROUNDED, CIRCLE, TRIANGLE, LINE;

    companion object {
        fun parse(raw: String?): ShapeKind =
            values().firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: RECT
    }
}

enum class TapKind {
    NONE, APP, URL, MUSIC;

    companion object {
        fun parse(raw: String?): TapKind =
            values().firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NONE
    }
}

/** What happens when the layer is tapped on the home screen. */
data class TapAction(val kind: TapKind = TapKind.NONE, val value: String = "") {
    val isSet: Boolean get() = kind != TapKind.NONE && value.isNotBlank()

    companion object {
        val NONE = TapAction()
    }
}

/**
 * One item in a wallpaper design.
 *
 * [x] and [y] are the layer centre as a fraction of the canvas (0..1).
 * [w] and [h] are the box size in dp. [rotation] is in degrees. [opacity] is 0..1.
 * [color] and [trackColor] are ARGB stored as a Long (0xFFRRGGBB).
 * [animation] is null when the layer has no motion (the v0.1.0 look).
 */
data class Layer(
    val id: String,
    val type: LayerType,
    val x: Float = 0.5f,
    val y: Float = 0.5f,
    val w: Float = 140f,
    val h: Float = 60f,
    val rotation: Float = 0f,
    val opacity: Float = 1f,
    val color: Long = COLOR_CREAM,
    val text: String = "",
    val fontSize: Float = 32f,
    val bold: Boolean = false,
    val shape: ShapeKind = ShapeKind.RECT,
    val imageUri: String = "",
    val value: String = "\$batt\$",
    val trackColor: Long = COLOR_TRACK,
    val action: TapAction = TapAction.NONE,
    val animation: Anim? = null
) {
    /** Short name for the layer list in the editor. */
    fun title(): String = when (type) {
        LayerType.TEXT -> "TEXT  " + short(text.ifBlank { "(empty)" })
        LayerType.SHAPE -> "SHAPE  " + shape.name
        LayerType.IMAGE -> "IMAGE"
        LayerType.PROGRESS -> (if (shape == ShapeKind.CIRCLE) "RING  " else "BAR  ") + short(value.ifBlank { "(empty)" })
        LayerType.ICON -> "ICON  " + short(text.ifBlank { "(empty)" })
    }

    private fun short(s: String): String =
        if (s.length <= 18) s else s.substring(0, 17) + "\u2026"
}

/** A whole wallpaper: the black canvas, the slow glow and the layers (back to front). */
data class Design(
    val name: String = "Untitled",
    val layers: List<Layer> = emptyList(),
    val ambient: Boolean = true,
    val ambientColor: Long = COLOR_CRIMSON
)

/** A named design. Built-in presets cannot be deleted. */
data class Preset(
    val name: String,
    val design: Design,
    val builtin: Boolean = false
)

/** Colors shared by the editor and the wallpaper. ARGB as Long. */
const val COLOR_BG = 0xFF050507L
const val COLOR_CREAM = 0xFFFFF6E6L
const val COLOR_WHITE = 0xFFFFFFFFL
const val COLOR_MUTED = 0xFF9A9488L
const val COLOR_DIM = 0xFF6E6A62L
const val COLOR_CRIMSON = 0xFF9E2A2BL
const val COLOR_CRIMSON_BRIGHT = 0xFFC13B3CL
const val COLOR_DEEP_RED = 0xFF4A1416L
const val COLOR_SLATE = 0xFF141418L
const val COLOR_TRACK = 0xFF2A2A32L
const val COLOR_GREEN = 0xFF4C9A62L
const val COLOR_BLUE = 0xFF4A6FA5L
const val COLOR_GOLD = 0xFFD4A24CL
const val COLOR_BLACK = 0xFF000000L

/** The colors offered in the editor color rows. */
val SWATCHES: List<Long> = listOf(
    COLOR_CREAM, COLOR_WHITE, COLOR_MUTED, COLOR_CRIMSON, COLOR_CRIMSON_BRIGHT, COLOR_DEEP_RED,
    COLOR_SLATE, COLOR_TRACK, COLOR_BLACK, COLOR_GREEN, COLOR_BLUE, COLOR_GOLD
)

const val MIN_SIZE_DP = 2f
const val MAX_SIZE_DP = 2400f
const val MIN_FONT_SP = 8f
const val MAX_FONT_SP = 200f
const val MAX_LAYERS = 40

/** The built-in symbols an ICON layer can show. Tap one in the layer screen. */
val ICON_GLYPHS: List<String> = listOf(
    "\u2605", "\u2606", "\u2665", "\u2661", "\u263E", "\u2600", "\u2601", "\u2602",
    "\u266A", "\u266B", "\u2669", "\u26A1", "\u2709", "\u260E", "\u2699", "\u2691",
    "\u25B6", "\u23F8", "\u23ED", "\u23EE", "\u23F9", "\u25B2", "\u25BC", "\u25C0",
    "\u25CF", "\u25CB", "\u25A0", "\u25A1", "\u2713", "\u2715", "\u2795", "\u23F0"
)

/** Rules that keep a design in one fixed format. Pure Kotlin. */
object Wall {
    const val DEFAULT_W = 200f
    const val DEFAULT_H = 80f

    fun newId(): String = UUID.randomUUID().toString().replace("-", "").substring(0, 10)

    fun cleanLayer(layer: Layer): Layer = layer.copy(
        x = layer.x.coerceIn(0f, 1f),
        y = layer.y.coerceIn(0f, 1f),
        w = layer.w.coerceIn(MIN_SIZE_DP, MAX_SIZE_DP),
        h = layer.h.coerceIn(MIN_SIZE_DP, MAX_SIZE_DP),
        rotation = normDeg(layer.rotation),
        opacity = layer.opacity.coerceIn(0f, 1f),
        fontSize = layer.fontSize.coerceIn(MIN_FONT_SP, MAX_FONT_SP),
        action = if (layer.action.kind == TapKind.NONE) TapAction.NONE else layer.action,
        animation = layer.animation?.let { Anims.clean(it) }
    )

    fun cleanDesign(design: Design): Design = design.copy(
        layers = design.layers.take(MAX_LAYERS).map { cleanLayer(it) }
    )

    fun normDeg(deg: Float): Float {
        var d = deg % 360f
        if (d > 180f) d -= 360f
        if (d < -180f) d += 360f
        return round1(d)
    }

    fun round1(v: Float): Float = Math.round(v * 10f) / 10f

    // ---- layer list edits (index 0 is the back, the last index is the front) ----

    fun add(design: Design, layer: Layer): Design {
        if (design.layers.size >= MAX_LAYERS) return design
        return design.copy(layers = design.layers + cleanLayer(layer))
    }

    fun replace(design: Design, layer: Layer): Design =
        design.copy(layers = design.layers.map { if (it.id == layer.id) cleanLayer(layer) else it })

    fun remove(design: Design, id: String): Design =
        design.copy(layers = design.layers.filterNot { it.id == id })

    fun find(design: Design, id: String?): Layer? =
        if (id == null) null else design.layers.firstOrNull { it.id == id }

    /** Move one step toward the front (drawn later, so on top). Stays put when already on top. */
    fun bringForward(design: Design, id: String): Design {
        val i = design.layers.indexOfFirst { it.id == id }
        if (i < 0 || i >= design.layers.size - 1) return design
        val list = design.layers.toMutableList()
        val item = list.removeAt(i)
        list.add(i + 1, item)
        return design.copy(layers = list)
    }

    /** Move one step toward the back (drawn earlier, so behind). Stays put when already at the back. */
    fun sendBack(design: Design, id: String): Design {
        val i = design.layers.indexOfFirst { it.id == id }
        if (i <= 0) return design
        val list = design.layers.toMutableList()
        val item = list.removeAt(i)
        list.add(i - 1, item)
        return design.copy(layers = list)
    }

    // ---- new layers for the Add buttons ----

    fun newText(y: Float = 0.35f): Layer = Layer(
        id = newId(), type = LayerType.TEXT, x = 0.5f, y = y,
        w = 300f, h = 90f, text = "\$time\$", fontSize = 56f, bold = true, color = COLOR_CREAM
    )

    fun newShape(x: Float = 0.5f, y: Float = 0.5f): Layer = Layer(
        id = newId(), type = LayerType.SHAPE, x = x, y = y,
        w = 160f, h = 160f, shape = ShapeKind.ROUNDED, color = COLOR_CRIMSON, opacity = 0.9f
    )

    fun newImage(x: Float = 0.5f, y: Float = 0.5f): Layer = Layer(
        id = newId(), type = LayerType.IMAGE, x = x, y = y,
        w = 200f, h = 200f, color = COLOR_WHITE
    )

    fun newBar(y: Float = 0.55f): Layer = Layer(
        id = newId(), type = LayerType.PROGRESS, x = 0.5f, y = y,
        w = 240f, h = 14f, value = "\$batt\$", color = COLOR_CRIMSON, trackColor = COLOR_TRACK
    )

    fun newIcon(x: Float = 0.5f, y: Float = 0.5f): Layer = Layer(
        id = newId(), type = LayerType.ICON, x = x, y = y,
        w = 90f, h = 90f, text = ICON_GLYPHS[0], fontSize = 56f, color = COLOR_CREAM
    )

    /** Next free spot for a newly added layer, so new layers do not all land on one point. */
    fun nextSpot(design: Design, baseY: Float): Pair<Float, Float> {
        val n = design.layers.size
        val x = 0.5f + ((n % 3) - 1) * 0.08f
        val y = (baseY + (n % 4) * 0.05f).coerceIn(0.1f, 0.9f)
        return x to y
    }

    fun sameColor(a: Long, b: Long): Boolean = abs((a and 0xFFFFFFFFL) - (b and 0xFFFFFFFFL)) == 0L
}
