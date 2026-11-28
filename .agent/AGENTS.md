# Image Editor — Agent Proxy

App Android de edición de imágenes con IA en dispositivo (Compose + LiteRT/TFLite + ML Kit).

Este archivo es el **punto de entrada obligatorio**. Contiene el estado real del repo, los
comandos que funcionan y las reglas generales. Si tu tarea coincide con una fila de la tabla
de rutas, lee **solo** el documento indicado y vuelve aquí para las reglas. Si no coincide,
con lo de este archivo tienes suficiente.

## Estado actual (verificado en dispositivo)

- `assembleDebug` compila y el APK se instala y arranca sin crashes.
- Las 4 funciones (borrado mágico, escalado x4, OCR, mejora de color) están conectadas y
  probadas en un dispositivo real por ADB.
- **No hay tests automatizados todavía** (ni unitarios ni instrumentados).
- El resultado editado **no se guarda** en galería; solo se muestra en pantalla.

## Comandos rápidos

```bash
./r                      # compila + instala + abre en el primer dispositivo ADB
./r -Device 192.168.18.4:44033
./gradlew.bat assembleDebug
```

En macOS/Linux usa `./gradlew`; en Windows/Git Bash el wrapper funciona igual. `./r` elige
`./gradlew` si es ejecutable y si no `./gradlew.bat`.

## Mapa del repo

```
app/src/main/java/com/tuapp/imageeditor/
├── MainActivity.kt          # edge-to-edge, estado del tema, setContent
├── ui/
│   ├── EditorScreen.kt      # pantalla única, preview, máscara, ThemeToggle
│   ├── EditorViewModel.kt   # StateFlow<UiState> y operaciones
│   └── theme/Theme.kt       # AppTheme (Material3, claro/oscuro)
├── data/
│   ├── ImageRepository.kt   # decodificación de URIs + fachada de operaciones
│   └── model/ImageOperation.kt  # sin uso todavía
├── ml/
│   ├── ModelLoader.kt       # mmap del .tflite + Interpreter (una vez)
│   ├── Upscaler.kt          # EDSR x4 por mosaicos
│   ├── MagicEraser.kt       # MiGAN inpainting con máscara
│   ├── ImageEnhancer.kt     # contraste + balance de blancos + enfoque
│   └── TextRecognizer.kt    # ML Kit OCR
└── assets/edsr.tflite, migan_fp16.tflite
```

Otros: `gradle/libs.versions.toml` (todas las versiones), `r` (script build+install+launch),
`.agent/` (esta documentación), `.agent/docs/` (docs por tarea).

## Tabla de rutas (proxy)

| Si tu tarea es…                                  | Lee                                   |
|--------------------------------------------------|---------------------------------------|
| Compilar, instalar, depurar, ADB, errores de build | `docs/build-and-run.md`             |
| Cambiar UI, layout, insets, tema, iconos         | `docs/ui-guide.md`                    |
| Tocar modelos, inferencia, shapes, preprocesado  | `docs/ml-models.md`                   |
| Entender capas, flujo de datos, threading        | `docs/architecture.md`                |
| Añadir una feature nueva                         | `docs/architecture.md` + `docs/ui-guide.md` |
| Refactorizar sin romper                          | `docs/refactoring.md`                 |
| Estilo, naming, imports, manejo de errores       | `docs/conventions.md`                 |
| Escribir o ejecutar tests / QA manual            | `docs/testing.md`                     |
| Ver qué falta y mediciones                       | `PROGRESS.md`                         |

## Reglas duras

- **Nunca** inferencia ni trabajo de CPU en el hilo principal: usa `Dispatchers.Default`/`IO`
  (los `suspend` de `ml/` ya lo hacen).
- Estado de UI **solo** con `StateFlow` (`MutableStateFlow` + `asStateFlow()`). Cero `LiveData`.
- UI **solo** Compose. Cero XML layouts.
- Recicla bitmaps temporales (`recycle()`) que crees tú; **nunca** recicles el bitmap que está
  mostrando la UI (lo posee el `UiState`).
- Modelos se cargan con `ModelLoader.load(...)` y `by lazy`: no crees un `Interpreter` por llamada.
- Si añades una dependencia, declárala en `gradle/libs.versions.toml` y referénciala como `libs.*`.
- Strings visibles nuevos: a `strings.xml` cuando toques esa pantalla; no añadas más literales
  hardcodeados de los que ya existen.
- Si cambias el build, versiones, shapes o arquitectura, **actualiza el doc correspondiente en el
  mismo cambio** (ver `docs/refactoring.md`).
- No commitees `local.properties`, `build/`, `.gradle/` ni APKs.

## Trampas conocidas

- **No cambies el wrapper a Gradle 8.0**: AGP 8.11.1 exige Gradle ≥ 8.13. El wrapper usa 8.14.5
  y esa distribución ya está cacheada en la máquina.
- El `AndroidManifest.xml` y `gradle.properties` (`android.useAndroidX=true`) son obligatorios;
  si desaparecen, el build falla con errores poco claros.
- En Git Bash, rutas como `/sdcard/...` se reescriben a `C:/Program Files/Git/...`: usa
  `export MSYS_NO_PATHCONV=1` antes de comandos `adb shell` con rutas absolutas.
- El teléfono puede aparecer **dos veces** en `adb devices` (TCP + mDNS); por eso `./r` usa `-s`.
