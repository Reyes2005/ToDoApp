# Especificaciones Técnicas, Requerimientos y Librerías — RecuerdaME v2.0.21

Este documento detalla los requisitos del entorno de desarrollo, las librerías utilizadas en `app/build.gradle.kts`, la configuración de compilación Release con R8 y los comandos para probar y empaquetar la aplicación.

---

## 1. Requerimientos del Entorno de Desarrollo

| Componente | Versión Requerida | Función en el Proyecto |
| :--- | :--- | :--- |
| **Java Development Kit (JDK)** | `JDK 17` o `JDK 21 LTS` | Entorno de ejecución para Gradle, compilador Kotlin y procesador KSP. |
| **Kotlin** | `2.0.21` | Lenguaje principal y compilador de Jetpack Compose. |
| **Gradle** | `8.12` | Sistema de construcción, resolución de dependencias y empaquetado APK. |
| **Android Gradle Plugin (AGP)** | `8.7.2` | Integración del flujo Android (`assembleDebug`, `assembleRelease`, `testDebugUnitTest`). |
| **KSP (Kotlin Symbol Processing)** | `2.0.21-1.0.27` | Generación de implementaciones Room (`TaskDao_Impl`, `RecuerdaMeDatabase_Impl`) y exportación de esquemas JSON en `app/schemas/`. |
| **Android SDK Platform** | `API 35` (Android 15) | `compileSdk = 35` y `targetSdk = 35`. |
| **Android SDK Build-Tools** | `35.0.0` | Herramientas `d8`, `zipalign` y `apksigner`. |
| **Min SDK** | `API 24` (Android 7.0+) | Compatibilidad mínima de dispositivos Android. |

> **Nota sobre OneDrive en Windows**: En `gradle.properties` se configuró `ksp.incremental=false` para prevenir bloqueos de sincronización de archivos temporales de KSP cuando el proyecto se aloja dentro de carpetas sincronizadas por OneDrive.

---

## 2. Librerías y Dependencias (`app/build.gradle.kts`)

### 2.1. Núcleo Android, Splash Screen y Ciclo de Vida
* `androidx.core:core-ktx:1.13.1`: Extensiones idiomáticas de Kotlin para las APIs base del sistema Android.
* `androidx.core:core-splashscreen:1.0.1`: API oficial de Android Splash Screen (`installSplashScreen()`).
* `androidx.lifecycle:lifecycle-runtime-ktx:2.8.7` y `lifecycle-runtime-compose:2.8.7`: Observación segura de `StateFlow` mediante `collectAsStateWithLifecycle()`.
* `androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7` y `lifecycle-viewmodel-compose:2.8.7`.
* `androidx.activity:activity-compose:1.9.3`: Soporte para `enableEdgeToEdge()`, `setContent {}` y contratos SAF (`CreateDocument`, `OpenDocument`).

### 2.2. Interfaz de Usuario (Jetpack Compose + Material 3)
* `androidx.compose:compose-bom:2024.10.01`
* `androidx.compose.ui:ui`, `ui-graphics`, `ui-tooling-preview`
* `androidx.compose.material3:material3`: Componentes Material 3 incluyendo `DatePickerDialog`, `TimePicker`, `ExposedDropdownMenuBox`, `BadgedBox`, `LinearProgressIndicator`, `Switch` y `RadioButton`.
* `androidx.compose.material:material-icons-extended`

### 2.3. Persistencia Local (Room v2 + Jetpack DataStore)
* `androidx.room:room-runtime:2.6.1`, `room-ktx:2.6.1`, `room-compiler:2.6.1` (KSP): SQLite local con migración explícita `MIGRATION_1_2` y exportación de esquemas (`room.schemaLocation`).
* `androidx.datastore:datastore-preferences:1.1.1`: Preferencias de tema, actualizaciones, MOTD y marcas de respaldo.

### 2.4. Red y Renderizado Markdown → Web
* `com.squareup.okhttp3:okhttp:4.12.0`: Cliente HTTP/HTTPS hacia `https://delraf.net/apps/recuerdame/`.
* `org.commonmark:commonmark:0.22.0`, `commonmark-ext-gfm-tables:0.22.0`, `commonmark-ext-gfm-strikethrough:0.22.0`: Conversión de `changelog.md` a HTML5 seguro para su renderizado en `WebView`.

### 2.5. Asincronía y Pruebas Unitarias
* `org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0`
* `junit:junit:4.13.2`
* `org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0`
* `org.json:json:20240303`: Soporte JVM para pruebas unitarias de JSON (`BackupManagerTest`, `DelrafApiClientTest`).
* `com.squareup.okhttp3:mockwebserver:4.12.0`: Simulación local de servidor HTTP (`200`, `403`, `404`, `500`, JSON inválido) en `DelrafApiClientTest`.

---

## 3. Compilación y Comandos Útiles

1. **Ejecutar la suite completa de pruebas unitarias**:
   ```powershell
   .\gradlew.bat testDebugUnitTest
   ```
2. **Compilar el APK Release optimizado (R8 + firma Release)**:
   ```powershell
   .\gradlew.bat assembleRelease
   ```
   El APK resultante se genera en `app/build/outputs/apk/release/app-release.apk` y se distribuye en la raíz del repositorio como `RecuerdaME-v2.0.21.apk`.
   > Si se compila en una máquina nueva sin `keystore.properties` ni `recuerdame-release.jks`, Gradle aplica automáticamente un respaldo con firma `debug` local para no bloquear al equipo.
3. **Instalar directamente en un dispositivo Android conectado por USB (ADB)**:
   ```powershell
   .\gradlew.bat installRelease
   ```
