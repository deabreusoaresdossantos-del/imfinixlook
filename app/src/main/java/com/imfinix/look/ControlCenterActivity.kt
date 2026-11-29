package com.imfinix.look

import android.app.Activity
import android.app.ActivityManager
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.format.Formatter
import android.widget.LinearLayout

class ControlCenterActivity : Activity() {

    companion object {
        private const val REQUEST_EXPORT = 4101
        private const val REQUEST_IMPORT = 4102
    }

    private lateinit var content: LinearLayout
    private var skipFirstResume = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        build()
    }

    override fun onResume() {
        super.onResume()

        if (skipFirstResume) {
            skipFirstResume = false
        } else if (::content.isInitialized) {
            build()
        }
    }

    private fun build() {
        content = Ui.root(this)

        Ui.header(
            content,
            "Central de Controle",
            "Utilitários, diagnóstico e segurança das configurações"
        )

        Ui.hero(
            content,
            "Controle inteligente",
            "Acompanhe o aparelho e gerencie cópias das configurações do ImfinixLook.",
            "🛠️"
        )

        Ui.section(content, "Estado do aparelho")

        Ui.card(
            content,
            "📱",
            "Dispositivo",
            "${Build.MANUFACTURER} ${Build.MODEL}\n" +
                "Android ${Build.VERSION.RELEASE} • API ${Build.VERSION.SDK_INT}",
            0
        ) {}

        Ui.card(
            content,
            "🔋",
            "Bateria",
            batterySummary(),
            1
        ) {}

        Ui.card(
            content,
            "🧠",
            "Memória",
            memorySummary(),
            2
        ) {}

        Ui.card(
            content,
            "💾",
            "Armazenamento do app",
            storageSummary(),
            3
        ) {}

        Ui.section(content, "Permissões e acessos")

        Ui.card(
            content,
            if (Settings.System.canWrite(this)) "✅" else "⚙️",
            "Modificar configurações do sistema",
            if (Settings.System.canWrite(this))
                "Permissão concedida"
            else
                "Não concedida — necessária apenas para controles compatíveis",
            4
        ) {
            openSetting(Settings.ACTION_MANAGE_WRITE_SETTINGS)
        }

        Ui.card(
            content,
            if (Settings.canDrawOverlays(this)) "✅" else "⚙️",
            "Sobrepor a outros apps",
            if (Settings.canDrawOverlays(this))
                "Permissão concedida"
            else
                "Não concedida — usada pela alça lateral e recursos flutuantes",
            5
        ) {
            openSetting(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
        }

        Ui.card(
            content,
            if (notificationAccessEnabled()) "✅" else "⚙️",
            "Acesso às notificações",
            if (notificationAccessEnabled())
                "Permissão concedida"
            else
                "Não concedida — necessária para o histórico de notificações",
            6
        ) {
            openSetting(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        }

        Ui.card(
            content,
            if (accessibilityEnabled()) "✅" else "⚙️",
            "Serviço de acessibilidade",
            if (accessibilityEnabled())
                "Serviço do ImfinixLook ativado"
            else
                "Desativado — habilite somente se for usar recursos de acessibilidade",
            7
        ) {
            openSetting(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        }

        Ui.note(
            content,
            "O ImfinixLook não concede permissões sozinho. " +
                "Você decide quais acessos liberar nas configurações do Android."
        )

        Ui.section(content, "Backup e restauração")

        Ui.card(
            content,
            "🗄️",
            "Backup local",
            BackupManager.backupSummary(this),
            8
        ) {
            Ui.toast(
                this,
                BackupManager.export(applicationContext)
            )
            build()
        }

        Ui.button(
            content,
            "Exportar backup para arquivo",
            primary = true
        ) {
            createExportDocument()
        }

        Ui.button(
            content,
            "Importar e restaurar arquivo",
            primary = false
        ) {
            openImportDocument()
        }

        Ui.card(
            content,
            "♻️",
            "Recuperar estado anterior",
            if (BackupManager.hasPreviousState(this))
                "Existe uma cópia de segurança criada antes da última restauração"
            else
                "Nenhuma cópia anterior disponível",
            9
        ) {
            AlertDialog.Builder(this)
                .setTitle("Recuperar configurações anteriores?")
                .setMessage(
                    "As preferências atuais dos módulos serão substituídas " +
                        "pela cópia de segurança anterior."
                )
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Recuperar") { _, _ ->
                    Ui.toast(
                        this,
                        BackupManager.restorePreviousState(applicationContext)
                    )
                    build()
                }
                .show()
        }

        Ui.note(
            content,
            "O backup inclui preferências dos módulos, temas, wallpapers e perfis. " +
                "Por segurança, não inclui chaves de API nem o conteúdo privado " +
                "das notificações. Não salva permissões do Android, contas ou " +
                "dados internos de outros aplicativos."
        )

        Ui.section(content, "Histórico de operações")

        val entries = BackupManager.history(this)

        Ui.card(
            content,
            "📜",
            "Ver histórico",
            if (entries.isEmpty())
                "Nenhuma operação registrada ainda"
            else
                "${entries.size} operações registradas neste aparelho",
            10
        ) {
            val message =
                if (entries.isEmpty()) {
                    "Ainda não há operações para mostrar."
                } else {
                    entries.asReversed().joinToString(
                        "\n\n──────────────\n\n"
                    )
                }

            AlertDialog.Builder(this)
                .setTitle("Histórico do ImfinixLook")
                .setMessage(message)
                .setPositiveButton("Fechar", null)
                .setNeutralButton("Limpar histórico") { _, _ ->
                    getSharedPreferences(
                        "imfinix_config_history",
                        MODE_PRIVATE
                    ).edit().clear().apply()

                    BackupManager.record(
                        this,
                        "Histórico limpo",
                        "O usuário limpou o registro local de operações"
                    )

                    build()
                }
                .show()
        }

        Ui.section(content, "Diagnóstico")

        if (CrashLogger.hasLog(application as android.app.Application)) {
            Ui.card(
                content,
                "🚨",
                "Relatório de falhas",
                "Existe um relatório de erro salvo no aparelho.",
                11
            ) {
                AlertDialog.Builder(this)
                    .setTitle("Relatório de falhas")
                    .setMessage(
                        CrashLogger.read(
                            application as android.app.Application
                        )
                    )
                    .setPositiveButton("Fechar", null)
                    .setNeutralButton("Limpar") { _, _ ->
                        CrashLogger.clear(
                            application as android.app.Application
                        )
                        build()
                    }
                    .show()
            }
        } else {
            Ui.card(
                content,
                "✅",
                "Integridade do app",
                "Nenhuma falha registrada pelo monitor atual.",
                11
            ) {}
        }
    }

    private fun batterySummary(): String {
        val intent = registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        ) ?: return "Informações de bateria indisponíveis"

        val level = intent.getIntExtra(
            BatteryManager.EXTRA_LEVEL,
            -1
        )

        val scale = intent.getIntExtra(
            BatteryManager.EXTRA_SCALE,
            100
        ).coerceAtLeast(1)

        val percent =
            if (level >= 0) (level * 100) / scale else -1

        val status = intent.getIntExtra(
            BatteryManager.EXTRA_STATUS,
            -1
        )

        val charging =
            status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL

        return if (percent >= 0) {
            "$percent% • ${
                if (charging) "carregando ou conectado" else "em uso"
            }"
        } else {
            "Nível indisponível"
        }
    }

    private fun memorySummary(): String {
        val manager =
            getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager

        val info = ActivityManager.MemoryInfo()
        manager.getMemoryInfo(info)

        return "Disponível: ${Formatter.formatFileSize(this, info.availMem)} " +
            "• Total: ${Formatter.formatFileSize(this, info.totalMem)} " +
            "• ${
                if (info.lowMemory)
                    "memória baixa detectada"
                else
                    "sem alerta de memória baixa"
            }"
    }

    private fun storageSummary(): String {
        val dir = filesDir
        val stat = android.os.StatFs(dir.absolutePath)

        val total = stat.blockCountLong * stat.blockSizeLong
        val free = stat.availableBlocksLong * stat.blockSizeLong

        return "Espaço livre na partição do app: " +
            "${Formatter.formatFileSize(this, free)} " +
            "• Total: ${Formatter.formatFileSize(this, total)}"
    }

    private fun notificationAccessEnabled(): Boolean {
        val enabled = Settings.Secure.getString(
            contentResolver,
            "enabled_notification_listeners"
        ) ?: return false

        return enabled.contains(packageName)
    }

    private fun accessibilityEnabled(): Boolean {
        val enabled = Settings.Secure.getInt(
            contentResolver,
            Settings.Secure.ACCESSIBILITY_ENABLED,
            0
        ) == 1

        if (!enabled) return false

        val services = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        return services.contains(packageName)
    }

    private fun openSetting(action: String) {
        try {
            val intent =
                if (
                    action == Settings.ACTION_MANAGE_WRITE_SETTINGS ||
                    action == Settings.ACTION_MANAGE_OVERLAY_PERMISSION
                ) {
                    Intent(
                        action,
                        android.net.Uri.parse("package:$packageName")
                    )
                } else {
                    Intent(action)
                }

            startActivity(intent)

        } catch (_: Exception) {
            Ui.toast(
                this,
                "Essa tela de configuração não está disponível neste aparelho."
            )
        }
    }

    private fun createExportDocument() {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"

            putExtra(
                Intent.EXTRA_TITLE,
                "imfinixlook-backup.json"
            )
        }

        try {
            startActivityForResult(intent, REQUEST_EXPORT)
        } catch (_: Exception) {
            Ui.toast(
                this,
                "Não foi possível abrir o seletor de arquivos."
            )
        }
    }

    private fun openImportDocument() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
        }

        try {
            startActivityForResult(intent, REQUEST_IMPORT)
        } catch (_: Exception) {
            Ui.toast(
                this,
                "Não foi possível abrir o seletor de arquivos."
            )
        }
    }

    @Deprecated("Compatibilidade com Activity tradicional do projeto")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (resultCode != RESULT_OK) return

        val uri = data?.data ?: return

        when (requestCode) {
            REQUEST_EXPORT -> {
                Ui.toast(
                    this,
                    BackupManager.writeToUri(applicationContext, uri)
                )
                build()
            }

            REQUEST_IMPORT -> {
                AlertDialog.Builder(this)
                    .setTitle("Restaurar este backup?")
                    .setMessage(
                        "As preferências dos módulos incluídas no arquivo " +
                            "substituirão as atuais. Uma cópia do estado atual " +
                            "será guardada antes da restauração."
                    )
                    .setNegativeButton("Cancelar", null)
                    .setPositiveButton("Restaurar") { _, _ ->
                        Ui.toast(
                            this,
                            BackupManager.restoreFromUri(
                                applicationContext,
                                uri
                            )
                        )
                        build()
                    }
                    .show()
            }
        }
    }
}
