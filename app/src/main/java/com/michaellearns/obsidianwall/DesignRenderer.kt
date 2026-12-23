package com.michaellearns.obsidianwall

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.michaellearns.obsidianwall.core.COLOR_BG
import com.michaellearns.obsidianwall.core.Design
import com.michaellearns.obsidianwall.core.Formula
import com.michaellearns.obsidianwall.core.FormulaData
import com.michaellearns.obsidianwall.core.FrameState
import com.michaellearns.obsidianwall.core.Layer
import com.michaellearns.obsidianwall.core.LayerType
import com.michaellearns.obsidianwall.core.Look
import com.michaellearns.obsidianwall.core.ShapeKind
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Draws a design on any canvas. Used by the editor preview and by the live
 * wallpaper, so both always show the same picture.
 * [frame] is the animated state of each layer and of the glow at this moment; null
 * draws the plain, unanimated design.
 */
class DesignRenderer {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val ringRect = RectF()
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bgPaint = Paint().apply { color = COLOR_BG.toInt() }
    private val dst = RectF()
    private val triPath = Path()

    fun draw(
        canvas: Canvas, design: Design, w: Float, h: Float, density: Float,
        data: FormulaData, timeMs: Long, images: ImageCache?, frame: FrameState? = null
    ) {
        if (w <= 0f || h <= 0f) return
        canvas.drawRect(0f, 0f, w, h, bgPaint)
        val glowMul = frame?.glowMul ?: 1f
        if (design.ambient) drawAmbient(canvas, design.ambientColor, w, h, timeMs, glowMul)
        for (layer in design.layers) drawLayer(canvas, layer, w, h, density, data, images, frame?.looks?.get(layer.id))
    }

    /** Three soft blobs that drift very slowly. Cheap to draw at 15 frames a second. */
    private fun drawAmbient(canvas: Canvas, ambientColor: Long, w: Float, h: Float, timeMs: Long, glowMul: Float = 1f) {
        val t = timeMs / 1000.0
        val g = glowMul.coerceIn(0.2f, 1f)
        blob(canvas, w * (0.25 + 0.20 * sin(t * 0.11)).toFloat(), h * (0.28 + 0.10 * cos(t * 0.09)).toFloat(),
            w * (0.62 + 0.08 * sin(t * 0.07)).toFloat(), ambientColor, (44 * g).toInt())
        blob(canvas, w * (0.78 + 0.16 * cos(t * 0.08)).toFloat(), h * (0.62 + 0.12 * sin(t * 0.10)).toFloat(),
            w * 0.66f, ambientColor, (30 * g).toInt())
        blob(canvas, w * (0.50 + 0.28 * sin(t * 0.06 + 1.3)).toFloat(), h * (0.86 + 0.06 * cos(t * 0.07 + 0.5)).toFloat(),
            w * 0.72f, 0xFF3A4C6EL, (20 * g).toInt())
    }

    private fun blob(canvas: Canvas, cx: Float, cy: Float, radius: Float, color: Long, alpha: Int) {
        if (radius <= 1f) return
        val rgb = color.toInt() and 0x00FFFFFF
        val a = alpha.coerceIn(0, 255)
        val shader = RadialGradient(
            cx, cy, radius,
            intArrayOf((a shl 24) or rgb, ((a * 45 / 100) shl 24) or rgb, 0x00000000),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        glowPaint.shader = shader
        canvas.drawCircle(cx, cy, radius, glowPaint)
        glowPaint.shader = null
    }

    private fun drawLayer(
        canvas: Canvas, layer: Layer, w: Float, h: Float, density: Float,
        data: FormulaData, images: ImageCache?, look: Look?
    ) {
        val on = look != null && look.active
        val alphaMul = if (on) look!!.alphaMul.coerceIn(0f, 1f) else 1f
        val alpha = (layer.opacity.coerceIn(0f, 1f) * alphaMul * 255f).toInt()
        if (alpha <= 0) return
        val cx = layer.x * w + (if (on) look!!.dxPx else 0f)
        val cy = layer.y * h + (if (on) look!!.dyPx else 0f)
        val pw = layer.w * density
        val ph = layer.h * density

        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(layer.rotation + (if (on) look!!.rotDelta else 0f))
        val scale = if (on) look!!.scale else 1f
        if (scale != 1f && scale > 0f) canvas.scale(scale, scale)

        when (layer.type) {
            LayerType.TEXT -> {
                textPaint.textSize = layer.fontSize * density
                textPaint.typeface = if (layer.bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                textPaint.textAlign = Paint.Align.CENTER
                textPaint.color = layer.color.toInt()
                textPaint.alpha = alpha
                val s = Formula.render(layer.text, data)
                if (s.isNotEmpty()) {
                    val fm = textPaint.fontMetrics
                    canvas.drawText(s, 0f, -(fm.ascent + fm.descent) / 2f, textPaint)
                }
            }
            LayerType.SHAPE -> {
                fill.color = layer.color.toInt()
                fill.alpha = alpha
                val l = -pw / 2f
                val t = -ph / 2f
                val r = pw / 2f
                val b = ph / 2f
                when (layer.shape) {
                    ShapeKind.RECT -> canvas.drawRect(l, t, r, b, fill)
                    ShapeKind.ROUNDED -> {
                        val cr = min(pw, ph) * 0.24f
                        canvas.drawRoundRect(l, t, r, b, cr, cr, fill)
                    }
                    ShapeKind.CIRCLE -> canvas.drawOval(l, t, r, b, fill)
                    ShapeKind.TRIANGLE -> {
                        triPath.reset()
                        triPath.moveTo(0f, t)
                        triPath.lineTo(r, b)
                        triPath.lineTo(l, b)
                        triPath.close()
                        canvas.drawPath(triPath, fill)
                    }
                    ShapeKind.LINE -> {
                        val cr = ph / 2f
                        canvas.drawRoundRect(l, t, r, b, cr, cr, fill)
                    }
                }
            }
            LayerType.ICON -> {
                textPaint.textSize = layer.fontSize * density
                textPaint.typeface = Typeface.DEFAULT
                textPaint.textAlign = Paint.Align.CENTER
                textPaint.color = layer.color.toInt()
                textPaint.alpha = alpha
                if (layer.text.isNotEmpty()) {
                    val fm = textPaint.fontMetrics
                    canvas.drawText(layer.text, 0f, -(fm.ascent + fm.descent) / 2f, textPaint)
                }
            }
            LayerType.IMAGE -> {
                val bmp: Bitmap? = images?.get(layer.imageUri)
                if (bmp != null && bmp.width > 0 && bmp.height > 0) {
                    // Centre-crop the picture into the layer box.
                    val boxW = pw
                    val boxH = ph
                    val scaleBmp = max(boxW / bmp.width, boxH / bmp.height)
                    val visW = boxW / scaleBmp
                    val visH = boxH / scaleBmp
                    val left = (bmp.width - visW) / 2f
                    val top = (bmp.height - visH) / 2f
                    dst.set(-boxW / 2f, -boxH / 2f, boxW / 2f, boxH / 2f)
                    val src = Rect(
                        left.toInt().coerceIn(0, bmp.width - 1),
                        top.toInt().coerceIn(0, bmp.height - 1),
                        (left + visW).toInt().coerceIn(1, bmp.width),
                        (top + visH).toInt().coerceIn(1, bmp.height)
                    )
                    bitmapPaint.alpha = alpha
                    canvas.save()
                    canvas.clipRect(dst)
                    canvas.drawBitmap(bmp, src, dst, bitmapPaint)
                    canvas.restore()
                } else {
                    stroke.color = Ui.DIM
                    stroke.alpha = alpha
                    stroke.strokeWidth = 2f * density
                    val l = -pw / 2f
                    val t = -ph / 2f
                    val r = pw / 2f
                    val b = ph / 2f
                    val cr = 12f * density
                    canvas.drawRoundRect(l, t, r, b, cr, cr, stroke)
                    val mid = 18f * density
                    canvas.drawLine(-mid, 0f, mid, 0f, stroke)
                    canvas.drawLine(0f, -mid, 0f, mid, stroke)
                }
            }
            LayerType.PROGRESS -> {
                val frac = Formula.progress(layer.value, data)
                if (layer.shape == ShapeKind.CIRCLE) {
                    // Ring: a round track with a round-ended arc for the value.
                    val sw = max(4f * density, min(pw, ph) * 0.12f)
                    val radius = max(1f, min(pw, ph) / 2f - sw / 2f)
                    ringPaint.strokeWidth = sw
                    ringPaint.color = layer.trackColor.toInt()
                    ringPaint.alpha = alpha
                    canvas.drawCircle(0f, 0f, radius, ringPaint)
                    if (frac > 0f) {
                        ringPaint.color = layer.color.toInt()
                        ringPaint.alpha = alpha
                        ringRect.set(-radius, -radius, radius, radius)
                        canvas.drawArc(ringRect, -90f, 360f * frac.coerceIn(0f, 1f), false, ringPaint)
                    }
                } else {
                    val radius = ph / 2f
                    fill.color = layer.trackColor.toInt()
                    fill.alpha = alpha
                    canvas.drawRoundRect(-pw / 2f, -ph / 2f, pw / 2f, ph / 2f, radius, radius, fill)
                    if (frac > 0f) {
                        var fw = pw * frac
                        if (fw < ph) fw = min(ph, pw)
                        fill.color = layer.color.toInt()
                        fill.alpha = alpha
                        canvas.drawRoundRect(-pw / 2f, -ph / 2f, -pw / 2f + fw, ph / 2f, radius, radius, fill)
                    }
                }
            }
        }
        canvas.restore()
    }
}
