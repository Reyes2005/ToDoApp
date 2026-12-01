package net.delraf.recuerdame.backup

import net.delraf.recuerdame.BuildConfig
import net.delraf.recuerdame.data.local.RecurrenceType
import net.delraf.recuerdame.data.local.TaskEntity
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Gestiona la exportación e importación de paquetes de respaldo (.zip) de RecuerdaME.
 * Cada paquete contiene:
 *  - manifest.json: metadatos, versión de formato, fecha, conteo y firma SHA-256.
 *  - tasks.json: arreglo JSON con todas las tareas y su configuración de recordatorio.
 */
object BackupManager {

    const val CURRENT_FORMAT_VERSION = 1
    private const val MANIFEST_ENTRY = "manifest.json"
    private const val TASKS_ENTRY = "tasks.json"

    fun suggestedBackupFileName(nowMillis: Long = System.currentTimeMillis()): String {
        val formatter = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US)
        return "RecuerdaME_respaldo_${formatter.format(Date(nowMillis))}.zip"
    }

    fun exportToStream(
        tasks: List<TaskEntity>,
        outputStream: OutputStream,
        exportedAtMillis: Long = System.currentTimeMillis()
    ): BackupOperationResult {
        return try {
            val tasksJsonBytes = serializeTasks(tasks).toByteArray(StandardCharsets.UTF_8)
            val sha256 = sha256Hex(tasksJsonBytes)
            val manifest = BackupManifest(
                formatVersion = CURRENT_FORMAT_VERSION,
                appName = "RecuerdaME",
                appVersion = BuildConfig.VERSION_NAME,
                exportedAtMillis = exportedAtMillis,
                taskCount = tasks.size,
                tasksSha256 = sha256
            )
            val manifestBytes = serializeManifest(manifest).toByteArray(StandardCharsets.UTF_8)

            ZipOutputStream(outputStream).use { zip ->
                zip.putNextEntry(ZipEntry(MANIFEST_ENTRY))
                zip.write(manifestBytes)
                zip.closeEntry()

                zip.putNextEntry(ZipEntry(TASKS_ENTRY))
                zip.write(tasksJsonBytes)
                zip.closeEntry()
            }

            BackupOperationResult.Success(
                message = "¡Copia de seguridad guardada con éxito! (${tasks.size} tarea(s)).",
                taskCount = tasks.size
            )
        } catch (_: Exception) {
            BackupOperationResult.Error(
                "No pudimos guardar tu copia de seguridad. Verifica el espacio disponible e intenta de nuevo."
            )
        }
    }

    fun readAndValidatePackage(inputStream: InputStream): Result<ParsedBackupPackage> {
        return try {
            var manifestBytes: ByteArray? = null
            var tasksBytes: ByteArray? = null

            ZipInputStream(inputStream).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val content = readEntryBytes(zip)
                        when (entry.name) {
                            MANIFEST_ENTRY -> manifestBytes = content
                            TASKS_ENTRY -> tasksBytes = content
                        }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }

            val rawManifest = manifestBytes
                ?: return Result.failure(IllegalArgumentException("El archivo elegido no es una copia de seguridad válida de RecuerdaME."))
            val rawTasks = tasksBytes
                ?: return Result.failure(IllegalArgumentException("El archivo elegido no contiene tareas de RecuerdaME."))

            val manifest = parseManifest(String(rawManifest, StandardCharsets.UTF_8))
            if (manifest.formatVersion > CURRENT_FORMAT_VERSION) {
                return Result.failure(
                    IllegalStateException(
                        "Esta copia de seguridad se creó con una versión más nueva de RecuerdaME. Actualiza la app antes de restaurarla."
                    )
                )
            }

            val actualSha = sha256Hex(rawTasks)
            if (!actualSha.equals(manifest.tasksSha256, ignoreCase = true)) {
                return Result.failure(
                    SecurityException("Esta copia de seguridad parece estar dañada o incompleta y no se pudo restaurar.")
                )
            }

            val tasks = parseTasks(String(rawTasks, StandardCharsets.UTF_8))
            Result.success(ParsedBackupPackage(manifest = manifest, tasks = tasks))
        } catch (_: Exception) {
            Result.failure(
                IllegalArgumentException(
                    "No pudimos abrir este archivo como una copia de seguridad válida de RecuerdaME."
                )
            )
        }
    }

    private fun readEntryBytes(zip: ZipInputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(4 * 1024)
        var read: Int
        while (zip.read(buffer).also { read = it } != -1) {
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun serializeManifest(manifest: BackupManifest): String {
        return JSONObject().apply {
            put("formatVersion", manifest.formatVersion)
            put("appName", manifest.appName)
            put("appVersion", manifest.appVersion)
            put("exportedAtMillis", manifest.exportedAtMillis)
            put("taskCount", manifest.taskCount)
            put("tasksSha256", manifest.tasksSha256)
        }.toString(2)
    }

    private fun parseManifest(rawJson: String): BackupManifest {
        val json = JSONObject(rawJson)
        return BackupManifest(
            formatVersion = json.getInt("formatVersion"),
            appName = json.optString("appName", "RecuerdaME"),
            appVersion = json.optString("appVersion", BuildConfig.VERSION_NAME),
            exportedAtMillis = json.optLong("exportedAtMillis", System.currentTimeMillis()),
            taskCount = json.optInt("taskCount", 0),
            tasksSha256 = json.getString("tasksSha256")
        )
    }

    private fun serializeTasks(tasks: List<TaskEntity>): String {
        val array = JSONArray()
        for (task in tasks) {
            val item = JSONObject().apply {
                put("title", task.title)
                put("description", task.description)
                put("isCompleted", task.isCompleted)
                put("createdAt", task.createdAt)
                put("updatedAt", task.updatedAt)
                if (task.reminderTimeMillis != null) {
                    put("reminderTimeMillis", task.reminderTimeMillis)
                } else {
                    put("reminderTimeMillis", JSONObject.NULL)
                }
                put("recurrenceType", task.recurrenceType)
                put("recurrenceInterval", task.recurrenceInterval)
                put("isReminderEnabled", task.isReminderEnabled)
            }
            array.put(item)
        }
        return JSONObject().apply {
            put("tasks", array)
        }.toString(2)
    }

    private fun parseTasks(rawJson: String): List<TaskEntity> {
        val root = JSONObject(rawJson)
        val array = root.getJSONArray("tasks")
        val list = mutableListOf<TaskEntity>()
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val title = obj.optString("title", "").trim()
            if (title.isEmpty()) continue
            val reminderTime = if (obj.isNull("reminderTimeMillis")) {
                null
            } else {
                obj.optLong("reminderTimeMillis").takeIf { it > 0L }
            }
            list.add(
                TaskEntity(
                    id = 0L,
                    title = title,
                    description = obj.optString("description", "").trim(),
                    isCompleted = obj.optBoolean("isCompleted", false),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
                    reminderTimeMillis = reminderTime,
                    recurrenceType = RecurrenceType.fromStored(obj.optString("recurrenceType")).name,
                    recurrenceInterval = obj.optInt("recurrenceInterval", 1).coerceAtLeast(1),
                    isReminderEnabled = obj.optBoolean("isReminderEnabled", false) && reminderTime != null
                )
            )
        }
        return list
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }
}
