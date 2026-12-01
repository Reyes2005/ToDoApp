# Especificación Técnica del Servidor (`delraf.net`) — RecuerdaME v2.0.21

Este documento especifica exactamente los archivos, rutas, esquemas JSON, formatos Markdown y escenarios de prueba que deben desplegarse en el servidor **`delraf.net`** para distribuir las actualizaciones y avisos de la aplicación.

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
├── changelog.md                    # Historial acumulativo de novedades en Markdown (renderizado a Web)
├── motd.json                       # Mensaje del Día para los usuarios
└── releases/
    ├── RecuerdaME-v2.0.2.apk       # Versión anterior (opcional para historial)
    └── RecuerdaME-v2.0.21.apk      # Paquete APK instalable actual (firmado con llave Release)
```

> **Requisito HTTPS**: Android 9+ bloquea tráfico HTTP en texto plano por defecto (`usesCleartextTraffic=false`). Todo el contenido bajo `https://delraf.net/apps/recuerdame/` debe servirse mediante **HTTPS válido**.

---

## 2. Contrato de Cada Archivo

### 2.1. `update.json` (`https://delraf.net/apps/recuerdame/update.json`)

Configuración lista para desplegar **RecuerdaME v2.0.21** (`versionCode = 5`):

```json
{
  "enabled": true,
  "disabledMessage": "",
  "latestVersionCode": 5,
  "latestVersionName": "2.0.21",
  "minSupportedVersionCode": 1,
  "apkUrl": "https://delraf.net/apps/recuerdame/releases/RecuerdaME-v2.0.21.apk",
  "sha256": "ffd69ddcb173d8dae21bc20a80917004b2b455654e5422dd4487ce82d2228d84",
  "changelogUrl": "https://delraf.net/apps/recuerdame/changelog.md",
  "releaseDate": "2026-12-01",
  "isMandatory": false
}
```

**Descripción de campos:**
* `enabled` *(boolean, opcional, default `true`)*: Si se establece en `false`, la app interpreta que el servicio de actualizaciones fue deshabilitado intencionalmente y muestra `disabledMessage` sin tratarlo como fallo técnico.
* `latestVersionCode` *(int, obligatorio)*: Código numérico entero (`versionCode` en Gradle). La app muestra actualización disponible cuando `latestVersionCode > BuildConfig.VERSION_CODE` (en `v2.0.21` vale `5`).
* `latestVersionName` *(string, obligatorio)*: Nombre legible de versión (ej. `"2.0.21"`).
* `minSupportedVersionCode` *(int, opcional)*: Versión mínima recomendada.
* `apkUrl` *(string, obligatorio)*: URL absoluta o relativa a la ruta base desde donde descargar el `.apk`.
* `sha256` *(string, opcional)*: Hash SHA-256 en minúsculas del APK de verificación.
* `changelogUrl` *(string, opcional)*: URL absoluta o relativa al archivo `.md` con el historial de cambios. (También puede enviarse `changelogMarkdown` embebido como respaldo si no hay URL).
* `releaseDate` *(string, opcional)*: Fecha de publicación legible.
* `isMandatory` *(boolean, opcional)*: Bandera informativa para indicar actualización recomendada/obligatoria.

**Cómo calcular el SHA-256 antes de subir un nuevo APK al servidor:**
```powershell
Get-FileHash .\RecuerdaME-v2.0.21.apk -Algorithm SHA256
```

---

### 2.2. `changelog.md` (`https://delraf.net/apps/recuerdame/changelog.md`) — Formato Extensible

La aplicación descarga este archivo como texto Markdown, lo procesa con CommonMark y lo renderiza en HTML5 dentro de un `WebView` estilizado con los colores de RecuerdaME. **Mantén un historial acumulativo agregando las nuevas versiones en la parte superior y conservando las anteriores debajo**, siempre con lenguaje amigable para el usuario final:

```markdown
# Historial de Novedades — RecuerdaME

Aquí puedes consultar todas las mejoras, correcciones y nuevas funciones que llegan en cada versión de **RecuerdaME**, ordenadas de la más reciente a la primera.

---

## Versión 2.0.21 *(1 de diciembre de 2026)*
* **Recordatorios siempre hacia adelante**: El calendario y el selector de hora ahora solo permiten elegir fechas y horarios a partir del momento actual, evitando programar alertas en el pasado por error.
* **Validación inmediata y clara**: Tanto en recordatorios únicos como periódicos, la aplicación te avisa al instante si la hora elegida ya pasó antes de guardar.

---

## Versión 2.0.2 *(30 de noviembre de 2026)*
* **Copias de seguridad mucho más simples y confiables**: Ahora tu copia se guarda en un único archivo portable fácil de respaldar y enviar, sin que tu teléfono intente descomprimirlo o bloquearlo.
* **Importación compatible al instante**: Al elegir tu archivo para restaurar, RecuerdaME valida automáticamente su compatibilidad —aceptando tanto copias nuevas como copias `.zip` de versiones anteriores— y permite importar en un toque.
* **Mayor seguridad al instalar**: Eliminamos permisos innecesarios de instalación y firmamos la aplicación con su certificado propio de lanzamiento, reduciendo alertas de seguridad en los dispositivos Android.
* **Actualizaciones más seguras**: Las descargas de nuevas versiones ahora se abren directamente desde tu navegador de confianza.

---

## Versión 2.0.1 *(30 de noviembre de 2026)*
* **Mensajes más claros y cercanos**: Renovamos los textos de Configuración, Actualizaciones, Copias de Seguridad y Mensaje del Día para que todo sea más fácil de entender.
* **Avisos de conexión amigables**: Mejoramos las explicaciones cuando no tienes Internet o cuando el servicio de novedades está temporalmente pausado.
* **Privacidad y Términos más simples**: Ahora puedes leer cómo cuidamos tu información dentro de la app con palabras cotidianas y sin tecnicismos.
* **Historial de novedades acumulativo**: A partir de esta versión conservamos el registro completo de mejoras para que siempre sepas qué cambió en cada actualización.

---

## Versión 2.0.0 *(30 de noviembre de 2026 — Lanzamiento oficial)*
* **Nueva imagen inspirada en el cempasúchil**: Estrenamos logotipo, pantalla de bienvenida y modos **Claro** y **Oscuro** para mayor comodidad visual.
* **Recordatorios inteligentes y periódicos**: Programa la fecha y hora exacta de tus avisos o haz que se repitan automáticamente cada ciertos minutos, horas, días, semanas o meses.
* **Copias de seguridad portables**: Guarda una copia de tus tareas y restáurala fácilmente (*combinando* o *reemplazando*) si cambias de teléfono.
* **Buscador y filtros rápidos**: Encuentra cualquier pendiente al instante por título, notas o recordatorios activos.
* **Mensaje del Día y novedades integradas**: Recibe consejos útiles y mantén RecuerdaME al día directamente desde Configuración.

| Lo que incluye RecuerdaME | Disponibilidad |
| :--- | :--- |
| Tareas y recordatorios sin conexión | Siempre disponible |
| Copias de seguridad (Guardar / Restaurar) | Incluido en Configuración |
| Privacidad total en tu dispositivo | 100% sin cuentas ni registros |
```

**Cómo publicar futuras versiones (ejemplo `2.0.3` o `2.1.0`):**
1. Incrementar `versionCode` y `versionName` en `app/build.gradle.kts` y compilar `.\gradlew.bat testDebugUnitTest assembleRelease`.
2. Agregar un nuevo bloque `## Versión X.Y.Z *(Fecha)*` al inicio de [docs/usuario/CHANGELOG.md](../usuario/CHANGELOG.md), sin borrar las versiones anteriores.
3. Copiar `app/build/outputs/apk/release/app-release.apk` como `RecuerdaME-vX.Y.Z.apk` en la raíz, crear el commit en español y su tag Git (`git tag -a vX.Y.Z -m "..."`).
4. Ejecutar `python deploy_recuerdame.py` para generar `update.json` (con el nuevo `sha256`), copiar `changelog.md`, subir el `.apk` a `delraf.net` y verificar los endpoints HTTPS en vivo.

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
| **1. Versión al día** | `latestVersionCode: 5` en `update.json` (con `v2.0.21` instalada) | Al pulsar *"Buscar actualizaciones y ver novedades"* muestra *"RecuerdaME está al día"* + changelog web acumulativo. |
| **2. Actualización disponible** | `latestVersionCode: 6` en `update.json` (o probar desde `v2.0.2` apuntando a `v2.0.21`) | Aparece insignia de actualización en barra superior, muestra el changelog web y el botón *"Descargar actualización"* abre `apkUrl` en el navegador del dispositivo. |
| **3. Sin conexión a Internet** | Activar Modo Avión en el teléfono | Muestra *"No tienes conexión a Internet en este momento..."* y botón Reintentar; las tareas offline siguen intactas. |
| **4. Recurso deshabilitado (JSON)** | Poner `"enabled": false` en `update.json` o `motd.json` | Muestra mensaje de servicio pausado temporalmente sin error técnico. |
| **5. Error HTTP 403 (Acceso denegado)** | Cambiar permisos `chmod 000` o bloquear acceso en Nginx/Apache | La app informa *"Este contenido no está disponible en este momento (Error 403)..."*. |
| **6. Error HTTP 404 (No encontrado)** | Renombrar temporalmente `update.json` o `motd.json` | La app informa *"No pudimos encontrar la información solicitada en este momento (Error 404)..."*. |
| **7. Error HTTP 500 (Error de servidor)** | Devolver status 500 desde regla de servidor o script | La app informa *"El servicio presenta inconvenientes temporales (Error 500)..."*. |
| **8. Política MOTD** | Probar `Siempre`, `Solo al actualizarse` (cambiar `id`) y `Nunca` en Configuración | Respeta exactamente cada modalidad al cerrar y reabrir la aplicación. |
