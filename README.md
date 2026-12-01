# RecuerdaME — Gestión de Tareas y Recordatorios en Android

**RecuerdaME** es una aplicación nativa para Android diseñada para organizar actividades diarias y recordatorios con almacenamiento local privado en el dispositivo, avisos periódicos, copias de seguridad portables, Mensaje del Día y verificación de actualizaciones integrada.

---

## Funcionalidades Principales

1. **Gestión de tareas**: Alta con validación de título obligatorio, notas opcionales, búsqueda instantánea, filtros por estado y barra de progreso.
2. **Recordatorios puntuales y periódicos**: Programación por fecha/hora y repeticiones automáticas por minutos, horas, días, semanas o meses, con restauración automática tras reiniciar el dispositivo.
3. **Copias de seguridad portables**: Exportación e importación en archivo único `.json` autoverificable, compatible también con paquetes `.zip` y archivos `tasks.json` de versiones anteriores.
4. **Actualizaciones y Mensaje del Día**: Verificación contra `delraf.net` con historial acumulativo de novedades renderizado desde Markdown y preferencias configurables de avisos.
5. **Apariencia personalizable**: Soporte para Modo Claro, Modo Oscuro y tema del sistema.

---

## Descarga e Instalación (`.apk`)

* **Paquete listo para Android 7.0+:** [`RecuerdaME-v2.0.21.apk`](./RecuerdaME-v2.0.21.apk)
* **Versión actual:** `2.0.21` (`versionCode = 5`, firma Release propia)
* **Peso aproximado:** `1.96 MB` (`2,055,665 bytes`)
* **SHA-256:** `ffd69ddcb173d8dae21bc20a80917004b2b455654e5422dd4487ce82d2228d84`

---

## Documentación del Proyecto (`docs/`)

### Documentación de Usuario (`docs/usuario/`)
* [`docs/usuario/MANUAL_DE_USUARIO.md`](./docs/usuario/MANUAL_DE_USUARIO.md): Guía de instalación y uso paso a paso.
* [`docs/usuario/CHANGELOG.md`](./docs/usuario/CHANGELOG.md): Historial acumulativo de novedades y mejoras por versión.
* [`docs/usuario/POLITICA_DE_PRIVACIDAD.md`](./docs/usuario/POLITICA_DE_PRIVACIDAD.md): Tratamiento local de datos, permisos y copias de seguridad.
* [`docs/usuario/TERMINOS_Y_CONDICIONES.md`](./docs/usuario/TERMINOS_Y_CONDICIONES.md): Condiciones generales de uso de la aplicación.

### Documentación Técnica (`docs/tecnico/`)
* [`docs/tecnico/ARQUITECTURA_Y_CONTEXTO.md`](./docs/tecnico/ARQUITECTURA_Y_CONTEXTO.md): Arquitectura MVVM + Repository, módulos y matriz de cumplimiento.
* [`docs/tecnico/REQUERIMIENTOS_Y_STACK.md`](./docs/tecnico/REQUERIMIENTOS_Y_STACK.md): Entorno, librerías, R8, firma Release y comandos de compilación.
* [`docs/tecnico/GUIA_TECNICA.md`](./docs/tecnico/GUIA_TECNICA.md): Guía de implementación en Kotlin, patrones de diseño, Room v2, AlarmManager, red y respaldos.
* [`docs/tecnico/ESPECIFICACION_SERVIDOR_DELRAF.md`](./docs/tecnico/ESPECIFICACION_SERVIDOR_DELRAF.md): Contrato de archivos y endpoints en `delraf.net` (`update.json`, `changelog.md`, `motd.json`) y matriz de pruebas.
* [`docs/tecnico/EQUIPO_Y_ROLES.md`](./docs/tecnico/EQUIPO_Y_ROLES.md): Distribución de roles, alcance técnico y contribuciones del equipo en el proyecto.

---

## Compilación y Pruebas desde Terminal

```powershell
# Ejecutar suite de pruebas unitarias
.\gradlew.bat testDebugUnitTest

# Compilar APK Release optimizado con R8
.\gradlew.bat assembleRelease

# Instalar en dispositivo conectado por ADB
.\gradlew.bat installRelease
```
