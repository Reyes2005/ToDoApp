package net.delraf.recuerdame

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import net.delraf.recuerdame.backup.BackupManager
import net.delraf.recuerdame.data.local.ThemeMode
import net.delraf.recuerdame.reminders.ReminderNotificationHelper
import net.delraf.recuerdame.ui.components.BackupImportDialog
import net.delraf.recuerdame.ui.components.LegalDocumentDialog
import net.delraf.recuerdame.ui.components.MotdDialog
import net.delraf.recuerdame.ui.components.UpdateDialog
import net.delraf.recuerdame.ui.screens.HomeScreen
import net.delraf.recuerdame.ui.screens.SettingsScreen
import net.delraf.recuerdame.ui.theme.RecuerdaMeTheme
import net.delraf.recuerdame.viewmodel.MainViewModel
import net.delraf.recuerdame.viewmodel.MainViewModelFactory

/**
 * Actividad principal de RecuerdaME.
 * Integra Splash Screen oficial, navegación entre Inicio y Configuración,
 * selector de archivos SAF para copias de seguridad y enlace de actualizaciones.
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContainer = application as RecuerdaMeApplication
        val viewModelFactory = MainViewModelFactory(
            repository = appContainer.repository,
            settingsRepository = appContainer.settingsRepository,
            reminderScheduler = appContainer.reminderScheduler,
            apiClient = appContainer.apiClient,
            updateRepository = appContainer.updateRepository
        )

        var keepSplash = true
        splashScreen.setKeepOnScreenCondition { keepSplash }

        setContent {
            val viewModel: MainViewModel = viewModel(factory = viewModelFactory)
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(uiState.isLoading) {
                if (!uiState.isLoading) {
                    keepSplash = false
                }
            }

            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { }

            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !ReminderNotificationHelper.hasNotificationPermission(this@MainActivity)
                ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            val exportLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("application/json")
            ) { uri: Uri? ->
                uri?.let { targetUri ->
                    try {
                        val stream = contentResolver.openOutputStream(targetUri, "wt")
                        if (stream != null) {
                            viewModel.exportBackup(stream)
                        } else {
                            viewModel.reportUserMessage("No se pudo abrir la ubicación elegida para guardar la copia.")
                        }
                    } catch (_: Exception) {
                        viewModel.reportUserMessage("No pudimos escribir la copia en la ubicación seleccionada.")
                    }
                }
            }

            val importLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri: Uri? ->
                uri?.let { sourceUri ->
                    try {
                        val stream = contentResolver.openInputStream(sourceUri)
                        if (stream != null) {
                            viewModel.previewBackupImport(stream)
                        } else {
                            viewModel.reportUserMessage("No se pudo leer el archivo seleccionado.")
                        }
                    } catch (_: Exception) {
                        viewModel.reportUserMessage("No pudimos abrir el archivo seleccionado. Verifica que siga disponible.")
                    }
                }
            }

            val isDark = when (uiState.settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            var currentScreen by rememberSaveable { mutableStateOf("home") }

            RecuerdaMeTheme(darkTheme = isDark) {
                when (currentScreen) {
                    "settings" -> SettingsScreen(
                        uiState = uiState,
                        hasNotificationPermission = ReminderNotificationHelper.hasNotificationPermission(this@MainActivity),
                        canScheduleExactAlarms = appContainer.reminderScheduler.canScheduleExactAlarms(),
                        onNavigateBack = { currentScreen = "home" },
                        onCheckUpdatesNow = { viewModel.checkForUpdates(openDialog = true, isDarkTheme = isDark) },
                        onCheckUpdatesOnLaunchChange = viewModel::setCheckUpdatesOnLaunch,
                        onMotdModeChange = viewModel::setMotdDisplayMode,
                        onFetchMotdNow = viewModel::fetchMotdManually,
                        onExportBackupClick = {
                            exportLauncher.launch(BackupManager.suggestedBackupFileName())
                        },
                        onImportBackupClick = {
                            importLauncher.launch(arrayOf("*/*"))
                        },
                        onOpenSystemAlarmSettings = { openAppNotificationOrAlarmSettings() },
                        onThemeModeChange = viewModel::setThemeMode,
                        onOpenLegalDocument = viewModel::showLegalDocument,
                        onClearUserMessage = viewModel::clearUserMessage
                    )

                    else -> HomeScreen(
                        uiState = uiState,
                        onOpenSettings = { currentScreen = "settings" },
                        onOpenUpdateDialog = viewModel::openUpdateDialog,
                        onToggleSearch = viewModel::toggleSearch,
                        onSearchQueryChange = viewModel::onSearchQueryChange,
                        onFilterChange = viewModel::onFilterChange,
                        onDismissMotdBanner = viewModel::dismissMotdBanner,
                        onOpenNewTask = viewModel::openNewTaskDialog,
                        onOpenEditTask = viewModel::openEditTaskDialog,
                        onToggleCompletion = viewModel::toggleTaskCompletion,
                        onRequestDelete = viewModel::requestDeleteConfirmation,
                        onConfirmDelete = viewModel::confirmDeleteTask,
                        onCancelDelete = viewModel::cancelDeleteConfirmation,
                        onTitleChange = viewModel::onTitleChange,
                        onDescriptionChange = viewModel::onDescriptionChange,
                        onReminderEnabledChange = viewModel::onReminderEnabledChange,
                        onReminderTimeChange = viewModel::onReminderTimeChange,
                        onRecurrenceTypeChange = viewModel::onRecurrenceTypeChange,
                        onRecurrenceIntervalChange = viewModel::onRecurrenceIntervalChange,
                        onSaveTask = viewModel::saveTask,
                        onDismissForm = viewModel::dismissFormDialog,
                        onClearUserMessage = viewModel::clearUserMessage
                    )
                }

                if (uiState.isUpdateDialogVisible) {
                    UpdateDialog(
                        updateState = uiState.updateCheckState,
                        onRetry = { viewModel.checkForUpdates(openDialog = true, isDarkTheme = isDark) },
                        onOpenApkUrlInBrowser = { url ->
                            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        },
                        onDismiss = viewModel::dismissUpdateDialog
                    )
                }

                MotdDialog(
                    state = uiState.motdDialogState,
                    onRetry = viewModel::fetchMotdManually,
                    onDismiss = viewModel::dismissMotdDialog
                )

                uiState.pendingBackupPackage?.let { pkg ->
                    BackupImportDialog(
                        backupPackage = pkg,
                        currentTaskCount = uiState.totalCount,
                        onConfirmImport = viewModel::confirmBackupImport,
                        onDismiss = viewModel::dismissBackupImportDialog
                    )
                }

                uiState.visibleLegalDocument?.let { docType ->
                    LegalDocumentDialog(
                        documentType = docType,
                        onDismiss = viewModel::dismissLegalDocument
                    )
                }
            }
        }
    }

    private fun openAppNotificationOrAlarmSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
        }
        startActivity(intent)
    }
}
