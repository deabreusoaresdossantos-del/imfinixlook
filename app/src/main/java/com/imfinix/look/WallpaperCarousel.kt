package com.imfinix.look

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.WallpaperManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

/**
 * Carrossel: até 50 fotos copiadas (já no tamanho da tela) para a pasta interna do app,
 * trocando sozinhas por alarme. Nada sai do aparelho e não depende da galeria depois de importar.
 */
object WallpaperCarousel {

    const val MAX = 50
    const val ACTION_TICK = "com.imfinix.look.CAROUSEL_TICK"
    private const val PREFS = "imfinix_carousel"

    fun prefs(c: Context): SharedPreferences = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun dir(c: Context): File {
        val d = File(c.filesDir, "carousel")
        d.mkdirs()
        return d
    }

    fun files(c: Context): List<File> {
        val list = dir(c).listFiles { f -> f.name.endsWith(".jpg") } ?: return emptyList()
        return list.sortedBy { it.name }
    }

    fun enabled(c: Context): Boolean = prefs(c).getBoolean("enabled", false)

    fun intervalMin(c: Context): Int = prefs(c).getInt("interval", 360)

    fun target(c: Context): Int =
        prefs(c).getInt("target", WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK)

    /** Copia as fotos escolhidas para dentro do app. Devolve quantas entraram. */
    fun importUris(c: Context, uris: List<Uri>): Int {
        val size = ImageUtil.screenSize(c)
        val existing = files(c)
        var next = (existing.maxOfOrNull { it.nameWithoutExtension.toIntOrNull() ?: 0 } ?: -1) + 1
        var total = existing.size
        var added = 0
        for (u in uris) {
            if (total >= MAX) break
            val bmp: Bitmap = ImageUtil.decodeCropped(c, u, size.first, size.second) ?: continue
            try {
                val f = File(dir(c), String.format("%03d.jpg", next))
                FileOutputStream(f).use { out -> bmp.compress(Bitmap.CompressFormat.JPEG, 88, out) }
                next++
                total++
                added++
            } catch (e: Exception) {
                // pula essa foto
            }
            bmp.recycle()
        }
        return added
    }

    fun clear(c: Context) {
        files(c).forEach { it.delete() }
        prefs(c).edit().putInt("index", -1).apply()
        schedule(c)
    }

    /** Troca para a próxima foto. Devolve uma mensagem pronta para mostrar. */
    fun next(c: Context): String {
        val list = files(c)
        if (list.isEmpty()) return "Adicione fotos ao carrossel primeiro"
        val p = prefs(c)
        val idx = (p.getInt("index", -1) + 1) % list.size
        return try {
            val bmp = BitmapFactory.decodeFile(list[idx].absolutePath)
            if (bmp == null) {
                "Não consegui abrir a foto ${idx + 1}"
            } else {
                WallpaperManager.getInstance(c).setBitmap(bmp, null, true, target(c))
                p.edit().putInt("index", idx).apply()
                "Wallpaper ${idx + 1} de ${list.size} aplicado ✅"
            }
        } catch (e: Exception) {
            "Falhou: ${e.message}"
        } catch (e: OutOfMemoryError) {
            "Memória insuficiente para essa foto"
        }
    }

    private fun pending(c: Context): PendingIntent {
        val i = Intent(c, CarouselReceiver::class.java)
        i.action = ACTION_TICK
        return PendingIntent.getBroadcast(c, 913, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    /** (Re)agenda a próxima troca, ou cancela se o carrossel estiver desligado/vazio. */
    fun schedule(c: Context) {
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(pending(c))
        if (!enabled(c) || files(c).isEmpty()) return
        val at = System.currentTimeMillis() + intervalMin(c) * 60000L
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending(c))
    }
}

class CarouselReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (!WallpaperCarousel.enabled(c)) return
        when (i.action) {
            Intent.ACTION_BOOT_COMPLETED -> WallpaperCarousel.schedule(c)
            WallpaperCarousel.ACTION_TICK -> {
                WallpaperCarousel.next(c)
                WallpaperCarousel.schedule(c)
            }
            else -> {}
        }
    }
}
