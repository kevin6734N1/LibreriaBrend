# Documentación — LibreriaBrend

Índice general de la documentación del repositorio. El punto de partida del proyecto
(puesta en marcha, stack, demo local, CI) es el [README principal](../README.md).

## Mapa de carpetas

| Carpeta | Contenido |
|---|---|
| [producto/](producto/) | El QUÉ y el CÓMO actuales: contratos de negocio del [Sprint 0](producto/sprint0/) (requisitos, casos de uso, HU, trazabilidad, decisiones D1-D6) y [el sistema final](producto/sistema-final.md) (arquitectura, reglas de la casa, dónde vive cada cosa). |
| [QA/](QA/) | Aseguramiento de calidad: sprints de pruebas (RF02, RF03, Sprint 4), caso combinado de caja negra + caja blanca, seguridad y saneamiento del repositorio, informe de validación, evidencias históricas y planes JMeter. Su índice propio está en [QA/README.md](QA/README.md). |
| [auditoria/](auditoria/) | Auditoría de Fase 2 del desarrollo histórico: informe, cierre con limitaciones y evidencias. |
| [historial/](historial/) | Documentación de los sprints históricos (archivo, no base): registro de cambios, diagramas de casos de uso de los Sprint 1-2, reporte del panel admin, fichas de ciclos. |
| [academico/](academico/) | Entregables académicos del curso: laboratorio TDD y plantilla de pruebas unitarias. |

## Documentos destacados

- [decisiones-negocio.md](producto/sprint0/decisiones-negocio.md) — la verdad del negocio: estados, cancelación, envío, cupones, comprobante, stock (D1-D6).
- [sistema-final.md](producto/sistema-final.md) — cómo está armado el sistema tras el refactor y dónde tocar cada cosa.
- [trazabilidad.md](producto/sprint0/trazabilidad.md) — HU ↔ RF ↔ caso de uso ↔ test.
- [REGISTRO_CAMBIOS.md](historial/REGISTRO_CAMBIOS.md) — historia de cambios del proyecto, entrada por entrada.
- [SEGURIDAD_REPOSITORIO.md](QA/SEGURIDAD_REPOSITORIO.md) — saneamiento de datos del backup y riesgo residual.

## Datos de base de datos

Los scripts SQL viven en [`database/`](../database/): la demo con datos sintéticos
(`demo/libreria_brenda_demo.sql`), el esquema y fixtures de pruebas (`schema_test.sql`,
`fixtures_test.sql`) y el respaldo saneado del proyecto
(`backup/libreria_brenda_backup.sql`, importable directo en MySQL 8.4).
