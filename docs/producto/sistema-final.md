# Librería Brenda — Documento de arquitectura

> Estructura inspirada en **arc42** (plantilla de comunicación arquitectónica),
> aplicada al tamaño real del proyecto: cada sección dice lo justo y apunta a
> dónde vive la verdad. Audiencia: estudiantes que quieran leer código real
> y cualquier evaluador del portafolio.

## 1. Introducción y metas

Tienda web de libros y útiles escolares con panel de administración
(catálogo, carrito, cupones, pedidos, comprobantes, reportes). Proyecto
académico de Calidad y Pruebas de Software (UPN).

- **Qué hace el sistema**: [sprint0/RF-RNF.md](sprint0/RF-RNF.md)
- **Cómo debe comportarse el negocio**: [sprint0/decisiones-negocio.md](sprint0/decisiones-negocio.md) (D1–D6, la fuente de verdad)

## 2. Restricciones

- Java 21, Jakarta EE 10 (Servlet 6.0/JSP 3.1), Tomcat 11, MySQL 8.4 — **sin frameworks** ni gestores de dependencias (JARs versionados en el repo).
- Proyecto académico: carga de decenas de usuarios concurrentes (referencia JMeter en §10), credenciales de desarrollo documentadas en el README.

## 3. Alcance y contexto

Actores: Visitante, Cliente, Administrador y el asistente n8n externo
(ver [sprint0/casos-uso.md](sprint0/casos-uso.md)). El sistema NO incluye:
pagos reales, envíos logísticos, ni los workflows del asistente (viven en
otro repositorio: `n8n-inventory-copilot`; aquí solo hay proxies).

## 4. Estrategia de solución

MVC clásico en capas estrictas: **Vista** (JSP + JS nativo) → **Controlador**
(Servlets + `AuthFilter` RBAC) → **Persistencia** (DAOs JDBC con
transacciones explícitas) → **MySQL** (pool nativo del contenedor vía JNDI).
Cero magia: cualquier estudiante puede seguir un request con el debugger.

Recorrido de un request entre las capas:

```mermaid
flowchart TD
    NAVEGADOR["Navegador<br/>(Visitante / Cliente / Admin)"] -->|"HTTP"| VISTA
    subgraph VISTA["Vista (JSP + JS nativo)"]
        JSP["WebContent/*.jsp"]
        JS["js/*.js"]
    end
    VISTA -->|"form / fetch JSON"| CTRL
    subgraph CTRL["Controlador (Servlets + AuthFilter)"]
        FILTER["AuthFilter<br/>(RBAC, libreria.filtros)"]
        SERVLETS["libreria.servlets<br/>(PedidoServlet, ProductoServlet, …)"]
    end
    FILTER -->|"pasa solo si el rol lo permite"| SERVLETS
    SERVLETS -->|"llamadas DAO"| DAO
    subgraph PERSIST["Persistencia (DAOs JDBC)"]
        DAO["libreria.dao<br/>(PedidoDAO, ReporteDAO, …)<br/>transacciones explícitas"]
    end
    DAO -->|"JDBC vía pool JNDI"| DB[("MySQL 8.4<br/>jdbc/libreriaBrenda")]
```

## 5. Bloques (dónde vive cada cosa)

| Bloque | Ubicación | Regla de la casa |
|---|---|---|
| Vistas cliente | `WebContent/*.jsp` + `js/*` | Todo texto dinámico pasa por `escaparHtml()` (JS) o `HtmlUtil.escapar()` (Java) |
| Vistas panel | `WebContent/WEB-INF/jsp/` | Solo servidas por `AdminDashboardServlet` |
| Fragmentos compartidos | `WEB-INF/jspf/` (navbar, sidebar) | Una sola copia por pieza |
| Controladores | `libreria.servlets` | JSON a mano con `JsonUtil.escapar()` |
| Acceso a datos | `libreria.dao` | Dinero: solo `PedidoDAO` con transacción; reportes: `ReporteDAO` (D5) |
| Modelos/DTOs | `libreria.models` | Filas tipadas (`PedidoResumen`, `Reportes.*`), sin `Map` crudos |
| Utilidades | `libreria.util` | `ConexionBD` (JNDI/DriverManager), `HtmlUtil`, `JsonUtil`, `Sesion`, `NegocioConstantes`, `ProxyN8n`, `ControlIntentosLogin` |

## 6. Vista de ejecución (los 2 flujos que importan)

**Checkout** (`PedidoServlet.guardarDB` → `PedidoDAO.crear`): una transacción
inserta pedido + ítems, descuenta stock, registra cupón; si algo falta,
rollback total — no queda rastro (contrato D6).

**Cancelación** (`PedidoDAO.ejecutarCancelacion`, compartida cliente/admin):
una transacción marca CANCELADO, repone stock, libera cupón y anula
comprobante (contrato D2). El resto de flujos son variantes de estos dos.

Checkout transaccional con rollback total (D6):

```mermaid
sequenceDiagram
    autonumber
    actor C as Cliente
    participant S as PedidoServlet
    participant D as PedidoDAO
    participant B as MySQL
    C->>S: confirmar pedido (carrito)
    S->>D: crear(pedido, ítems, cupón)
    D->>B: BEGIN (setAutoCommit false)
    D->>B: INSERT pedidos (PENDIENTE) + pedido_items
    D->>B: UPDATE productos (descuenta stock)
    D->>B: INSERT uso del cupón (si aplica)
    alt Stock insuficiente o cupón inválido
        D->>B: ROLLBACK
        D-->>S: error
        S-->>C: pedido rechazado, sin rastro
    else Todo válido
        D->>B: COMMIT
        D-->>S: pedido creado
        S-->>C: pedido PENDIENTE con stock reservado
    end
```

Cancelación transaccional con stock, cupón y comprobante (D2):

```mermaid
sequenceDiagram
    autonumber
    actor U as Cliente o Admin
    participant S as Servlet de pedidos
    participant D as PedidoDAO
    participant B as MySQL
    U->>S: cancelar pedido
    S->>D: cancelación compartida cliente/admin
    D->>B: BEGIN (setAutoCommit false)
    D->>B: UPDATE pedidos a CANCELADO (solo si el estado lo permite)
    alt UPDATE afecta 0 filas (ya cancelado o no cancelable)
        D-->>S: no-op o rechazo (nada se toca)
    else Estado actualizado
        D->>B: UPDATE productos (repone stock de cada ítem)
        D->>B: DELETE uso del cupón (el cliente puede reusarlo)
        D->>B: DELETE comprobante (deja de contar como ingreso)
        D->>B: COMMIT
        D-->>S: cancelación confirmada
    end
    S-->>U: resultado
```

## 7. Vista de despliegue

Un Tomcat 11 + un MySQL 8.4 con tres esquemas: `libreria_brenda` (app),
`_test` (pruebas), `_demo` (demostración). El pool se define en
`META-INF/context.xml` (JNDI); para apuntar a otra base se sobrescribe con
`conf/Catalina/localhost/LibreriaBrend.xml` sin tocar el repo. Fuera del
contenedor (tests de la CI) `ConexionBD` cae a `DriverManager`. Puesta en
marcha paso a paso: [README](../../README.md).

Topología de despliegue:

```mermaid
flowchart LR
    NAV["Navegador"] -->|"HTTP"| APP
    subgraph TOM["Apache Tomcat 11"]
        APP["LibreríaBrend (WAR)<br/>JSP + Servlets + DAOs"]
        POOL["Pool JNDI jdbc/libreriaBrenda<br/>META-INF/context.xml"]
    end
    APP --> POOL
    POOL -->|"JDBC"| DBS
    subgraph DBS["MySQL 8.4"]
        S1["libreria_brenda<br/>(app)"]
        S2["libreria_brenda_test<br/>(pruebas)"]
        S3["libreria_brenda_demo<br/>(demostración)"]
    end
    APP -.->|"ProxyN8n (solo proxies)"| N8N["n8n externo<br/>(opcional)"]
    CI["Tests de la CI<br/>(sin contenedor)"] -.->|"DriverManager"| DBS
```

## 8. Conceptos transversales

- **Escapado obligatorio**: HTML por `HtmlUtil`/`escaparHtml()`, JSON por `JsonUtil` — sin excepciones.
- **Sesiones**: atributos tipados vía `libreria.util.Sesion`; rotación de ID al autenticar; solo cookies.
- **Errores**: `java.util.logging` con clase+contexto; `error.jsp` para lo no manejado; nada de `printStackTrace` al usuario.
- **Constantes de negocio**: `NegocioConstantes` (el lado JS mantiene literales — están anotados en el Sprint 0).

## 9. Decisiones (resumen ADR-style)

Las decisiones de negocio (D1–D6) viven en
[sprint0/decisiones-negocio.md](sprint0/decisiones-negocio.md). Las
arquitectónicas del refactor 2026, con su porqué: pool nativo JNDI en vez
de pool propio (carrera de concurrencia, auditoría §7), vistas admin tras
`WEB-INF` (innaccesibles directo), DTOs en vez de `Map` (casts ciegos),
`AuthFilter` como único RBAC (antes chequeos dispersos). Historial completo
de fases con auditoría: commits `a576114`→`b913e2b` del historial de git.

## 10. Requisitos de calidad y su evidencia

Los RNF están definidos en [sprint0/RF-RNF.md](sprint0/RF-RNF.md) y su
**evidencia de cumplimiento** (qué test vigila qué) en
[sprint0/trazabilidad.md](sprint0/trazabilidad.md): 124 pruebas JUnit +
266 checks HTTP contra el sistema real. Rendimiento: planes JMeter
versionados en `docs/QA/evidencias/jmeter/` (re-medidos en cada cierre de
fase; referencia F5 en `output/jmeter-fase5/`).

## 11. Riesgos y deuda técnica

Única lista vigente: `output/pendientes-post-refactorizacion.md` (23 ítems
revisables; los aceptados se convertirán en issues de GitHub con
autorización de Kevin). El mayor: cobertura de ramas del último diff al
~61% contra el umbral 80% acordado como pendiente (ítem 20, con plan de
cierre).

## 12. Glosario

Vocabulario común del negocio (pedido, venta confirmada, comprobante,
cancelar, cupón…): [sprint0/glosario.md](sprint0/glosario.md).
