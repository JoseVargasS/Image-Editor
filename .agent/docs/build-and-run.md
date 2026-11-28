# Build, install and debug

## Toolchain (verificado)

| Pieza | Versión | Nota |
|---|---|---|
| Gradle (wrapper) | 8.14.5 | Distribución ya cacheada en `~/.gradle/wrapper/dists` |
| AGP | 8.11.1 | Exige Gradle ≥ 8.13 |
| Kotlin / plugin Compose | 2.2.20 | Plugin `org.jetbrains.kotlin.plugin.compose` |
| Compose BOM | 2024.12.01 | Material3 1.3.x |
| compileSdk / targetSdk | 35 | minSdk 26 |
| JVM target | 17 | JDK de Android Studio (JBR 21) |
| LiteRT | 1.4.1 | `com.google.ai.edge.litert:litert` |
| ML Kit OCR | 16.0.1 | `com.google.mlkit:text-recognition` (modelo incluido, sin descarga) |

Todas las versiones viven en `gradle/libs.versions.toml`. El módulo `app` las consume con
`alias(libs.plugins...)` / `libs.*`; el `build.gradle.kts` raíz solo las declara con `apply false`.

## Comandos

```bash
./gradlew.bat assembleDebug        # Windows
./gradlew assembleDebug            # macOS/Linux (o Git Bash)
./r                                # build + install + launch en el primer device ADB
./r -Device 192.168.18.4:44033     # device explícito (alias: --device, -d)
```

`./r` autodetecta: primero un device con formato `ip:puerto`, si no el primero de `adb devices`.
Falla con mensaje claro si no hay dispositivos.

APK: `app/build/outputs/apk/debug/app-debug.apk`.

## ADB por WiFi

```bash
adb connect <ip>:<puerto>          # el puerto cambia en cada conexión
adb devices -l
adb -s <serial> install -r app/build/outputs/apk/debug/app-debug.apk
adb -s <serial> shell am start -n com.tuapp.imageeditor/.MainActivity
adb -s <serial> logcat -d -b crash | tail -30
```

Si el mismo teléfono aparece dos veces (una por TCP y otra por mDNS, p. ej.
`adb-XXXX._adb-tls-connect._tcp`), **siempre pasa `-s`**. Para limpiar:
`adb disconnect <ip>:<puerto>`.

## Regenerar el wrapper (si hiciera falta)

```bash
~/.gradle/wrapper/dists/gradle-8.14.5-bin/*/gradle-8.14.5/bin/gradle wrapper \
  --gradle-version 8.14.5 --distribution-type bin
```

No bajes la versión del wrapper: AGP 8.11.1 rechaza Gradle < 8.13 con
"Minimum supported Gradle version is 8.13".

## Errores de build frecuentes

| Síntoma | Causa | Solución |
|---|---|---|
| `Minimum supported Gradle version is 8.13` | Wrapper viejo (p. ej. 8.0) | Regenerar wrapper a 8.14.5 |
| `This project uses AndroidX...` | Falta `android.useAndroidX=true` | Revisar `gradle.properties` |
| `Manifest file does not exist` | Falta `app/src/main/AndroidManifest.xml` | Restaurarlo (declara `.MainActivity`) |
| `Unresolved reference: openFileDescriptor` | API inexistente | Usar `assets.openFd(...)` (ver `ModelLoader`) |
| `@Composable invocations can only happen...` | Composable dentro de lambda no composable (`rememberSaveable { isSystemInDarkTheme() }`) | Leer el valor antes del `remember` |
| `Argument type mismatch: Bitmap.Config?` | `bitmap.config` es nullable | `bitmap.config ?: Bitmap.Config.ARGB_8888` |
| `SDK location not found` | Falta `local.properties` | `sdk.dir=...` (no se commitea) |
| Recursos no encontrados (`@color/md_theme_...`) | `themes.xml` referenciando colores inexistentes | Usar `android:Theme.Material.Light.NoActionBar` |

## Verificación mínima tras un cambio

```bash
./gradlew.bat assembleDebug                      # debe terminar BUILD SUCCESSFUL
./r -Device <serial>
adb -s <serial> logcat -d -b crash               # debe estar vacío
adb -s <serial> shell pidof com.tuapp.imageeditor
```

## Medidas actuales (debug)

- APK: ~98 MB (incluye 24 MB de modelos y las libs nativas de LiteRT/ML Kit).
- Build incremental: ~5–15 s. Build limpio: ~2 min.
- Escalado x4 en dispositivo: < 10 s para una imagen de ~1 MP.

## Notas de entorno

- `local.properties` apunta al SDK local (`C:\Users\JoseV\AppData\Local\Android\Sdk`) y **no**
  debe commitearse.
- SDK instalado: platforms 34/35/36, build-tools 34–37. No hace falta instalar nada extra.
- En Git Bash exporta `MSYS_NO_PATHCONV=1` para rutas `/sdcard/...`.
