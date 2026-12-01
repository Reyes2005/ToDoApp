package net.delraf.recuerdame.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import net.delraf.recuerdame.backup.ImportMode
import net.delraf.recuerdame.backup.ParsedBackupPackage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BackupImportDialog(
    backupPackage: ParsedBackupPackage,
    currentTaskCount: Int,
    onConfirmImport: (ImportMode) -> Unit,
    onDismiss: () -> Unit
) {
    val exportedDate = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("es", "MX"))
        .format(Date(backupPackage.manifest.exportedAtMillis))

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        icon = {
            Icon(
                imageVector = Icons.Outlined.Verified,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(text = "Archivo compatible listo")
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "✓ Copia verificada de RecuerdaME",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "• Tareas incluidas: ${backupPackage.tasks.size}\n" +
                        "• Guardada el: $exportedDate\n" +
                        "• Versión de origen: ${backupPackage.manifest.appName} ${backupPackage.manifest.appVersion}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(14.dp))
                if (currentTaskCount == 0) {
                    Button(
                        onClick = { onConfirmImport(ImportMode.MERGE) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Importar ${backupPackage.tasks.size} tarea(s)")
                    }
                } else {
                    Text(
                        text = "¿Cómo deseas restaurar estas tareas?",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { onConfirmImport(ImportMode.MERGE) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Importar y combinar (recomendado)")
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = { onConfirmImport(ImportMode.REPLACE) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Reemplazar mi lista actual")
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
