package com.imfinix.look

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri

object ImageUtil {

    /** Mesma regra do WallpaperEngine: resolução da tela, com um mínimo seguro. */
    fun screenSize(c: Context): Pair<Int, Int> {
        val m = c.resources.displayMetrics
        return Pair(maxOf(m.widthPixels, 720), maxOf(m.heightPixels, 1280))
    }

    private fun exifDegrees(c: Context, uri: Uri): Int {
        return try {
            c.contentResolver.openInputStream(uri)?.use { s ->
                when (ExifInterface(s).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            } ?: 0
        } catch (e: Exception) {
            0
        }
    }

    /** Corta no centro (como um wallpaper) para exatamente w x h. */
    fun crop(src: Bitmap, w: Int, h: Int): Bitmap {
        val scale = maxOf(w.toFloat() / src.width, h.toFloat() / src.height)
        val sw = maxOf(w, Math.round(src.width * scale))
        val sh = maxOf(h, Math.round(src.height * scale))
        val scaled = if (sw == src.width && sh == src.height) src else Bitmap.createScaledBitmap(src, sw, sh, true)
        val x = (sw - w) / 2
        val y = (sh - h) / 2
        return Bitmap.createBitmap(scaled, x, y, w, h)
    }

    /** Lê a foto já girada pelo EXIF e cortada no centro para w x h. Devolve null se não der. */
    fun decodeCropped(c: Context, uri: Uri, w: Int, h: Int): Bitmap? {
        try {
            val bounds = BitmapFactory.Options()
            bounds.inJustDecodeBounds = true
            c.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            val deg = exifDegrees(c, uri)
            val swap = deg == 90 || deg == 270
            val bw = if (swap) bounds.outHeight else bounds.outWidth
            val bh = if (swap) bounds.outWidth else bounds.outHeight
            var sample = 1
            while (bw / (sample * 2) >= w && bh / (sample * 2) >= h) sample *= 2

            val opts = BitmapFactory.Options()
            opts.inSampleSize = sample
            val raw = c.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null
            val upright = if (deg != 0) {
                val m = Matrix()
                m.postRotate(deg.toFloat())
                Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true)
            } else {
                raw
            }
            return crop(upright, w, h)
        } catch (e: Exception) {
            return null
        } catch (e: OutOfMemoryError) {
            return null
        }
    }
}
