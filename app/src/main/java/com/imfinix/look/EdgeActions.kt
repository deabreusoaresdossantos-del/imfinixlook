package com.imfinix.look

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences

/**
 * Ações dos gestos laterais (Alça de Borda). Cada gesto de cada lado pode ter uma ação.
 * As ações do sistema usam o serviço de acessibilidade do ImfinixLook (ações globais do Android).
 */
object EdgeActions {

    data class Act(val id: String, val label: String)

    val all = listOf(
        Act("none", "Nada"),
        Act("apps", "Abrir a lista de apps"),
        Act("back", "Voltar"),
        Act("home", "Ir para o início"),
        Act("recents", "Apps recentes"),
        Act("notif", "Painel de notificações"),
        Act("qs", "Ajustes rápidos"),
        Act("lock", "Bloquear a tela"),
        Act("shot", "Captura de tela"),
        Act("power", "Menu de energia")
    )

    private const val PREFS = "imfinix_edge"

    fun prefs(c: Context): SharedPreferences = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** side: "r" (direita) ou "l" (esquerda). gesture: "tap", "in", "up" ou "down". */
    private fun defaultFor(gesture: String): String = when (gesture) {
        "in" -> "back"
        "tap" -> "apps"
        else -> "none"
    }

    fun get(c: Context, side: String, gesture: String): String =
        prefs(c).getString(side + "_" + gesture, null) ?: defaultFor(gesture)

    fun set(c: Context, side: String, gesture: String, id: String) {
        prefs(c).edit().putString(side + "_" + gesture, id).apply()
    }

    fun label(id: String): String = all.firstOrNull { it.id == id }?.label ?: "Nada"

    /** Executa a ação. Devolve false se não deu (ex.: acessibilidade desligada). */
    fun run(c: Context, id: String): Boolean {
        if (id == "none") return true
        if (id == "apps") {
            val i = Intent(c, AppPickerActivity::class.java)
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            c.startActivity(i)
            return true
        }
        val code = when (id) {
            "back" -> AccessibilityService.GLOBAL_ACTION_BACK
            "home" -> AccessibilityService.GLOBAL_ACTION_HOME
            "recents" -> AccessibilityService.GLOBAL_ACTION_RECENTS
            "notif" -> AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS
            "qs" -> AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS
            "power" -> AccessibilityService.GLOBAL_ACTION_POWER_DIALOG
            "lock" -> AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN
            "shot" -> AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT
            else -> -1
        }
        if (code < 0) return true
        if ((id == "lock" || id == "shot") && android.os.Build.VERSION.SDK_INT < 28) {
            Ui.toast(c, "Essa ação precisa do Android 9 ou mais novo")
            return false
        }
        val ok = ImfinixAccessibilityService.perform(code)
        if (!ok) Ui.toast(c, "Ative o serviço de acessibilidade do ImfinixLook")
        return ok
    }
}