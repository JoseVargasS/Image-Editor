# Development Progress

Última actualización: 2026-11-28.

## Estado

La app compila (`assembleDebug`), se instala y funciona en dispositivo real. Las cuatro
operaciones están conectadas y probadas por ADB.

## Completado

- ✅ Build reparado: wrapper 8.14.5 alineado con AGP 8.11.1, plugins `apply false` en el root,
  version catalog usado por `app`, `gradle.properties` con `android.useAndroidX`.
- ✅ `AndroidManifest.xml` y `AppTheme` creados; `themes.xml` sin colores inexistentes.
- ✅ Script `./r` (build + install + launch, `-Device` opcional con autodetección).
- ✅ Carga de imagen desde galería con `ImageDecoder` (EXIF, software allocator, máx. 2048 px).
- ✅ Vista previa de la imagen y overlay de progreso.
- ✅ Borrado mágico con máscara pintada por el dedo (MiGAN, NCHW, composición con alfa).
- ✅ Escalado x4 por mosaicos (EDSR, NCHW) con tope de entrada 768 px.
- ✅ OCR con diálogo de resultado.
- ✅ Mejora de color reescrita con arrays (sin RenderScript ni `getPixel` por píxel).
- ✅ Icono adaptativo nuevo (degradado + marco de foto/montañas/sol) y toggle sol/luna.
- ✅ Fix de insets: nada queda bajo la barra de notificaciones.
- ✅ Documentación reestructurada (proxy `AGENTS.md` + docs por tarea).

## Pendiente

- ❏ Guardar el resultado en galería (MediaStore) y/o compartir.
- ❏ Deshacer / goma en la máscara; hoy hay que cancelar y repintar.
- ❏ Solape entre mosaicos del upscaler para eliminar costuras.
- ❏ Mover los textos de los botones a `strings.xml`.
- ❏ Tests: unitarios de lógica pura e instrumentados de ML (ver `docs/testing.md`).
- ❏ Eliminar `data/model/ImageOperation.kt` (sin uso) o darle uso.
- ❏ Revisar el límite de 768 px del upscaler según memoria del dispositivo.

## Medidas (debug, dispositivo real)

| Métrica | Valor |
|---|---|
| APK debug | ~98 MB (24 MB son modelos) |
| Build limpio / incremental | ~2 min / ~5–15 s |
| Escalado x4 (~1 MP) | < 10 s |
| OCR | ~2–4 s |
| Mejora de color | ~2–5 s |

## Dispositivo de prueba

- Xiaomi `25069PTEBG` (Android con ADB por WiFi), pantalla 1280×2772.
- `adb devices` puede mostrarlo duplicado (TCP + mDNS): usar `-s`.

## Cambios incompatibles

- Ninguno todavía (primer commit del repo).
