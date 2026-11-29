package com.imfinix.look

import android.app.Activity
import android.content.Intent
import android.os.Bundle

/** Mapa das 100 ideias de personalização: o que já existe, o que vem a seguir e o que exige root. */
class IdeasActivity : Activity() {

    private var filter = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        build()
    }

    private fun targetOf(key: String): Class<*>? = when (key) {
        "controle" -> ControleTotalActivity::class.java
        "depth" -> DepthActivity::class.java
        "visuais" -> VisualSetsActivity::class.java
        "temas" -> ThemesActivity::class.java
        "carrossel" -> CarouselActivity::class.java
        "lab" -> WallpaperLabActivity::class.java
        "gestos" -> GesturesActivity::class.java
        "widgets" -> IconPackActivity::class.java
        "notificacoes" -> NotificationHistoryActivity::class.java
        else -> null
    }

    private fun statusEmoji(s: Int): String = when (s) {
        IdeasCatalog.READY -> "✅"
        IdeasCatalog.NEW -> "🆕"
        IdeasCatalog.PARTIAL -> "🟡"
        IdeasCatalog.NEXT -> "🧭"
        else -> "🔒"
    }

    private fun statusText(s: Int): String = when (s) {
        IdeasCatalog.READY -> "Já pronto"
        IdeasCatalog.NEW -> "Novo na 3.0"
        IdeasCatalog.PARTIAL -> "Parcial"
        IdeasCatalog.NEXT -> "Próximo lote"
        else -> "Exige root"
    }

    private fun tagText(tag: String): String = when (tag) {
        "SR" -> "Sem root"
        "SH" -> "Shizuku"
        else -> "Root"
    }

    private fun build() {
        val col = Ui.root(this)
        Ui.header(col, "Mapa das 100 ideias", "O que já existe, o que vem a seguir e o que exige root")

        val inApp = IdeasCatalog.count(IdeasCatalog.READY) + IdeasCatalog.count(IdeasCatalog.NEW)
        val partial = IdeasCatalog.count(IdeasCatalog.PARTIAL)
        val next = IdeasCatalog.count(IdeasCatalog.NEXT)
        val root = IdeasCatalog.count(IdeasCatalog.ROOT)
        Ui.card(
            col, "🧠", "$inApp no app • $partial parciais",
            "$next dá para fazer sem root nos próximos lotes. $root exigem root ou módulo de sistema (LSPosed/Magisk) e não cabem num app comum.",
            0
        ) {}

        val labels = listOf("Todas", "No app", "Próximas", "Root")
        Ui.chips(col, labels, filter) { i ->
            filter = i
            build()
        }

        val shown = IdeasCatalog.all.filter {
            when (filter) {
                1 -> it.status == IdeasCatalog.READY || it.status == IdeasCatalog.NEW || it.status == IdeasCatalog.PARTIAL
                2 -> it.status == IdeasCatalog.NEXT
                3 -> it.status == IdeasCatalog.ROOT
                else -> true
            }
        }
        shown.forEach { idea ->
            val target = targetOf(idea.target)
            var desc = tagText(idea.tag) + "  •  " + statusText(idea.status)
            if (idea.note.isNotEmpty()) desc += "\n" + idea.note
            Ui.card(col, statusEmoji(idea.status), "#" + idea.n + "  " + idea.title, desc, -1,
                if (target != null) ({ startActivity(Intent(this, target)) }) else null)
        }
        if (shown.isEmpty()) Ui.note(col, "Nada nesta lista.")
        Ui.note(col, "Fonte: PDF \"Top 100 Ideias de Personalização\". A classificação (sem root, Shizuku ou root) segue o PDF; o status mostra o que existe de verdade neste app.")
    }
}