package com.michaellearns.obsidianwall

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri

/** Small memory cache for picked images. Decodes down-sampled so memory stays low. */
class ImageCache(private val context: Context) {
    private val cache = HashMap<String, Bitmap?>()
    private val maxPx = 1400

    fun get(uri: String): Bitmap? {
        if (uri.isBlank()) return null
        if (cache.containsKey(uri)) return cache[uri]
        val bmp = try {
            load(uri)
        } catch (e: Exception) {
            null
        }
        cache[uri] = bmp
        return bmp
    }

    private fun load(uri: String): Bitmap? {
        val parsed = Uri.parse(uri)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(parsed)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val w = bounds.outWidth
        val h = bounds.outHeight
        if (w <= 0 || h <= 0) {
            return context.contentResolver.openInputStream(parsed)?.use { BitmapFactory.decodeStream(it) }
        }
        var sample = 1
        while (w / sample > maxPx * 2 || h / sample > maxPx * 2) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return context.contentResolver.openInputStream(parsed)?.use { BitmapFactory.decodeStream(it, null, opts) }
    }

    /** Drops images that are no longer used by the design. */
    fun keep(uris: Set<String>) {
        cache.keys.retainAll(uris)
    }

    fun clear() {
        cache.clear()
    }
}
