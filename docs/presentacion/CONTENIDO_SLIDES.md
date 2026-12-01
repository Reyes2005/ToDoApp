# Contenido para Presentación Ejecutiva — RecuerdaME v2.0.0

> **Nota:** El **Slide #1 (PORTADA)** se omite intencionalmente conforme a las indicaciones del proyecto. A continuación se entrega el contenido revisado, sin errores de ortografía y sin textos de prueba para los **Slides #2 al #8**.

---

## Slide #2. RESUMEN

**Título:** **RecuerdaME v2.0.0 — Organiza tu día, recuerda lo importante**

**Párrafo de lanzamiento:**
**RecuerdaME** es una aplicación móvil nativa para Android pensada para transformar la gestión diaria de pendientes en una experiencia clara, confiable y culturalmente cercana. Inspirada en la calidez de la flor de cempasúchil mexicana como símbolo de memoria y acompañamiento, **RecuerdaME** combina almacenamiento local privado en el dispositivo con recordatorios periódicos inteligentes, respaldos portables en paquetes `.zip`, mensaje del día y un actualizador integrado con notas de cambios web conectado a `delraf.net`.

**Ficha técnica rápida:**
* **Nombre comercial:** RecuerdaME (`net.delraf.recuerdame`)
* **Versión de lanzamiento:** `2.0.0` (`versionCode = 2`)
* **Peso aproximado del APK:** `1.96 MB` (`2,056,313 bytes`, compilación Release optimizada con R8)
* **Compatibilidad:** Android 7.0 (API 24) hasta Android 15 (API 35)
* **Logo oficial:** Flor de cempasúchil geométrica en tonos naranja y dorado con marca de verificación central sobre fondo morado nocturno (`#1E1633`), implementada como *Adaptive Icon* y *Splash Screen* oficial.
* **Funcionalidades clave:**
  1. Gestión completa de tareas (crear, buscar, filtrar, editar, completar y eliminar con confirmación).
  2. Recordatorios por fecha/hora y repeticiones periódicas (minutos, horas, días, semanas o meses).
  3. Actualizador integrado contra `delraf.net` con *Changelog* Markdown renderizado a contenido web.
  4. Mensaje del Día (MOTD) configurable (*Siempre*, *Solo al actualizarse* o *Nunca*).
  5. Exportación e importación de respaldos `.zip` verificados con SHA-256.

---

## Slide #3. DEV TEAM

**Organigrama del Talento Humano (ordenado por Apellido Paterno):**

| Integrante | Rol Asignado | Justificación Personal del Rol |
| :--- | :--- | :--- |
| **De los Reyes Faz Angel** | **Desarrollador Principal** (*Mobile App Developer / Programmer*) | Asume la programación central en Kotlin, Jetpack Compose, integración de alarmas, cliente HTTP para `delraf.net` y empaquetado final, por su dominio práctico del ecosistema Android y la resolución técnica de extremo a extremo. |
| **Hurtado Pérez Rodrigo Daniel** | **Arquitecto de Software** (*Software Architect*) | Diseña la separación en capas desacopladas (MVVM, Repository, DataStore, Red y Recordatorios) y define los contratos técnicos, garantizando que el proyecto sea escalable, mantenible y fácil de probar. |
| **Martínez Gutiérrez Carolina** | **Auditora de Base de Datos** (*Database Analyst*) | Garantiza la integridad del esquema SQLite en Room v2, audita la migración `v1 → v2` sin pérdida de datos y valida la consistencia de los paquetes de respaldo JSON/ZIP, asegurando la confiabilidad de la información del usuario. |
| **Pérez Flores Zayda Yareth** | **Auditora y Tester de UI/UX** (*UI/UX Designer & Tester*) | Supervisa la estética moderna del tema Cempasúchil, la claridad tipográfica y ortográfica sin textos de prueba, y ejecuta pruebas funcionales sobre notificaciones, errores de red y experiencia de usuario en dispositivos reales. |

---

## Slide #4. COTIZACIÓN

Estimación comercial profesional para la publicación, puesta en producción y venta del proyecto **RecuerdaME** (tipo de cambio de referencia: **\$20.00 MXN = \$1.00 USD**):

| Concepto | Detalle | Costo Unitario / Tarifa | Subtotal (USD) | Subtotal (MXN) |
| :--- | :--- | :--- | ---: | ---: |
| **Registro Google Play Console (Simulado)** | Cuenta oficial de desarrollador en Google Play Console (pago único oficial de registro) | \$25.00 USD (pago único) | \$25.00 | \$500.00 |
| **Dominio y Hosting (`delraf.net`)** | Alojamiento HTTPS anual para `update.json`, `changelog.md`, `motd.json` y descargas APK | \$45.00 USD / año | \$45.00 | \$900.00 |
| **Arquitectura de Software y Diseño UI/UX** | Definición MVVM/Repository, identidad Cempasúchil, Adaptive Icon, Splash Screen y Tema Claro/Oscuro (20 hrs) | \$25.00 USD / hora | \$500.00 | \$10,000.00 |
| **Desarrollo Móvil Android (Kotlin + Compose)** | Implementación CRUD, Room v2, AlarmManager, Cliente `delraf.net`, WebView Changelog y Respaldos ZIP (45 hrs) | \$28.00 USD / hora | \$1,260.00 | \$25,200.00 |
| **Auditoría de Base de Datos y Pruebas QA** | Validación de migraciones SQLite, integridad SHA-256, pruebas unitarias y testing en dispositivos físicos (15 hrs) | \$22.00 USD / hora | \$330.00 | \$6,600.00 |
| **Documentación, Empaquetado y Soporte Inicial** | Manuales técnico y de usuario, política de privacidad, guía de servidor y 1 mes de soporte post-entrega | Paquete fijo | \$190.00 | \$3,800.00 |
| **TOTAL ESTIMADO DE VENTA DEL PROYECTO** | **Entrega llave en mano con código fuente, APK Release y publicación lista** | — | **\$2,350.00 USD** | **\$47,000.00 MXN** |

---

## Slide #5. DEVELOPMENT (2 Design Patterns con Code Snippets Comentados)

### Ejemplo 1: Patrón Singleton (`RecuerdaMeDatabase.kt`)
Garantiza que exista una única instancia de la base de datos SQLite en memoria aunque accedan simultáneamente la interfaz y los receptores de alarmas en segundo plano:

```kotlin
// Archivo: app/src/main/java/net/delraf/recuerdame/data/local/RecuerdaMeDatabase.kt
abstract class RecuerdaMeDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao

    companion object {
        private const val DATABASE_NAME = "recuerdame_database.db"

        // @Volatile asegura visibilidad inmediata de la instancia entre distintos hilos
        @Volatile
        private var INSTANCE: RecuerdaMeDatabase? = null

        // Double-Checked Locking: crea la instancia una sola vez de forma segura
        fun getInstance(context: Context): RecuerdaMeDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    RecuerdaMeDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2) // Conserva los datos al migrar de v1 a v2
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
```

### Ejemplo 2: Patrón Repository (`TaskRepository.kt`)
Abstrae la fuente de datos (Room SQLite) detrás de una interfaz limpia para desacoplar el `MainViewModel` y facilitar las pruebas unitarias:

```kotlin
// Archivo: app/src/main/java/net/delraf/recuerdame/data/local/TaskRepository.kt
// Contrato que expone operaciones de dominio sin exponer detalles de SQLite
interface TaskRepository {
    val allTasks: Flow<List<TaskEntity>>
    suspend fun addTask(
        title: String,
        description: String,
        reminderTimeMillis: Long? = null,
        recurrenceType: RecurrenceType = RecurrenceType.NONE,
        recurrenceInterval: Int = 1,
        isReminderEnabled: Boolean = false
    ): TaskEntity
    suspend fun importTasks(tasks: List<TaskEntity>, replaceExisting: Boolean): Int
}

// Implementación concreta conectada al DAO de Room
class RoomTaskRepository(private val taskDao: TaskDao) : TaskRepository {
    override val allTasks: Flow<List<TaskEntity>> = taskDao.observeAllTasks()

    override suspend fun addTask(
        title: String,
        description: String,
        reminderTimeMillis: Long?,
        recurrenceType: RecurrenceType,
        recurrenceInterval: Int,
        isReminderEnabled: Boolean
    ): TaskEntity {
        val now = System.currentTimeMillis()
        val safeEnabled = isReminderEnabled && reminderTimeMillis != null
        val entity = TaskEntity(
            title = title.trim(),
            description = description.trim(),
            createdAt = now,
            updatedAt = now,
            reminderTimeMillis = if (safeEnabled) reminderTimeMillis else null,
            recurrenceType = recurrenceType.name,
            recurrenceInterval = recurrenceInterval.coerceAtLeast(1),
            isReminderEnabled = safeEnabled
        )
        val generatedId = taskDao.insertTask(entity)
        return entity.copy(id = generatedId)
    }
}
```

---

## Slide #6. PREVIEW (3 Interfaces Nuevas y Originales — Textos Reales para Mockup)

Para los *mockups* en dispositivos Android se capturan estas **3 pantallas originales** con datos reales en español (sin *lorem ipsum*):

1. **Interfaz 1 — Pantalla Principal (`HomeScreen` + Banner MOTD + Progreso)**
   * **Encabezado:** Logo Cempasúchil + *"RecuerdaME / Organiza y recuerda tu día"* + botones de Búsqueda y Configuración.
   * **Banner MOTD:** *"¡Bienvenido a RecuerdaME v2.0.0! — Recuerda realizar un respaldo .zip desde Configuración si vas a cambiar de dispositivo."*
   * **Tarjeta de Progreso:** Total `4` · Pendientes `2` · Hechas `2` · Alertas `2` · Progreso general `50%`.
   * **Tarjetas de ejemplo reales:**
     * *"Entregar proyecto final de Móviles"* (Pendiente · Recordatorio: `Diariamente · 09:00`).
     * *"Respaldar base de datos antes de actualizar"* (Pendiente · Recordatorio: `Cada 2 días`).
2. **Interfaz 2 — Formulario de Tarea con Recordatorio Periódico (`TaskFormDialog`)**
   * **Campos reales:** Título *"Revisar servidor delraf.net"*, Descripción *"Validar update.json, changelog.md y motd.json en producción"*, Interruptor **Recordatorio** activado, Fecha `01/12/2026`, Hora `08:30`, Periodicidad `Diariamente`, Intervalo `1 día(s)`.
3. **Interfaz 3 — Pantalla de Configuración y Actualizador Web (`SettingsScreen` + `UpdateDialog`)**
   * **Secciones visibles:** *Actualizaciones (delraf.net)*, *Mensaje del Día (Siempre / Solo al actualizarse / Nunca)*, *Respaldo y Migración de Tareas (Exportar / Importar)*, *Apariencia (Seguir sistema / Claro / Oscuro)* y *Política de Privacidad / Términos y Condiciones*.

---

## Slide #7. PRIVACY POLICY

**Texto listo para colocar en la diapositiva (exactamente 2 párrafos):**

**RecuerdaME** respeta de forma estricta la privacidad de sus usuarios bajo un principio de almacenamiento 100% local: toda la información que registras —títulos, descripciones, fechas, horarios de recordatorios y configuraciones— se guarda exclusivamente dentro de tu dispositivo en una base de datos SQLite privada (`recuerdame_database.db`) y preferencias locales (`DataStore`). La aplicación no solicita registro de cuenta, correo electrónico, número telefónico ni datos biométricos, ni recopila analíticas o telemetría en segundo plano.

Las únicas comunicaciones externas que realiza la aplicación son consultas de solo lectura hacia el servidor `https://delraf.net/apps/recuerdame/` para verificar si existen nuevas versiones (`update.json`), mostrar las notas de cambios (`changelog.md`) y consultar el Mensaje del Día (`motd.json`), sin transmitir en ningún momento tus tareas ni identificadores personales. Asimismo, cuando decides exportar un respaldo, RecuerdaME genera un paquete `.zip` protegido con verificación de integridad SHA-256 únicamente en la carpeta o servicio que tú elijas mediante el selector oficial del sistema Android (SAF), otorgándote control absoluto sobre tu información.

**Enlace al documento completo:** [`docs/usuario/POLITICA_DE_PRIVACIDAD.md`](../usuario/POLITICA_DE_PRIVACIDAD.md) (también accesible directamente dentro de la app en *Configuración > Política de Privacidad*).

---

## Slide #8. DEMO (Guión de Demostración Técnica Presencial)

1. **Instalación y Arranque (Angel):** Instalación del APK `RecuerdaME-v2.0.0.apk` en dispositivos Android reales; visualización del App Icon Cempasúchil en el launcher y del *Splash Screen* oficial.
2. **CRUD, Búsqueda y Tema Claro/Oscuro (Zayda):** Creación de una tarea validando título obligatorio, búsqueda instantánea, filtros (*Todas*, *Pendientes*, *Completadas*, *Con recordatorio*), cambio a Modo Oscuro y revisión visual.
3. **Recordatorios Periódicos (Rodrigo):** Programación de un recordatorio cercano (ej. cada 1 o 2 minutos), verificación de la notificación en barra de estado y uso de la acción *"Marcar completada"* desde la notificación.
4. **Respaldos `.zip` y Persistencia SQLite (Carolina):** Cierre completo de la app y reapertura para comprobar persistencia; exportación de paquete `.zip`, borrado de tareas y restauración validada por SHA-256 (*Combinar* y *Reemplazar*).
5. **Integración con `delraf.net` y Manejo de Errores (Equipo completo):** Consulta de actualizaciones con renderizado del `changelog.md` en `WebView`, consulta del Mensaje del Día en sus 3 modalidades y demostración en vivo de errores controlados (Modo Avión / sin internet, recurso deshabilitado, 403, 404 y 500).
