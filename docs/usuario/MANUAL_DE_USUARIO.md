# Manual de Usuario — RecuerdaME v2.0.0

¡Bienvenido a **RecuerdaME**! Esta guía te explica paso a paso cómo instalar y aprovechar todas las funciones de la aplicación en tu dispositivo Android.

---

## 1. Instalación de la Aplicación (.apk)
1. Descarga el archivo **`RecuerdaME-v2.0.0.apk`** en tu teléfono Android (compatible desde Android 7.0 en adelante).
2. Toca el archivo descargado desde tu gestor de archivos o navegador.
3. Si Android solicita permiso para *"Instalar aplicaciones de esta fuente"*, habilítalo temporalmente y pulsa **Instalar**.
4. Al abrir la app verás la pantalla de bienvenida con la **flor de cempasúchil** de RecuerdaME. Si usas Android 13 o superior, acepta el permiso de **Notificaciones** para recibir tus recordatorios.

---

## 2. Gestión de Tareas
* **Crear una tarea**: Pulsa el botón flotante **"+ Nueva tarea"**, escribe un **título** (obligatorio) y opcionalmente una **descripción**.
* **Buscar y filtrar**:
  * Usa el ícono de **lupa (🔍)** en la parte superior para buscar por título o descripción.
  * Usa los filtros **Todas**, **Pendientes**, **Completadas** y **Con recordatorio**.
* **Marcar como completada**: Toca el círculo a la izquierda de cualquier tarea. El progreso superior se actualizará automáticamente.
* **Editar o eliminar**: Usa el ícono de **lápiz** para modificar una tarea o el ícono de **basura** para eliminarla (siempre te pedirá confirmación para evitar borrados accidentales).

---

## 3. Recordatorios por Fecha/Hora y Periódicos
1. Dentro del formulario **Nueva tarea** o **Editar tarea**, activa el interruptor **Recordatorio**.
2. Selecciona la **fecha** y la **hora** de la primera alerta.
3. En **Periodicidad**, elige la frecuencia que necesites:
   * **Una sola vez**
   * **Cada cierto tiempo (minutos)** *(ej. cada 30 minutos)*
   * **Cada hora(s)** *(ej. cada 2 horas)*
   * **Diariamente**, **Semanalmente** o **Mensualmente**
4. Cuando llegue la alerta, podrás tocar **"Marcar completada"** directamente desde la notificación. Si el recordatorio es periódico, RecuerdaME programará automáticamente la siguiente fecha sin que tengas que hacerlo manualmente.

---

## 4. Respaldo de Tareas (Exportar e Importar)
Si vas a cambiar de teléfono o deseas guardar una copia de seguridad:

### Exportar respaldo
1. Toca el ícono de **Configuración (⚙️)** en la esquina superior derecha.
2. En **Respaldo y Migración de Tareas**, pulsa **Exportar**.
3. Elige la carpeta donde deseas guardar el paquete `.zip` (por ejemplo `Descargas` o `Google Drive`).

### Importar respaldo
1. En **Configuración > Respaldo y Migración de Tareas**, pulsa **Importar**.
2. Selecciona tu archivo `.zip` exportado previamente.
3. RecuerdaME validará su firma de integridad **SHA-256** y te mostrará cuántas tareas contiene.
4. Elige una de las dos opciones:
   * **Combinar con mis tareas actuales**: conserva tus tareas actuales y agrega las del respaldo sin duplicar las idénticas.
   * **Reemplazar todo el listado**: sustituye tus tareas actuales por las del paquete importado.

---

## 5. Actualizaciones y Mensaje del Día (`delraf.net`)
Desde **Configuración (⚙️)** puedes controlar cómo interactúa RecuerdaME con el servidor `delraf.net`:
* **Actualizaciones**:
  * Activa o desactiva **"Comprobar actualizaciones al abrir"**.
  * Pulsa **"Buscar actualizaciones y ver novedades"** en cualquier momento para ver si existe una nueva versión y leer el **Changelog** renderizado en formato web. Si hay actualización, puedes descargar el `.apk` directamente e instalarlo.
* **Mensaje del Día (MOTD)**:
  * **Siempre**: muestra el aviso cada vez que abres la app.
  * **Solo al actualizarse** *(recomendado)*: muestra el aviso únicamente cuando se publica un mensaje nuevo.
  * **Nunca**: desactiva la visualización automática al abrir (siempre podrás consultarlo manualmente con *"Consultar mensaje del día ahora"*).
* **Apariencia**: Elige entre tema **Seguir sistema**, **Claro** u **Oscuro**.

---

## 6. Mensajes de Error Frecuentes y Solución
| Mensaje en pantalla | Causa | Qué hacer |
| :--- | :--- | :--- |
| *Sin conexión a Internet* | Wi-Fi o datos desactivados. | Conéctate a una red y pulsa **Reintentar**. Todas tus tareas siguen disponibles offline. |
| *Recurso no habilitado temporalmente* | El servidor pausó la actualización o el aviso del día. | Intenta más tarde; la app seguirá funcionando con normalidad. |
| *Acceso denegado (Error 403)* | El archivo en `delraf.net` no tiene permisos públicos de lectura. | Contacta al administrador del servidor o intenta más tarde. |
| *Recurso no encontrado (Error 404)* | El archivo aún no se publica en `delraf.net`. | Verifica con el equipo técnico que `update.json` / `motd.json` estén en línea. |
| *Paquete de respaldo inválido / dañado* | El `.zip` fue editado o no pertenece a RecuerdaME. | Selecciona un respaldo `.zip` íntegro exportado desde la app. |
