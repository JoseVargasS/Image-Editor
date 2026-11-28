# Refactoring

## Antes de tocar nada

1. Lee `AGENTS.md` y el doc del área (`architecture`, `ui-guide`, `ml-models`).
2. `./gradlew.bat assembleDebug` para confirmar que partes de un build verde.
3. Identifica si el cambio afecta contratos documentados: shapes de modelo, `UiState`,
   estructura de la pantalla, versiones del build.

## Refactor seguro

- Cambios pequeños y compilando entre pasos; evita "big bang".
- No mezcles refactor con features nuevas en el mismo commit.
- Mantén el comportamiento observable: mismos textos, mismos flujos, mismos resultados.
- Si mueves una función de sitio, actualiza imports y cualquier doc que la nombre.
- Nunca cambies el orden de planos de un modelo "porque parece más natural": está verificado.

## Contratos que no se deben romper

| Contrato | Dónde vive |
|---|---|
| `UiState(image, ocrText, isProcessing, errorMessage)` | `EditorViewModel.kt` |
| Operaciones `suspend` en `ml/` con `Mutex` + `Dispatchers.Default` | `ml/*.kt` |
| Layout NCHW de entrada/salida | `ml/Upscaler.kt`, `ml/MagicEraser.kt` |
| Escala/offset del mapeo de la máscara | `EditorScreen.ImagePreview` |
| `Scaffold` + `innerPadding` para insets | `EditorScreen` |
| Gradle 8.14.5 / AGP 8.11.1 / Kotlin 2.2.20 | `gradle/libs.versions.toml` + wrapper |

## Matriz de actualización de docs

| Si cambias… | Actualiza |
|---|---|
| Versiones, dependencias, tasks, scripts | `docs/build-and-run.md`, tabla de `AGENTS.md` si aplica |
| Assets `.tflite`, shapes, preprocesado | `docs/ml-models.md` |
| UI, componentes, tema, strings | `docs/ui-guide.md` |
| Capas, `UiState`, threading | `docs/architecture.md` |
| Naming/estilo/reglas | `docs/conventions.md` |
| Tests o QA | `docs/testing.md` |
| Estado de features o mediciones | `PROGRESS.md` |

## Verificación

```bash
./gradlew.bat assembleDebug
./r -Device <serial>
adb -s <serial> logcat -d -b crash
```

Si el refactor toca UI o ML, repite el flujo manual de `docs/testing.md`.

## Breaking changes

- Documéntalos en `PROGRESS.md` (sección "Cambios incompatibles").
- Actualiza todos los archivos afectados en el mismo commit.
- No dejes docs describiendo el comportamiento anterior.
