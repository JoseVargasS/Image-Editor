# Arquitectura

Este archivo quedó como puntero para no duplicar contenido. La fuente de verdad es:

- Capas, flujo de datos, threading y `UiState` → [`docs/architecture.md`](docs/architecture.md)
- Reglas de código y estilo → [`docs/conventions.md`](docs/conventions.md)
- Modelos e inferencia → [`docs/ml-models.md`](docs/ml-models.md)
- Pantalla y componentes → [`docs/ui-guide.md`](docs/ui-guide.md)

Regla de oro que resume todo: **nada de inferencia ni trabajo pesado en el hilo principal** y
**estado solo por `StateFlow`**.
