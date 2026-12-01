# Especificación Técnica del Servidor (`delraf.net`) — RecuerdaME v2.0.0

Este documento especifica exactamente los archivos, rutas, esquemas JSON, formatos Markdown y escenarios de prueba que deben desplegarse en el servidor **`delraf.net`** una vez concluido el desarrollo de la aplicación móvil.

---

## 1. Ruta Base y Estructura de Archivos en el Servidor

La aplicación apunta por configuración (`BuildConfig.BASE_SERVER_URL`) a la ruta base:

```text
https://delraf.net/apps/recuerdame/
```

Estructura recomendada dentro del servidor web (Nginx / Apache / hosting estático):

```text
/apps/recuerdame/
├── update.json                     # Descriptor de la versión más reciente
├── changelog.md                    # Notas de cambios en Markdown (renderizado a Web en la app)
├── motd.json                       # Mensaje del Día (MOTD) para los usuarios
└── releases/
    └── RecuerdaME-v2.0.0.apk       # Paquete APK instalable descargable desde la app
```

> **Requisito HTTPS**: Android 9+ bloquea tráfico HTTP en texto plano por defecto (`usesCleartextTraffic=false`). Todo el contenido bajo `https://delraf.net/apps/recuerdame/` debe servirse mediante **HTTPS válido**.

---

## 2. Contrato de Cada Archivo

### 2.1. `update.json` (`https://delraf.net/apps/recuerdame/update.json`)

```json
{
  "enabled": true,
  "disabledMessage": "",
  "latestVersionCode": 3,
  "latestVersionName": "2.1.0",
  "minSupportedVersionCode": 1,
  "apkUrl": "https://delraf.net/apps/recuerdame/releases/RecuerdaME-v2.1.0.apk",
  "sha256": "REEMPLAZAR_CON_SHA256_REAL_DEL_APK",
  "changelogUrl": "https://delraf.net/apps/recuerdame/changelog.md",
  "releaseDate": "2026-12-01",
  "isMandatory": false
}
```

**Descripción de campos:**
* `enabled` *(boolean, opcional, default `true`)*: Si se establece en `false`, la app interpreta que el servicio de actualizaciones fue deshabilitado intencionalmente y muestra `disabledMessage` sin tratarlo como fallo técnico.
* `latestVersionCode` *(int, obligatorio)*: Código numérico entero (`versionCode` en Gradle). La app muestra actualización disponible cuando `latestVersionCode > BuildConfig.VERSION_CODE` (actualmente `2`).
* `latestVersionName` *(string, obligatorio)*: Nombre legible de versión (ej. `"2.1.0"`).
* `minSupportedVersionCode` *(int, opcional)*: Versión mínima recomendada.
* `apkUrl` *(string, obligatorio)*: URL absoluta o relativa a la ruta base desde donde descargar el `.apk`.
* `sha256` *(string, opcional)*: Hash SHA-256 en minúsculas del APK. Si se incluye, la app verifica la integridad criptográfica del archivo descargado antes de abrir el instalador de Android.
* `changelogUrl` *(string, opcional)*: URL absoluta o relativa al archivo `.md` con el historial de cambios. (También puede enviarse `changelogMarkdown` embebido como respaldo si no hay URL).
* `releaseDate` *(string, opcional)*: Fecha de publicación legible.
* `isMandatory` *(boolean, opcional)*: Bandera informativa para indicar actualización recomendada/obligatoria.

**Cómo calcular el SHA-256 antes de subir el APK al servidor:**
```powershell
Get-FileHash .\RecuerdaME-v2.0.0.apk -Algorithm SHA256
```

---

### 2.2. `changelog.md` (`https://delraf.net/apps/recuerdame/changelog.md`)

La aplicación descarga este archivo como texto Markdown, lo procesa con CommonMark (soporte de encabezados, listas, negritas, tablas GFM, citas, código y tachado) y lo renderiza en HTML5 dentro de un `WebView` estilizado con los colores de RecuerdaME. **El texto debe mantenerse amigable y claro para el usuario final (sin tecnicismos internos).**

Ejemplo listo para publicar:

```markdown
# ¡Bienvenido a RecuerdaME!

## Novedades de la versión 2.0.0
Esta actualización marca el lanzamiento oficial de **RecuerdaME**, diseñada para acompañarte cada día y ayudarte a no olvidar lo importante.

- **Nueva imagen inspirada en el cempasúchil**: Estrenamos logotipo, pantalla de bienvenida y modos **Claro** y **Oscuro** para mayor comodidad visual.
- **Recordatorios inteligentes y periódicos**: Elige la fecha y hora exacta de tus avisos o prográmalos para que se repitan cada ciertos minutos, horas, días, semanas o meses.
- **Copias de seguridad portables**: Guarda una copia de tus tareas y restáurala fácilmente si cambias de teléfono.
- **Buscador y filtros rápidos**: Encuentra cualquier pendiente al instante por título, notas o recordatorios activos.
- **Mensaje del Día y novedades integradas**: Recibe consejos útiles y entérate cuando haya mejoras disponibles directamente desde Configuración.

| Lo que encuentras en esta versión | Disponibilidad |
| :--- | :--- |
| Tareas y recordatorios sin conexión | Siempre disponible |
| Copias de seguridad (Guardar / Restaurar) | Incluido en Configuración |
| Privacidad total en tu dispositivo | 100% sin cuentas ni registros |
```

---

### 2.3. `motd.json` (`https://delraf.net/apps/recuerdame/motd.json`)

```json
{
  "enabled": true,
  "disabledMessage": "",
  "id": "motd-2026-12-01-bienvenida",
  "title": "¡Hola! Bienvenido a RecuerdaME",
  "message": "Tip del día: Si vas a cambiar de teléfono, recuerda guardar una copia de tus tareas desde Configuración para llevar tus recordatorios contigo.",
  "type": "tip",
  "updatedAt": "2026-12-01T12:00:00Z",
  "expiresAt": null
}
```

**Descripción de campos:**
* `enabled` *(boolean)*: Permite encender o apagar el Mensaje del Día sin borrar el archivo.
* `id` y `updatedAt` *(strings, obligatorios)*: Cuando el usuario tiene la configuración **"Solo al actualizarse"**, la app compara ambos campos contra el último aviso cerrado en `DataStore` y solo vuelve a mostrar el banner si cambia alguno de los dos.
* `type` *(string)*: Valores aceptados: `"info"`, `"tip"`, `"warning"`, `"celebration"`.

---

## 3. Configuración Recomendada del Servidor (Nginx / Apache)

### Nginx
```nginx
location /apps/recuerdame/ {
    alias /var/www/delraf.net/apps/recuerdame/;
    add_header Cache-Control "no-cache, must-revalidate";

    types {
        application/json json;
        text/markdown md;
        application/vnd.android.package-archive apk;
    }
}
```

### Apache (`.htaccess` dentro de `/apps/recuerdame/`)
```apache
AddType application/json .json
AddType text/markdown .md
AddType application/vnd.android.package-archive .apk

<IfModule mod_headers.c>
    Header set Cache-Control "no-cache, must-revalidate"
</IfModule>
```

---

## 4. Plan de Pruebas Servidor ↔ App (Simulación de Errores)

Una vez publicados los archivos en `delraf.net`, ejecutar la siguiente matriz de pruebas desde un dispositivo Android real:

| Escenario | Cómo simularlo en servidor / dispositivo | Comportamiento esperado en RecuerdaME |
| :--- | :--- | :--- |
| **1. Versión al día** | `latestVersionCode: 2` en `update.json` | Al pulsar *"Buscar actualizaciones"* muestra *"RecuerdaME está al día"* + changelog web. |
| **2. Actualización disponible** | Subir `latestVersionCode: 3` y `latestVersionName: "2.0.1"` | Aparece insignia de actualización en barra superior; descarga APK con progreso, valida SHA-256 y abre instalador. |
| **3. Sin conexión a Internet** | Activar Modo Avión en el teléfono | Muestra *"Sin conexión a Internet. Verifica tu red Wi-Fi o datos móviles..."* y botón Reintentar; las tareas offline siguen intactas. |
| **4. Recurso deshabilitado (JSON)** | Poner `"enabled": false` en `update.json` o `motd.json` | Muestra mensaje de recurso no habilitado temporalmente sin error técnico. |
| **5. Error HTTP 403 (Acceso denegado)** | Cambiar permisos `chmod 000` o bloquear acceso en Nginx/Apache | La app informa *"Acceso denegado (Error 403). El recurso en delraf.net no tiene permisos públicos habilitados."* |
| **6. Error HTTP 404 (No encontrado)** | Renombrar temporalmente `update.json` o `motd.json` | La app informa *"Recurso no encontrado en el servidor (Error 404)..."*. |
| **7. Error HTTP 500 (Error de servidor)** | Devolver status 500 desde regla de servidor o script | La app informa *"El servidor delraf.net presentó un error interno (Error 500)..."*. |
| **8. Política MOTD** | Probar `Siempre`, `Solo al actualizarse` (cambiar `id`) y `Nunca` en Configuración | Respeta exactamente cada modalidad al cerrar y reabrir la aplicación. |
