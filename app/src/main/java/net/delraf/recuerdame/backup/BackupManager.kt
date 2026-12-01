package net.delraf.recuerdame.backup

import net.delraf.recuerdame.BuildConfig
import net.delraf.recuerdame.data.local.RecurrenceType
import net.delraf.recuerdame.data.local.TaskEntity
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipInputStream

/**
 * Gestiona copias de seguridad portables de RecuerdaME.
 *
 * - Exporta un archivo único .json autoverificable (formato v2), fácil de guardar y compartir
 *   sin que gestores de archivos o mensajería lo bloqueen o descompriman.
 * - Al importar, detecta automáticamente y acepta:
 *     1) Archivo único .json (formato v2 actual).
 *     2) Paquete .zip anterior (v2.0.0 / v2.0.1), incluso si fue reempaquetado en subcarpetas.
 *     3) Archivo tasks.json suelto extraído de un respaldo .zip anterior.
 */
object BackupManager {

    const val CURRENT_FORMAT_VERSION = 2
    private const val LEGACY_ZIP_FORMAT_VERSION = 1
    private const val MANIFEST_ENTRY = "manifest.json"
    private const val TASKS_ENTRY = "tasks.json"
    private const val MAX_BACKUP_BYTES = 10 * 1024 * 1024 // 10 MB

    fun suggestedBackupFileName(nowMillis: Long = System.currentTimeMillis()): String {
        val formatter = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US)
        return "RecuerdaME_copia_${formatter.format(Date(nowMillis))}.json"
    }

    fun exportToStream(
        tasks: List<TaskEntity>,
        outputStream: OutputStream,
        exportedAtMillis: Long = System.currentTimeMillis()
    ): BackupOperationResult {
        return try {
            val tasksArray = buildTasksArray(tasks)
            val tasksCanonical = tasksArray.toString()
            val sha256 = sha256Hex(tasksCanonical.toByteArray(StandardCharsets.UTF_8))

            val payload = JSONObject().apply {
                put("app", "RecuerdaME")
                put("formatVersion", CURRENT_FORMAT_VERSION)
                put("appVersion", BuildConfig.VERSION_NAME)
                put("exportedAtMillis", exportedAtMillis)
                put("taskCount", tasks.size)
                put("tasksSha256", sha256)
                put("tasks", tasksArray)
            }.toString(2)

            outputStream.write(payload.toByteArray(StandardCharsets.UTF_8))
            outputStream.flush()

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
            val rawBytes = readBoundedBytes(inputStream, MAX_BACKUP_BYTES)
                ?: return Result.failure(
                    IllegalArgumentException("El archivo seleccionado es demasiado grande para ser una copia de seguridad de RecuerdaME.")
                )

            if (rawBytes.isEmpty()) {
                return Result.failure(
                    IllegalArgumentException("El archivo seleccionado está vacío.")
                )
            }

            if (isZipArchive(rawBytes)) {
                readLegacyZipBackup(rawBytes)
            } else {
                readJsonBackup(rawBytes)
            }
        } catch (_: Exception) {
            Result.failure(
                IllegalArgumentException(
                    "El archivo elegido no es una copia de seguridad compatible con RecuerdaME."
                )
            )
        }
    }

    private fun readJsonBackup(rawBytes: ByteArray): Result<ParsedBackupPackage> {
        val text = String(rawBytes, StandardCharsets.UTF_8).trim().removePrefix("\uFEFF")
        if (!text.startsWith("{")) {
            return Result.failure(
                IllegalArgumentException("El archivo elegido no es una copia de seguridad compatible con RecuerdaME.")
            )
        }

        val root = JSONObject(text)
        if (!root.has("tasks")) {
            return Result.failure(
                IllegalArgumentException("El archivo elegido no contiene tareas de RecuerdaME.")
            )
        }

        val tasksArray = root.getJSONArray("tasks")
        val isV2Package = root.optString("app") == "RecuerdaME" || root.has("formatVersion")

        if (isV2Package) {
            val appName = root.optString("app", "RecuerdaME")
            if (appName != "RecuerdaME") {
                return Result.failure(
                    IllegalArgumentException("Este archivo pertenece a otra aplicación y no es compatible con RecuerdaME.")
                )
            }
            val version = root.optInt("formatVersion", CURRENT_FORMAT_VERSION)
            if (version > CURRENT_FORMAT_VERSION) {
                return Result.failure(
                    IllegalStateException(
                        "Esta copia de seguridad se creó con una versión más nueva de RecuerdaME. Actualiza la app antes de restaurarla."
                    )
                )
            }
            val expectedSha = root.optString("tasksSha256", "")
            if (expectedSha.isNotBlank()) {
                val actualSha = sha256Hex(tasksArray.toString().toByteArray(StandardCharsets.UTF_8))
                if (!actualSha.equals(expectedSha, ignoreCase = true)) {
                    return Result.failure(
                        SecurityException("Esta copia de seguridad parece estar dañada o incompleta y no se pudo restaurar.")
                    )
                }
            }
            val tasks = parseTasksArray(tasksArray)
            val manifest = BackupManifest(
                formatVersion = version,
                appName = appName,
                appVersion = root.optString("appVersion", BuildConfig.VERSION_NAME),
                exportedAtMillis = root.optLong("exportedAtMillis", System.currentTimeMillis()),
                taskCount = tasks.size,
                tasksSha256 = expectedSha
            )
            return Result.success(ParsedBackupPackage(manifest = manifest, tasks = tasks))
        }

        // Respaldo tasks.json suelto extraído de un paquete .zip anterior
        val tasks = parseTasksArray(tasksArray)
        if (tasks.isEmpty() && tasksArray.length() > 0) {
            return Result.failure(
                IllegalArgumentException("El archivo elegido no tiene un formato de tareas compatible con RecuerdaME.")
            )
        }
        val manifest = BackupManifest(
            formatVersion = LEGACY_ZIP_FORMAT_VERSION,
            appName = "RecuerdaME",
            appVersion = "2.0",
            exportedAtMillis = System.currentTimeMillis(),
            taskCount = tasks.size,
            tasksSha256 = ""
        )
        return Result.success(ParsedBackupPackage(manifest = manifest, tasks = tasks))
    }

    private fun readLegacyZipBackup(rawZipBytes: ByteArray): Result<ParsedBackupPackage> {
        var manifestBytes: ByteArray? = null
        var tasksBytes: ByteArray? = null

        ZipInputStream(ByteArrayInputStream(rawZipBytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val fileName = entry.name.substringAfterLast('/')
                    when (fileName) {
                        MANIFEST_ENTRY -> manifestBytes = readZipEntryBounded(zip)
                        TASKS_ENTRY -> tasksBytes = readZipEntryBounded(zip)
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        val rawTasks = tasksBytes
            ?: return Result.failure(
                IllegalArgumentException("El archivo ZIP elegido no es una copia de seguridad válida de RecuerdaME.")
            )

        val rawManifest = manifestBytes
        if (rawManifest == null) {
            // Si el usuario comprimió solo tasks.json, lo aceptamos igualmente
            return readJsonBackup(rawTasks)
        }

        val manifest = parseLegacyManifest(String(rawManifest, StandardCharsets.UTF_8))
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

        val rootTasks = JSONObject(String(rawTasks, StandardCharsets.UTF_8))
        val tasks = parseTasksArray(rootTasks.getJSONArray("tasks"))
        return Result.success(ParsedBackupPackage(manifest = manifest, tasks = tasks))
    }

    private fun isZipArchive(bytes: ByteArray): Boolean {
        return bytes.size >= 4 &&
            bytes[0] == 0x50.toByte() &&
            bytes[1] == 0x4B.toByte() &&
            (bytes[2] == 0x03.toByte() || bytes[2] == 0x05.toByte() || bytes[2] == 0x07.toByte())
    }

    private fun readBoundedBytes(input: InputStream, maxBytes: Int): ByteArray? {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        var total = 0
        var read: Int
        while (input.read(buffer).also { read = it } != -1) {
            total += read
            if (total > maxBytes) return null
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun readZipEntryBounded(zip: ZipInputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(4 * 1024)
        var total = 0
        var read: Int
        while (zip.read(buffer).also { read = it } != -1) {
            total += read
            if (total > MAX_BACKUP_BYTES) {
                throw IllegalArgumentException("Archivo interno demasiado grande")
            }
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun parseLegacyManifest(rawJson: String): BackupManifest {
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

    private fun buildTasksArray(tasks: List<TaskEntity>): JSONArray {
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
        return array
    }

    private fun parseTasksArray(array: JSONArray): List<TaskEntity> {
        val list = mutableListOf<TaskEntity>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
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
