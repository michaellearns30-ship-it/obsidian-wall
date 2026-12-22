package com.michaellearns.obsidianwall.core

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Screen geometry for layers. Pure Kotlin, so it can be unit tested on the JVM.
 * Angles are in degrees. Pixels are screen pixels. Sizes in a Layer are dp.
 */
object Geometry {
    const val HIT_PAD_DP = 10f
    const val HANDLE_PAD_DP = 24f
    const val MIN_DP = 16f
    const val MAX_DP = 1200f

    /** Point in layer space: origin at the layer centre, x to the right, y down. */
    fun toLocal(layer: Layer, px: Float, py: Float, canvasW: Float, canvasH: Float, density: Float): FloatArray {
        val dx = px - layer.x * canvasW
        val dy = py - layer.y * canvasH
        val r = Math.toRadians(-layer.rotation.toDouble())
        val c = cos(r).toFloat()
        val s = sin(r).toFloat()
        return floatArrayOf(dx * c - dy * s, dx * s + dy * c)
    }

    /** The layer under the point, or null. The front layer (last in the list) wins. */
    fun hitTest(
        layers: List<Layer>, px: Float, py: Float, canvasW: Float, canvasH: Float, density: Float,
        padDp: Float = HIT_PAD_DP
    ): Layer? {
        val pad = padDp * density
        for (i in layers.indices.reversed()) {
            val l = layers[i]
            val p = toLocal(l, px, py, canvasW, canvasH, density)
            val hw = l.w * density / 2f + pad
            val hh = l.h * density / 2f + pad
            if (abs(p[0]) <= hw && abs(p[1]) <= hh) return l
        }
        return null
    }

    /** Screen position of the resize handle (the bottom-right corner of the layer box). */
    fun handlePos(layer: Layer, canvasW: Float, canvasH: Float, density: Float): FloatArray {
        val hw = layer.w * density / 2f
        val hh = layer.h * density / 2f
        val r = Math.toRadians(layer.rotation.toDouble())
        val c = cos(r).toFloat()
        val s = sin(r).toFloat()
        return floatArrayOf(
            layer.x * canvasW + hw * c - hh * s,
            layer.y * canvasH + hw * s + hh * c
        )
    }

    fun onHandle(
        layer: Layer, px: Float, py: Float, canvasW: Float, canvasH: Float, density: Float,
        padDp: Float = HANDLE_PAD_DP
    ): Boolean {
        val h = handlePos(layer, canvasW, canvasH, density)
        val pad = padDp * density
        return abs(px - h[0]) <= pad && abs(py - h[1]) <= pad
    }

    /** Move the layer by a drag in pixels. The centre stays inside the canvas. */
    fun move(layer: Layer, dxPx: Float, dyPx: Float, canvasW: Float, canvasH: Float): Layer {
        if (canvasW <= 0f || canvasH <= 0f) return layer
        val nx = (layer.x + dxPx / canvasW).coerceIn(0f, 1f)
        val ny = (layer.y + dyPx / canvasH).coerceIn(0f, 1f)
        // No rounding here: tiny drag steps must add up smoothly.
        return layer.copy(x = nx, y = ny)
    }

    /**
     * Resize the layer by dragging the handle. The drag is in screen pixels;
     * it is projected on the layer's own axes so a rotated layer resizes the right way.
     */
    fun resize(layer: Layer, dxPx: Float, dyPx: Float, density: Float): Layer {
        if (density <= 0f) return layer
        val r = Math.toRadians(layer.rotation.toDouble())
        val c = cos(r).toFloat()
        val s = sin(r).toFloat()
        val localDx = dxPx * c + dyPx * s
        val localDy = -dxPx * s + dyPx * c
        val nw = (layer.w + localDx / density).coerceIn(MIN_DP, MAX_DP)
        val nh = (layer.h + localDy / density).coerceIn(MIN_DP, MAX_DP)
        return layer.copy(w = Wall.round1(nw), h = Wall.round1(nh))
    }

    /** Angle from point 1 to point 2, in degrees, for a two-finger twist. */
    fun angleDeg(x1: Float, y1: Float, x2: Float, y2: Float): Float =
        Math.toDegrees(atan2((y2 - y1).toDouble(), (x2 - x1).toDouble())).toFloat()

    /** Shortest turn from one angle to the other, -180..180. */
    fun angleDelta(fromDeg: Float, toDeg: Float): Float = Wall.normDeg(toDeg - fromDeg)

    fun rotateBy(layer: Layer, deltaDeg: Float): Layer =
        layer.copy(rotation = Wall.normDeg(layer.rotation + deltaDeg))
}
