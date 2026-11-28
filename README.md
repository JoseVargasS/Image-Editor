# Image Editor

App Android de edición de imágenes con IA en dispositivo: Compose + LiteRT (TFLite) + ML Kit.

## Funciones

| Función | Estado | Implementación |
|---|---|---|
| Borrar objeto mágico | ✅ | MiGAN (inpainting) con máscara pintada a mano |
| Escalar x4 | ✅ | EDSR por mosaicos 128×128 |
| Reconocer texto | ✅ | ML Kit OCR (modelo incluido) |
| Mejorar color | ✅ | Contraste + balance de blancos + enfoque |
| Guardar/compartir resultado | ❌ | Pendiente (MediaStore) |

## Requisitos

- Android SDK 35 y JDK 17+ (Android Studio JBR sirve).
- Gradle lo aporta el wrapper (8.14.5); no hace falta instalar Gradle.
- Móvil con Android 8.0+ (minSdk 26).

## Compilar, instalar y abrir

```bash
./gradlew.bat assembleDebug     # Windows
./gradlew assembleDebug         # macOS/Linux

./r                             # build + install + launch en el primer device ADB
./r -Device 192.168.18.4:44033  # device explícito (ADB por WiFi)
```

APK: `app/build/outputs/apk/debug/app-debug.apk` (~98 MB en debug por los modelos y las libs
nativas).

## Estructura

```
app/src/main/java/com/tuapp/imageeditor/
├── MainActivity.kt      # edge-to-edge, tema claro/oscuro
├── ui/                  # EditorScreen, EditorViewModel, tema
├── data/                # ImageRepository (carga de URIs)
└── ml/                  # Upscaler, MagicEraser, ImageEnhancer, TextRecognizer
```

## Documentación para agentes

Empieza en [`AGENTS.md`](AGENTS.md) (proxy) → [`.agent/AGENTS.md`](.agent/AGENTS.md) con
tablas de rutas a build, arquitectura, modelos, UI, convenciones y testing.
