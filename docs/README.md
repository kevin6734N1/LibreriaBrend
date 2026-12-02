# Documentación — Librería Brenda

Esta carpeta documenta **el sistema que existe hoy**, no cómo se llegó a él. La historia de
trabajo vive en Git; aquí solo está lo que un lector necesita para entender, ejecutar y
extender el proyecto. Puesta en marcha, stack y demo: [README principal](../README.md).

## Cómo leerla

| Quiero… | Empiezo por |
|---|---|
| Entender la arquitectura | [arquitectura.md](arquitectura.md) (arc42 §1–§12) y su versión visual [arquitectura.html](diagramas/arquitectura.html) |
| Ver los diagramas | [diagramas/](diagramas/): arquitectura, casos de uso, decisiones, modelo de datos, trazabilidad y calidad |
| Saber qué hace el sistema | [producto/requisitos.md](producto/requisitos.md) y [producto/casos-uso.md](producto/casos-uso.md) |
| Entender las reglas del negocio | [producto/decisiones.md](producto/decisiones.md) (D1–D6) |
| Ver el modelo de datos | [producto/modelo-datos.md](producto/modelo-datos.md) |
| Revisar la calidad y las pruebas | [calidad/README.md](calidad/README.md) |
| Seguir la construcción por etapas | `sprints/` (abajo) |

## Estructura

```
docs/
├── arquitectura.md          Documento arc42: contexto, bloques, ejecución, despliegue,
│                            conceptos, decisiones, calidad, riesgos y glosario.
├── diagramas/               Versiones visuales autocontenidas (se abren en el navegador).
│   ├── arquitectura.html    Capas MVC, checkout (D6), cancelación (D2) y despliegue.
│   ├── casos-uso.html       Actores y casos de uso del sistema.
│   ├── decisiones.html      Máquina de estados D1 y reglas D2–D6.
│   ├── modelo-datos.html    Entidades, relaciones e integridad.
│   ├── trazabilidad.html    Matriz HU ↔ RF ↔ CU ↔ prueba.
│   └── calidad.html         Pruebas, cobertura y campaña no funcional.
├── producto/
│   ├── requisitos.md        RF-01…RF-17 y RNF-01…RNF-10 con criterios verificables.
│   ├── casos-uso.md         Casos de uso por actor + diagramas Mermaid.
│   ├── decisiones.md        Reglas de negocio D1–D6 y constantes compartidas.
│   ├── modelo-datos.md      Entidades, relaciones, integridad y vistas SQL.
│   └── glosario.md          Vocabulario común.
├── sprints/
│   ├── 00-refactor/         El trabajo de refactorización que dejó el sistema como está.
│   ├── 01-identidad/        Registro, login, sesión, bloqueo por fuerza bruta.
│   ├── 02-catalogo/         Catálogo público, búsqueda y gestión de productos.
│   ├── 03-compra/           Carrito, cupones, checkout, historial, cancelación, accesibilidad.
│   └── 04-administracion/   Panel, pedidos, comprobantes, reportes, chat y calidad no funcional.
└── calidad/
    ├── README.md            Estrategia de pruebas, cifras vigentes y evidencias.
    ├── rendimiento-y-cobertura.md   JMeter y JaCoCo con sus límites.
    ├── seguridad-repositorio.md     Saneamiento de datos y riesgo residual.
    └── evidencias/          Salidas crudas de la última campaña y planes JMeter.
```

## El sistema en cinco etapas

| Etapa | Qué deja en el producto | Dónde se documenta |
|---|---|---|
| **Sprint 0 — Refactorización 2026** | Arquitectura en capas saneada, RBAC central, pool JNDI, transacciones de dinero, vistas de panel protegidas, documentación y red de pruebas. | [sprints/00-refactor](sprints/00-refactor/README.md) |
| **Sprint 1 — Identidad** | Registro, login de cliente/admin con BCrypt, sesión rotada y bloqueo tras 5 fallos. | [sprints/01-identidad](sprints/01-identidad/README.md) |
| **Sprint 2 — Catálogo** | Catálogo público, búsqueda/filtro y CRUD de productos con imagen validada. | [sprints/02-catalogo](sprints/02-catalogo/README.md) |
| **Sprint 3 — Compra** | Carrito, cupones, checkout transaccional, historial, cancelación con reposición y accesibilidad. | [sprints/03-compra](sprints/03-compra/README.md) |
| **Sprint 4 — Administración** | Dashboard, despacho con máquina de estados, comprobantes, reportes, chat n8n y campaña no funcional. | [sprints/04-administracion](sprints/04-administracion/README.md) |

Los sprints describen **capacidades del sistema final**, no un diario de cambios: lo que
muestra cada uno es cómo se verifica hoy que esa capacidad funciona.

## Datos y configuración

Los scripts SQL viven en [`database/`](../database/): demo con datos sintéticos
(`demo/libreria_brenda_demo.sql`), esquema y fixtures de pruebas (`schema_test.sql`,
`fixtures_test.sql`) y respaldo saneado (`backup/libreria_brenda_backup.sql`).
