# Skills

Patrones reutilizables para tareas repetitivas del repo.

## Convención

- Un skill = un archivo markdown autocontenido e idempotente.
- Formato: `# Skill: <nombre>`, seguido de cuándo usarlo, pasos exactos y verificación.
- Si un skill depende de un comando del repo, enlaza al doc que lo define (`docs/build-and-run.md`)
  en lugar de copiarlo, para que no se desincronice.

## Disponibles

- Ninguno todavía.

## Candidatos (cuando se repitan)

- **`verify-on-device`**: build + install + flujo manual por ADB (hoy descrito en
  `docs/testing.md`).
- **`new-ml-operation`**: pasos de `docs/ml-models.md` + `docs/ui-guide.md`.
