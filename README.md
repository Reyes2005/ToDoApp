# RecuerdaME v2.0.0 — Gestión de Tareas, Recordatorios y Respaldos en Android

Aplicación nativa para Android (`net.delraf.recuerdame`) desarrollada en **Kotlin** con **Jetpack Compose (Material 3)**, **Room Database (SQLite v2)**, **Jetpack DataStore**, **AlarmManager**, **OkHttp** y **CommonMark**, bajo arquitectura **MVVM + Repository**.

---

## Características Principales

1. **Identidad Formal y Branding Cempasúchil**: Nombre oficial **RecuerdaME**, *Adaptive Icon* multicapa (flor de cempasúchil con verificación central sobre morado nocturno) y *Splash Screen* oficial (`androidx.core:core-splashscreen`).
2. **Gestión Completa de Tareas**: Alta con validación de título obligatorio, edición, búsqueda en tiempo real, filtros (*Todas*, *Pendientes*, *Completadas*, *Con recordatorio*), progreso animado y pantalla *Empty State*.
3. **Recordatorios por Fecha/Hora y Periódicos**: Programación exacta mediante `AlarmManager`, repeticiones cada *N* minutos, horas, días, semanas o meses, acción *"Marcar completada"* desde la notificación y restauración tras reinicio (`BOOT_COMPLETED`).
4. **Actualizador Integrado + Changelog Web (`delraf.net`)**: Consulta `update.json` en `https://delraf.net/apps/recuerdame/`, renderiza `changelog.md` como HTML5 dentro de un `WebView` seguro y descarga/instala el `.apk` verificando su firma SHA-256.
5. **Mensaje del Día (MOTD)**: Consulta `motd.json` en `delraf.net` con frecuencia configurable (*Siempre*, *Solo al actualizarse* o *Nunca*).
6. **Respaldos Portables (`.zip`)**: Exportación e importación de tareas mediante *Storage Access Framework (SAF)* con verificación de integridad `SHA-256` y modos *Combinar* o *Reemplazar todo*.
7. **Manejo Explícito de Errores y Tema Claro/Oscuro**: Mensajes claros ante ausencia de Internet, recursos deshabilitados, `403`, `404`, `500` y JSON inválido, además de soporte para tema Claro, Oscuro y Sistema.

---

## Empaquetado Instalable (`.apk`)

* **Archivo listo para distribución:** [`RecuerdaME-v2.0.0.apk`](./RecuerdaME-v2.0.0.apk)
* **Peso (Release optimizado con R8):** `1.96 MB` (`2,056,313 bytes`)
* **SHA-256:** `e60b1162bb15ce8941bf8dda6f4169876585981f34a74c90f8ec6024e9061a53`

---

## Documentación Organizada (`docs/`)

### Manuales de Usuario (`docs/usuario/`)
* [`docs/usuario/MANUAL_DE_USUARIO.md`](./docs/usuario/MANUAL_DE_USUARIO.md): Guía paso a paso para usuarios finales.
* [`docs/usuario/POLITICA_DE_PRIVACIDAD.md`](./docs/usuario/POLITICA_DE_PRIVACIDAD.md): Política completa de privacidad y resumen ejecutivo de 2 párrafos.
* [`docs/usuario/TERMINOS_Y_CONDICIONES.md`](./docs/usuario/TERMINOS_Y_CONDICIONES.md): Términos y condiciones de uso.

### Manuales Técnicos (`docs/tecnico/`)
* [`docs/tecnico/ARQUITECTURA_Y_CONTEXTO.md`](./docs/tecnico/ARQUITECTURA_Y_CONTEXTO.md): Arquitectura por capas, paquetes y matriz de cumplimiento.
* [`docs/tecnico/REQUERIMIENTOS_Y_STACK.md`](./docs/tecnico/REQUERIMIENTOS_Y_STACK.md): Entorno, dependencias, R8 y comandos de compilación.
* [`docs/tecnico/GUIA_TECNICA.md`](./docs/tecnico/GUIA_TECNICA.md): Guía técnica detallada de Kotlin, patrones de diseño, Room v2, AlarmManager, red y respaldos.
* [`docs/tecnico/ESPECIFICACION_SERVIDOR_DELRAF.md`](./docs/tecnico/ESPECIFICACION_SERVIDOR_DELRAF.md): Contrato de archivos y endpoints en `delraf.net` (`update.json`, `changelog.md`, `motd.json`) y matriz de pruebas de error.
* [`docs/tecnico/EQUIPO_Y_ROLES.md`](./docs/tecnico/EQUIPO_Y_ROLES.md): Organigrama, justificación de roles y guía de estudio para cada integrante.

### Presentación (`docs/presentacion/`)
* [`docs/presentacion/CONTENIDO_SLIDES.md`](./docs/presentacion/CONTENIDO_SLIDES.md): Contenido de los Slides #2 al #8 (resumen, dev team, cotización Google Play Console, 2 code snippets de patrones de diseño, 3 interfaces sin texto de prueba, 2 párrafos de privacidad y guión de demo).

---

## Comandos Rápidos desde Terminal

```powershell
# Ejecutar pruebas unitarias (19 pruebas en 6 suites)
.\gradlew.bat testDebugUnitTest

# Compilar el APK Release optimizado con R8
.\gradlew.bat assembleRelease

# Instalar en dispositivo conectado por ADB
.\gradlew.bat installRelease
```

---

## Equipo de Desarrollo

* **De los Reyes Faz Angel** — Desarrollador / Programador Principal
* **Hurtado Pérez Rodrigo Daniel** — Arquitecto de Software
* **Martínez Gutiérrez Carolina** — Auditora de Base de Datos
* **Pérez Flores Zayda Yareth** — Auditora y Tester de UI/UX
