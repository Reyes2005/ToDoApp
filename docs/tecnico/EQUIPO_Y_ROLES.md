# Roles y Responsabilidades del Equipo — RecuerdaME

Este documento detalla la organización técnica del equipo de desarrollo de **RecuerdaME**, la justificación de cada rol asignado en función de las aportaciones reales realizadas sobre la aplicación y el alcance de los módulos bajo responsabilidad de cada integrante.

---

## 1. Estructura del Equipo y Justificación de Roles

| Integrante | Rol Asignado | Justificación Técnica del Rol |
| :--- | :--- | :--- |
| **Angel de los Reyes Faz** | **Desarrollador / Programador Principal** (*Lead Mobile App Developer*) | Responsable de la programación central de la aplicación en Kotlin y Jetpack Compose, la integración de los módulos de recordatorios, red y copias de seguridad, la configuración de firma Release y el empaquetado final de las versiones distribuibles. |
| **Rodrigo Daniel Hurtado Pérez** | **Arquitecto de Software** (*Software Architect*) | Responsable de definir la arquitectura desacoplada por capas (UI, ViewModel, Repository, datos locales/remotos, recordatorios y respaldos), los contratos entre componentes, los patrones de diseño aplicados y las especificaciones de integración con el servidor remoto. |
| **Carolina Martínez Gutiérrez** | **Auditora de Base de Datos** (*Database Analyst*) | Responsable del modelado relacional en Room/SQLite, la validación de migraciones sin pérdida de registros, la auditoría de esquemas exportados y el control de integridad y compatibilidad en los formatos de respaldo. |
| **Zayda Yareth Pérez Flores** | **Auditora y Tester de UI/UX** (*UI/UX Designer & Tester*) | Responsable de la validación visual de la identidad Cempasúchil (tema claro y oscuro), la coherencia y claridad de los textos orientados al usuario, la usabilidad de los flujos interactivos y las pruebas funcionales en dispositivos Android. |

---

## 2. Alcance Técnico y Trabajo Realizado por Integrante

### 2.1. Angel de los Reyes Faz — Desarrollador Principal
* **Implementación principal del cliente Android (`net.delraf.recuerdame`)**:
  * Configuración del proyecto en Gradle (`app/build.gradle.kts`), configuración de compilación Release con R8/ProGuard, firma de lanzamiento propia y optimización de permisos en `AndroidManifest.xml`.
  * Desarrollo de `RecuerdaMeApplication.kt` y `MainActivity.kt` con Splash Screen oficial (`androidx.core:core-splashscreen`), manejo de permisos de notificaciones y conectores de archivos mediante Storage Access Framework (SAF).
  * Implementación de `MainViewModel.kt` y `MainUiState.kt` coordinando estado reactivo (`StateFlow`), búsqueda, filtros, programación de alertas, consulta de actualizaciones y restauración de copias de seguridad.
  * Desarrollo de la capa remota (`DelrafApiClient.kt`, `UpdateRepository.kt`, `MarkdownHtmlConverter.kt`, `ServerResult.kt`), integración con `https://delraf.net/apps/recuerdame/`, generación de APK y automatización de despliegue (`deploy_recuerdame.py`).

### 2.2. Rodrigo Daniel Hurtado Pérez — Arquitecto de Software
* **Diseño estructural y contratos de integración**:
  * Definición de la separación estricta bajo **MVVM + Repository + Unidirectional Data Flow**, descrita en [ARQUITECTURA_Y_CONTEXTO.md](./ARQUITECTURA_Y_CONTEXTO.md).
  * Estructuración de los patrones **Singleton** (`RecuerdaMeDatabase.kt`) y **Repository** (`TaskRepository.kt`, `SettingsRepository.kt`) para permitir pruebas unitarias deterministas mediante implementaciones falsas (`FakeTaskDao`, `FakeSettingsRepository`, `FakeReminderScheduler`) sin depender de emulador.
  * Diseño del contrato de comunicación con `delraf.net` documentado en [ESPECIFICACION_SERVIDOR_DELRAF.md](./ESPECIFICACION_SERVIDOR_DELRAF.md), incluyendo la clasificación explícita de errores (`NoInternet`, `ResourceDisabled`, `Forbidden 403`, `NotFound 404`, `ServerError 5xx`, `Timeout`, `InvalidResponse`) y las reglas de `MotdPolicy.kt`.
  * Definición de la interacción desacoplada del subsistema de alarmas (`ReminderScheduler`, `RecurrenceCalculator`, `ReminderReceiver`, `BootCompletedReceiver`).

### 2.3. Carolina Martínez Gutiérrez — Auditora de Base de Datos
* **Persistencia, migraciones y respaldos de datos**:
  * Validación del esquema de la tabla `tasks` (`TaskEntity.kt`) con columnas para control de tareas, marcas de tiempo (`created_at`, `updated_at`) y programación de recordatorios (`reminder_time_millis`, `recurrence_type`, `recurrence_interval`, `is_reminder_enabled`).
  * Auditoría de consultas reactivas y operaciones transaccionales en `TaskDao.kt` (`observeAllTasks`, `getTasksWithActiveReminders`, `@Transaction replaceAllTasks`).
  * Verificación de la transición de esquema `MIGRATION_1_2` en `RecuerdaMeDatabase.kt` y revisión de los archivos de esquema exportados en `app/schemas/net.delraf.recuerdame.data.local.RecuerdaMeDatabase/` (`1.json` y `2.json`).
  * Diseño y validación del formato de copias de seguridad (`BackupManager.kt`), asegurando verificación de integridad mediante SHA-256, compatibilidad retroactiva entre archivos `.json` v2, paquetes `.zip` v1 y archivos `tasks.json` sueltos, así como los modos de restauración *Combinar* y *Reemplazar* verificados en `BackupManagerTest.kt`.

### 2.4. Zayda Yareth Pérez Flores — Auditora y Tester de UI/UX
* **Diseño visual, experiencia de usuario y aseguramiento de calidad (QA)**:
  * Definición y revisión de la identidad visual **RecuerdaME** basada en la flor de cempasúchil (ícono adaptativo `ic_launcher_*` y paleta Material 3 en `Color.kt`, `Theme.kt` y `Type.kt` con soporte completo para Modo Claro, Modo Oscuro y tema del sistema).
  * Revisión de componentes e interfaces principales (`HomeScreen.kt`, `SettingsScreen.kt`, `TaskItemCard.kt`, `TaskFormDialog.kt`, `EmptyStateView.kt`, `UpdateDialog.kt`, `MotdBannerCard.kt`, `BackupImportDialog.kt` y `LegalDocumentDialog.kt`).
  * Auditoría de redacción y tono en todos los mensajes visibles al usuario final, sustituyendo tecnicismos por lenguaje claro en Configuración, copias de seguridad, manejo de errores de red, manuales de usuario ([MANUAL_DE_USUARIO.md](../usuario/MANUAL_DE_USUARIO.md)) e historial de novedades ([CHANGELOG.md](../usuario/CHANGELOG.md)).
  * Pruebas funcionales integrales en dispositivos Android físicos: validaciones de formulario, flujo de recordatorios periódicos, persistencia de preferencias en DataStore, restauración de respaldos y respuesta visual ante fallos de conectividad.
