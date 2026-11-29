package com.imfinix.look

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Backup local das preferências do ImfinixLook. Não inclui chaves de API nem conteúdo de notificações. */
object BackupManager {

    private val PREFS_FILES = listOf(
        "imfinix_theme",
        "imfinix_wall",
        "imfinix_state",
        "sound_profiles",
        "imfinix_depth",
        "imfinix_glass",
        "imfinix_icons",
        "imfinix_clock",
        "imfinix_lock",
        "imfinix_edge"
    )

    private const val HISTORY_PREFS = "imfinix_config_history"
    private const val HISTORY_KEY = "entries"
    private const val MAX_HISTORY = 100

    private fun backupFile(c: Context): File =
        File(c.getExternalFilesDir(null) ?: c.filesDir, "imfinix-backup.json")

    private fun safetyFile(c: Context): File =
        File(c.filesDir, "imfinix-pre-restore.json")

    private fun now(): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())

    /** Foto das configurações atuais como JSON (usada pelo backup e por Meus Visuais). */
    fun snapshot(c: Context): JSONObject = snapshotPair(c).first

    private fun countOf(root: JSONObject): Int {
        var total = 0
        PREFS_FILES.forEach { name -> total += root.optJSONObject(name)?.length() ?: 0 }
        return total
    }

    private fun snapshotPair(c: Context): Pair<JSONObject, Int> {
        val root = JSONObject()
        var count = 0

        PREFS_FILES.forEach { name ->
            val all = c.getSharedPreferences(name, Context.MODE_PRIVATE).all
            val obj = JSONObject()

            all.forEach { (key, value) ->
                when (value) {
                    is Boolean, is Int, is Long, is String -> obj.put(key, value)
                    is Float -> obj.put(key, value.toDouble())
                    is Set<*> -> {
                        val values = JSONArray()
                        value.filterIsInstance<String>().forEach { values.put(it) }

                        val wrapped = JSONObject()
                            .put("__imfinix_type", "string_set")
                            .put("values", values)

                        obj.put(key, wrapped)
                    }
                }

                if (obj.has(key)) count++
            }

            root.put(name, obj)
        }

        root.put("_app", "imfinixlook")
        root.put("_version", 2)
        root.put("_created_at", now())
        root.put("_included_preferences", JSONArray(PREFS_FILES))
        root.put(
            "_excluded",
            JSONArray(
                listOf(
                    "imfinix_ai (chaves e modelos)",
                    "notif_log (conteúdo privado das notificações)"
                )
            )
        )

        return Pair(root, count)
    }

    /** true se o JSON é um backup/visual do ImfinixLook (usado por Meus Visuais). */
    fun isValid(root: JSONObject): Boolean = validate(root) == null

    /** Aplica uma foto de configurações. Devolve quantos ajustes foram gravados, ou -1 se não for do ImfinixLook. */
    fun applySnapshot(c: Context, root: JSONObject): Int {
        if (!isValid(root)) return -1
        var count = 0
        PREFS_FILES.forEach { name ->
            val obj = root.optJSONObject(name) ?: return@forEach
            val editor = c.getSharedPreferences(name, Context.MODE_PRIVATE).edit()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                when (val value = obj.opt(key)) {
                    is Boolean -> editor.putBoolean(key, value)
                    is Int -> editor.putInt(key, value)
                    is Long -> editor.putLong(key, value)
                    is Double -> editor.putFloat(key, value.toFloat())
                    is String -> editor.putString(key, value)
                    is JSONObject -> {
                        if (value.optString("__imfinix_type") == "string_set") {
                            val array = value.optJSONArray("values") ?: JSONArray()
                            val set = mutableSetOf<String>()
                            for (i in 0 until array.length()) {
                                val item = array.optString(i, "")
                                if (item.isNotEmpty()) set.add(item)
                            }
                            editor.putStringSet(key, set)
                        }
                    }
                }
                count++
            }
            editor.apply()
        }
        return count
    }

    private fun validate(root: JSONObject): String? {
        if (root.optString("_app") != "imfinixlook") {
            return "Esse arquivo não é um backup do ImfinixLook."
        }

        val version = root.optInt("_version", 1)

        if (version !in 1..2) {
            return "Versão de backup não compatível: $version."
        }

        if (PREFS_FILES.none { root.has(it) }) {
            return "O backup não contém configurações reconhecidas."
        }

        return null
    }

    fun export(c: Context): String {
        return try {
            val (root, count) = snapshotPair(c)
            val file = backupFile(c)

            file.parentFile?.mkdirs()
            file.writeText(root.toString(2))

            record(
                c,
                "Backup local criado",
                "$count valores • ${file.name}"
            )

            "Backup salvo no aparelho ($count configurações). " +
                "Chaves de IA e histórico de notificações foram excluídos por segurança. ✅"

        } catch (e: Exception) {
            "Falha ao criar backup: ${e.message ?: "erro desconhecido"}"
        }
    }

    fun backupExists(c: Context): Boolean =
        backupFile(c).exists()

    fun backupSummary(c: Context): String {
        val file = backupFile(c)

        if (!file.exists()) {
            return "Nenhum backup local encontrado."
        }

        return try {
            val root = JSONObject(file.readText())

            "Backup de ${root.optString("_created_at", "data não informada")} " +
                "• ${file.length() / 1024} KB"

        } catch (_: Exception) {
            "Existe um arquivo de backup, mas não foi possível ler seus dados."
        }
    }

    fun writeToUri(c: Context, uri: Uri): String {
        return try {
            val (root, count) = snapshotPair(c)

            val output: OutputStream =
                c.contentResolver.openOutputStream(uri)
                    ?: return "Não foi possível abrir o destino para gravação."

            output.use {
                it.write(root.toString(2).toByteArray(Charsets.UTF_8))
            }

            record(
                c,
                "Backup exportado",
                "$count valores • arquivo escolhido pelo usuário"
            )

            "Backup exportado com $count configurações. ✅"

        } catch (e: Exception) {
            "Falha ao exportar: ${e.message ?: "erro desconhecido"}"
        }
    }

    fun restore(c: Context): String {
        return try {
            val file = backupFile(c)

            if (!file.exists()) {
                return "Nenhum backup encontrado. Faça um backup primeiro."
            }

            val root = JSONObject(file.readText())

            restoreRoot(c, root, "backup local")

        } catch (e: Exception) {
            "Falha ao restaurar: ${e.message ?: "erro desconhecido"}"
        }
    }

    fun restoreFromUri(c: Context, uri: Uri): String {
        return try {
            val input: InputStream =
                c.contentResolver.openInputStream(uri)
                    ?: return "Não foi possível abrir o arquivo selecionado."

            val content = input.bufferedReader(Charsets.UTF_8).use {
                it.readText()
            }

            restoreRoot(c, JSONObject(content), "arquivo importado")

        } catch (e: Exception) {
            "Falha ao importar/restaurar: ${e.message ?: "arquivo inválido"}"
        }
    }

    private fun restoreRoot(
        c: Context,
        root: JSONObject,
        source: String
    ): String {

        validate(root)?.let {
            return it
        }

        // Guarda o estado atual antes de sobrescrever qualquer preferência.
        val before = snapshotPair(c).first
        safetyFile(c).writeText(before.toString(2))

        var restored = 0

        PREFS_FILES.forEach { name ->
            val obj = root.optJSONObject(name) ?: return@forEach

            val editor = c.getSharedPreferences(
                name,
                Context.MODE_PRIVATE
            ).edit().clear()

            val keys = obj.keys()

            while (keys.hasNext()) {
                val key = keys.next()
                val value = obj.opt(key)

                when (value) {
                    is Boolean -> editor.putBoolean(key, value)
                    is Int -> editor.putInt(key, value)
                    is Long -> editor.putLong(key, value)
                    is Double -> editor.putFloat(key, value.toFloat())
                    is String -> editor.putString(key, value)

                    is JSONObject -> {
                        if (value.optString("__imfinix_type") == "string_set") {
                            val array =
                                value.optJSONArray("values") ?: JSONArray()

                            val set = mutableSetOf<String>()

                            for (i in 0 until array.length()) {
                                val item = array.optString(i, "")

                                if (item.isNotEmpty()) {
                                    set.add(item)
                                }
                            }

                            editor.putStringSet(key, set)
                            restored++
                        }
                    }

                    is JSONArray -> {
                        val set = mutableSetOf<String>()

                        for (i in 0 until value.length()) {
                            set.add(value.optString(i, ""))
                        }

                        editor.putStringSet(key, set)
                    }
                }

                if (
                    value !is JSONObject ||
                    value.optString("__imfinix_type") != "string_set"
                ) {
                    restored++
                }
            }

            editor.apply()
        }

        record(
            c,
            "Configurações restauradas",
            "$restored valores • origem: $source • cópia de segurança anterior criada"
        )

        return "Restauração concluída: $restored configurações. " +
            "Uma cópia do estado anterior foi guardada para recuperação. " +
            "Reabra os módulos para atualizar a interface. ✅"
    }

    fun restorePreviousState(c: Context): String {
        return try {
            val file = safetyFile(c)

            if (!file.exists()) {
                return "Não existe uma cópia anterior de segurança."
            }

            restoreRoot(
                c,
                JSONObject(file.readText()),
                "cópia anterior à última restauração"
            )

        } catch (e: Exception) {
            "Não foi possível recuperar o estado anterior: ${e.message}"
        }
    }

    fun hasPreviousState(c: Context): Boolean =
        safetyFile(c).exists()

    fun record(c: Context, action: String, details: String) {
        try {
            val prefs = c.getSharedPreferences(
                HISTORY_PREFS,
                Context.MODE_PRIVATE
            )

            val old = JSONArray(
                prefs.getString(HISTORY_KEY, "[]") ?: "[]"
            )

            val updated = JSONArray()

            updated.put(
                JSONObject()
                    .put("time", now())
                    .put("action", action)
                    .put("details", details)
            )

            val start =
                (old.length() - MAX_HISTORY + 1).coerceAtLeast(0)

            for (i in start until old.length()) {
                updated.put(old.getJSONObject(i))
            }

            prefs.edit()
                .putString(HISTORY_KEY, updated.toString())
                .apply()

        } catch (_: Exception) {
            // O histórico nunca deve impedir uma operação principal.
        }
    }

    fun history(c: Context): List<String> {
        return try {
            val array = JSONArray(
                c.getSharedPreferences(
                    HISTORY_PREFS,
                    Context.MODE_PRIVATE
                ).getString(HISTORY_KEY, "[]") ?: "[]"
            )

            (0 until array.length()).map { i ->
                val item = array.getJSONObject(i)

                "${item.optString("time")}\n" +
                    "${item.optString("action")}\n" +
                    "${item.optString("details")}"
            }

        } catch (_: Exception) {
            emptyList()
        }
    }
}
