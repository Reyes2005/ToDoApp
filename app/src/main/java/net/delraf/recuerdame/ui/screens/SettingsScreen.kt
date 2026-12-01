package net.delraf.recuerdame.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import net.delraf.recuerdame.BuildConfig
import net.delraf.recuerdame.data.local.ThemeMode
import net.delraf.recuerdame.data.remote.MotdDisplayMode
import net.delraf.recuerdame.viewmodel.LegalDocumentType
import net.delraf.recuerdame.viewmodel.MainUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: MainUiState,
    hasNotificationPermission: Boolean,
    canScheduleExactAlarms: Boolean,
    onNavigateBack: () -> Unit,
    onCheckUpdatesNow: () -> Unit,
    onCheckUpdatesOnLaunchChange: (Boolean) -> Unit,
    onMotdModeChange: (MotdDisplayMode) -> Unit,
    onFetchMotdNow: () -> Unit,
    onExportBackupClick: () -> Unit,
    onImportBackupClick: () -> Unit,
    onOpenSystemAlarmSettings: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onOpenLegalDocument: (LegalDocumentType) -> Unit,
    onClearUserMessage: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.userMessage) {
        uiState.userMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            onClearUserMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Configuración") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Regresar"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SettingsSectionCard(
                icon = Icons.Outlined.SystemUpdate,
                title = "Actualizaciones (delraf.net)"
            ) {
                Text(
                    text = "Versión instalada: v${BuildConfig.VERSION_NAME} (código ${BuildConfig.VERSION_CODE})",
                    style = MaterialTheme.typography.bodyMedium
                )
                uiState.settings.lastUpdateCheckMillis?.let { lastCheck ->
                    Text(
                        text = "Última comprobación: ${formatDateTime(lastCheck)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onCheckUpdatesOnLaunchChange(!uiState.settings.checkUpdatesOnLaunch)
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Comprobar actualizaciones al abrir",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = "Consulta update.json automáticamente al iniciar la app",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = uiState.settings.checkUpdatesOnLaunch,
                        onCheckedChange = onCheckUpdatesOnLaunchChange
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = onCheckUpdatesNow,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Buscar actualizaciones y ver novedades")
                }
            }

            SettingsSectionCard(
                icon = Icons.Outlined.Campaign,
                title = "Mensaje del Día (MOTD)"
            ) {
                MotdDisplayMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onMotdModeChange(mode) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = uiState.settings.motdDisplayMode == mode,
                            onClick = { onMotdModeChange(mode) }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(text = mode.label, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = mode.description,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = onFetchMotdNow,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Consultar mensaje del día ahora")
                }
            }

            SettingsSectionCard(
                icon = Icons.Outlined.Backup,
                title = "Respaldo y Migración de Tareas"
            ) {
                Text(
                    text = "Exporta todas tus tareas y recordatorios en un paquete .zip para cambiar de dispositivo o restaurarlos cuando lo necesites.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                uiState.settings.lastBackupMillis?.let { lastBackup ->
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Último respaldo exportado: ${formatDateTime(lastBackup)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onExportBackupClick,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Backup,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Exportar")
                    }
                    OutlinedButton(
                        onClick = onImportBackupClick,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Restore,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Importar")
                    }
                }
            }

            SettingsSectionCard(
                icon = Icons.Outlined.NotificationsActive,
                title = "Recordatorios y Permisos"
            ) {
                Text(
                    text = "• Notificaciones: ${if (hasNotificationPermission) "Habilitadas" else "Pendiente de permiso"}\n" +
                        "• Alarmas exactas: ${if (canScheduleExactAlarms) "Habilitadas" else "Modo aproximado (permiso opcional)"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onOpenSystemAlarmSettings,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Ajustar permisos en Android")
                }
            }

            SettingsSectionCard(
                icon = Icons.Outlined.Palette,
                title = "Apariencia"
            ) {
                ThemeMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onThemeModeChange(mode) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = uiState.settings.themeMode == mode,
                            onClick = { onThemeModeChange(mode) }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = mode.label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }

            SettingsSectionCard(
                icon = Icons.Outlined.PrivacyTip,
                title = "Privacidad, Términos y Equipo"
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenLegalDocument(LegalDocumentType.PRIVACY) }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PrivacyTip,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Política de Privacidad", style = MaterialTheme.typography.bodyLarge)
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenLegalDocument(LegalDocumentType.TERMS) }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Gavel,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Términos y Condiciones", style = MaterialTheme.typography.bodyLarge)
                }

                HorizontalDivider()

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Equipo RecuerdaME:\n" +
                        "• Angel de los Reyes Faz (Desarrollador Principal)\n" +
                        "• Carolina Martínez Gutiérrez (Auditora de Base de Datos)\n" +
                        "• Zayda Yareth Pérez Flores (Auditora y Tester UI/UX)\n" +
                        "• Rodrigo Daniel Hurtado Pérez (Arquitecto de Software)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SettingsSectionCard(
    icon: ImageVector,
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

private fun formatDateTime(millis: Long): String {
    return SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("es", "MX")).format(Date(millis))
}
