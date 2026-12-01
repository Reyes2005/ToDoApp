# Organización del Equipo, Roles y Guía de Conocimiento — RecuerdaME

Este documento formaliza la estructura del equipo de desarrollo de **RecuerdaME**, la justificación de cada rol asignado y los conocimientos técnicos y funcionales concretos que cada integrante debe dominar para las pruebas colaborativas y la demostración presencial (Evaluación del Saber *"SER"*).

---

## 1. Organigrama y Asignación de Roles

| Integrante (Apellido Paterno Primero) | Rol Asignado | Rol Equivalente (Estándar Industria) | Justificación de la Asignación |
| :--- | :--- | :--- | :--- |
| **De los Reyes Faz Angel** | **Desarrollador / Programador Principal** | *Lead Mobile App Developer & Software Engineer* | Lidera la implementación integral en Kotlin, Jetpack Compose, Room, AlarmManager, cliente HTTP para `delraf.net` y empaquetado APK, garantizando coherencia técnica entre todas las capas. |
| **Hurtado Pérez Rodrigo Daniel** | **Arquitecto de Software** | *Software Architect & Technical Lead* | Define la separación por capas (UI, ViewModel, Repository, Local/Remote Data, Reminders, Backup), los contratos de red y la integración de patrones de diseño reutilizables y testeables. |
| **Martínez Gutiérrez Carolina** | **Auditora de Base de Datos** | *Database Analyst* | Supervisa el modelado relacional SQLite en Room, audita la integridad de la migración `v1 → v2` sin pérdida de datos, valida las exportaciones `app/schemas/` y verifica la consistencia de respaldos JSON/ZIP. |
| **Pérez Flores Zayda Yareth** | **Auditora y Tester de UI/UX** | *UI/UX Designer & QA Tester* | Evalúa la coherencia visual del tema Cempasúchil (modo claro/oscuro), ortografía sin textos de prueba, accesibilidad, flujo de recordatorios, manejo comprensible de errores de red y experiencia final en dispositivos Android. |

---

## 2. Qué Debe Saber y Dominar Cada Integrante

### 2.1. Angel de los Reyes Faz — Desarrollador Principal (*Lead Mobile App Developer*)
* **Arquitectura y código clave**:
  * Punto de entrada (`RecuerdaMeApplication.kt`, `MainActivity.kt`) con `installSplashScreen()`, `FileProvider` y lanzadores SAF (`CreateDocument`, `OpenDocument`).
  * `MainViewModel.kt` y `MainUiState.kt`: manejo reactivo con `StateFlow`, `viewModelScope` e inyección de dependencias.
  * Motor de red (`DelrafApiClient.kt`, `UpdateRepository.kt`, `MarkdownHtmlConverter.kt`) y descarga verificada por SHA-256.
  * Compilación Release con R8/ProGuard y generación del archivo `RecuerdaME-v2.0.0.apk`.
* **En la demostración presencial**: Explica el flujo completo de creación/actualización en vivo, ejecuta pruebas unitarias y demuestra el actualizador integrado contra `delraf.net` y los casos de error (`403`, `404`, `500`, sin internet).

### 2.2. Rodrigo Daniel Hurtado Pérez — Arquitecto de Software (*Software Architect*)
* **Qué debe dominar del proyecto**:
  * Diagrama completo de capas en [ARQUITECTURA_Y_CONTEXTO.md](./ARQUITECTURA_Y_CONTEXTO.md) y flujo unidireccional de datos (UDF).
  * Por qué se eligieron **MVVM + Repository** (desacoplamiento, testabilidad sin emulador mediante `FakeTaskDao` / `FakeSettingsRepository`) y **Singleton** en `RecuerdaMeDatabase`.
  * Diseño del contrato remoto en [ESPECIFICACION_SERVIDOR_DELRAF.md](./ESPECIFICACION_SERVIDOR_DELRAF.md) (`update.json`, `changelog.md`, `motd.json`, `ServerResult`).
  * Cómo interactúa el módulo de recordatorios (`ReminderScheduler`, `ReminderReceiver`, `BootCompletedReceiver`) con el resto de la app.
* **En la demostración presencial**: Explica los 2 Design Patterns (Slide #5: Singleton y Repository), la arquitectura modular y cómo la app se mantiene 100% operativa sin Internet.

### 2.3. Carolina Martínez Gutiérrez — Auditora de Base de Datos (*Database Analyst*)
* **Qué debe dominar del proyecto**:
  * Estructura exacta de la tabla `tasks` en `TaskEntity.kt`: columnas `id`, `title`, `description`, `is_completed`, `created_at`, `updated_at`, `reminder_time_millis`, `recurrence_type`, `recurrence_interval`, `is_reminder_enabled`.
  * Consultas SQL reactivas y transaccionales en `TaskDao.kt` (`observeAllTasks`, `getTasksWithActiveReminders`, `@Transaction replaceAllTasks`).
  * Cómo opera la migración `MIGRATION_1_2` en `RecuerdaMeDatabase.kt` y dónde se auditan los esquemas exportados (`app/schemas/net.delraf.recuerdame.data.local.RecuerdaMeDatabase/1.json` y `2.json`).
  * Estructura del paquete de respaldo ZIP (`BackupManager.kt`): `manifest.json`, `tasks.json`, firma SHA-256 y diferencia entre importar en modo **Combinar** vs **Reemplazar todo**.
* **En la demostración presencial**: Explica la persistencia local SQLite, demuestra que las tareas sobreviven al cierre completo de la app y realiza la demostración de exportar e importar un paquete de respaldo `.zip` entre dispositivos.

### 2.4. Zayda Yareth Pérez Flores — Auditora y Tester de UI/UX (*UI/UX Designer & Tester*)
* **Qué debe dominar del proyecto**:
  * Identidad visual **RecuerdaME**: concepto de la flor de cempasúchil (inspirado en *Recuérdame* / *Coco*), Adaptive Icon (`ic_launcher_foreground.xml`, `ic_launcher_background.xml`, `ic_launcher_monochrome.xml`) y Splash Screen oficial.
  * Paleta Material 3 (`Color.kt`, `Theme.kt`): Modo Claro, Modo Oscuro y Seguir Sistema.
  * Flujo de usuario completo en `HomeScreen.kt`, `TaskFormDialog.kt` (validación de título obligatorio, DatePicker/TimePicker, selector de periodicidad) y `SettingsScreen.kt`.
  * Validación QA de mensajes de error comprensibles en español (sin textos de prueba ni inglés técnico expuesto al usuario final) y revisión de Política de Privacidad y Términos.
* **En la demostración presencial**: Guía el recorrido visual por las 3 interfaces principales en el dispositivo físico, prueba el cambio entre tema claro y oscuro, demuestra la validación de campos, la creación de recordatorios periódicos y la configuración del Mensaje del Día.
