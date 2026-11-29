package com.imfinix.look

import android.app.Activity
import android.app.AlertDialog
import android.app.WallpaperManager
import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Meus Visuais: guarda combinações inteiras de configurações (tema, estilo de wallpaper, relógios,
 * vidro, perfis de som, gestos...), troca com um toque e leva para outro aparelho por arquivo.
 */
class VisualSetsActivity : Activity() {

    private val REQ_EXPORT = 801
    private val REQ_IMPORT = 802
    private var pendingExport: String? = null

    private fun store() = getSharedPreferences("imfinix_sets", MODE_PRIVATE)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        build()
    }

    private fun stamp(t: Long): String = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(t))

    private fun build() {
        val col = Ui.root(this)
        Ui.header(col, "Meus Visuais", "Salve combinações, troque com um toque e compartilhe em arquivo")

        Ui.section(col, "Salvar")
        Ui.button(col, "💾 Salvar o visual atual") { askName() }
        Ui.note(col, "Guarda tema, estilo de wallpaper, relógios, vidro, perfis de som, gestos e favoritos. O wallpaper gerado é refeito pelo estilo salvo; suas fotos não entram.")

        Ui.section(col, "Meus visuais salvos")
        val items = ArrayList<Pair<String, Long>>()
        for ((name, value) in store().all) {
            val text = value as? String ?: continue
            try {
                items.add(Pair(name, JSONObject(text).optLong("_time", 0L)))
            } catch (e: Exception) {
                // entrada inválida: ignora
            }
        }
        items.sortByDescending { it.second }
        if (items.isEmpty()) {
            Ui.note(col, "Nenhum visual salvo ainda. Monte o seu jeito e toque em \"Salvar o visual atual\".")
        }
        items.forEachIndexed { idx, item ->
            val sub = if (item.second > 0) "salvo em ${stamp(item.second)}" else "toque para ver as opções"
            Ui.card(col, "🎭", item.first, sub, idx) { showOptions(item.first) }
        }

        Ui.section(col, "Arquivo")
        Ui.button(col, "📤 Exportar tudo para um arquivo", primary = false) {
            pendingExport = BackupManager.snapshot(this).toString(2)
            createDoc("imfinixlook-visual.json")
        }
        Ui.button(col, "📥 Importar de um arquivo", primary = false) {
            val i = Intent(Intent.ACTION_OPEN_DOCUMENT)
            i.addCategory(Intent.CATEGORY_OPENABLE)
            i.type = "*/*"
            try {
                startActivityForResult(i, REQ_IMPORT)
            } catch (e: Exception) {
                Ui.toast(this, "Nenhum seletor de arquivos encontrado")
            }
        }
        Ui.note(col, "A importação entra na lista acima como um visual novo - nada muda até você tocar nele e aplicar. Chaves de IA nunca vão para o arquivo.")
    }

    private fun createDoc(fileName: String) {
        val i = Intent(Intent.ACTION_CREATE_DOCUMENT)
        i.addCategory(Intent.CATEGORY_OPENABLE)
        i.type = "application/json"
        i.putExtra(Intent.EXTRA_TITLE, fileName)
        try {
            startActivityForResult(i, REQ_EXPORT)
        } catch (e: Exception) {
            Ui.toast(this, "Nenhum seletor de arquivos encontrado")
        }
    }

    private fun askName() {
        val input = EditText(this)
        input.hint = "Ex.: Noite neon"
        AlertDialog.Builder(this)
            .setTitle("Nome do visual")
            .setView(input)
            .setPositiveButton("Salvar") { _, _ ->
                val name = input.text.toString().trim().replace("\n", " ").take(30)
                if (name.isEmpty()) {
                    Ui.toast(this, "Dê um nome ao visual")
                } else {
                    store().edit().putString(name, BackupManager.snapshot(this).toString()).apply()
                    Ui.toast(this, "Visual \"$name\" salvo 💾")
                    build()
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun showOptions(name: String) {
        val options = arrayOf("Aplicar", "Aplicar + wallpaper", "Exportar para arquivo", "Excluir")
        AlertDialog.Builder(this)
            .setTitle(name)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> applySet(name, false)
                    1 -> applySet(name, true)
                    2 -> {
                        pendingExport = store().getString(name, null)
                        if (pendingExport != null) createDoc("imfinixlook-" + name.replace(" ", "-") + ".json")
                    }
                    else -> {
                        store().edit().remove(name).apply()
                        Ui.toast(this, "Visual excluído")
                        build()
                    }
                }
            }
            .show()
    }

    private fun applySet(name: String, withWallpaper: Boolean) {
        val text = store().getString(name, null)
        if (text == null) {
            Ui.toast(this, "Visual não encontrado")
            return
        }
        try {
            val root = JSONObject(text)
            val n = BackupManager.applySnapshot(this, root)
            if (n < 0) {
                Ui.toast(this, "Esse visual não é do ImfinixLook")
                return
            }
            var msg = "Visual \"$name\" aplicado ($n ajustes)"
            if (withWallpaper) msg += wallpaperFrom(root)
            Ui.toast(this, msg + ". Reabra as telas para ver tudo.")
        } catch (e: Exception) {
            Ui.toast(this, "Falhou ao aplicar: ${e.message}")
        }
    }

    private fun wallpaperFrom(root: JSONObject): String {
        val w = root.optJSONObject("imfinix_wall") ?: return " (sem wallpaper salvo)"
        val style = w.optString("style", "")
        if (style.isEmpty()) return " (sem wallpaper salvo)"
        if (style == "foto") return " (wallpaper de foto não é refeito)"
        return try {
            val bmp = WallpaperEngine.generate(this, style, w.optLong("seed", 42L))
            WallpaperManager.getInstance(this).setBitmap(
                bmp, null, true, WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
            )
            " + wallpaper"
        } catch (e: Exception) {
            " (o wallpaper falhou)"
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK || data?.data == null) return
        val uri = data.data!!
        if (requestCode == REQ_EXPORT) {
            val text = pendingExport
            pendingExport = null
            if (text == null) return
            try {
                contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
                Ui.toast(this, "Arquivo salvo ✅")
            } catch (e: Exception) {
                Ui.toast(this, "Não consegui salvar: ${e.message}")
            }
        } else if (requestCode == REQ_IMPORT) {
            try {
                val text = contentResolver.openInputStream(uri)?.use { String(it.readBytes(), Charsets.UTF_8) }
                val root = JSONObject(text ?: "")
                if (!BackupManager.isValid(root)) {
                    Ui.toast(this, "Esse arquivo não é do ImfinixLook")
                    return
                }
                val name = "Importado " + stamp(System.currentTimeMillis())
                store().edit().putString(name, root.toString()).apply()
                Ui.toast(this, "Importado em Meus Visuais ✅")
                build()
            } catch (e: Exception) {
                Ui.toast(this, "Não consegui ler o arquivo: ${e.message}")
            }
        }
    }
}
