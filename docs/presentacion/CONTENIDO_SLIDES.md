# Contenido para Presentación Ejecutiva — RecuerdaME v2.0.21

> **Nota:** El **Slide #1 (PORTADA)** se omite intencionalmente conforme a las indicaciones del proyecto. A continuación se entrega el contenido revisado, sin errores de ortografía y sin textos de prueba para los **Slides #2 al #8**.

---

## Slide #2. RESUMEN

**Título:** **RecuerdaME 2.0.21 — Organiza tu día, recuerda lo importante**

**Párrafo de lanzamiento:**
**RecuerdaME** es una aplicación móvil para Android pensada para transformar la organización diaria de pendientes en una experiencia clara, cálida y confiable. Inspirada en la flor de cempasúchil mexicana como símbolo de memoria y acompañamiento, **RecuerdaME** te permite guardar tus tareas de forma privada en tu teléfono, programar recordatorios periódicos para tus hábitos, llevar tus pendientes a un teléfono nuevo mediante copias de seguridad, leer el Mensaje del Día y mantener la app al día con novedades integradas.

**Ficha técnica rápida:**
* **Nombre de lanzamiento:** RecuerdaME (`net.delraf.recuerdame`)
* **Versión de lanzamiento:** `2.0.21` (`versionCode = 5`)
* **Peso aproximado del APK:** `1.96 MB` (`2,055,665 bytes`)
* **Compatibilidad:** Dispositivos Android desde la versión 7.0 en adelante
* **Logo oficial:** Flor de cempasúchil geométrica en tonos naranja y dorado con marca de verificación central sobre fondo morado nocturno, integrada como ícono de aplicación y pantalla de bienvenida.
* **¿Qué ofrece al usuario?**
  1. Registro rápido de tareas con búsqueda instantánea, filtros y barra de progreso.
  2. Recordatorios por fecha/hora y repeticiones periódicas (minutos, horas, días, semanas o meses).
  3. Búsqueda de actualizaciones con vista de novedades integrada.
  4. Mensaje del Día personalizable (*Siempre*, *Solo al actualizarse* o *Nunca*).
  5. Copias de seguridad fáciles de guardar y restaurar al cambiar de celular.

---

## Slide #3. DEV TEAM

**Organigrama del Talento Humano (ordenado por Apellido Paterno):**

| Integrante | Rol Asignado | Justificación Personal del Rol |
| :--- | :--- | :--- |
| **De los Reyes Faz Angel** | **Desarrollador Principal** (*Mobile App Developer / Programmer*) | Lidera la programación en Kotlin, Jetpack Compose, integración de recordatorios, conexión de actualizaciones y empaquetado final, por su dominio práctico del ecosistema Android y la resolución técnica de extremo a extremo. |
| **Hurtado Pérez Rodrigo Daniel** | **Arquitecto de Software** (*Software Architect*) | Diseña la separación por capas (MVVM, Repository, Preferencias, Red, Recordatorios y Copias de Seguridad) y define los contratos entre módulos, garantizando que el proyecto sea ordenado, escalable y fácil de probar. |
| **Martínez Gutiérrez Carolina** | **Auditora de Base de Datos** (*Database Analyst*) | Garantiza la integridad de la base de datos local SQLite (Room v2), audita la migración sin pérdida de datos y valida la consistencia de las copias de seguridad portables, asegurando la confiabilidad de la información del usuario. |
| **Pérez Flores Zayda Yareth** | **Auditora y Tester de UI/UX** (*UI/UX Designer & Tester*) | Supervisa la estética moderna del diseño Cempasúchil, la claridad y ortografía de cada texto orientado al usuario, y realiza pruebas completas de usabilidad, recordatorios y mensajes de error en dispositivos físicos. |

---

## Slide #4. COTIZACIÓN

Estimación comercial profesional para la publicación, puesta en producción y venta del proyecto **RecuerdaME** (tipo de cambio de referencia: **\$20.00 MXN = \$1.00 USD**):

| Concepto | Detalle | Costo Unitario / Tarifa | Subtotal (USD) | Subtotal (MXN) |
| :--- | :--- | :--- | ---: | ---: |
| **Registro Google Play Console (Simulado)** | Cuenta oficial de desarrollador en Google Play Console (pago único oficial de registro) | \$25.00 USD (pago único) | \$25.00 | \$500.00 |
| **Dominio y Hosting (`delraf.net`)** | Alojamiento seguro anual para notas de versión, actualizaciones y Mensaje del Día | \$45.00 USD / año | \$45.00 | \$900.00 |
| **Arquitectura de Software y Diseño UI/UX** | Diseño de arquitectura modular, identidad Cempasúchil, ícono, pantalla de bienvenida y modo claro/oscuro (20 hrs) | \$25.00 USD / hora | \$500.00 | \$10,000.00 |
| **Desarrollo Móvil Android (Kotlin + Compose)** | Programación de tareas, recordatorios periódicos, actualizador web, Mensaje del Día y copias de seguridad (45 hrs) | \$28.00 USD / hora | \$1,260.00 | \$25,200.00 |
| **Auditoría de Base de Datos y Pruebas QA** | Validación de migraciones, verificación de copias de seguridad, pruebas unitarias y pruebas en dispositivos reales (15 hrs) | \$22.00 USD / hora | \$330.00 | \$6,600.00 |
| **Documentación, Empaquetado y Soporte Inicial** | Manuales de usuario y técnicos, política de privacidad y 1 mes de soporte post-entrega | Paquete fijo | \$190.00 | \$3,800.00 |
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

Para los *mockups* en dispositivos Android se presentan **3 pantallas originales** con contenido real en español (sin *lorem ipsum*):

1. **Interfaz 1 — Pantalla Principal (`HomeScreen` + Mensaje del Día + Progreso)**
   * **Encabezado:** Logo Cempasúchil + *"RecuerdaME / Organiza y recuerda tu día"* + iconos de Búsqueda y Configuración.
   * **Mensaje del Día:** *"¡Hola! Bienvenido a RecuerdaME — Tip del día: Si vas a cambiar de teléfono, recuerda guardar una copia de tus tareas desde Configuración para llevar tus recordatorios contigo."*
   * **Resumen de Progreso:** Total `4` · Pendientes `2` · Hechas `2` · Alertas `2` · Progreso general `50%`.
   * **Tarjetas de ejemplo reales:**
     * *"Entregar proyecto final de Aplicaciones Móviles"* (Pendiente · Recordatorio: `Todos los días · 09:00`).
     * *"Tomar agua y descansar la vista"* (Pendiente · Recordatorio: `Cada 2 horas`).
2. **Interfaz 2 — Formulario de Tarea con Recordatorio Periódico (`TaskFormDialog`)**
   * **Campos reales:** Título *"Pagar recibo de internet"*, Descripción *"Revisar comprobante antes de mediodía"*, Interruptor **Recordatorio** activado, Fecha `01/12/2026`, Hora `09:00`, Periodicidad `Mensualmente`, Intervalo `1 mes(es)`.
3. **Interfaz 3 — Pantalla de Configuración (`SettingsScreen`) y Novedades (`UpdateDialog`)**
   * **Secciones visibles:** *Actualizaciones (Buscar actualizaciones y ver novedades)*, *Mensaje del Día (Siempre / Solo al actualizarse / Nunca)*, *Copia de Seguridad (Guardar copia / Restaurar)*, *Apariencia (Seguir sistema / Claro / Oscuro)* y *Política de Privacidad / Términos y Condiciones*.

---

## Slide #7. PRIVACY POLICY

**Texto listo para colocar en la diapositiva (exactamente 2 párrafos):**

**RecuerdaME** cuida tu privacidad desde su diseño: todas las tareas, descripciones, fechas, recordatorios y preferencias que guardas permanecen únicamente en la memoria privada de tu teléfono. La aplicación no requiere crear cuentas, no te pide correo electrónico ni teléfono, y nunca recopila información personal ni envía tus pendientes a servidores externos.

Las únicas consultas a Internet que realiza la aplicación sirven para revisar si hay una versión nueva disponible, mostrarte las novedades de actualización y presentarte el Mensaje del Día; durante estas consultas solo se descarga información general y jamás se comparte tu información personal. Además, cuando guardas una copia de seguridad para cambiar de teléfono, tú eliges libremente dónde almacenarla y RecuerdaME verifica automáticamente que tu archivo esté completo y seguro al restaurarlo.

**Enlace al documento completo:** [`docs/usuario/POLITICA_DE_PRIVACIDAD.md`](../usuario/POLITICA_DE_PRIVACIDAD.md) (también disponible dentro de la aplicación en *Configuración > Política de Privacidad*).

---

## Slide #8. DEMO (Guión de Demostración Técnica Presencial)

1. **Instalación y Bienvenida (Angel):** Instalación de `RecuerdaME-v2.0.21.apk` en teléfonos Android reales, mostrando el ícono de flor de cempasúchil y la pantalla de bienvenida.
2. **Organización, Búsqueda y Tema Claro/Oscuro (Zayda):** Alta de tarea con validación de título, uso del buscador, filtros por estado y cambio instantáneo entre Modo Claro y Modo Oscuro.
3. **Recordatorios Periódicos en Vivo (Rodrigo):** Programación de un recordatorio periódico cercano, recepción de la alerta en la barra de notificaciones y cierre rápido con *"Marcar completada"*.
4. **Copia de Seguridad y Persistencia (Carolina):** Cierre completo de la app y reapertura para comprobar que las tareas se conservan; guardado de una copia de seguridad y restauración (*Combinar* y *Reemplazar*) simulando un cambio de teléfono.
5. **Novedades, Mensaje del Día y Manejo de Errores (Equipo completo):** Revisión de actualizaciones y lectura de novedades dentro de la app, configuración del Mensaje del Día en sus 3 opciones (*Siempre*, *Solo al actualizarse*, *Nunca*) y demostración de mensajes claros ante falta de Internet, recurso pausado y errores `403`/`404`/`500`.
