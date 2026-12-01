# RecuerdaME — Tu app diaria de tareas y recordatorios para Android

**RecuerdaME** es una aplicación para Android pensada para ayudarte a organizar tus pendientes y no olvidar lo importante. Inspirada en la calidez de la flor de cempasúchil mexicana, combina un diseño moderno en tonos claros y oscuros con almacenamiento 100% privado en tu teléfono, recordatorios periódicos, copias de seguridad portables, Mensaje del Día y novedades de actualización integradas.

---

## Lo que puedes hacer con RecuerdaME

1. **Organizar tus tareas con claridad**: Crea pendientes con título y notas, encuéntralos al instante con el buscador, fíltralos por estado y sigue tu avance con la barra de progreso.
2. **Programar recordatorios puntuales y periódicos**: Recibe notificaciones en la fecha y hora que elijas o repítelas automáticamente cada ciertos minutos, horas, días, semanas o meses, incluso si reinicias tu teléfono.
3. **Llevar tus tareas a otro teléfono**: Guarda una copia de seguridad desde Configuración y restáurala cuando quieras (*combinando* o *reemplazando* tu lista).
4. **Mantenerte al día**: Consulta novedades, busca nuevas versiones desde la app y elige cómo ver el Mensaje del Día (*Siempre*, *Solo al actualizarse* o *Nunca*).
5. **Usarla en Modo Claro u Oscuro**: Cambia la apariencia entre Claro, Oscuro o el tema de tu teléfono, con total tranquilidad aunque no tengas conexión a Internet.

---

## Descarga e Instalación (`.apk`)

* **Paquete listo para Android 7.0+:** [`RecuerdaME-v2.0.2.apk`](./RecuerdaME-v2.0.2.apk)
* **Versión actual:** `2.0.2` (`versionCode = 4`, firma Release propia)
* **Peso aproximado:** `1.96 MB` (`2,055,661 bytes`)
* **SHA-256:** `2fe52b8079b211015fb4df415250b00596928c463f2e0b08c6556ebab57777a9`

---

## Guías y Documentación (`docs/`)

### Para Usuarios (`docs/usuario/`)
* [`docs/usuario/MANUAL_DE_USUARIO.md`](./docs/usuario/MANUAL_DE_USUARIO.md): Guía sencilla paso a paso para usar todas las funciones.
* [`docs/usuario/CHANGELOG.md`](./docs/usuario/CHANGELOG.md): Historial acumulativo de novedades y mejoras por versión.
* [`docs/usuario/POLITICA_DE_PRIVACIDAD.md`](./docs/usuario/POLITICA_DE_PRIVACIDAD.md): Cómo cuidamos tus datos y privacidad.
* [`docs/usuario/TERMINOS_Y_CONDICIONES.md`](./docs/usuario/TERMINOS_Y_CONDICIONES.md): Condiciones de uso de la aplicación.

### Para el Equipo Técnico (`docs/tecnico/`)
* [`docs/tecnico/ARQUITECTURA_Y_CONTEXTO.md`](./docs/tecnico/ARQUITECTURA_Y_CONTEXTO.md): Arquitectura MVVM + Repository, módulos y cumplimiento.
* [`docs/tecnico/REQUERIMIENTOS_Y_STACK.md`](./docs/tecnico/REQUERIMIENTOS_Y_STACK.md): Entorno, librerías, R8 y comandos de compilación.
* [`docs/tecnico/GUIA_TECNICA.md`](./docs/tecnico/GUIA_TECNICA.md): Guía de desarrollo en Kotlin, patrones de diseño, Room v2, AlarmManager, red y respaldos.
* [`docs/tecnico/ESPECIFICACION_SERVIDOR_DELRAF.md`](./docs/tecnico/ESPECIFICACION_SERVIDOR_DELRAF.md): Contrato de archivos para `delraf.net` (`update.json`, `changelog.md`, `motd.json`) y matriz de pruebas.
* [`docs/tecnico/EQUIPO_Y_ROLES.md`](./docs/tecnico/EQUIPO_Y_ROLES.md): Roles, justificación y temario de cada integrante.

### Presentación (`docs/presentacion/`)
* [`docs/presentacion/CONTENIDO_SLIDES.md`](./docs/presentacion/CONTENIDO_SLIDES.md): Contenido completo para los Slides #2 al #8.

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

---

## Equipo de Desarrollo

* **De los Reyes Faz Angel** — Desarrollador / Programador Principal
* **Hurtado Pérez Rodrigo Daniel** — Arquitecto de Software
* **Martínez Gutiérrez Carolina** — Auditora de Base de Datos
* **Pérez Flores Zayda Yareth** — Auditora y Tester de UI/UX
