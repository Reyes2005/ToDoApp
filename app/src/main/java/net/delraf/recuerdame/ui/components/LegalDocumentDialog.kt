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
Política de Privacidad — RecuerdaME

1. Tus tareas siempre son tuyas y viven en tu teléfono
RecuerdaME guarda todas tus tareas, descripciones, fechas y recordatorios únicamente en la memoria privada de tu dispositivo. No necesitas crear una cuenta, no pedimos correo ni contraseña, y jamás enviamos, vendemos ni compartimos tus actividades con terceros.

2. Qué ocurre cuando buscas actualizaciones o ves el Mensaje del Día
Cuando revisas si hay una nueva versión o consultas el Mensaje del Día, RecuerdaME únicamente descarga esa información general para mostrártela. En ningún momento se envían tus tareas ni datos personales. Si prefieres usar la app sin conexión, puedes desactivar estas revisiones automáticas desde Configuración.

3. Copias de seguridad bajo tu control
Al guardar una copia de seguridad, tú eliges exactamente en qué carpeta o servicio personal guardarla mediante el selector de archivos de tu teléfono. Cuando la restauras en el mismo dispositivo o en uno nuevo, la aplicación verifica automáticamente que el archivo esté completo y sin daños.

4. Para qué pedimos permisos en tu teléfono
• Internet: solo para comprobar si hay mejoras disponibles y mostrar el Mensaje del Día.
• Notificaciones y recordatorios: para avisarte puntualmente de tus tareas pendientes, incluso si reinicias tu teléfono.
• Instalación de actualizaciones: únicamente si decides descargar e instalar una nueva versión desde la app.

Puedes consultar la versión completa en la documentación de usuario del proyecto.
""".trimIndent()

private val TERMS_AND_CONDITIONS_TEXT = """
Términos y Condiciones de Uso — RecuerdaME

1. Bienvenida y uso de la aplicación
RecuerdaME es una aplicación gratuita pensada para ayudarte a organizar tus actividades y recordatorios diarios de forma sencilla y segura, creada por Angel de los Reyes Faz, Carolina Martínez Gutiérrez, Zayda Yareth Pérez Flores y Rodrigo Daniel Hurtado Pérez.

2. Cuidado de tu información y copias de seguridad
Como todas tus tareas se guardan directamente en tu teléfono y no en una nube automática, te recomendamos guardar una copia de seguridad desde Configuración antes de cambiar, reiniciar o formatear tu dispositivo.

3. Actualizaciones y Mensaje del Día
Las novedades, actualizaciones y mensajes del día dependen de la disponibilidad del servicio en línea. Si no tienes Internet o el servicio está en mantenimiento, podrás seguir creando, editando y recordando todas tus tareas con total normalidad.
""".trimIndent()
