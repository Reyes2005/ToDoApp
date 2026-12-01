package net.delraf.recuerdame.ui.components

import android.annotation.SuppressLint
import android.webkit.WebView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import net.delraf.recuerdame.BuildConfig
import net.delraf.recuerdame.data.remote.ApkDownloadState
import net.delraf.recuerdame.viewmodel.UpdateCheckUiState

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun UpdateDialog(
    updateState: UpdateCheckUiState,
    downloadState: ApkDownloadState,
    onRetry: () -> Unit,
    onDownloadAndInstall: () -> Unit,
    onOpenApkUrlInBrowser: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        icon = {
            Icon(
                imageVector = when (updateState) {
                    is UpdateCheckUiState.Error -> Icons.Outlined.CloudOff
                    is UpdateCheckUiState.UpToDate -> Icons.Outlined.CheckCircleOutline
                    else -> Icons.Outlined.SystemUpdate
                },
                contentDescription = null,
                tint = if (updateState is UpdateCheckUiState.Error) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                }
            )
        },
        title = {
            Text(
                text = when (updateState) {
                    UpdateCheckUiState.Idle,
                    UpdateCheckUiState.Loading -> "Buscando actualizaciones..."
                    is UpdateCheckUiState.Available ->
                        "Nueva versión ${updateState.payload.updateInfo.latestVersionName}"
                    is UpdateCheckUiState.UpToDate ->
                        "RecuerdaME está al día"
                    is UpdateCheckUiState.Error ->
                        "Error al consultar actualizaciones"
                },
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            when (updateState) {
                UpdateCheckUiState.Idle,
                UpdateCheckUiState.Loading -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Conectando con delraf.net...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                is UpdateCheckUiState.Error -> {
                    Text(
                        text = updateState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                is UpdateCheckUiState.UpToDate -> {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Versión instalada: v${BuildConfig.VERSION_NAME} (código ${BuildConfig.VERSION_CODE}).",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        ChangelogWebView(htmlContent = updateState.payload.changelogHtml)
                    }
                }

                is UpdateCheckUiState.Available -> {
                    val info = updateState.payload.updateInfo
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Instalada: v${BuildConfig.VERSION_NAME}  →  Disponible: v${info.latestVersionName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        info.releaseDate?.let { date ->
                            Text(
                                text = "Fecha de publicación: $date",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        ChangelogWebView(htmlContent = updateState.payload.changelogHtml)

                        when (downloadState) {
                            is ApkDownloadState.Downloading -> {
                                Spacer(modifier = Modifier.height(12.dp))
                                LinearProgressIndicator(
                                    progress = { downloadState.progressPercent / 100f },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Descargando paquete APK: ${downloadState.progressPercent}%",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            is ApkDownloadState.Failed -> {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = downloadState.errorMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            is ApkDownloadState.Downloaded -> {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Descarga completa. Abriendo instalador de Android...",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            ApkDownloadState.Idle -> Unit
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { onOpenApkUrlInBrowser(info.apkUrl) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.OpenInBrowser,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Abrir enlace en el navegador")
                        }
                    }
                }
            }
        },
        confirmButton = {
            when (updateState) {
                is UpdateCheckUiState.Available -> {
                    val isDownloading = downloadState is ApkDownloadState.Downloading
                    Button(
                        onClick = onDownloadAndInstall,
                        enabled = !isDownloading,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Download,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isDownloading) "Descargando..." else "Descargar e instalar")
                    }
                }
                is UpdateCheckUiState.Error -> {
                    Button(onClick = onRetry, shape = RoundedCornerShape(10.dp)) {
                        Text("Reintentar")
                    }
                }
                else -> {
                    Button(onClick = onDismiss, shape = RoundedCornerShape(10.dp)) {
                        Text("Aceptar")
                    }
                }
            }
        },
        dismissButton = {
            if (updateState is UpdateCheckUiState.Available || updateState is UpdateCheckUiState.Error) {
                TextButton(onClick = onDismiss) {
                    Text("Cerrar")
                }
            }
        }
    )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun ChangelogWebView(htmlContent: String) {
    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = false
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                loadDataWithBaseURL(
                    "https://delraf.net/apps/recuerdame/",
                    htmlContent,
                    "text/html",
                    "UTF-8",
                    null
                )
            }
        },
        update = { webView ->
            webView.loadDataWithBaseURL(
                "https://delraf.net/apps/recuerdame/",
                htmlContent,
                "text/html",
                "UTF-8",
                null
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 140.dp, max = 260.dp)
            .clip(RoundedCornerShape(12.dp))
    )
}
