package com.michaellearns.obsidianwall.wall

import android.content.SharedPreferences
import android.graphics.Canvas
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.view.MotionEvent
import android.view.SurfaceHolder
import com.michaellearns.obsidianwall.DesignRenderer
import com.michaellearns.obsidianwall.DesignStore
import com.michaellearns.obsidianwall.ImageCache
import com.michaellearns.obsidianwall.WallData
import com.michaellearns.obsidianwall.core.Design
import com.michaellearns.obsidianwall.core.Geometry

/**
 * The live wallpaper. It draws the stored design behind the home screen icons.
 *
 * Battery-friendly on purpose:
 * - It draws about 15 frames a second while the home screen is visible.
 * - It stops all drawing when it is not visible.
 * - It holds no wake lock and needs no permission.
 * - Battery and Wi-Fi are read at most every 1.5 seconds.
 */
class ObsidianWallService : WallpaperService() {
    override fun onCreateEngine(): Engine = WallEngine()

    inner class WallEngine : Engine(), SharedPreferences.OnSharedPreferenceChangeListener {
        private val handler = Handler(Looper.getMainLooper())
        private val renderer = DesignRenderer()
        private val tick = object : Runnable {
            override fun run() {
                if (!visible) return
                drawFrame()
                handler.postDelayed(this, FRAME_MS)
            }
        }
        private lateinit var store: DesignStore
        private lateinit var data: WallData
        private lateinit var images: ImageCache
        private var design: Design = Design()
        private var visible = false
        private var width = 0
        private var height = 0
        private var downX = 0f
        private var downY = 0f
        private var downAt = 0L

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            setTouchEventsEnabled(true)
            store = DesignStore(this@ObsidianWallService)
            data = WallData(this@ObsidianWallService)
            images = ImageCache(this@ObsidianWallService)
            design = store.current()
            keepImages()
            store.register(this)
        }

        override fun onDestroy() {
            handler.removeCallbacks(tick)
            if (::store.isInitialized) store.unregister(this)
            if (::images.isInitialized) images.clear()
            super.onDestroy()
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, w: Int, h: Int) {
            super.onSurfaceChanged(holder, format, w, h)
            width = w
            height = h
            drawFrame()
        }

        override fun onVisibilityChanged(isVisible: Boolean) {
            visible = isVisible
            handler.removeCallbacks(tick)
            if (isVisible) {
                drawFrame()
                handler.postDelayed(tick, FRAME_MS)
            }
        }

        override fun onSharedPreferenceChanged(sp: SharedPreferences?, key: String?) {
            if (key != null && key != DesignStore.KEY_CURRENT) return
            design = store.current()
            keepImages()
            if (visible) drawFrame()
        }

        private fun keepImages() {
            images.keep(design.layers.map { it.imageUri }.filter { it.isNotBlank() }.toSet())
        }

        private fun drawFrame() {
            if (width <= 0 || height <= 0) return
            var canvas: Canvas? = null
            try {
                val h = surfaceHolder ?: return
                canvas = h.lockCanvas() ?: return
                renderer.draw(
                    canvas, design, width.toFloat(), height.toFloat(),
                    resources.displayMetrics.density,
                    data.snapshot(System.currentTimeMillis()), SystemClock.elapsedRealtime(), images
                )
            } catch (e: Exception) {
                // Surface went away; the next visibility change starts drawing again.
            } finally {
                if (canvas != null) {
                    try {
                        surfaceHolder?.unlockCanvasAndPost(canvas)
                    } catch (e: Exception) {
                        // Ignore a surface that is already gone.
                    }
                }
            }
        }

        override fun onTouchEvent(event: MotionEvent) {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.x
                    downY = event.y
                    downAt = SystemClock.uptimeMillis()
                }
                MotionEvent.ACTION_UP -> {
                    val slop = 24f * resources.displayMetrics.density
                    val dx = event.x - downX
                    val dy = event.y - downY
                    val quick = SystemClock.uptimeMillis() - downAt < 800L
                    if (quick && dx * dx + dy * dy <= slop * slop) runTap(event.x, event.y)
                }
            }
        }

        private fun runTap(x: Float, y: Float) {
            if (width <= 0 || height <= 0) return
            val hit = Geometry.hitTest(
                design.layers, x, y, width.toFloat(), height.toFloat(),
                resources.displayMetrics.density, padDp = 4f
            ) ?: return
            WallActions.run(this@ObsidianWallService, hit.action)
        }
    }

    companion object {
        /** About 15 frames a second: smooth enough for a slow glow, cheap on battery. */
        const val FRAME_MS = 66L
    }
}
