package net.delraf.recuerdame.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddTask
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import net.delraf.recuerdame.R
import net.delraf.recuerdame.viewmodel.TaskFilter

@Composable
fun EmptyStateView(
    filter: TaskFilter,
    hasSearchQuery: Boolean,
    onCreateTaskClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val title = when {
        hasSearchQuery -> "Sin coincidencias para tu búsqueda"
        filter == TaskFilter.ALL -> "Aún no tienes tareas en RecuerdaME"
        filter == TaskFilter.PENDING -> "No tienes tareas pendientes"
        filter == TaskFilter.COMPLETED -> "Aún no has completado tareas"
        else -> "No hay recordatorios activos"
    }

    val subtitle = when {
        hasSearchQuery -> "Prueba con otra palabra clave o limpia la barra de búsqueda para ver todas tus actividades."
        filter == TaskFilter.ALL -> "Organiza tu día con pendientes y recordatorios periódicos. Toda tu información se guarda localmente en tu dispositivo."
        filter == TaskFilter.PENDING -> "¡Excelente avance! Completaste todas las actividades pendientes."
        filter == TaskFilter.COMPLETED -> "Marca tus tareas con el círculo de verificación cuando las termines."
        else -> "Activa un recordatorio por fecha u hora periódica al crear o editar una tarea."
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(Color(0xFF1E1633)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_launcher_foreground),
                contentDescription = "Flor de cempasúchil RecuerdaME",
                modifier = Modifier.size(84.dp)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        if (!hasSearchQuery && (filter == TaskFilter.ALL || filter == TaskFilter.WITH_REMINDER)) {
            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = onCreateTaskClick,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(
                    imageVector = Icons.Outlined.AddTask,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(text = "Crear nueva tarea")
            }
        }
    }
}
