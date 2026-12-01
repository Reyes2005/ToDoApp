package net.delraf.recuerdame

import net.delraf.recuerdame.backup.BackupManager
import net.delraf.recuerdame.backup.BackupOperationResult
import net.delraf.recuerdame.data.local.RecurrenceType
import net.delraf.recuerdame.data.local.TaskEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class BackupManagerTest {

    @Test
    fun exportarEImportarArchivoUnicoJson_preservaTareasYRecordatorios() {
        val original = listOf(
            TaskEntity(
                title = "Revisar esquemas SQLite",
                description = "Auditar migración v1 a v2",
                isCompleted = false,
                createdAt = 1000L,
                updatedAt = 2000L,
                reminderTimeMillis = 1_800_000_000_000L,
                recurrenceType = RecurrenceType.DAILY.name,
                recurrenceInterval = 1,
                isReminderEnabled = true
            ),
            TaskEntity(
                title = "Probar interfaz oscura",
                description = "",
                isCompleted = true,
                createdAt = 1500L,
                updatedAt = 2500L
            )
        )

        val out = ByteArrayOutputStream()
        val exportResult = BackupManager.exportToStream(original, out, exportedAtMillis = 9999L)
        assertTrue(exportResult is BackupOperationResult.Success)

        val jsonText = String(out.toByteArray(), StandardCharsets.UTF_8)
        assertTrue(jsonText.contains("\"app\": \"RecuerdaME\""))

        val parsed = BackupManager.readAndValidatePackage(ByteArrayInputStream(out.toByteArray()))
        assertTrue(parsed.isSuccess)
        val pkg = parsed.getOrThrow()
        assertEquals(2, pkg.manifest.taskCount)
        assertEquals(2, pkg.tasks.size)
        assertEquals("Revisar esquemas SQLite", pkg.tasks[0].title)
        assertEquals(RecurrenceType.DAILY, pkg.tasks[0].recurrence)
        assertTrue(pkg.tasks[0].isReminderEnabled)
        assertTrue(pkg.tasks[1].isCompleted)
    }

    @Test
    fun importarZipHeredadoConSubcarpeta_yTasksJsonSuelto_funcionanCorrectamente() {
        val tasksJson = """{"tasks":[{"title":"Tarea desde ZIP anterior","description":"Compatible","isCompleted":false,"createdAt":500,"updatedAt":600}]}"""
        val tasksBytes = tasksJson.toByteArray(StandardCharsets.UTF_8)
        val sha = MessageDigest.getInstance("SHA-256").digest(tasksBytes)
            .joinToString("") { "%02x".format(it) }

        val zipOut = ByteArrayOutputStream()
        ZipOutputStream(zipOut).use { zip ->
            zip.putNextEntry(ZipEntry("subcarpeta/manifest.json"))
            zip.write(
                """{"formatVersion":1,"appName":"RecuerdaME","appVersion":"2.0.1","exportedAtMillis":1234,"taskCount":1,"tasksSha256":"$sha"}"""
                    .toByteArray(StandardCharsets.UTF_8)
            )
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("subcarpeta/tasks.json"))
            zip.write(tasksBytes)
            zip.closeEntry()
        }

        val parsedZip = BackupManager.readAndValidatePackage(ByteArrayInputStream(zipOut.toByteArray()))
        assertTrue(parsedZip.isSuccess)
        assertEquals("Tarea desde ZIP anterior", parsedZip.getOrThrow().tasks.first().title)

        val parsedLooseJson = BackupManager.readAndValidatePackage(ByteArrayInputStream(tasksBytes))
        assertTrue(parsedLooseJson.isSuccess)
        assertEquals("Tarea desde ZIP anterior", parsedLooseJson.getOrThrow().tasks.first().title)
    }

    @Test
    fun archivoNoCompatibleOHashAlterado_retornaFalloClaro() {
        val fakeText = "Esto es una imagen o documento ajeno".toByteArray(StandardCharsets.UTF_8)
        assertTrue(BackupManager.readAndValidatePackage(ByteArrayInputStream(fakeText)).isFailure)

        val otherAppJson = """{"app":"OtraApp","tasks":[{"title":"X"}]}""".toByteArray(StandardCharsets.UTF_8)
        assertTrue(BackupManager.readAndValidatePackage(ByteArrayInputStream(otherAppJson)).isFailure)

        val tamperedV2 = """{"app":"RecuerdaME","formatVersion":2,"tasksSha256":"0000bad","tasks":[{"title":"Alterada"}]}"""
            .toByteArray(StandardCharsets.UTF_8)
        assertTrue(BackupManager.readAndValidatePackage(ByteArrayInputStream(tamperedV2)).isFailure)
    }
}
