# Architecture

## Capas

```
Compose UI (EditorScreen)
      │  eventos
      ▼
EditorViewModel  ── StateFlow<UiState>
      │
      ▼
ImageRepository  (decodifica URIs, fachada)
      │
      ▼
ml/  Upscaler · MagicEraser · ImageEnhancer · TextRecognizer
      │
      ▼
ModelLoader → Interpreter (mmap del .tflite, una vez por clase)
```

- **UI**: solo render y gestos. `EditorScreen` posee el estado efímero de la máscara (trazos) y
  el modo pintado; no conoce modelos.
- **ViewModel**: `AndroidViewModel` porque necesita `Application` para el repositorio. Expone
  `StateFlow<UiState>` inmutable y lanza cada operación en `viewModelScope`.
- **Repository**: decodifica la imagen de la galería con límite de tamaño y delega las 4
  operaciones. No guarda estado.
- **ML**: clases con estado mínimo (intérprete cacheado + `Mutex`) y funciones `suspend` que
  cambian a `Dispatchers.Default`.

## Flujo: elegir imagen

1. `EditorScreen` lanza `ActivityResultContracts.GetContent("image/*")`.
2. `viewModel.loadImage(uri)` → `repository.loadBitmap(uri)`.
3. `ImageDecoder` (API 28+) con `ALLOCATOR_SOFTWARE` (necesario para `getPixels`) y
   `setTargetSize` si el lado mayor supera **2048 px**; aplica rotación EXIF.
   En API 26–27 usa `BitmapFactory` con `inSampleSize`.
4. El bitmap va a `UiState.image` y se muestra con `Image(bitmap.asImageBitmap(), ContentScale.Fit)`.

No se recicla el bitmap anterior: puede seguir referenciado por la composición.

## Flujo: operación (escalar, mejorar, borrar)

1. La UI llama a `viewModel.upscaleImage()` / `enhance()` / `eraseObject(mask)`.
2. `process {}` marca `isProcessing = true` (overlay "Procesando…"), ejecuta la operación con el
   bitmap **actual** del estado y escribe el resultado en `image`.
3. Errores → `UiState.errorMessage`; la UI lo muestra con `SnackbarHost` y lo limpia con
   `clearError()`.

Las operaciones son encadenables: cada una parte del bitmap que está en pantalla.

## Flujo: borrado con máscara

1. "Borrar objeto" activa `painting = true`.
2. `ImagePreview` captura el drag con `detectDragGestures` y guarda puntos en **coordenadas de la
   imagen** (no de pantalla), convirtiendo con la escala de `ContentScale.Fit` y el offset del
   letterbox.
3. "Aplicar borrado" rasteriza los trazos en un bitmap blanco-sobre-negro del tamaño de la imagen
   (`buildMask`, radio = 3 % del ancho) y llama `viewModel.eraseObject(mask)`.
4. `MagicEraser` infiere a 512×512 y compone el resultado **solo** donde la máscara es blanca,
   con alfa proporcional a la luminancia (bordes suaves).

## Threading

- `viewModelScope` = Main; todas las operaciones `suspend` de `ml/` hacen
  `withContext(Dispatchers.Default)`.
- Cada clase ML tiene un `Mutex` para serializar el uso del intérprete (no es thread-safe).
- `Interpreter` se crea con `by lazy` en `Dispatchers.Default`, nunca en el hilo principal.

## Estado

`EditorViewModel.UiState`:

```kotlin
data class UiState(
    val image: Bitmap? = null,
    val ocrText: String? = null,
    val isProcessing: Boolean = false,
    val errorMessage: String? = null
)
```

El modo de pintado y los trazos viven en la UI (`remember`) porque son estado de interacción
efímero; se limpian cuando cambia `uiState.image`.

## Tema

`MainActivity` mantiene `darkTheme` con `rememberSaveable`, llama `enableEdgeToEdge()` y ajusta
`isAppearanceLightStatusBars/NavigationBars`. `AppTheme` aplica `MaterialTheme` con
`lightColorScheme()` / `darkColorScheme()`.

## Pendiente de diseño

- Persistencia del resultado (MediaStore) y compartir.
- Estado de máscara en el ViewModel si se quiere deshacer/rehacer.
- Tests: ver `docs/testing.md`.
