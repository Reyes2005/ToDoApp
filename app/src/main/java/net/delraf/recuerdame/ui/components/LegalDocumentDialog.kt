package net.delraf.recuerdame.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import net.delraf.recuerdame.viewmodel.LegalDocumentType

@Composable
fun LegalDocumentDialog(
    documentType: LegalDocumentType,
    onDismiss: () -> Unit
) {
    val bodyText = when (documentType) {
        LegalDocumentType.PRIVACY -> PRIVACY_POLICY_TEXT
        LegalDocumentType.TERMS -> TERMS_AND_CONDITIONS_TEXT
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        icon = {
            Icon(
                imageVector = if (documentType == LegalDocumentType.PRIVACY) {
                    Icons.Outlined.PrivacyTip
                } else {
                    Icons.Outlined.Gavel
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text(documentType.title) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = bodyText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, shape = RoundedCornerShape(10.dp)) {
                Text("Cerrar")
            }
        }
    )
}

private val PRIVACY_POLICY_TEXT = """
Política de Privacidad — RecuerdaME v2.0.0

1. Responsable y Principio de Privacidad Local
RecuerdaME almacena todas tus tareas, descripciones, fechas y recordatorios periódicos exclusivamente en la base de datos SQLite local de tu dispositivo (recuerdame_database.db) y tus preferencias en Jetpack DataStore. No requiere registro de cuenta, correo electrónico ni contraseña, y jamás envía ni vende tus tareas a servidores externos.

2. Conexiones con delraf.net
La aplicación únicamente realiza consultas de solo lectura hacia https://delraf.net/apps/recuerdame/ para verificar nuevas versiones disponibles (update.json), descargar las notas de cambios (changelog.md) o el paquete APK solicitado por ti, y consultar el Mensaje del Día (motd.json). Durante estas consultas no se envían identificadores personales ni el contenido de tus tareas. Puedes desactivar las consultas automáticas en cualquier momento desde Configuración.

3. Paquetes de Respaldo (Exportar / Importar)
Cuando exportas tus tareas, la aplicación genera un archivo comprimido .zip en la ubicación que tú elijas mediante el selector oficial de archivos de Android (Storage Access Framework). Tú conservas el control total sobre dónde almacenar o compartir ese archivo y puedes restaurarlo en otro dispositivo verificando su integridad SHA-256.

4. Permisos de Android utilizados
• INTERNET / ACCESS_NETWORK_STATE: consultar actualizaciones y mensaje del día en delraf.net.
• POST_NOTIFICATIONS / SCHEDULE_EXACT_ALARM / RECEIVE_BOOT_COMPLETED: mostrar recordatorios puntuales y restaurar alarmas al reiniciar el teléfono.
• REQUEST_INSTALL_PACKAGES: permitir instalar una actualización descargada voluntariamente.

Documento completo disponible en docs/usuario/POLITICA_DE_PRIVACIDAD.md.
""".trimIndent()

private val TERMS_AND_CONDITIONS_TEXT = """
Términos y Condiciones de Uso — RecuerdaME v2.0.0

1. Aceptación y Alcance
RecuerdaME es una aplicación móvil gratuita de organización personal y recordatorios desarrollada por el equipo de proyecto (Angel de los Reyes Faz, Carolina Martínez Gutiérrez, Zayda Yareth Pérez Flores y Rodrigo Daniel Hurtado Pérez).

2. Almacenamiento y Respaldo de Información
Debido a que la información reside localmente en tu dispositivo, la conservación de tus tareas ante pérdida, daño o cambio de teléfono depende de los paquetes de respaldo que exportes periódicamente desde Configuración.

3. Actualizaciones y Avisos desde delraf.net
El módulo de actualización y el Mensaje del Día dependen de la disponibilidad del servidor delraf.net. Si no hay conexión a Internet o el recurso se encuentra deshabilitado, las funciones principales de gestión de tareas y recordatorios siguen operando sin restricciones en modo offline.

4. Uso Adecuado
El usuario se compromete a utilizar la aplicación de forma lícita y a verificar la procedencia oficial de los paquetes de actualización e importación utilizados.
""".trimIndent()
