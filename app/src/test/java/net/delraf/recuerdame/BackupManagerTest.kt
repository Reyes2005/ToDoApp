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
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class BackupManagerTest {

    @Test
    fun exportarEImportarPaqueteZip_preservaTareasYRecordatorios() {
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
    fun paqueteConHashAlteradoOIncompleto_retornaFallo() {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry("manifest.json"))
            zip.write(
                """{"formatVersion":1,"appName":"RecuerdaME","appVersion":"2.0.0","exportedAtMillis":100,"taskCount":1,"tasksSha256":"0000deadbeef"}"""
                    .toByteArray(StandardCharsets.UTF_8)
            )
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("tasks.json"))
            zip.write("""{"tasks":[{"title":"Alterada"}]}""".toByteArray(StandardCharsets.UTF_8))
            zip.closeEntry()
        }

        val parsed = BackupManager.readAndValidatePackage(ByteArrayInputStream(out.toByteArray()))
        assertTrue(parsed.isFailure)
    }
}
