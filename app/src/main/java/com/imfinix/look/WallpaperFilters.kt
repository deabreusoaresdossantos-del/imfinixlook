package com.imfinix.look

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader

object WallpaperFilters {

    /**
     * blur 0..20, dim 0..80 (%), sat 0..200 (100 = normal), vignette 0..100 (%),
     * duo = duotone usando as cores c1 (sombras) e c2 (luzes).
     */
    data class Params(
        val blur: Int,
        val dim: Int,
        val sat: Int,
        val vignette: Int,
        val duo: Boolean,
        val c1: Int,
        val c2: Int
    )

    fun apply(src: Bitmap, p: Params): Bitmap {
        val w = src.width
        val h = src.height

        var base: Bitmap = src
        if (p.blur > 0) base = blurred(src, p.blur)

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        if (!p.duo && p.sat != 100) {
            val cm = ColorMatrix()
            cm.setSaturation(p.sat / 100f)
            paint.colorFilter = ColorMatrixColorFilter(cm)
        }
        canvas.drawBitmap(base, 0f, 0f, paint)

        if (p.duo) {
            val dark = Ui.blend(p.c1, Color.BLACK, 0.22f)
            val light = Ui.blend(p.c2, Color.WHITE, 0.55f)
            duotoneInPlace(out, dark, light)
        }

        if (p.dim > 0) {
            val alpha = (p.dim * 2.55f).toInt().coerceIn(0, 204)
            canvas.drawColor(Color.argb(alpha, 0, 0, 0))
        }

        if (p.vignette > 0) {
            val cx = w / 2f
            val cy = h / 2f
            val radius = Math.hypot(cx.toDouble(), cy.toDouble()).toFloat()
            val edge = Color.argb((p.vignette * 2.2f).toInt().coerceIn(0, 220), 0, 0, 0)
            val shader = RadialGradient(
                cx, cy, radius,
                intArrayOf(Color.TRANSPARENT, edge),
                floatArrayOf(0.45f, 1f),
                Shader.TileMode.CLAMP
            )
            val vp = Paint()
            vp.shader = shader
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), vp)
        }
        return out
    }

    /** Desfoque rápido: reduz bastante e amplia de volta (em duas etapas, para ficar suave). */
    private fun blurred(src: Bitmap, amount: Int): Bitmap {
        val w = src.width
        val h = src.height
        val factor = 1f + amount * 0.45f
        val sw = maxOf(8, (w / factor).toInt())
        val sh = maxOf(8, (h / factor).toInt())
        val small = Bitmap.createScaledBitmap(src, sw, sh, true)
        val mid = Bitmap.createScaledBitmap(small, maxOf(4, sw / 2), maxOf(4, sh / 2), true)
        return Bitmap.createScaledBitmap(mid, w, h, true)
    }

    private fun duotoneInPlace(bmp: Bitmap, dark: Int, light: Int) {
        val w = bmp.width
        val h = bmp.height
        val px = IntArray(w * h)
        bmp.getPixels(px, 0, w, 0, 0, w, h)
        val dr = Color.red(dark)
        val dg = Color.green(dark)
        val db = Color.blue(dark)
        val lr = Color.red(light)
        val lg = Color.green(light)
        val lb = Color.blue(light)
        for (i in px.indices) {
            val p = px[i]
            val l = (0.299f * Color.red(p) + 0.587f * Color.green(p) + 0.114f * Color.blue(p)) / 255f
            val r = (dr + (lr - dr) * l).toInt().coerceIn(0, 255)
            val g = (dg + (lg - dg) * l).toInt().coerceIn(0, 255)
            val b = (db + (lb - db) * l).toInt().coerceIn(0, 255)
            px[i] = Color.argb(255, r, g, b)
        }
        bmp.setPixels(px, 0, w, 0, 0, w, h)
    }
}
