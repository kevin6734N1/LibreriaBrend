# Contraste: Estructura del Informe Final de QA vs. Repositorio

Este documento contrasta la **estructura obligatoria del Informe Final de QA** (8 secciones,
según la plantilla oficial del curso) contra lo que efectivamente existe en este repositorio.
Para cada sección se indica: qué exige la plantilla, dónde está cubierta en el repositorio,
qué evidencia la sustenta y qué brechas quedan para el informe final.

| Estado | Significado |
|---|---|
| ✅ Cubierto | Existe documentación y/o evidencia verificable en el repositorio |
| 🟡 Parcial | Existe material relacionado pero falta consolidarlo en el formato pedido |
| ❌ Pendiente | No existe todavía material que cubra la sección |

---

## 1. Carátula y Resumen Ejecutivo — 🟡 Parcial

**Exige:** datos generales (institución, curso, título, integrantes con rol Scrum, docente,
fecha) y un párrafo de resumen ejecutivo.

**En el repositorio:**
- Institución, curso y roles del equipo están en [README.md](../../README.md), sección
  *Equipo y Contexto Académico*: UPN, curso *Calidad y Pruebas de Software*, con
  Product Owner (Brenda Erika Bolo Vergara), Scrum Master (Nicolás Favio Quiroz Salvador)
  y QA (Kevin David Urbe Bolo), más equipo de desarrollo.
- **Falta:** carátula formal (título del informe, docente y fecha en un solo lugar) y el
  resumen ejecutivo de un párrafo. Los datos existen pero están dispersos.

---

## 2. Descripción del Sistema y Alcance — ✅ Cubierto

**Exige:** qué hace el sistema, en qué entorno se probó, módulos a probar y tipos de prueba.

**En el repositorio:**
- Descripción completa del sistema (portal de clientes, tienda online, panel de
  administración, seguridad y control de acceso) en [README.md](../../README.md),
  secciones *Características del Sistema* y *Arquitectura y Stack Tecnológico*
  (Java 21, Servlets/JSP, MariaDB, Tomcat 11).
- Entorno de prueba documentado: Tomcat 11.0.26 con base de pruebas
  `libreria_brenda_test` en Docker (MariaDB 11.8 en CI, 12.3.3 local), según
  [SPRINT4_PRUEBAS_NO_FUNCIONALES.md](SPRINT4_PRUEBAS_NO_FUNCIONALES.md) y el README.
- Alcance de módulos: autenticación (RF02), bloqueo por fuerza bruta (RF03),
  catálogo/carrito/cupones/despacho (regresión comercial), panel de administración
  (HU-08) y auditoría de datos.

---

## 3. Organización con Scrum — 🟡 Parcial

**Exige:** roles (PO, SM, Equipo QA), reglas de calidad y herramientas.

**En el repositorio:**
- Roles: cubiertos en el README principal y reforzados en [docs/QA/README.md](README.md)
  (sección *Atribución*).
- Herramientas: exhaustivamente documentadas — JUnit 5, JaCoCo 0.8.12, Apache JMeter
  5.6.3, GitHub Actions (workflow `junit.yml`), Tomcat 11, MariaDB/Docker, BCrypt.
- **Falta:** una sección explícita de *reglas de calidad* del equipo (Definition of Done,
  criterios de aceptación de las HU). Los criterios de aceptación de rendimiento sí
  existen (p95 por servicio en el Sprint 4), pero las reglas de trabajo por sprints no
  están escritas como tales.

---

## 4. Plan de Pruebas (QA Backlog) — 🟡 Parcial

**Exige:** lista priorizada de funcionalidades (Historias de Usuario o flujos críticos)
y tabla de casos de prueba (ID, escenario, pasos, resultado esperado, estado Pasó/Falló).

**En el repositorio:**
- El backlog existe de facto y priorizado por HU: HU-01 (autenticación), HU-03 (catálogo),
  HU-05 (checkout), HU-08 (panel de administración), con criterios de aceptación
  medibles (p95, tasa de error, throughput) en
  [SPRINT4_PRUEBAS_NO_FUNCIONALES.md](SPRINT4_PRUEBAS_NO_FUNCIONALES.md) §2.
- Casos de prueba en formato matriz con ID y resultado:
  [RF02_LOGIN.md](RF02_LOGIN.md) (matriz resumida), [RF03_BLOQUEO_LOGIN.md](RF03_BLOQUEO_LOGIN.md)
  (matriz RF03 con brechas G1–G7), [caso-combinado](caso-combinado/Informe_Caso_Combinado.md)
  (caja blanca + caja negra) y [EVIDENCIAS_PRUEBAS.md](EVIDENCIAS_PRUEBAS.md).
- **Falta:** una única tabla consolidada de todos los casos de prueba con el estado
  Pasó/Falló por ID; hoy está repartida por RF/sprint.

---

## 5. Ejecución de Pruebas por Sprints — ✅ Cubierto

**Exige:** análisis estático, pruebas funcionales (manuales y automatizadas, UI y API),
pruebas de rendimiento y reporte de defectos, divididos por sprint.

**En el repositorio (por sprint):**
- **Sprints previos (funcional):** RF02 — 62/62 HTTP, 0 fallos JUnit
  ([RF02_LOGIN.md](RF02_LOGIN.md)); RF03 — 29/29 HTTP tras corrección, 78 JUnit sin BD /
  97 con BD ([RF03_BLOQUEO_LOGIN.md](RF03_BLOQUEO_LOGIN.md)); regresión general 80/80;
  caso combinado caja blanca + caja negra con orquestación de agentes
  ([CASO_COMBINADO_ORQUESTACION.md](CASO_COMBINADO_ORQUESTACION.md)).
- **Sprint 4 (no funcional, 09/11/2026):**
  [SPRINT4_PRUEBAS_NO_FUNCIONALES.md](SPRINT4_PRUEBAS_NO_FUNCIONALES.md):
  - *Pruebas funcionales/automatizadas:* 103/103 JUnit y 36/36 comprobaciones HTTP.
  - *Rendimiento (JMeter 5.6.3):* 281.619 muestras en 10 escenarios (carga, estrés,
    resistencia, picos); 16 de 18 servicios CUMPLE; p95 de 80 ms en login (criterio
    ≤ 800 ms), 5 ms en catálogo, 16 ms en checkout. Evidencia cruda:
    [evidencias/sprint4-jmeter-escenarios-2026-11-09.txt](evidencias/sprint4-jmeter-escenarios-2026-11-09.txt).
  - *Análisis estático / deuda técnica:* hallazgos QA-S4-01 (ID de pedido no único bajo
    concurrencia, corregido), QA-S4-02 (sin pool de conexiones → 15.698 sockets
    `TIME_WAIT`, corregido), QA-S4-03 (sin paginación en `admin.jsp` /
    `admin-pedidos.jsp`, **abierto**).
- **Reporte de defectos:** con ID, severidad y evidencia en
  [docs/auditoria/FASE2_INFORME.md](../auditoria/FASE2_INFORME.md): R-01 IDOR de lectura
  (Crítico), R-02 fuga de mensajes JVM (Alto), R-07 sin defensa CSRF (Alto), R-03/R-06/R-08
  (Bajo), R-04 (Medio); más defectos TDD reales en RF02/RF03 (BCrypt truncado, session
  fixation, error HTTP en bloqueo).

---

## 6. Resultados y Métricas — ✅ Cubierto

**Exige:** tabla de indicadores (casos exitosos %, total de defectos, defectos críticos
sin resolver, tiempo promedio de respuesta).

**Con los datos del repositorio, la tabla queda así:**

| Métrica | Resultado Obtenido | Estado |
|---|---|---|
| Casos de prueba exitosos (%) | Sprint 4: 103/103 JUnit (100 %), 36/36 HTTP (100 %); acumulado RF02 62/62, RF03 29/29, regresión 80/80 | ✅ Cumple |
| Total de defectos encontrados | 9 hallazgos de auditoría runtime (R-01…R-09) + 3 hallazgos Sprint 4 (QA-S4-01/02/03) + 3 defectos TDD reales (BCrypt, session fixation, HTTP RF03) ≈ **15** | Documentados y con evidencia |
| Defectos críticos sin resolver | R-01 (IDOR, confirmado por HTTP, Crítico) sin registro de corrección en el historial; QA-S4-03 (paginación) abierto, severidad alta bajo carga | 🟠 Requiere cierre |
| Tiempo promedio de respuesta (carga) | Login p50 66–149 ms / p95 80–276 ms; catálogo p95 5 ms; checkout p95 16 ms; carga mixta p95 73–515 ms (2 páginas JSP del panel NO cumplen: 51–55 s bajo carga mixta) | ⚠️ Parcial |

Cobertura instrumentada (JaCoCo 0.8.12, 41 clases): **57,55 % líneas, 41,66 % ramas,
72,60 % métodos** combinando JUnit + tráfico HTTP real.

---

## 7. Conclusiones y Recomendaciones — 🟡 Parcial

**Exige:** nivel de calidad actual, efectividad de trabajar por sprints y las 3 mejoras
más urgentes.

**En el repositorio:**
- Existen conclusiones parciales por documento (INFORME_VALIDACION, FASE2_INFORME,
  Sprint 4), pero **no** una conclusión global consolidada del nivel de calidad.
- Las 3 mejoras urgentes se deducen directamente de los hallazgos abiertos:
  1. Corregir el IDOR de lectura (R-01) sobre la identidad del cliente — severidad crítica.
  2. Implementar paginación en `admin.jsp` y `admin-pedidos.jsp` (QA-S4-03) — falla con
     85,83 % y 95,41 % de error bajo carga mixta.
  3. Añadir defensa CSRF (token + cookie `SameSite`, R-07) y observabilidad de errores
     en el contenedor (R-04).

---

## 8. Anexos — ✅ Cubierto

**Exige:** capturas del tablero Scrum, reportes de herramientas y evidencias de bugs.

**En el repositorio:**
- 40+ evidencias en [docs/QA/evidencias/](evidencias/): JMeter por escenario, JaCoCo,
  suites JUnit, corridas HTTP RF02/RF03, pruebas RED de TDD, aislamiento negativo, CI.
- Evidencias de auditoría en [docs/auditoria/evidencias/](../auditoria/evidencias/):
  baselines de BD, verificación de integridad, requests/responses HTTP y logs de Tomcat.
- **Falta:** capturas del tablero Scrum (el tablero físico/digital del equipo no está
  versionado en el repositorio).

---

## Resumen del contraste

| Sección de la plantilla | Estado | Principal brecha |
|---|---|---|
| 1. Carátula y Resumen Ejecutivo | 🟡 | Falta carátula unificada y resumen ejecutivo |
| 2. Descripción y Alcance | ✅ | — |
| 3. Organización con Scrum | 🟡 | Falta redactar las reglas de calidad del equipo |
| 4. Plan de Pruebas (Backlog) | 🟡 | Falta tabla consolidada de casos de prueba |
| 5. Ejecución por Sprints | ✅ | — |
| 6. Resultados y Métricas | ✅ | Cerrar R-01 y QA-S4-03 para un estado limpio |
| 7. Conclusiones y Recomendaciones | 🟡 | Falta conclusión global consolidada |
| 8. Anexos | ✅ | Falta captura del tablero Scrum |

**Lectura general:** el repositorio cubre con evidencia verificable el núcleo técnico del
informe (alcance, ejecución por sprints, métricas y anexos) y tiene el backlog y los
defectos bien documentados pero dispersos. El trabajo restante para el informe final es
editorial: consolidar la carátula, el resumen ejecutivo, la tabla única de casos de
prueba y las conclusiones globales a partir del material ya existente.
