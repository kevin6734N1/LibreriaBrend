# Calidad — estrategia, cifras y evidencias

El proyecto se apoya en tres redes que se complementan: **pruebas unitarias y de persistencia**
(JUnit 5), **pruebas HTTP de extremo a extremo** (bash + `curl` sobre Tomcat) y **medición no
funcional** (JMeter y JaCoCo). La regla es simple: una capacidad sin una prueba que la vigile no
está terminada.

## Cifras vigentes

| Red | Alcance | Resultado |
|---|---|---|
| JUnit 5 | 124 casos: dominio, validadores, utilidades, DAO y login | **117/117** con base de datos y **94/94** sin base de datos en la CI del 30/11/2026 |
| HTTP | 266 comprobaciones en 4 suites: RF02 (62), RF03 (29), regresión general (114) y paginación del panel (61) | todas en verde sobre Tomcat |
| JMeter | 10 escenarios: carga, estrés, picos y resistencia de 15 minutos | **327.764 muestras, 0,00 % de error en 19/19 servicios** (29/11/2026) |
| JaCoCo 0.8.12 | 41 clases de producción, suite + tráfico HTTP | **57,55 % de líneas · 41,66 % de ramas · 72,60 % de métodos** |

Las cifras salen de artefactos reproducibles (salidas JUnit, reportes JaCoCo y resúmenes de
JMeter), no de estimaciones.

## Qué vigila cada sprint

| Sprint | Pruebas principales |
|---|---|
| [1 — Identidad](../sprints/01-identidad/README.md) | `rf02-login-tests.sh`, `rf03-bloqueo-tests.sh`, tests DAO de login, `ControlIntentosLogin*`, `PasswordUtilTest`, `ValidadorEmailTest` |
| [2 — Catálogo](../sprints/02-catalogo/README.md) | `ValidadorProductoTest` + CRUD de producto en la suite general |
| [3 — Compra](../sprints/03-compra/README.md) | `PedidoDAODineroTest`, `CodigoPromoDAOValidarTest`, `PedidoTest`, `CodigoPromoTest`, `ClienteDAOPedidosTest` |
| [4 — Administración](../sprints/04-administracion/README.md) | `ReporteDAOTest`, `qa-s4-03-pagination-tests.sh`, campaña JMeter y JaCoCo |

## Cómo se ejecuta

```bash
# 1) JUnit sin base de datos (rápido, sin contenedor)
JUNIT_EXCLUDE='libreria\.dao\..*' bash test/run-junit-tests.sh

# 2) JUnit completo sobre la base de pruebas
DB_HOST=127.0.0.1 DB_PORT=3306 DB_NAME=libreria_brenda_test \
DB_USER=root DB_PASSWORD=tu_clave bash test/run-junit-tests.sh

# 3) Suites HTTP (requiere Tomcat con /LibreriaBrend y la base de pruebas cargada)
BASE=http://localhost:8080/LibreriaBrend DB_NAME=libreria_brenda_test \
  bash test/integration/http-tests.sh
```

La CI ejecuta solo los dos primeros jobs. Las suites HTTP y JMeter se ejecutan a mano.

## Documentos

| Documento | Contenido |
|---|---|
| [rendimiento-y-cobertura.md](rendimiento-y-cobertura.md) | Campaña JMeter completa (por escenario y re-medición), cobertura por paquete, hallazgos QA-S4-01/02/03 y límites de la medición. |
| [seguridad-repositorio.md](seguridad-repositorio.md) | Saneamiento de datos, datos sintéticos, reescritura del historial y riesgo residual del repositorio público. |
| [evidencias/](evidencias/) | Salidas crudas de la última campaña, reporte de cobertura y los planes `.jmx` versionados. |

## Límites (leer antes de citar cifras)

- **La cobertura es la del código que ejercitan las pruebas**, no una certificación del producto:
  servlets y DAO son las capas con menor cobertura de ramas (31,20 % y 36,70 %).
- **Las suites HTTP no corren en la CI.** Una regresión de servlet puede pasar el pipeline; se
  detecta al ejecutar las suites a mano.
- **La carga se generó en el mismo equipo que servía la aplicación.** El agotamiento de puertos
  efímeros del cliente pone un techo pesimista a los percentiles; no son cifras de producción.
- **No se prueban** pagos reales, envío logístico, correo ni los workflows internos de n8n: están
  fuera del alcance del sistema.
- El repositorio se publicó con datos sintéticos; el historial anterior al saneamiento puede
  conservar objetos antiguos (ver [seguridad-repositorio.md](seguridad-repositorio.md)).
