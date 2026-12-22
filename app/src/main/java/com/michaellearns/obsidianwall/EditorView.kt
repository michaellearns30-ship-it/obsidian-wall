package com.michaellearns.obsidianwall

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.SystemClock
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.michaellearns.obsidianwall.core.AnimEnv
import com.michaellearns.obsidianwall.core.AnimRuntime
import com.michaellearns.obsidianwall.core.Design
import com.michaellearns.obsidianwall.core.FrameState
import com.michaellearns.obsidianwall.core.Geometry
import com.michaellearns.obsidianwall.core.Layer
import com.michaellearns.obsidianwall.core.Wall
import com.michaellearns.obsidianwall.wall.Watch
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.atan2

/**
 * Shows a design the way the wallpaper shows it (same aspect ratio as the phone screen).
 * In the editor it also handles touch: tap to select, drag to move, corner handle to
 * resize and a two-finger twist to rotate. In the layer screen it is a passive preview.
 * It plays the layer animations while it is on screen, at the same modest frame rate
 * as the wallpaper, and stops when it is hidden.
 */
class EditorView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    interface Listener {
        fun onSelection(id: String?)
        fun onDesignChanged(design: Design)
    }

    var listener: Listener? = null
    var interactive: Boolean = true

    private val density = resources.displayMetrics.density
    private val renderer = DesignRenderer()
    private val data = WallData(context)
    private val images = ImageCache(context)
    private val runtime = AnimRuntime()
    private val tick = object : Runnable {
        override fun run() {
            invalidate()
            postDelayed(this, PREVIEW_FRAME_MS)
        }
    }
    private val canvasRect = RectF()
    private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Ui.CRIMSON_BRIGHT
        strokeWidth = 2f * density
    }
    private val handleFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Ui.CRIMSON_BRIGHT }
    private val handleStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Ui.CREAM
        strokeWidth = 1.5f * density
    }

    private var design = Design()
    private var selectedId: String? = null
    private var screenAspect = 2.2f

    companion object {
        /** The preview runs at the same modest rate as the wallpaper: about 15 frames a second. */
        const val PREVIEW_FRAME_MS = 66L
    }

    private enum class Mode { NONE, DRAG, RESIZE, ROTATE }
    private var mode = Mode.NONE
    private var activeId: String? = null
    private var lastX = 0f
    private var lastY = 0f
    private var downX = 0f
    private var downY = 0f
    private var lastAngle = 0f

    /** Screen height divided by screen width, so the preview matches the home screen. */
    fun setScreenAspect(aspect: Float) {
        screenAspect = if (aspect > 0.8f && aspect < 4f) aspect else 2.2f
        recomputeRect()
    }

    fun setDesign(d: Design, selected: String?) {
        design = d
        selectedId = selected
        val keep = d.layers.map { it.imageUri }.filter { it.isNotBlank() }.toSet()
        images.keep(keep)
        invalidate()
    }

    private fun recomputeRect() {
        val vw = width.toFloat()
        val vh = height.toFloat()
        if (vw <= 0f || vh <= 0f) return
        var cw = vw
        var ch = cw * screenAspect
        if (ch > vh) {
            ch = vh
            cw = ch / screenAspect
        }
        val left = (vw - cw) / 2f
        val top = (vh - ch) / 2f
        canvasRect.set(left, top, left + cw, top + ch)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        recomputeRect()
    }

    // The preview plays the animations while it is on screen, and stops when it is not.
    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        runtime.reset()
        removeCallbacks(tick)
        if (windowVisibility == VISIBLE) postDelayed(tick, PREVIEW_FRAME_MS)
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(tick)
        super.onDetachedFromWindow()
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        removeCallbacks(tick)
        if (visibility == VISIBLE) {
            runtime.reset()
            postDelayed(tick, PREVIEW_FRAME_MS)
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val rect = canvasRect
        if (rect.width() <= 1f || rect.height() <= 1f) return
        val cw = rect.width()
        val ch = rect.height()
        canvas.save()
        canvas.translate(rect.left, rect.top)
        canvas.clipRect(0f, 0f, cw, ch)
        val now = System.currentTimeMillis()
        val snap = data.snapshot(now)
        val cal = Calendar.getInstance()
        val env = AnimEnv(
            hour = cal.get(Calendar.HOUR_OF_DAY),
            minute = cal.get(Calendar.MINUTE),
            batt = snap.batt,
            charging = snap.charging,
            foregroundPkg = Watch.foregroundPkg,
            musicPlaying = Watch.musicPlaying,
            accessOn = Watch.connected
        )
        val frame: FrameState = runtime.frame(
            design, SystemClock.elapsedRealtime(), env, cw, ch, density, previewTap = true
        )
        renderer.draw(canvas, design, cw, ch, density, snap, SystemClock.elapsedRealtime(), images, frame)
        if (interactive) {
            val l = Wall.find(design, selectedId)
            if (l != null) drawSelection(canvas, l, cw, ch)
        }
        canvas.restore()
    }

    private fun drawSelection(canvas: Canvas, l: Layer, cw: Float, ch: Float) {
        canvas.save()
        canvas.translate(l.x * cw, l.y * ch)
        canvas.rotate(l.rotation)
        val pw = l.w * density
        val ph = l.h * density
        val pad = 4f * density
        canvas.drawRect(-pw / 2f - pad, -ph / 2f - pad, pw / 2f + pad, ph / 2f + pad, outlinePaint)
        val hs = 12f * density
        canvas.drawRoundRect(pw / 2f - hs, ph / 2f - hs, pw / 2f + hs, ph / 2f + hs, 4f * density, 4f * density, handleFill)
        canvas.drawRoundRect(pw / 2f - hs, ph / 2f - hs, pw / 2f + hs, ph / 2f + hs, 4f * density, 4f * density, handleStroke)
        canvas.restore()
    }

    private fun updateActive(block: (Layer) -> Layer) {
        val id = activeId ?: return
        val cur = Wall.find(design, id) ?: return
        val next = block(cur)
        if (next == cur) return
        design = Wall.replace(design, next)
        listener?.onDesignChanged(design)
        invalidate()
    }

    private fun angleOf(e: MotionEvent): Float {
        val x0 = e.getX(0) - canvasRect.left
        val y0 = e.getY(0) - canvasRect.top
        val x1 = e.getX(1) - canvasRect.left
        val y1 = e.getY(1) - canvasRect.top
        return Math.toDegrees(atan2((y1 - y0).toDouble(), (x1 - x0).toDouble())).toFloat()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!interactive) return false
        val cw = canvasRect.width()
        val ch = canvasRect.height()
        if (cw <= 1f) return false
        val x = event.x - canvasRect.left
        val y = event.y - canvasRect.top

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = x
                downY = y
                lastX = x
                lastY = y
                val sel = Wall.find(design, selectedId)
                if (sel != null && Geometry.onHandle(sel, x, y, cw, ch, density)) {
                    mode = Mode.RESIZE
                    activeId = sel.id
                } else {
                    val hit = Geometry.hitTest(design.layers, x, y, cw, ch, density)
                    if (hit != null) {
                        if (hit.id != selectedId) {
                            selectedId = hit.id
                            listener?.onSelection(hit.id)
                            invalidate()
                        }
                        mode = Mode.DRAG
                        activeId = hit.id
                    } else {
                        if (selectedId != null) {
                            selectedId = null
                            listener?.onSelection(null)
                            invalidate()
                        }
                        mode = Mode.NONE
                    }
                }
                return true
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                val sel = Wall.find(design, selectedId)
                if (sel != null && event.pointerCount >= 2) {
                    mode = Mode.ROTATE
                    activeId = sel.id
                    lastAngle = angleOf(event)
                }
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (mode == Mode.NONE || activeId == null) return true
                if (mode == Mode.ROTATE) {
                    if (event.pointerCount < 2) return true
                    val a = angleOf(event)
                    val delta = Geometry.angleDelta(lastAngle, a)
                    lastAngle = a
                    updateActive { Geometry.rotateBy(it, delta) }
                    return true
                }
                val dx = x - lastX
                val dy = y - lastY
                lastX = x
                lastY = y
                if (mode == Mode.DRAG) {
                    updateActive { Geometry.move(it, dx, dy, cw, ch) }
                } else if (mode == Mode.RESIZE) {
                    updateActive { Geometry.resize(it, dx, dy, density) }
                }
                return true
            }
            MotionEvent.ACTION_POINTER_UP -> {
                // Fingers changed; stop the current gesture so the layer does not jump.
                mode = Mode.NONE
                activeId = null
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                mode = Mode.NONE
                activeId = null
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
