package com.imfinix.look

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.Normalizer
import java.util.Calendar

class MainActivity : Activity() {

    companion object {
        val C_PURPLE = Color.parseColor("#A78BFA")
        val C_BLUE = Color.parseColor("#6C8CFF")
        val C_CYAN = Color.parseColor("#22D3EE")
        val C_AMBER = Color.parseColor("#FBBF24")
        val C_VIOLET = Color.parseColor("#9D6CFF")
        val C_SLATE = Color.parseColor("#94A3B8")
        val C_GREEN = Color.parseColor("#34D399")
        val C_PINK = Color.parseColor("#F472B6")
        val C_YELLOW = Color.parseColor("#FACC15")
        val C_ORANGE = Color.parseColor("#FB923C")
        val C_TEAL = Color.parseColor("#2DD4BF")
        val C_RED = Color.parseColor("#F87171")
        val C_INDIGO = Color.parseColor("#818CF8")
        val C_LIME = Color.parseColor("#A3E635")
    }

    /** cat: 0 = Personalização, 1 = Experiência, 2 = Ferramentas */
    private class Module(
        val id: String,
        val emoji: String,
        val title: String,
        val desc: String,
        val cat: Int,
        val tint: Int,
        val target: Class<*>
    )

    private val catNames = listOf("Personalização", "Experiência", "Ferramentas")

    private val tabs = listOf(
        "🏠" to "Início",
        "🎨" to "Personalizar",
        "🧰" to "Ferramentas",
        "⚙" to "Configurações"
    )

    private var paletteAtBuild: String = ""
    private var tab = 0
    private var query = ""
    private var scroll: ScrollView? = null
    private var builtOnce = false

    private fun modules(): List<Module> = listOf(
        Module("temas", "🎨", "Temas", "9 paletas de cor + tema a partir de uma foto", 0, C_PINK, ThemesActivity::class.java),
        Module("liquid", "💧", "Liquid Glass", "Ícones e widgets de vidro", 0, C_CYAN, IconPackActivity::class.java),
        Module("wallpapers", "🌌", "Wallpapers", "16 estilos + sua foto", 0, C_VIOLET, WallpapersActivity::class.java),
        Module("lab", "🧪", "Laboratório de Wallpaper", "Desfoque, escurecer, vinheta e duotone", 0, C_PURPLE, WallpaperLabActivity::class.java),
        Module("carrossel", "🔁", "Carrossel de Wallpapers", "Suas fotos trocando sozinhas", 0, C_TEAL, CarouselActivity::class.java),
        Module("depth", "🪄", "Profundidade", "Sujeito na frente do relógio", 0, C_BLUE, DepthActivity::class.java),
        Module("relogios", "🕐", "Relógios", "5 estilos + modo mesa", 0, C_GREEN, ClockStylesActivity::class.java),
        Module("bloqueio", "🔒", "Tela de Bloqueio", "Wallpaper e ajustes", 0, C_SLATE, LockScreenActivity::class.java),
        Module("visuais", "🎭", "Meus Visuais", "Salve, troque e compartilhe combinações", 0, C_PINK, VisualSetsActivity::class.java),

        Module("ajustes", "⚡", "Ajustes Rápidos", "Brilho, tela e atalhos", 1, C_YELLOW, QuickSettingsActivity::class.java),
        Module("painel", "🎛", "Painel Rápido", "Configs escondidas", 1, C_ORANGE, QuickPanelActivity::class.java),
        Module("gestos", "✋", "Gestos", "Alça de borda, ações por gesto e apps", 1, C_RED, GesturesActivity::class.java),
        Module("sons", "🔊", "Perfis de Som", "Volumes e perfis", 1, C_TEAL, SoundProfilesActivity::class.java),
        Module("notif", "🔔", "Notificações", "Histórico completo", 1, C_INDIGO, NotificationHistoryActivity::class.java),

        Module("controle", "👑", "Domínio Total", "Animações, DPI, status bar, Hz", 2, C_AMBER, ControleTotalActivity::class.java),
        Module("ia", "🤖", "Assistente IA", "Claude, Perplexity e offline", 2, C_PURPLE, AiChatActivity::class.java),
        Module("dicas", "💡", "Dicas XOS", "Truques do sistema", 2, C_LIME, TipsActivity::class.java),
        Module("ideias", "🧠", "Mapa das 100 ideias", "O que já existe e o que vem a seguir", 2, C_CYAN, IdeasActivity::class.java)
    )

    // ---------- estado real dos recursos (só aparece quando há informação de verdade) ----------

    private fun statusOf(id: String): String? {
        return when (id) {
            "temas" -> Theme.current(this).name + (if (Theme.liquid(this)) " + vidro" else "")
            "wallpapers" ->
                if (getSharedPreferences("imfinix_wall", MODE_PRIVATE).getBoolean("daily", false)) "Do dia ligado" else null
            "carrossel" -> if (WallpaperCarousel.enabled(this)) "Ligado" else null
            "gestos" ->
                if (getSharedPreferences("imfinix_state", MODE_PRIVATE).getBoolean("edge_handle", false)) "Alça ativa" else null
            "controle" -> when {
                ShizukuShell.hasSecureSettings(this) -> "Nível 3"
                Settings.System.canWrite(this) -> "Nível 2"
                else -> "Nível 1"
            }
            "notif" -> {
                val enabled = Settings.Secure.getString(contentResolver, "enabled_notification_listeners") ?: ""
                if (enabled.contains(packageName)) "Ativo" else "Permissão pendente"
            }
            else -> null
        }
    }

    // ---------- favoritos (guardados em "imfinix_home", chave "favs", ids separados por vírgula) ----------

    private fun favs(): MutableList<String> {
        val raw = getSharedPreferences("imfinix_home", MODE_PRIVATE).getString("favs", "") ?: ""
        return raw.split(",").filter { it.isNotEmpty() }.toMutableList()
    }

    private fun toggleFav(id: String) {
        val list = favs()
        if (list.contains(id)) list.remove(id) else list.add(id)
        getSharedPreferences("imfinix_home", MODE_PRIVATE).edit().putString("favs", list.joinToString(",")).apply()
    }

    // ---------- ciclo de vida ----------

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tab = savedInstanceState?.getInt("tab", 0) ?: 0
        paletteAtBuild = Theme.current(this).id
        build(false)
        if (savedInstanceState == null) stageSplash()
    }

    /** Splash com luz de palco: um holofote âmbar acende no topo e apaga devagar. */
    private fun stageSplash() {
        val v = android.view.View(this)
        val light = android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(
                android.graphics.Color.argb(235, 244, 162, 89),
                android.graphics.Color.argb(160, 232, 99, 43),
                android.graphics.Color.argb(0, 42, 29, 21)
            )
        )
        light.gradientType = android.graphics.drawable.GradientDrawable.RADIAL_GRADIENT
        light.gradientRadius = Ui.dp(this, 340).toFloat()
        light.setGradientCenter(0.5f, 0.12f)
        v.background = light
        val deco = window.decorView as android.view.ViewGroup
        deco.addView(
            v,
            android.view.ViewGroup.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        v.postDelayed({
            v.animate().alpha(0f).setDuration(650).withEndAction {
                deco.removeView(v)
            }.start()
        }, 420)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("tab", tab)
    }

    override fun onResume() {
        super.onResume()
        val now = Theme.current(this).id
        if (paletteAtBuild.isNotEmpty() && paletteAtBuild != now) {
            recreate()
        } else if (builtOnce) {
            // volta de uma tela interna: atualiza os estados reais e mantém a rolagem
            build(true)
        }
    }

    private fun build(keepScroll: Boolean) {
        val keepY = if (keepScroll) (scroll?.scrollY ?: 0) else 0
        val nav = Ui.bottomNav(this, tabs, tab) { i ->
            tab = i
            query = ""
            build(false)
        }
        val col = Ui.rootWithBottom(this, nav)
        if (!keepScroll) {
            // troca de aba: conteúdo desliza de baixo pra cima com fade (movimento suave)
            col.alpha = 0f
            col.translationY = Ui.dp(this, 22).toFloat()
            col.animate().alpha(1f).translationY(0f)
                .setDuration(260)
                .setInterpolator(android.view.animation.DecelerateInterpolator())
                .start()
        }
        scroll = col.parent as? ScrollView
        when (tab) {
            0 -> buildHome(col)
            1 -> buildCategories(col, "Personalizar", "Temas, wallpapers, relógios e a sua cara", listOf(0))
            2 -> buildCategories(col, "Ferramentas", "Controle do sistema, gestos, IA e utilitários", listOf(1, 2))
            else -> buildSettings(col)
        }
        if (keepScroll && keepY > 0) {
            scroll?.post { scroll?.scrollTo(0, keepY) }
        }
        builtOnce = true
    }

    private fun open(target: Class<*>) {
        startActivity(Intent(this, target))
    }

    // ---------- início ----------

    private fun greeting(): String = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 5..11 -> "Bom dia"
        in 12..17 -> "Boa tarde"
        else -> "Boa noite"
    }

    private fun versionName(): String = try {
        packageManager.getPackageInfo(packageName, 0).versionName ?: ""
    } catch (e: Exception) {
        ""
    }

    private fun buildHome(col: LinearLayout) {
        homeHeader(col)
        heroPanel(col)

        val prefs = getSharedPreferences("imfinix_state", MODE_PRIVATE)
        if (!prefs.getBoolean("seen_v31", false)) {
            Ui.card(
                col, "🎉", "Novidades da versão 3.1",
                "Cara nova de rock bar: cores vinil & café, fontes de pôster de show, botões pílula, navegação em cápsula com bolha de vidro, splash com luz de palco e backup automático no wi-fi.",
                -1
            ) {
                prefs.edit().putBoolean("seen_v31", true).apply()
                build(true)
            }
        }

        val list = LinearLayout(this)
        list.orientation = LinearLayout.VERTICAL
        Ui.searchBox(col, "🔎  Buscar módulo", { text ->
            query = text
            renderList(list)
        }).setText(query)
        col.addView(list)
        renderList(list)
    }

    private fun homeHeader(col: LinearLayout) {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        val rlp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        rlp.bottomMargin = Ui.dp(this, 16)
        row.layoutParams = rlp

        val logo = TextView(this)
        logo.text = "✨"
        logo.textSize = 22f
        logo.gravity = Gravity.CENTER
        val lbg = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(Ui.accent(this), Ui.accent2(this)))
        lbg.cornerRadius = Ui.dp(this, 14).toFloat()
        logo.background = lbg
        logo.layoutParams = LinearLayout.LayoutParams(Ui.dp(this, 46), Ui.dp(this, 46))
        row.addView(logo)

        val texts = LinearLayout(this)
        texts.orientation = LinearLayout.VERTICAL
        val tlp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        tlp.leftMargin = Ui.dp(this, 12)
        texts.layoutParams = tlp

        val title = TextView(this)
        title.text = "ImfinixLook"
        title.textSize = 24f
        title.setTextColor(Ui.TEXT)
        title.typeface = android.graphics.Typeface.DEFAULT_BOLD
        title.letterSpacing = -0.01f
        texts.addView(title)

        val sub = TextView(this)
        sub.text = greeting() + "! Seu Infinix com a sua cara"
        sub.textSize = Ui.T_BODY
        sub.setTextColor(Ui.SUB)
        sub.maxLines = 1
        sub.ellipsize = TextUtils.TruncateAt.END
        texts.addView(sub)

        val ver = versionName()
        if (ver.isNotEmpty()) {
            val v = TextView(this)
            v.text = "versão $ver"
            v.textSize = 10.5f
            v.setTextColor(Ui.blend(Ui.SUB, Ui.BG, 0.7f))
            texts.addView(v)
        }
        row.addView(texts)

        row.addView(Ui.iconButton(this, "⚙", "Configurações") {
            tab = 3
            build(false)
        })
        col.addView(row)
        Ui.animIn(row, 0)
    }

    private fun quickChip(label: String, onClick: () -> Unit): TextView {
        val chip = TextView(this)
        chip.text = label
        chip.textSize = 13f
        chip.typeface = android.graphics.Typeface.DEFAULT_BOLD
        chip.setTextColor(Color.WHITE)
        chip.gravity = Gravity.CENTER
        val bg = GradientDrawable()
        bg.setColor(Color.argb(46, 255, 255, 255))
        bg.cornerRadius = Ui.dp(this, 14).toFloat()
        bg.setStroke(Ui.dp(this, 1), Color.argb(70, 255, 255, 255))
        chip.background = bg
        chip.setOnClickListener { onClick() }
        return chip
    }

    private fun heroPanel(col: LinearLayout) {
        val t = Theme.current(this)
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.background = Ui.heroBg(this, 24f)
        val pad = Ui.dp(this, 18)
        box.setPadding(pad, pad, pad, pad)
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.bottomMargin = Ui.dp(this, 16)
        box.layoutParams = lp
        box.elevation = Ui.dp(this, 4).toFloat()

        val top = LinearLayout(this)
        top.orientation = LinearLayout.HORIZONTAL
        top.gravity = Gravity.CENTER_VERTICAL

        val sw = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(t.a, t.b))
        sw.cornerRadius = Ui.dp(this, 14).toFloat()
        sw.setStroke(Ui.dp(this, 1), Color.argb(110, 255, 255, 255))
        val swatch = TextView(this)
        swatch.background = sw
        swatch.layoutParams = LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48))
        top.addView(swatch)

        val texts = LinearLayout(this)
        texts.orientation = LinearLayout.VERTICAL
        val tlp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        tlp.leftMargin = Ui.dp(this, 14)
        texts.layoutParams = tlp

        val kicker = TextView(this)
        kicker.text = "SEU VISUAL AGORA"
        kicker.textSize = 10.5f
        kicker.typeface = android.graphics.Typeface.DEFAULT_BOLD
        kicker.letterSpacing = 0.14f
        kicker.setTextColor(Color.parseColor("#CFD6EA"))
        texts.addView(kicker)

        val name = TextView(this)
        name.text = t.emoji + " " + t.name
        name.textSize = 21f
        name.typeface = android.graphics.Typeface.DEFAULT_BOLD
        name.setTextColor(Color.WHITE)
        texts.addView(name)

        val detail = TextView(this)
        detail.text = if (Theme.liquid(this)) "Liquid Glass ligado" else "Cartões sólidos"
        detail.textSize = Ui.T_META
        detail.setTextColor(Color.parseColor("#E6E9F5"))
        texts.addView(detail)
        top.addView(texts)
        box.addView(top)

        val actions = LinearLayout(this)
        actions.orientation = LinearLayout.HORIZONTAL
        val alp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        alp.topMargin = Ui.dp(this, 16)
        actions.layoutParams = alp
        val labels = listOf(
            "🎨 Temas" to ThemesActivity::class.java,
            "🌌 Wallpapers" to WallpapersActivity::class.java,
            "🎭 Visuais" to VisualSetsActivity::class.java
        )
        labels.forEachIndexed { i, item ->
            val chip = quickChip(item.first) { open(item.second) }
            val clp = LinearLayout.LayoutParams(0, Ui.dp(this, 40), 1f)
            if (i < labels.size - 1) clp.rightMargin = Ui.dp(this, 8)
            actions.addView(chip, clp)
        }
        box.addView(actions)

        col.addView(box)
        Ui.animIn(box, 1)
    }

    // ---------- listas de módulos ----------

    private fun normalize(s: String): String =
        Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase()

    private fun addRow(container: LinearLayout, m: Module, rerender: () -> Unit) {
        val isFav = favs().contains(m.id)
        Ui.moduleRow(
            container, m.emoji, m.title, m.desc, m.tint, statusOf(m.id), isFav,
            { open(m.target) },
            {
                toggleFav(m.id)
                rerender()
            }
        )
    }

    /** Resultados da busca, ou favoritos + categorias quando a busca está vazia. */
    private fun renderList(container: LinearLayout) {
        container.removeAllViews()
        val all = modules()
        val rerender = { renderList(container) }
        val q = normalize(query.trim())

        if (q.isNotEmpty()) {
            val found = all.filter { normalize(it.title).contains(q) || normalize(it.desc).contains(q) }
            if (found.isEmpty()) {
                Ui.note(container, "Nenhum módulo encontrado para \"${query.trim()}\".")
            } else {
                Ui.section(container, "Resultados")
                found.forEach { addRow(container, it, rerender) }
            }
            return
        }

        val favIds = favs()
        val favModules = favIds.mapNotNull { id -> all.firstOrNull { it.id == id } }
        if (favModules.isNotEmpty()) {
            Ui.section(container, "★ Favoritos")
            favModules.forEach { addRow(container, it, rerender) }
        } else {
            Ui.note(container, "Toque na estrela ☆ de um módulo para fixá-lo aqui, no topo.")
        }
        for (cat in 0..2) {
            Ui.section(container, catNames[cat])
            all.filter { it.cat == cat }.forEach { addRow(container, it, rerender) }
        }
    }

    private fun buildCategories(col: LinearLayout, title: String, subtitle: String, cats: List<Int>) {
        Ui.header(col, title, subtitle, false)
        val list = LinearLayout(this)
        list.orientation = LinearLayout.VERTICAL
        col.addView(list)
        val all = modules()
        val rerender = { buildCategoriesList(list, all, cats) }
        buildCategoriesList(list, all, cats)
        if (false) rerender()
    }

    private fun buildCategoriesList(list: LinearLayout, all: List<Module>, cats: List<Int>) {
        list.removeAllViews()
        val rerender = { buildCategoriesList(list, all, cats) }
        for (cat in cats) {
            Ui.section(list, catNames[cat])
            all.filter { it.cat == cat }.forEach { addRow(list, it, rerender) }
        }
    }

    // ---------- configurações ----------

    private fun buildSettings(col: LinearLayout) {
        Ui.header(col, "Configurações", "Aparência, dados e informações do app", false)

        Ui.section(col, "Aparência")
        Ui.toggle(col, "💧", "Liquid Glass", "Cartões translúcidos com borda de vidro, em todo o app", Theme.liquid(this)) {
            Theme.setLiquid(this, it)
            build(true)
        }
        Ui.card(col, "🎨", "Cor do tema", "Atual: " + Theme.current(this).name, -1) { open(ThemesActivity::class.java) }

        Ui.section(col, "Seus dados")
        Ui.card(col, "🎭", "Meus Visuais", "Salvar, trocar, exportar e importar combinações", -1) { open(VisualSetsActivity::class.java) }
        Ui.card(col, "🗄", "Backup e diagnóstico", "Backup das configurações e relatório de erros", -1) { open(AboutActivity::class.java) }

        Ui.section(col, "Projeto")
        Ui.card(col, "🧠", "Mapa das 100 ideias", "O que já existe e o que vem a seguir", -1) { open(IdeasActivity::class.java) }
        val ver = versionName()
        Ui.card(
            col, "💎", "Sobre o ImfinixLook",
            (if (ver.isNotEmpty()) "Versão $ver  •  " else "") + "Feito para XOS / Android 14",
            -1
        ) { open(AboutActivity::class.java) }
    }
}
