# Sprint 0 — Base documental de Librería Brenda

> Contrato del refactor: QUÉ hace el sistema. La narrativa del CÓMO (arquitectura final,
> sprints reales de desarrollo) se documenta en la Fase 5 del plan.
> Plan y auditoría del ciclo: `output/refactor-2026/` (no versionado).

Lectura en orden:

1. [decisiones-negocio.md](decisiones-negocio.md) — **la verdad intendada**: máquina de estados, cancelación, envío, cupones, comprobante, stock, constantes.
2. [RF-RNF.md](RF-RNF.md) — matriz de requerimientos funcionales y no funcionales (RF-01..17, RNF-01..10).
3. [casos-uso.md](casos-uso.md) — casos de uso por actor (Visitante, Cliente, Administrador, Sistema externo n8n).
4. [modelo-entidades.md](modelo-entidades.md) — entidades, integridad y relaciones (fuente: `schema_test.sql` + `models/`).
5. [historias-usuario.md](historias-usuario.md) — HU-01..19 en la narrativa Sprint 1-4.
6. [trazabilidad.md](trazabilidad.md) — HU ↔ RF ↔ CU ↔ tests (existentes y planificados por fase).
7. [glosario.md](glosario.md) — vocabulario común del negocio.

## Regla de oro

Si el código y estos documentos discrepan, **gana el documento**; la discrepancia es un bug
con entrada en la matriz de trazabilidad.
