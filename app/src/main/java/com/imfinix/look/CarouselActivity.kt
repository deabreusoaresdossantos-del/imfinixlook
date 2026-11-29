package com.imfinix.look

import android.app.Activity
import android.app.AlertDialog
import android.app.WallpaperManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle

class CarouselActivity : Activity() {

    private val REQ_PICK = 471

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        build()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQ_PICK || resultCode != RESULT_OK || data == null) return

        val uris = ArrayList<Uri>()
        val clip = data.clipData
        if (clip != null) {
            for (i in 0 until clip.itemCount) uris.add(clip.getItemAt(i).uri)
        } else if (data.data != null) {
            uris.add(data.data!!)
        }
        if (uris.isEmpty()) return

        Ui.toast(this, "Importando ${uris.size} foto(s)... ⏳")
        Thread {
            val added = try {
                WallpaperCarousel.importUris(this, uris)
            } catch (e: Exception) {
                0
            }
            runOnUiThread {
                if (isFinishing) return@runOnUiThread
                Ui.toast(this, if (added > 0) "$added foto(s) no carrossel ✅" else "Nenhuma foto foi importada")
                WallpaperCarousel.schedule(this)
                build()
            }
        }.start()
    }

    private fun pickPhotos() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT)
        i.addCategory(Intent.CATEGORY_OPENABLE)
        i.type = "image/*"
        i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        try {
            startActivityForResult(i, REQ_PICK)
        } catch (e: Exception) {
            Ui.toast(this, "Nenhum seletor de arquivos encontrado")
        }
    }

    private fun build() {
        val col = Ui.root(this)
        Ui.header(col, "Carrossel de Wallpapers", "Suas fotos trocando sozinhas, sem sugestões do sistema")

        val count = WallpaperCarousel.files(this).size
        Ui.card(
            col, "📚", "$count de ${WallpaperCarousel.MAX} fotos no carrossel",
            if (count == 0) "Adicione fotos para começar" else "Cada foto é ajustada ao tamanho da sua tela e fica guardada só no aparelho", 0
        ) {}

        Ui.button(col, "➕ Adicionar fotos") { pickPhotos() }
        if (count > 0) {
            Ui.button(col, "⏭️ Trocar agora", primary = false) {
                Ui.toast(this, WallpaperCarousel.next(this))
            }
            Ui.button(col, "🗑️ Limpar o carrossel", primary = false) {
                AlertDialog.Builder(this)
                    .setTitle("Limpar o carrossel?")
                    .setMessage("As cópias das fotos dentro do ImfinixLook serão apagadas. As fotos da sua galeria continuam intactas.")
                    .setPositiveButton("Limpar") { _, _ ->
                        WallpaperCarousel.clear(this)
                        build()
                    }
                    .setNegativeButton("Cancelar", null)
                    .show()
            }
        }

        Ui.section(col, "Trocar a cada")
        val intervals = listOf(60 to "1 hora", 360 to "6 horas", 1440 to "24 horas")
        val selI = intervals.indexOfFirst { it.first == WallpaperCarousel.intervalMin(this) }.coerceAtLeast(0)
        Ui.chips(col, intervals.map { it.second }, selI) { i ->
            WallpaperCarousel.prefs(this).edit().putInt("interval", intervals[i].first).apply()
            WallpaperCarousel.schedule(this)
            build()
        }

        Ui.section(col, "Onde aplicar")
        val targets = listOf(
            WallpaperManager.FLAG_SYSTEM to "Início",
            WallpaperManager.FLAG_LOCK to "Bloqueio",
            (WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK) to "As duas"
        )
        val selT = targets.indexOfFirst { it.first == WallpaperCarousel.target(this) }.coerceAtLeast(2)
        Ui.chips(col, targets.map { it.second }, selT) { i ->
            WallpaperCarousel.prefs(this).edit().putInt("target", targets[i].first).apply()
            build()
        }

        Ui.section(col, "Automação")
        Ui.toggle(
            col, "🔁", "Carrossel ligado",
            "Troca para a próxima foto no intervalo escolhido",
            WallpaperCarousel.enabled(this)
        ) { on ->
            WallpaperCarousel.prefs(this).edit().putBoolean("enabled", on).apply()
            if (on && WallpaperCarousel.files(this).isEmpty()) {
                Ui.toast(this, "Adicione fotos primeiro")
            } else {
                Ui.toast(this, if (on) "Carrossel ligado 🔁" else "Carrossel desligado")
            }
            WallpaperCarousel.schedule(this)
        }
        Ui.note(col, "O Android pode adiar a troca para poupar bateria. Se o XOS fechar o app em segundo plano, tire o ImfinixLook da otimização de bateria nas configurações do aparelho.")
    }
}
