package com.imfinix.look

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.LinearLayout

class GesturesActivity : Activity() {

    override fun onResume() {
        super.onResume()
        build()
    }

    private fun isRunning(): Boolean {
        return getSharedPreferences("imfinix_state", MODE_PRIVATE).getBoolean("edge_handle", false)
    }

    private fun a11yOn(): Boolean =
        (Settings.Secure.getString(contentResolver, "enabled_accessibility_services") ?: "").contains(packageName)

    private fun build() {
        val col = Ui.root(this)
        Ui.header(col, "Gestos e Atalhos", "Estilo One Hand Operation+: o aparelho inteiro ao alcance do polegar")

        Ui.section(col, "Alça de Borda")
        val canDraw = Settings.canDrawOverlays(this)
        if (!canDraw) {
            Ui.card(col, "🔑", "Liberar a Alça de Borda", "A alça flutua na borda da tela por cima de qualquer app. Para funcionar, permita \"sobrepor a outros apps\".", 0) {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            }
        } else {
            Ui.toggle(col, "🎯", "Alça de Borda ativa", "Pílula flutuante na lateral da tela, por cima de qualquer app", isRunning()) { on ->
                getSharedPreferences("imfinix_state", MODE_PRIVATE).edit().putBoolean("edge_handle", on).apply()
                if (on) {
                    if (android.os.Build.VERSION.SDK_INT >= 33) {
                        requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 7)
                    }
                    EdgeHandleService.start(this)
                    Ui.toast(this, "Alça ativada! Procure a pílula na lateral 🎯")
                } else {
                    EdgeHandleService.stop(this)
                }
            }

            val prefs = EdgeActions.prefs(this)

            Ui.section(col, "Em que lado")
            val sides = listOf("right" to "Direita", "left" to "Esquerda", "both" to "Os dois")
            val curSide = prefs.getString("side", "right") ?: "right"
            Ui.chips(col, sides.map { it.second }, sides.indexOfFirst { it.first == curSide }.coerceAtLeast(0)) { i ->
                prefs.edit().putString("side", sides[i].first).apply()
                if (isRunning()) EdgeHandleService.restart(this)
                build()
            }

            Ui.section(col, "Arrastar na vertical")
            val modes = listOf("move" to "Mover a alça", "action" to "Executar ações")
            val curMode = prefs.getString("vmode", "move") ?: "move"
            Ui.chips(col, modes.map { it.second }, modes.indexOfFirst { it.first == curMode }.coerceAtLeast(0)) { i ->
                prefs.edit().putString("vmode", modes[i].first).apply()
                build()
            }
            Ui.note(col, if (curMode == "move")
                "Arrastar a alça para cima ou para baixo muda a posição dela (a posição fica salva). Para usar os gestos de cima e de baixo, troque para \"Executar ações\"."
            else
                "Deslizar a alça para cima ou para baixo executa as ações abaixo. A alça fica parada no meio da borda."
            )

            sideActions(col, "r", "Alça da direita", curSide != "left", curMode == "action")
            sideActions(col, "l", "Alça da esquerda", curSide != "right", curMode == "action")

            Ui.section(col, "Serviço de acessibilidade")
            if (a11yOn()) {
                Ui.card(col, "✅", "Acessibilidade ativa", "As ações do sistema (voltar, início, recentes, notificações, ajustes rápidos, bloquear, captura e energia) estão liberadas.", 2) {}
            } else {
                Ui.card(col, "♿", "Ativar as ações do sistema", "Voltar, início, recentes, notificações, ajustes rápidos, bloquear tela, captura e menu de energia precisam do serviço de acessibilidade do ImfinixLook.", 2) {
                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                }
                Ui.note(col, "Na lista de acessibilidade, ative o ImfinixLook. O serviço só executa a ação do gesto que você fizer na alça: o ImfinixLook não lê o conteúdo da tela.")
            }
        }

        Ui.section(col, "Apps")
        Ui.card(col, "📱", "Abrir app rapidamente", "Lista de todos os apps instalados, ordenados por nome", 1) {
            startActivity(Intent(this, AppPickerActivity::class.java))
        }

        Ui.section(col, "Gestos do sistema")
        Ui.card(col, "🧭", "Navegação por gestos", "Ative a navegação por gestos do XOS em Configurações", 2) {
            try {
                startActivity(Intent(Settings.ACTION_SETTINGS))
            } catch (e: Exception) {
                Ui.toast(this, "Indisponível")
            }
        }
        Ui.card(col, "♿", "Gestos de acessibilidade", "Toque assistido, ampliação e atalhos de acessibilidade", 3) {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        Ui.card(col, "🏠", "Tela inicial", "Grade de ícones, estilo e gestos do launcher", 4) {
            try {
                startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
            } catch (e: Exception) {
                Ui.toast(this, "Indisponível neste aparelho")
            }
        }

        Ui.note(col, "Gestos como toque nas costas, três dedos e botão lateral exigem root ou outros recursos do sistema: não fazem parte desta alça.")
    }

    /** Bloco de ações de um lado (r = direita, l = esquerda). */
    private fun sideActions(col: LinearLayout, side: String, title: String, visible: Boolean, actionMode: Boolean) {
        if (!visible) return
        Ui.section(col, "Ações - $title")
        actionRow(col, side, "tap", "👆", "Toque na alça")
        actionRow(col, side, "in", "↔", "Deslizar para dentro da tela")
        if (actionMode) {
            actionRow(col, side, "up", "⬆", "Deslizar para cima")
            actionRow(col, side, "down", "⬇", "Deslizar para baixo")
        }
    }

    private fun actionRow(col: LinearLayout, side: String, gesture: String, emoji: String, title: String) {
        val current = EdgeActions.label(EdgeActions.get(this, side, gesture))
        Ui.card(col, emoji, title, "Agora: $current", -1) {
            AlertDialog.Builder(this)
                .setTitle(title)
                .setItems(EdgeActions.all.map { it.label }.toTypedArray()) { _, which ->
                    EdgeActions.set(this, side, gesture, EdgeActions.all[which].id)
                    build()
                }
                .show()
        }
    }
}