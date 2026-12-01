# Política de Privacidad — RecuerdaME

**Última actualización:** 30 de noviembre de 2026  
**Aplicación:** RecuerdaME (v2.0.0 — `net.delraf.recuerdame`)

---

## Resumen Ejecutivo (2 Párrafos — Presentación / Slide #7)

> **Párrafo 1:** **RecuerdaME** respeta de forma estricta la privacidad de sus usuarios bajo un principio de almacenamiento 100% local: toda la información que registras —títulos, descripciones, fechas, horarios de recordatorios y configuraciones— se guarda exclusivamente dentro de tu dispositivo en una base de datos SQLite privada (`recuerdame_database.db`) y preferencias locales (`DataStore`). La aplicación no solicita registro de cuenta, correo electrónico, número telefónico ni datos biométricos, ni recopila analíticas o telemetría en segundo plano.
>
> **Párrafo 2:** Las únicas comunicaciones externas que realiza la aplicación son consultas de solo lectura hacia el servidor `https://delraf.net/apps/recuerdame/` para verificar si existen nuevas versiones (`update.json`), mostrar las notas de cambios (`changelog.md`) y consultar el Mensaje del Día (`motd.json`), sin transmitir en ningún momento tus tareas ni identificadores personales. Asimismo, cuando decides exportar un respaldo, RecuerdaME genera un paquete `.zip` protegido con verificación de integridad SHA-256 únicamente en la carpeta o servicio que tú elijas mediante el selector oficial del sistema Android (SAF), otorgándote control absoluto sobre tu información.

---

## Documento Completo

### 1. Datos que Maneja la Aplicación
* **Tareas y recordatorios**: título, descripción, estado de completado, fechas de creación/actualización, fecha/hora del recordatorio y tipo de periodicidad.
* **Preferencias locales**: tema elegido (Claro, Oscuro o Sistema), frecuencia del Mensaje del Día, preferencia de búsqueda automática de actualizaciones e identificadores del último aviso leído.
* **RecuerdaME NO recopila**: nombre real, correo electrónico, ubicación GPS, contactos, fotografías, micrófono, historial de navegación ni identificadores publicitarios.

### 2. Dónde y Cómo se Almacena tu Información
* **En tu dispositivo**: Los datos de tareas residen en la base de datos interna protegida por el *sandbox* de Android (`recuerdame_database.db`, administrada por Room/SQLite). Ninguna otra aplicación sin privilegios de sistema puede leer esa base de datos.
* **En el servidor (`delraf.net`)**: **Tus tareas NO se suben ni se almacenan en el servidor.** `delraf.net` únicamente aloja archivos públicos informativos (`update.json`, `changelog.md`, `motd.json` y el paquete `.apk` de actualización) que la aplicación lee bajo demanda o según tus ajustes.

### 3. Exportación e Importación de Respaldos
* Cuando pulsas **Exportar** en Configuración, RecuerdaME serializa tus tareas en `tasks.json`, calcula un resumen criptográfico `SHA-256` guardado en `manifest.json`, comprime ambos archivos en un paquete `.zip` y delega la escritura al selector oficial **Storage Access Framework (SAF)** de Android.
* El destino del archivo (almacenamiento interno, memoria SD o nube personal como Google Drive) depende enteramente de tu elección.
* Al pulsar **Importar**, RecuerdaME verifica la firma `SHA-256` antes de aplicar los datos para protegerte contra archivos corruptos o manipulados.

### 4. Permisos Solicitados en Android y su Finalidad
| Permiso | Finalidad Estricta |
| :--- | :--- |
| `INTERNET` y `ACCESS_NETWORK_STATE` | Comprobar conectividad y realizar consultas de solo lectura a `delraf.net` para actualizaciones y MOTD. |
| `POST_NOTIFICATIONS` | Mostrar las notificaciones locales de los recordatorios que tú programaste (Android 13+). |
| `SCHEDULE_EXACT_ALARM` | Disparar recordatorios puntuales en la fecha y hora exacta configurada. |
| `RECEIVE_BOOT_COMPLETED` | Reprogramar automáticamente tus recordatorios activos si reinicias el teléfono. |
| `REQUEST_INSTALL_PACKAGES` | Permitir que Android abra el instalador cuando solicitas descargar e instalar una actualización desde la app. |

### 5. Control del Usuario y Eliminación de Datos
Puedes editar o eliminar tareas individuales en cualquier momento, desactivar la búsqueda automática de actualizaciones o desactivar el Mensaje del Día (*Nunca*) en Configuración. Desinstalar la aplicación elimina por completo la base de datos local y las preferencias del dispositivo.

### 6. Contacto
Para dudas sobre esta Política de Privacidad o sobre los archivos publicados en `delraf.net`, puedes comunicarte con el equipo de desarrollo a través del repositorio oficial del proyecto o mediante el dominio `delraf.net`.
