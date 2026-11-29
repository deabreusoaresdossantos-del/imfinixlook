package com.imfinix.look

import android.graphics.Bitmap
import android.graphics.Color

/**
 * Extrai duas cores vivas de uma foto (principal e secundária) para virar um tema.
 * Sem bibliotecas: reduz a foto, agrupa os tons (hue) em 24 faixas e escolhe as mais fortes.
 */
object PhotoPalette {

    private const val BINS = 24

    fun extract(src: Bitmap): Pair<Int, Int> {
        val small = Bitmap.createScaledBitmap(src, 48, 48, true)
        val weights = FloatArray(BINS)
        val hsv = FloatArray(3)
        for (y in 0 until small.height) {
            for (x in 0 until small.width) {
                Color.colorToHSV(small.getPixel(x, y), hsv)
                // ignora cinzas e quase-pretos: não dão cor ao tema
                if (hsv[1] < 0.22f || hsv[2] < 0.18f) continue
                val bin = ((hsv[0] / 360f) * BINS).toInt().coerceIn(0, BINS - 1)
                weights[bin] += hsv[1] * hsv[2]
            }
        }
        if (small !== src) small.recycle()

        // suaviza com os vizinhos para não depender de um único degrau de tom
        val score = FloatArray(BINS)
        for (i in 0 until BINS) {
            val prev = weights[(i + BINS - 1) % BINS]
            val next = weights[(i + 1) % BINS]
            score[i] = weights[i] + 0.5f * (prev + next)
        }
        var best = 0
        for (i in 1 until BINS) if (score[i] > score[best]) best = i

        // foto praticamente sem cor (preto e branco): usa um grafite azulado
        if (score[best] < 0.5f) {
            return Pair(Color.parseColor("#A9B8D6"), Color.parseColor("#7C8DB5"))
        }

        val hue1 = (best + 0.5f) * (360f / BINS)

        // segunda cor: o melhor tom que fique a pelo menos 2 faixas (30 graus) da primeira
        var second = -1
        for (i in 0 until BINS) {
            val dist = minOf((i - best + BINS) % BINS, (best - i + BINS) % BINS)
            if (dist < 2) continue
            if (score[i] < score[best] * 0.25f) continue
            if (second == -1 || score[i] > score[second]) second = i
        }
        val hue2 = if (second >= 0) (second + 0.5f) * (360f / BINS) else (hue1 + 40f) % 360f

        val a = Color.HSVToColor(floatArrayOf(hue1, 0.62f, 0.98f))
        val b = Color.HSVToColor(floatArrayOf(hue2, 0.55f, 0.96f))
        return Pair(a, b)
    }
}
