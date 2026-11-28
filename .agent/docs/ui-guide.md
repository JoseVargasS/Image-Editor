# UI guide

Todo es Jetpack Compose Material3. No hay XML layouts ni navegación (una sola Activity).

## Estructura de `EditorScreen`

```
Scaffold(snackbarHost)
└── Column(padding innerPadding + 16.dp horizontal)
    ├── Row: [título + subtítulo] ............ ThemeToggle
    ├── Box(weight 1f, clip 18.dp, surfaceVariant)
    │   ├── ImagePreview (imagen + overlay de máscara + gestos)
    │   └── overlay "Procesando…" (si isProcessing)
    └── controles
        ├── modo normal: "Elegir/Selecciona imagen" + 2 filas de 2 botones
        └── modo pintado: ayuda + "Aplicar borrado" / "Cancelar"
```

Diálogo `AlertDialog` para el texto OCR.

## Insets / edge-to-edge (no romper esto)

- `MainActivity` llama `enableEdgeToEdge()` y ajusta `isAppearanceLightStatusBars/NavigationBars`
  según el tema. Sin esto los iconos de la barra no se leen en tema claro/oscuro.
- Todo el contenido va dentro de `Scaffold { innerPadding -> ... }` y aplica `padding(innerPadding)`.
  Sin ese padding el título se mete bajo la barra de notificaciones (bug ya corregido).
- No uses `Modifier.systemBarsPadding()` extra dentro del Scaffold: duplicaría el inset.

## Componentes

| Composable | Responsabilidad |
|---|---|
| `EditorScreen` | Orquesta estado, picker, modo máscara, diálogo OCR |
| `ImagePreview` | Imagen `ContentScale.Fit`, mapea toques a coordenadas de imagen, dibuja trazos |
| `ThemeToggle` | Píldora 64×34 dp con sol/luna y thumb animado |
| `buildMask` | Rasteriza trazos a bitmap blanco sobre negro del tamaño de la imagen |
| `MaskStroke` | Lista observable de `Offset` en coordenadas de imagen |

### Máscara: matemática del mapeo

`ImagePreview` calcula `scale = min(containerW/imgW, containerH/imgH)` y el offset del
letterbox. Al capturar un gesto convierte:
`img = ((pos - offset) / scale).coerceIn(0, tamaño-1)`. Si cambias `ContentScale` o el
contenedor, actualiza esta conversión o la máscara quedará desplazada.

El radio del pincel es **3 % del ancho de la imagen** (`BRUSH_RADIUS_RATIO`), igual en pantalla
(`* scale`) y al generar la máscara. Si lo cambias, cambia ambos usos a la vez.

## Añadir una acción de edición

1. `ml/`: implementa la operación `suspend` (ver `docs/ml-models.md`).
2. `ImageRepository`: añade el método delegando en la clase ML.
3. `EditorViewModel`: añade `fun nombre() = process { repository.nombre(it) }`.
4. `EditorScreen`: añade un `OutlinedButton` en la fila correspondiente con
   `enabled = image != null && !busy`.
5. Prueba en dispositivo y actualiza `PROGRESS.md` + docs afectados.

## Tema

- Estado en `MainActivity` (`rememberSaveable`), pasado a `AppTheme(darkTheme = ...)`.
- `ThemeToggle` es solo presentación: recibe `darkTheme` y `onToggle`.
- Colores: `MaterialTheme.colorScheme.*`. Evita colores literales salvo overlays
  (máscara `0x66FF3B30`, scrim negro 0.4).

## Recursos

- Iconos vectoriales propios: `drawable/ic_sun.xml`, `ic_moon.xml` (tintados con `Icon`).
- Icono adaptativo: `drawable/ic_launcher_foreground.xml` (marco de foto + montañas + sol) y
  `drawable/ic_launcher_background.xml` (degradado índigo→violeta), referenciados desde
  `mipmap-anydpi-v26/ic_launcher(.round).xml`.
- Strings: `res/values/strings.xml` (título, content-descriptions del toggle). Los textos de los
  botones siguen hardcodeados en español; si tocas esa pantalla, muévelos a `strings.xml`.

## Reglas visuales

- Layout pensado para 1280×2772 (vertical). Usa `weight(1f)` para la imagen y no fijes alturas.
- Botones en rejilla 2×2 con `Arrangement.spacedBy(8.dp)` y `Modifier.weight(1f)`.
- No añadas `verticalScroll` a la columna raíz: la imagen ya ocupa el espacio flexible.
- El estado "Procesando…" debe cubrir la imagen con scrim para bloquear toques dobles
  (los botones además se deshabilitan con `busy`).
