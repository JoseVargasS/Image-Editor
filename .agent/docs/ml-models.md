# ML models

## Inventario (shapes verificados leyendo el flatbuffer)

| Asset | Uso | Entrada | Salida | dtype |
|---|---|---|---|---|
| `edsr.tflite` | Superresolución x4 | `[1, 3, 128, 128]` **NCHW** | `[1, 3, 512, 512]` **NCHW** | float32 |
| `migan_fp16.tflite` | Inpainting (borrado) | `[1, 4, 512, 512]` **NCHW** | `[1, 3, 512, 512]` **NCHW** | float32 |

Ambos son NCHW (canal primero), **no** NHWC. Ese error hacía que los resultados salieran con
colores corruptos. No cambies el orden sin verificar el modelo.

## Upscaler (`edsr.tflite`)

- Entrada: 3 planos de 128×128 en orden R, G, B, normalizados a `[0,1]`.
- Salida: 3 planos de 512×512 (x4), `[0,1]` aproximadamente.
- Procesado **por mosaicos** de 128×128 sin solape; los bordes parciales se rellenan con clamp
  al píxel del borde. El resultado se escribe con `Bitmap.setPixels` en `(tileX*4, tileY*4)`.
- La imagen de entrada se limita a **768 px** de lado mayor (constante
  `maxInputDimension`) para acotar memoria/tiempo; salida máxima 3072 px.
- Buffers: entrada `4 * 3 * 128 * 128` bytes, salida `4 * 3 * 512 * 512` bytes.

Consecuencias a tener en cuenta:

- Sin solape puede haber costuras finas entre mosaicos. Si se mejora, usar solape 8–16 px y
  recortar el borde al pegar (y actualizar esta doc).
- Si subes `maxInputDimension`, el tiempo y la memoria crecen cuadráticamente
  (`(lado*4)^2 * 4` bytes para el bitmap de salida).

## MagicEraser (`migan_fp16.tflite`)

- Entrada 4 canales NCHW:
  - canal 0: máscara binaria (`1` = borrar, `0` = conservar).
  - canales 1–3: RGB con las zonas enmascaradas sustituidas por gris `0.5`.
- Salida: RGB 512×512 del área reconstruida.
- La imagen y la máscara se escalan a 512×512 para inferir; la composición final se hace a la
  resolución original: `resultado = original*(1-α) + generado*α`, con `α` = luminancia de la
  máscara escalada (bordes suaves).
- La máscara la genera la UI (`buildMask` en `EditorScreen`): fondo negro, trazos blancos de
  radio 3 % del ancho de imagen.

## ImageEnhancer (sin modelo)

Pipeline en `IntArray` (rápido, sin RenderScript):
1. Histograma de luminancia con recorte del 1 % → LUT de contraste.
2. Balance de blancos gray-world con escala limitada a `[0.5, 2.0]`.
3. Enfoque tipo unsharp con vecinos arriba/abajo/izquierda/derecha (factor 0.6).

## TextRecognizer (ML Kit)

`TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)` + `InputImage.fromBitmap`.
El modelo viene empaquetado en `com.google.mlkit:text-recognition:16.0.1` (no descarga nada).
Requiere `kotlinx-coroutines-play-services` para `Task.await()`.

## Cómo inspeccionar un modelo

Sin Android Studio ni flatc, con Python:

```bash
pip install tflite
python - <<'EOF'
from tflite.Model import Model
for path in ["app/src/main/assets/edsr.tflite", "app/src/main/assets/migan_fp16.tflite"]:
    m = Model.GetRootAsModel(open(path, 'rb').read(), 0)
    sg = m.Subgraphs(0)
    print(path)
    for i in range(sg.InputsLength()):
        t = sg.Tensors(sg.Inputs(i))
        print("  in ", t.Name().decode(), [t.Shape(j) for j in range(t.ShapeLength())])
    for i in range(sg.OutputsLength()):
        t = sg.Tensors(sg.Outputs(i))
        print("  out", t.Name().decode(), [t.Shape(j) for j in range(t.ShapeLength())])
EOF
```

También sirve `interpreter.getInputTensor(0).shape()` en runtime, o el plugin TFLite Model
Analyzer de Android Studio.

## Cargar modelos

Usa siempre `ml/ModelLoader.kt`:

```kotlin
private val interpreter: Interpreter by lazy { ModelLoader.load(context, "edsr.tflite") }
```

Mapea el asset con `assets.openFd(...)` (nunca `openFileDescriptor`, que no existe) y crea el
`Interpreter` una sola vez con `setNumThreads(4)`. Envolver cada uso en un `Mutex`.

## Añadir un modelo nuevo

1. Copia el `.tflite` a `app/src/main/assets/`.
2. Verifica shapes con el script de arriba (¡y anótalos aquí!).
3. Crea la clase en `ml/` con `suspend`, `Mutex` y `withContext(Dispatchers.Default)`.
4. Añade el método al `ImageRepository` y la operación al `EditorViewModel`.
5. Añade el botón en `EditorScreen` (ver `docs/ui-guide.md`).
6. Confirma que `androidResources { noCompress += "tflite" }` sigue en `app/build.gradle.kts`.
7. Actualiza este doc y `PROGRESS.md`.

## Síntomas típicos

| Síntoma | Causa probable |
|---|---|
| Colores/planos mezclados | Layout NHWC vs NCHW |
| `IllegalArgumentException: DataType error` / buffer size | Bytes del buffer no coinciden con el tensor |
| Resultado negro o gris uniforme | Entrada no normalizada o canal de máscara invertido |
| ANR | Inferencia en Main (debe ir por `Dispatchers.Default`) |
| OOM en fotos grandes | Subir `maxInputDimension` o quitar el límite de 2048 al decodificar |
