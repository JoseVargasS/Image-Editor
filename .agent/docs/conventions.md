# Conventions

## Naming

- Variables y funciones: `camelCase`; clases: `PascalCase`; constantes: `UPPER_SNAKE_CASE`.
- Archivos: `PascalCase.kt` (una clase pública por archivo).
- Paquetes: `com.tuapp.imageeditor.{ui,data,ml}`.
- IDs de recursos: `snake_case` (`ic_moon`, `switch_to_dark_theme`).

## Imports

- Explícitos, sin wildcards.
- Alias cuando hay colisión: `android.graphics.Canvas as AndroidCanvas`,
  `androidx.compose.ui.graphics.Color as ComposeColor`.
- Orden: Android/AndroidX, Kotlin/Java, proyecto.

## Compose

- Estado con `collectAsStateWithLifecycle()`; efectos con `LaunchedEffect`.
- Estado de pantalla recordado con `remember`/`mutableStateOf`; listas observables con
  `mutableStateListOf`.
- No pases el `ViewModel` a componentes hijos: pásales valores y callbacks.
- Los composables privados van al final del archivo, después del público.

## Estado y errores

- `UiState` inmutable, expuesto como `StateFlow`; mutaciones con `_uiState.update { it.copy(...) }`.
- Operaciones envueltas en `runCatching { }.onSuccess { }.onFailure { }`.
- Errores visibles solo vía `errorMessage` + Snackbar; nunca `Toast` ni `printStackTrace`.
- No dejes excepciones silenciadas sin mensaje (`?: "Algo falló"`).

## Threading

- Nada de IA/cálculo en Main. Dentro de `ml/`: `withContext(Dispatchers.Default)` + `Mutex`
  alrededor del `Interpreter`.
- El `Interpreter` se crea `by lazy`, una vez.

## Bitmaps

- Recicla los bitmaps temporales que crees (escalados, intermedios) con `recycle()`.
- **No** recicles el bitmap que está en `UiState`: la UI puede estar dibujándolo.
- Para leer/escribir píxeles usa `getPixels/setPixels` con `IntArray`; evita `getPixel/setPixel`
  en bucles grandes.
- Decodifica con `ImageDecoder` + `ALLOCATOR_SOFTWARE` (los bitmaps HARDWARE no permiten
  `getPixels`), limitando el lado mayor a 2048.

## Constantes

- Tamaños y límites de modelo: constantes privadas en su clase ML (`tileSize`, `size`,
  `maxInputDimension`).
- Constantes de UI compartidas al final del archivo (`BRUSH_RADIUS_RATIO` en `EditorScreen`).
- Strings de assets de modelo: literales en `ModelLoader.load(...)` desde la clase que lo usa.

## Dependencias

- Toda versión nueva va a `gradle/libs.versions.toml`; el módulo usa `libs.*`.
- Actualiza el módulo, no el `build.gradle.kts` raíz (solo declara plugins `apply false`).

## Documentación

Cambia el doc correspondiente en el mismo cambio:

| Cambio | Doc a actualizar |
|---|---|
| Versiones, tasks, scripts de build | `docs/build-and-run.md` + `AGENTS.md` (comandos) |
| Modelo, shapes, preprocesado | `docs/ml-models.md` |
| Pantalla, componentes, tema | `docs/ui-guide.md` |
| Capas, estado, threading | `docs/architecture.md` |
| Estilo, reglas | `docs/conventions.md` |
| Tests/QA | `docs/testing.md` |
| Estado de features y mediciones | `PROGRESS.md` |

Antes de decir "terminado": `./gradlew.bat assembleDebug` en verde y, si es UI, probarlo en el
dispositivo (ver `docs/testing.md`).
