# Contexto Arquitectónico y Estructura del Proyecto — RecuerdaME v2.0.21

## 1. Descripción General
**RecuerdaME** (`net.delraf.recuerdame`, `versionCode = 5`, `versionName = "2.0.21"`) es una aplicación nativa para Android desarrollada en **Kotlin** con **Jetpack Compose (Material 3)**, persistencia local en **Room Database (SQLite v2)**, preferencias reactivas en **Jetpack DataStore**, recordatorios mediante **AlarmManager**, respaldos portables en archivo único `.json` compatible con `.zip` anteriores (SAF) y sincronización de novedades, actualizaciones y Mensaje del Día (MOTD) contra el servidor **`https://delraf.net/apps/recuerdame/`**.

La aplicación funciona íntegramente en modo *offline-first*: todas las tareas y recordatorios se almacenan en el dispositivo (`recuerdame_database.db`), mientras que la conexión a `delraf.net` se utiliza exclusivamente para consultar actualizaciones, renderizar el `changelog.md` como contenido web en un `WebView` seguro y mostrar avisos del Mensaje del Día según la preferencia del usuario.

---

## 2. Arquitectura del Sistema

```text
+-----------------------------------------------------------------------+
|                       CAPA UI (Jetpack Compose)                       |
|  MainActivity (SplashScreen + SAF + Enlace a navegador)               |
|    ├── HomeScreen (Buscador, MOTD, Progreso, Filtros, LazyColumn)     |
|    ├── SettingsScreen (Actualizaciones, MOTD, Respaldos, Tema, Legal) |
|    └── Diálogos: TaskFormDialog (Fecha/Hora/Periodicidad),            |
|        UpdateDialog (WebView Changelog), BackupImportDialog,          |
|        MotdDialog, DeleteConfirmDialog, LegalDocumentDialog           |
+-----------------------------------------------------------------------+
                                    |
                     Observa StateFlow<MainUiState>
                     Envía eventos de usuario
                                    v
+-----------------------------------------------------------------------+
|                    CAPA VIEWMODEL (Lógica MVVM)                       |
|  MainViewModel + MainUiState + MainViewModelFactory                   |
+-----------------------------------------------------------------------+
        |                    |                    |                |
        v                    v                    v                v
+---------------+   +----------------+   +--------------+  +--------------+
| TaskRepository|   |SettingsRepo    |   |Reminder      |  |DelrafApi     |
| (Repository)  |   |(DataStore)     |   |Scheduler     |  |Client +      |
|               |   |                |   |(AlarmManager)|  |UpdateRepo    |
+---------------+   +----------------+   +--------------+  +--------------+
        |                                        |                |
        v                                        v                v
+---------------+                        +--------------+  +--------------+
| Room SQLite   |                        |Receivers     |  |delraf.net    |
| RecuerdaMeDB  |                        |Reminder /    |  |update.json   |
| (Singleton v2)|                        |BootCompleted |  |changelog.md  |
| + MIGRATION   |                        +--------------+  |motd.json     |
+---------------+                                          +--------------+
```

---

## 3. Responsabilidad por Paquete (`net.delraf.recuerdame`)

* **`data.local`**:
  * `TaskEntity.kt`: Entidad SQLite (`tasks`) con campos CRUD y configuración de recordatorio (`reminderTimeMillis`, `recurrenceType`, `recurrenceInterval`, `isReminderEnabled`).
  * `RecurrenceType.kt`: Enumeración de frecuencias (`NONE`, `CUSTOM_MINUTES`, `HOURLY`, `DAILY`, `WEEKLY`, `MONTHLY`).
  * `TaskDao.kt`: Consultas reactivas (`Flow<List<TaskEntity>>`), operaciones transaccionales (`replaceAllTasks`) y consultas para reprogramación de alarmas.
  * `RecuerdaMeDatabase.kt`: Base de datos Room v2 con patrón **Singleton** thread-safe, `exportSchema = true` (esquemas JSON en `app/schemas/`) y `MIGRATION_1_2`.
  * `TaskRepository.kt`: Patrón **Repository** que desacopla el almacenamiento SQLite de la capa de presentación.
  * `SettingsRepository.kt`: Preferencias persistentes en `DataStore` (`themeMode`, `checkUpdatesOnLaunch`, `motdDisplayMode`, historial de MOTD visto, última revisión y último respaldo).
* **`reminders`**:
  * `RecurrenceCalculator.kt`: Cálculo determinista de próximas fechas/horas de disparo.
  * `ReminderScheduler.kt`: Programación y cancelación en `AlarmManager` con verificación de alarmas exactas y degradación segura.
  * `ReminderNotificationHelper.kt`: Canal de notificaciones y acción rápida *"Marcar completada"*.
  * `ReminderReceiver.kt` y `BootCompletedReceiver.kt`: Disparo, reprogramación automática y restauración tras reinicio del dispositivo.
* **`data.remote`**:
  * `ServerResult.kt`: Jerarquía sellada de respuestas y errores (`NoInternet`, `ResourceDisabled`, `Forbidden` 403, `NotFound` 404, `ServerError` 5xx, `Timeout`, `InvalidResponse`).
  * `DelrafApiClient.kt`: Cliente OkHttp para consultar `update.json`, `changelog.md` y `motd.json`.
  * `MarkdownHtmlConverter.kt`: Conversor de Markdown (CommonMark + GFM) a HTML5 estilizado para `WebView`.
  * `UpdateRepository.kt` y `MotdPolicy.kt`: Evaluación de versiones y reglas de visualización del Mensaje del Día (`UpdateDialog` delega la descarga del `.apk` al navegador del sistema vía `Intent.ACTION_VIEW`).
* **`backup`**:
  * `BackupModels.kt` y `BackupManager.kt`: Exportación en archivo único `.json` (formato v2 con firma `SHA-256`) e importación con detección automática compatible con `.json` v2, paquetes `.zip` v1 heredados y `tasks.json` suelto, soportando modos `MERGE` y `REPLACE`.
* **`viewmodel`**: `MainUiState.kt`, `MainViewModel.kt`, `MainViewModelFactory`.
* **`ui`**:
  * `theme/`: Paleta Cempasúchil Ámbar + Morado Papel Picado en modo claro y oscuro (`Color.kt`, `Theme.kt`, `Type.kt`).
  * `components/`: Tarjetas, diálogos de formulario con `DatePicker`/`TimePicker`, `UpdateDialog` con `WebView`, `MotdBannerCard`, `BackupImportDialog`, `LegalDocumentDialog`, `DeleteConfirmDialog` y `EmptyStateView`.
  * `screens/`: `HomeScreen.kt` y `SettingsScreen.kt`.

---

## 4. Matriz de Cumplimiento de Funcionalidades

| Funcionalidad | Estado | Implementación Verificada |
| :--- | :--- | :--- |
| Identidad formal **RecuerdaME**, App Icon Cempasúchil y Splash Screen | Completado | `ic_launcher_*`, `Theme.RecuerdaME.Splash`, `installSplashScreen()` |
| CRUD completo + validación + Empty State + búsqueda y filtros | Completado | `MainViewModel`, `HomeScreen`, `TaskFormDialog`, `EmptyStateView` |
| Recordatorios por fecha/hora y periódicos | Completado | `RecurrenceCalculator`, `AndroidReminderScheduler`, `ReminderReceiver`, `BootCompletedReceiver` |
| Actualizador integrado contra `delraf.net` + Changelog Markdown a Web | Completado | `DelrafApiClient`, `UpdateRepository`, `MarkdownHtmlConverter`, `UpdateDialog` (`WebView`) |
| Mensaje del Día (MOTD) configurable (`Siempre` / `Al actualizarse` / `Nunca`) | Completado | `MotdPolicy`, `SettingsRepository`, `MotdBannerCard`, `MotdDialog` |
| Respaldo portable de tareas (Exportar e Importar `.json` / `.zip`) | Completado | `BackupManager` (SAF modo `"wt"` + `.json` v2 / `.zip` v1 / `tasks.json` + SHA-256) |
| Manejo de errores de red y servidor (offline, deshabilitado, 403, 404, 500) | Completado | `ServerResult` + pruebas con `MockWebServer` |
| Pantalla de Configuración completa + tema claro/oscuro + legal | Completado | `SettingsScreen`, `DataStoreSettingsRepository`, `LegalDocumentDialog` |
