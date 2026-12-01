# Manual Técnico y Guía de Desarrollo — RecuerdaME v2.0.21

Este documento explica **cómo funciona internamente RecuerdaME**, qué tecnologías implementa y cómo se estructuran sus patrones de diseño para facilitar el mantenimiento por todo el equipo.

---

## 1. Fundamentos de Kotlin Aplicados en el Proyecto

* **Inmutabilidad (`val` vs `var`) y `data class`**: Tanto las entidades de base de datos (`TaskEntity`) como el estado completo de la pantalla (`MainUiState`) y las preferencias (`AppSettings`) se modelan como `data class` inmutables. Cada actualización genera una copia controlada mediante `.copy(...)`, evitando efectos colaterales en Compose.
* **Seguridad contra nulos (`?`)**: Campos opcionales como `reminderTimeMillis: Long?` o `titleError: String?` obligan al compilador a validar su presencia antes de usarlos.
* **Clases selladas (`sealed class`)**: Se emplean para modelar estados finitos y seguros en tiempo de compilación, como `ServerResult<out T>`, `UpdateCheckUiState`, `MotdUiState` y `BackupOperationResult`.
* **Coroutines y `Flow`**: Todas las lecturas a SQLite devuelven `Flow<List<TaskEntity>>`, mientras que las operaciones de red (`DelrafApiClient`) y la lectura/escritura de copias de seguridad (`BackupManager`) usan funciones `suspend` o `withContext(Dispatchers.IO)` para no bloquear el hilo principal.

---

## 2. Patrones de Diseño Implementados

### 2.1. Patrón Singleton (`RecuerdaMeDatabase.kt`)
El acceso concurrente a SQLite desde la UI (`MainActivity`) y desde receptores en segundo plano (`ReminderReceiver`, `BootCompletedReceiver`) podría provocar bloqueos o corrupción si se abrieran múltiples conexiones simultáneas. `RecuerdaMeDatabase` aplica **Singleton con Double-Checked Locking** (`@Volatile` + `synchronized(this)`), asegurando una única instancia compartida en memoria.

### 2.2. Patrón Repository (`TaskRepository.kt` y `SettingsRepository.kt`)
Separa el dominio y el `ViewModel` de los detalles concretos de Room SQLite o DataStore. Gracias a que `TaskRepository` y `SettingsRepository` son interfaces, en producción se inyecta `RoomTaskRepository` / `DataStoreSettingsRepository` y en pruebas unitarias (`MainViewModelTest`) se inyectan implementaciones en memoria (`FakeTaskDao`, `FakeSettingsRepository`) sin depender de un emulador.

### 2.3. Patrón MVVM + Unidirectional Data Flow (UDF)
La vista (`HomeScreen`, `SettingsScreen`) observa un único flujo `StateFlow<MainUiState>` emitido por `MainViewModel` y envía eventos mediante lambdas (`onSaveTask`, `onToggleCompletion`, `onCheckUpdatesNow`).

---

## 3. Subsistema de Recordatorios Periódicos y Migración Room v2

1. **Migración `MIGRATION_1_2` (`RecuerdaMeDatabase.kt`)**:
   Al evolucionar de `ToDoApp` (v1) a `RecuerdaME` (v2), se definieron cuatro columnas nuevas (`reminder_time_millis`, `recurrence_type`, `recurrence_interval`, `is_reminder_enabled`) mediante sentencias `ALTER TABLE` sin destruir las tareas existentes. Los esquemas se exportan en `app/schemas/` para auditoría.
2. **Programación y Reprogramación (`AlarmManager` + `RecurrenceCalculator`)**:
   * Al guardar una tarea con recordatorio activo, `RecurrenceCalculator.normalizeInitialTrigger()` garantiza un instante futuro válido y `AndroidReminderScheduler` programa la alarma en `AlarmManager` (usando `setExactAndAllowWhileIdle` si el permiso está otorgado o `setAndAllowWhileIdle` como respaldo).
   * Cuando `ReminderReceiver` recibe el disparo, muestra la notificación (con botón rápido *"Marcar completada"*), y si `recurrenceType != NONE`, calcula la siguiente ocurrencia con `RecurrenceCalculator.calculateNextTrigger()`, actualiza SQLite y vuelve a programar la alarma.
   * `BootCompletedReceiver` escucha `BOOT_COMPLETED` y `MY_PACKAGE_REPLACED` para restaurar automáticamente todas las alarmas pendientes.

---

## 4. Actualizador Integrado, Changelog Web y MOTD (`delraf.net`)

1. **`DelrafApiClient.kt`**:
   * Verifica conectividad con `AndroidNetworkChecker` antes de abrir sockets.
   * Mapea cualquier fallo en `ServerResult`: `NoInternet`, `ResourceDisabled` (`enabled: false`), `Forbidden` (`403`), `NotFound` (`404`), `ServerError` (`5xx`), `Timeout` y `InvalidResponse`.
2. **`MarkdownHtmlConverter.kt` y `UpdateDialog.kt`**:
   * Convierte el Markdown de `changelog.md` mediante `commonmark` (con tablas y tachado GFM) en un documento HTML5 completo con CSS adaptado a tema claro u oscuro.
   * Renderiza ese HTML dentro de un `WebView` con `javaScriptEnabled = false`, `allowFileAccess = false` y `escapeHtml(true)` para prevenir ejecución de scripts no confiables.
   * Cuando existe una nueva versión, el botón **"Descargar actualización"** abre la URL segura (`apkUrl`) en el navegador del sistema mediante `Intent.ACTION_VIEW`, prescindiendo de `REQUEST_INSTALL_PACKAGES` y `FileProvider` para reducir alertas de seguridad en dispositivos Android.
3. **Mensaje del Día (`MotdPolicy.kt`)**:
   Evalúa la preferencia del usuario (`ALWAYS`, `ON_UPDATE`, `NEVER`) comparando `id` y `updatedAt` contra los valores guardados en `DataStore`.

---

## 5. Copias de Seguridad Portables (`BackupManager.kt`)

Utiliza **Storage Access Framework (SAF)** de Android (`CreateDocument("application/json")` en modo `"wt"` y `OpenDocument()` con filtro `*/*`), evitando solicitar permisos invasivos sobre el almacenamiento del teléfono.
* **Exportación (`formatVersion = 2`)**: Genera un único archivo `.json` (`RecuerdaME_copia_YYYYMMDD_HHmm.json`) con los metadatos (`app`, `formatVersion`, `appVersion`, `exportedAtMillis`, `taskCount`, `tasksSha256`) y el arreglo completo de tareas y recordatorios (`tasks`).
* **Importación con triple compatibilidad**: `BackupManager.readAndValidatePackage()` aplica un límite seguro de lectura de 10 MB y detecta automáticamente el formato del archivo elegido:
  1. Archivo único `.json` v2 actual (validando `app == "RecuerdaME"`, `formatVersion` y hash `SHA-256`).
  2. Paquete `.zip` v1 heredado (tolerando incluso subcarpetas internas y validando `manifest.json` + `tasks.json` + `tasksSha256`).
  3. Archivo `tasks.json` suelto extraído de un respaldo anterior.

Una vez validado, `BackupImportDialog` muestra las tareas detectadas y permite importar en un toque si la lista local está vacía, o elegir entre **Importar y combinar** (`MERGE`, evitando duplicados) y **Reemplazar mi lista actual** (`REPLACE`).
