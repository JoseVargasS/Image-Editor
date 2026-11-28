# Restricciones

Lista normativa. El detalle y los ejemplos están en [`docs/conventions.md`](docs/conventions.md).

- UI solo Compose; cero XML layouts.
- Estado solo `StateFlow`; cero `LiveData`.
- Cero inferencia en el hilo principal (`Dispatchers.Default` + `Mutex`).
- Bitmaps temporales reciclados; nunca el que muestra la UI.
- Dependencias siempre en `gradle/libs.versions.toml`.
- Nunca commitear `local.properties`, `build/`, `.gradle/` ni APKs.
- Todo cambio de contrato (shapes, `UiState`, build) actualiza su doc en el mismo commit.
