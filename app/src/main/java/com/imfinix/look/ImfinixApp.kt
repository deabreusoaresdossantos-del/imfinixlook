package com.imfinix.look

import android.app.Activity
import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ImfinixApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashLogger.install(this)
        // v3.1.0: aplica o tema "Vinil & Cafe" uma vez nesta atualizacao (aprovado pelo usuario);
        // se ele trocar de paleta depois, a escolha dele vale (a flag nao deixa reaplicar).
        val statePrefs = getSharedPreferences("imfinix_state", Context.MODE_PRIVATE)
        if (!statePrefs.getBoolean("palette_v31_applied", false)) {
            Theme.set(this, "rock")
            statePrefs.edit().putBoolean("palette_v31_applied", true).apply()
        }
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityCreated(a: Activity, s: Bundle?) {
                // telas deslizam de baixo pra cima ao abrir
                a.overridePendingTransition(R.anim.slide_in_up, R.anim.fade_out)
            }
            override fun onActivityResumed(a: Activity) {
                maybeAutoBackup(a)
            }
            override fun onActivityStarted(a: Activity) {}
            override fun onActivityPaused(a: Activity) {}
            override fun onActivityStopped(a: Activity) {}
            override fun onActivitySaveInstanceState(a: Activity, s: Bundle) {}
            override fun onActivityDestroyed(a: Activity) {}
        })
    }

    /** Backup automático "turnê": uma vez por dia, só no wi-fi, sem incomodar. */
    private fun maybeAutoBackup(a: Activity) {
        if (a !is MainActivity) return
        val prefs = a.getSharedPreferences("imfinix_state", Context.MODE_PRIVATE)
        val last = prefs.getLong("auto_backup_at", 0L)
        val now = System.currentTimeMillis()
        if (now - last < 24L * 60 * 60 * 1000) return
        val cm = a.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val net = cm.activeNetwork ?: return
        val caps = cm.getNetworkCapabilities(net) ?: return
        if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)) return
        prefs.edit().putLong("auto_backup_at", now).apply()
        Thread {
            try {
                BackupManager.export(a.application)
            } catch (_: Exception) {
            }
        }.start()
    }
}

object CrashLogger {

    private const val FILE = "crash.log"

    fun install(app: Application) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val sw = StringWriter()
                throwable.printStackTrace(PrintWriter(sw))
                val stamp = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.US).format(Date())
                val entry = "===== $stamp =====\nThread: ${thread.name}\n${sw}\n\n"
                File(app.filesDir, FILE).appendText(entry)
            } catch (_: Exception) {
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    fun hasLog(app: Application): Boolean {
        val f = File(app.filesDir, FILE)
        return f.exists() && f.length() > 0
    }

    fun read(app: Application): String {
        val f = File(app.filesDir, FILE)
        if (!f.exists()) return ""
        val text = f.readText()
        return if (text.length > 3500) "..." + text.takeLast(3500) else text
    }

    fun clear(app: Application) {
        try { File(app.filesDir, FILE).delete() } catch (_: Exception) {}
    }
}
