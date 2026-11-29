package com.imfinix.look

import android.app.Activity
import android.app.WallpaperManager
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout

class WallpaperLabActivity : Activity() {

    private val REQ_PHOTO = 461

    private var source: Bitmap? = null      // base pequena, só para a prévia
    private var photoUri: Uri? = null       // foto escolhida (null = wallpaper atual do Estúdio)
    private var preview: ImageView? = null

    private var blur = 0
    private var dim = 0
    private var sat = 100
    private var vignette = 0
    private var duo = false

    private var busy = false
    private var dirty = false

    private fun previewSize(): Pair<Int, Int> {
        val (sw, sh) = ImageUtil.screenSize(this)
        val pw = 240
        val ph = (pw.toFloat() * sh / sw).toInt()
        return Pair(pw, ph)
    }

    private fun studioBitmap(): Bitmap {
        val st = getSharedPreferences("imfinix_wall", MODE_PRIVATE)
        var style = st.getString("style", "aurora") ?: "aurora"
        if (style == "foto" && !WallpaperEngine.hasPhoto(this)) style = "aurora"
        return WallpaperEngine.generate(this, style, st.getLong("seed", 42L))
    }

    private fun loadStudioPreview() {
        val (pw, ph) = previewSize()
        photoUri = null
        source = Bitmap.createScaledBitmap(studioBitmap(), pw, ph, true)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loadStudioPreview()
        build()
        refreshPreview()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_PHOTO && resultCode == RESULT_OK && data?.data != null) {
            val uri = data.data!!
            val (pw, ph) = previewSize()
            val bmp = ImageUtil.decodeCropped(this, uri, pw, ph)
            if (bmp == null) {
                Ui.toast(this, "Não consegui ler essa foto")
            } else {
                photoUri = uri
                source = bmp
                Ui.toast(this, "Foto carregada 🖼️")
                refreshPreview()
            }
        }
    }

    private fun pickPhoto() {
        val i = try {
            if (android.os.Build.VERSION.SDK_INT >= 33) Intent(MediaStore.ACTION_PICK_IMAGES)
            else Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        } catch (e: Exception) {
            Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        }
        try {
            startActivityForResult(i, REQ_PHOTO)
        } catch (e: Exception) {
            Ui.toast(this, "Nenhum app de galeria encontrado")
        }
    }

    private fun params(): WallpaperFilters.Params {
        val t = Theme.current(this)
        return WallpaperFilters.Params(blur, dim, sat, vignette, duo, t.a, t.b)
    }

    /** Recalcula a prévia fora da thread principal; se mexer rápido nos controles, só o último vale. */
    private fun refreshPreview() {
        if (busy) {
            dirty = true
            return
        }
        val src = source ?: return
        busy = true
        val p = params()
        Thread {
            val out = try {
                WallpaperFilters.apply(src, p)
            } catch (e: Exception) {
                null
            }
            runOnUiThread {
                busy = false
                if (!isFinishing && out != null) preview?.setImageBitmap(out)
                if (dirty) {
                    dirty = false
                    refreshPreview()
                }
            }
        }.start()
    }

    private fun build() {
        val col = Ui.root(this)
        Ui.header(col, "Laboratório de Wallpaper", "Desfoque, escurecer, vinheta e duotone no seu wallpaper")

        val frame = LinearLayout(this)
        frame.orientation = LinearLayout.VERTICAL
        frame.gravity = Gravity.CENTER_HORIZONTAL
        frame.background = Ui.cardBg(this, 26f)
        frame.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14))
        val flp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        flp.bottomMargin = Ui.dp(this, 16)
        frame.layoutParams = flp

        val img = ImageView(this)
        img.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 300))
        img.scaleType = ImageView.ScaleType.CENTER_CROP
        img.clipToOutline = true
        img.background = Ui.cardBg(this, 20f)
        frame.addView(img)
        preview = img
        col.addView(frame)
        Ui.animIn(frame, 0)

        Ui.section(col, "Origem")
        Ui.button(col, "🖼️ Escolher uma foto") { pickPhoto() }
        Ui.button(col, "🎨 Usar o wallpaper do Estúdio", primary = false) {
            loadStudioPreview()
            Ui.toast(this, "Usando o wallpaper do Estúdio 🎨")
            refreshPreview()
        }

        Ui.section(col, "Filtros")
        Ui.slider(col, "Desfoque", "🌫️", 20, blur) { blur = it; refreshPreview() }
        Ui.slider(col, "Escurecer", "🌑", 80, dim) { dim = it; refreshPreview() }
        Ui.slider(col, "Saturação", "🎨", 200, sat) { sat = it; refreshPreview() }
        Ui.slider(col, "Vinheta", "⭕", 100, vignette) { vignette = it; refreshPreview() }
        Ui.toggle(col, "🎭", "Duotone", "Pinta a imagem só com as duas cores do seu tema", duo) {
            duo = it
            refreshPreview()
        }

        Ui.section(col, "Aplicar")
        Ui.button(col, "🏠 Tela inicial") { applyWallpaper(WallpaperManager.FLAG_SYSTEM) }
        Ui.button(col, "🔒 Tela de bloqueio", primary = false) { applyWallpaper(WallpaperManager.FLAG_LOCK) }
        Ui.button(col, "✨ As duas telas", primary = false) {
            applyWallpaper(WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK)
        }
        Ui.note(col, "A prévia é pequena para ser rápida; ao aplicar, o filtro é refeito na resolução exata da sua tela. Tudo acontece no aparelho.")
    }

    private fun applyWallpaper(which: Int) {
        Ui.toast(this, "Aplicando... ⏳")
        val p = params()
        val uri = photoUri
        Thread {
            val msg = try {
                val size = ImageUtil.screenSize(this)
                val base: Bitmap = if (uri != null) {
                    ImageUtil.decodeCropped(this, uri, size.first, size.second)
                        ?: throw IllegalStateException("não consegui abrir a foto de novo")
                } else {
                    studioBitmap()
                }
                val out = WallpaperFilters.apply(base, p)
                WallpaperManager.getInstance(this).setBitmap(out, null, true, which)
                "Wallpaper aplicado ✅"
            } catch (e: Exception) {
                "Não consegui aplicar: ${e.message}"
            } catch (e: OutOfMemoryError) {
                "Memória insuficiente para essa foto"
            }
            runOnUiThread { Ui.toast(this, msg) }
        }.start()
    }
}
