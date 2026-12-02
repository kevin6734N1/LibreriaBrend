# Arquitectura — Librería Brenda

> Documento maestro de arquitectura en **arc42**, adaptado al tamaño real del proyecto:
> cada sección responde su pregunta y delega el detalle en un único documento fuente.
> La versión visual (capas, checkout, cancelación y despliegue) está en
> [`arquitectura.html`](diagramas/arquitectura.html).
>
> Estado documentado: **sistema final tras la refactorización 2026**, rama
> `refactor/fase-2-seguridad-bugs`. Si el código y este documento discrepan, la
> discrepancia es un bug: se corrige el código o se actualiza el documento, nunca se
> deja la contradicción.

## Mapa arc42

| § | Sección | Dónde vive la verdad |
|---|---|---|
| 1 | Introducción y metas | este documento + [producto/requisitos.md](producto/requisitos.md) |
| 2 | Restricciones | este documento |
| 3 | Contexto y alcance | [producto/casos-uso.md](producto/casos-uso.md) |
| 4 | Estrategia de solución | este documento + [arquitectura.html](diagramas/arquitectura.html) §4 |
| 5 | Vista de bloques | este documento + [producto/modelo-datos.md](producto/modelo-datos.md) |
| 6 | Vista de ejecución | [producto/decisiones.md](producto/decisiones.md) + [arquitectura.html](diagramas/arquitectura.html) §6 |
| 7 | Vista de despliegue | [README principal](../README.md) + [arquitectura.html](diagramas/arquitectura.html) §7 |
| 8 | Conceptos transversales | este documento |
| 9 | Decisiones de arquitectura | este documento + [producto/decisiones.md](producto/decisiones.md) |
| 10 | Requisitos de calidad | [calidad/README.md](calidad/README.md) |
| 11 | Riesgos y deuda técnica | este documento §11 |
| 12 | Glosario | [producto/glosario.md](producto/glosario.md) |

---

## 1. Introducción y metas

Librería Brenda es una aplicación web de comercio electrónico y gestión comercial para una
librería de libros y útiles escolares: catálogo público, carrito, cupones, pedidos,
comprobantes y un panel de administración con inventario, clientes y reportes.

- **Meta funcional:** que un visitante compre sin fricción y que el administrador opere el
  negocio con datos reales (nada de métricas inventadas).
- **Meta de calidad:** cada regla de dinero y de seguridad tiene una prueba automatizada que
  la vigila. Es un proyecto del curso *Calidad y Pruebas de Software* (UPN), así que la
  trazabilidad requisito → caso de uso → prueba es parte del producto.
- **Meta didáctica:** el repositorio es público y se lee como material de estudio. El código
  usa Jakarta EE sin frameworks para que un request se pueda seguir con el depurador.

Requisitos: 17 funcionales (RF-01…RF-17) y 10 no funcionales (RNF-01…RNF-10) en
[producto/requisitos.md](producto/requisitos.md). Reglas de negocio D1–D6 en
[producto/decisiones.md](producto/decisiones.md).

## 2. Restricciones

| Restricción | Consecuencia |
|---|---|
| Java 21 + Jakarta EE 10 (Servlet 6.0, JSP 3.1) + Tomcat 11 | Sin Spring ni ORM; inyección de dependencias manual. |
| MySQL 8.4 LTS | SQL directo con `PreparedStatement`; vistas SQL para reportes. |
| **Sin Maven ni Gradle** | Los JAR se versionan (`lib/` para compilar/probar, `WebContent/WEB-INF/lib/` para desplegar); la compilación es `javac` desde scripts. |
| JUnit 5 Console Standalone | La suite se ejecuta con `test/run-junit-tests.sh`, sin plugins de build. |
| Un solo servidor para todo | Tomcat + MySQL en el mismo equipo; el generador de carga comparte máquina (límite de medición, ver §11). |
| Proyecto académico | Credenciales de desarrollo documentadas; datos sintéticos; sin pasarela de pago real. |

## 3. Contexto y alcance

**Actores:** Visitante (sin sesión), Cliente, Administrador y el **sistema externo n8n**
que responde el chat. Detalle de casos de uso: [producto/casos-uso.md](producto/casos-uso.md).

**Sistemas externos:**

| Sistema | Relación |
|---|---|
| MySQL 8.4 | Única persistencia; tres esquemas (`libreria_brenda`, `_test`, `_demo`). |
| n8n (`n8n-inventory-copilot`) | Asistente IA. Aquí solo hay proxies HTTP (`ProxyN8n`, `ChatTiendaServlet`, `AdminChatServlet`); los workflows viven en el otro repositorio. |
| GitHub Actions | CI con dos jobs JUnit (sin base de datos y con MySQL de servicio). |

**Fuera de alcance:** pagos reales, logística de envío, facturación electrónica ante SUNAT,
notificaciones por correo y los workflows del asistente.

## 4. Estrategia de solución

MVC en capas estrictas, sin magia: **Vista** (JSP + JavaScript nativo) → **Controlador**
(Servlets + `AuthFilter`) → **Lógica y persistencia** (DAOs JDBC con transacciones
explícitas) → **MySQL** (pool nativo del contenedor vía JNDI).

Cinco decisiones estructurales explican casi todo el código:

1. **El contenedor presta las conexiones.** `ConexionBD` obtiene el `DataSource` JNDI
   `jdbc/libreriaBrenda` (definido en `WebContent/META-INF/context.xml`); fuera de Tomcat
   cae a `DriverManager` para que la CI y los tests DAO funcionen sin contenedor.
2. **Un solo punto de autorización.** `AuthFilter` decide por rol qué recurso es privado y
   responde 401 JSON a las llamadas `fetch`, o redirige a `login.jsp` cuando es una página.
3. **El dinero vive en transacciones.** Crear y cancelar pedido son operaciones atómicas en
   `PedidoDAO` (todo o nada); ningún servlet manipula stock por su cuenta.
4. **Todo texto dinámico se escapa.** `HtmlUtil.escapar()` en Java y `escaparHtml()` en JS;
   JSON a mano con `JsonUtil.escapar()`. No hay plantillas que escapen por ti.
5. **DTOs, no `Map`.** Las filas que viajan a la vista son tipos (`PedidoResumen`,
   `Reportes.*`), así el compilador detecta un cambio de contrato.

Recorrido de un request:

```mermaid
flowchart TD
    NAV["Navegador<br/>(Visitante / Cliente / Admin)"] -->|HTTP| VISTA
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

## 5. Vista de bloques

| Bloque | Ubicación | Responsabilidad |
|---|---|---|
| Vistas de tienda | `WebContent/*.jsp` (`index`, `productos`, `carrito`, `pedidos`, `login`, `registro`, `error`) | Renderizar catálogo, carrito y cuenta del cliente. |
| Vistas de panel | `WebContent/admin.jsp`, `admin-pedidos.jsp`, `clientes.jsp`, `reportes.jsp` | Panel administrativo; protegidas por `AuthFilter`. |
| Fragmentos compartidos | `WebContent/WEB-INF/jspf/navbar.jspf`, `admin-sidebar.jspf` | Una sola copia de la navegación y del menú lateral. |
| Controladores | `src/libreria/servlets` | `LoginServlet`, `RegistroServlet`, `LogoutServlet`, `ProductoServlet`, `PedidoServlet`, `ClienteServlet`, `AdminDashboardServlet`, `ReporteServlet`, `ImagenProductoServlet`, `PreferenciaAccesibilidadServlet`, `ChatTiendaServlet`, `AdminChatServlet`. |
| Autorización | `src/libreria/filtros/AuthFilter.java` | RBAC `CLIENTE`/`ADMINISTRADOR` en un único lugar. |
| Acceso a datos | `src/libreria/dao` | Un DAO por agregado; `PedidoDAO` concentra las transacciones de dinero. |
| Modelos y DTOs | `src/libreria/models` | Entidades y proyecciones tipadas para las vistas. |
| Utilidades | `src/libreria/util` | `ConexionBD`, `HtmlUtil`, `JsonUtil`, `Sesion`, `NegocioConstantes`, `ProxyN8n`, `ControlIntentosLogin`, `PasswordUtil`, `ValidadorEmail`, `ValidadorProducto`. |
| Pruebas | `test/` | JUnit 5 (`test/libreria`) y suites HTTP en bash (`test/integration`). |

Modelo de datos, integridad referencial y vistas SQL: [producto/modelo-datos.md](producto/modelo-datos.md).

```
src/libreria/
├── dao/        Administrador, Cliente, Producto, Pedido, Comprobante,
│               CodigoPromo, PreferenciaAccesibilidad, Reporte (+ excepciones)
├── filtros/    AuthFilter
├── models/     Cliente, Administrador, Producto, Pedido, PedidoResumen,
│               Comprobante, CodigoPromo, PreferenciaAccesibilidad, Reportes
├── servlets/   12 controladores HTTP
└── util/       ConexionBD, HtmlUtil, JsonUtil, Sesion, NegocioConstantes,
                ProxyN8n, ControlIntentosLogin, PasswordUtil, validadores
```

## 6. Vista de ejecución

Solo dos flujos concentran el riesgo del sistema; el resto son variantes de ellos.

**Checkout** (`PedidoServlet` → `PedidoDAO.crear`): una transacción inserta el pedido y sus
ítems, descuenta stock y registra el uso del cupón. Si un ítem supera el stock o el cupón ya no
es válido, hay *rollback* total: no queda pedido, ni ítems, ni cupón consumido, ni stock tocado
(D6). El identificador del pedido es único incluso bajo concurrencia (secuencia monotónica).

**Cancelación** (`PedidoDAO`, misma operación para cliente y admin): marca `CANCELADO` solo si
la máquina de estados lo permite, repone stock, libera el cupón y anula el comprobante; si el
pedido ya estaba cancelado es un no-op (D2). Diagramas de secuencia en
[arquitectura.html §6](diagramas/arquitectura.html).

Estados y permisos: [producto/decisiones.md §D1](producto/decisiones.md).

## 7. Vista de despliegue

Un **Tomcat 11** con la aplicación desplegada como contexto `/LibreriaBrend` y un
**MySQL 8.4** con tres esquemas: `libreria_brenda` (aplicación), `libreria_brenda_test`
(pruebas y CI) y `libreria_brenda_demo` (demostración con datos sintéticos). El pool se define
en `WebContent/META-INF/context.xml`; para apuntar a otra base se sobrescribe con
`conf/Catalina/localhost/LibreriaBrend.xml` sin tocar el repositorio.

La CI (`.github/workflows/junit.yml`) corre en Ubuntu con JDK 21: un job sin base de datos y
otro con un servicio `mysql:8.4` que carga `database/schema_test.sql` y
`database/fixtures_test.sql`. Puesta en marcha paso a paso: [README principal](../README.md).

## 8. Conceptos transversales

| Concepto | Regla de la casa |
|---|---|
| **Escapado** | Todo valor dinámico pasa por `HtmlUtil.escapar()` (Java) o `escaparHtml()` (JS); JSON con `JsonUtil.escapar()`. Nunca `innerHTML` con datos crudos. |
| **Sesión** | Atributos tipados vía `libreria.util.Sesion`; el ID se regenera al autenticar (anti *session fixation*); solo cookie (`tracking-mode COOKIE`). |
| **Contraseñas** | BCrypt (`jbcrypt`) con salt; nunca se registran ni viajan en claro. |
| **Autorización** | `AuthFilter` como único RBAC; el catálogo y el login son públicos, el resto exige rol. |
| **Transacciones** | `setAutoCommit(false)` + `commit`/`rollback` en un `try`; los errores de base de datos se propagan, no se convierten en `return false`. |
| **Errores y logs** | `java.util.logging` con clase y contexto; `error.jsp` y `error-page` 500/`Throwable`; nunca un *stacktrace* al usuario. |
| **Constantes de negocio** | `NegocioConstantes` es la fuente en Java (envío, límites, VIP, bloqueo); el JS mantiene los literales anotados contra esa fuente. |
| **Codificación** | UTF-8 de extremo a extremo (`pageEncoding`, filtros, respuestas JSON) para evitar *mojibake* en acentos. |
| **Accesibilidad** | Preferencias de daltonismo y lectura por voz persistidas por cliente; etiquetas ARIA en controles. |
| **Integración n8n** | Proxies con timeout y sin exponer datos privados; el asistente es opcional y su caída no bloquea la tienda. |

## 9. Decisiones de arquitectura

Las reglas de negocio (D1–D6) están en [producto/decisiones.md](producto/decisiones.md). Las
decisiones técnicas que sostienen el sistema:

| ID | Decisión | Alternativa descartada | Porqué |
|---|---|---|---|
| A1 | Pool de conexiones **nativo de Tomcat (JNDI)** | Pool propio de 60 conexiones | La refactorización eliminó el pool casero: la conexión la administra el contenedor y los DAO no cambian (`try-with-resources` sigue devolviendo la conexión al pool). |
| A2 | Vistas de panel bajo `WEB-INF` cuando son solo-servidor | JSP sueltas accesibles por URL | Evita servir vistas sin datos y reduce la superficie de acceso directo. |
| A3 | `AuthFilter` como único control de rol | Chequeos repetidos en cada JSP/servlet | Un solo lugar que auditar; responde 401 JSON o redirige según el tipo de recurso. |
| A4 | DTOs tipados (`PedidoResumen`, `Reportes.*`) | `List<Map<String,Object>>` + casts | El compilador detecta cambios de contrato; sin `ClassCastException` en runtime. |
| A5 | Transacciones explícitas en `PedidoDAO` | Autocommit por sentencia | El dinero no admite estados intermedios. |
| A6 | ID de pedido con secuencia monotónica | `System.currentTimeMillis()` | Bajo concurrencia dos checkouts colisionaban en la clave primaria; existe prueba de 1.600 pedidos en 64 hilos. |
| A7 | Paginación real con `LIMIT ?/OFFSET ?` | `listarTodos()` en memoria | El panel materializaba todos los pedidos (3,86 MB de HTML y p95 de 49 s en carga). |
| A8 | Sin framework ni gestor de dependencias | Spring Boot / Maven | Requisito del curso y del entorno: compilar y desplegar con las herramientas del contenedor. |

## 10. Requisitos de calidad

Los RNF están definidos en [producto/requisitos.md](producto/requisitos.md); su evidencia
vigente, en [calidad/README.md](calidad/README.md).

| RNF | Cómo se vigila |
|---|---|
| RNF-01 contraseñas | `PasswordUtilTest` + tests DAO de login. |
| RNF-02 RBAC | `rf02-login-tests.sh` + `AuthFilter`. |
| RNF-03 XSS | `HtmlUtilTest` + revisión de los JSP. |
| RNF-04 SQLi | 100 % de consultas con `PreparedStatement`. |
| RNF-05 errores visibles | `error-page` en `web.xml` + `error.jsp`. |
| RNF-06 rendimiento | 10 escenarios JMeter (327.764 muestras, 19/19 servicios sin error). |
| RNF-09 dinero transaccional | `PedidoDAODineroTest`, `CodigoPromoDAOValidarTest`, `ReporteDAOTest`. |
| RNF-10 auditabilidad | Comprobante único por pedido con el administrador que confirmó. |

## 11. Riesgos y deuda técnica

Deuda conocida y aceptada al cierre de la refactorización. Nada de esto está oculto: es la
lista que un estudiante puede tomar como ejercicio.

| Riesgo | Impacto | Dónde se ve |
|---|---|---|
| Cobertura de ramas del 41,66 % sobre las 41 clases de producción | Ramas de servlets y DAO sin ejercitar; el 80 % es la meta del proyecto | [calidad/rendimiento-y-cobertura.md](calidad/rendimiento-y-cobertura.md) |
| Las suites HTTP **no** corren en la CI (solo JUnit) | Una regresión de servlet puede pasar el pipeline | `.github/workflows/junit.yml` |
| `adminNombre` se interpola sin escapar en `clientes.jsp`, `productos.jsp` y `reportes.jsp` | XSS almacenado si un administrador cambia su nombre | líneas 58, 34 y 63 |
| `reportes.jsp` concatena `err.message` en `innerHTML` | XSS reflejado ante un error de servidor | `reportes.jsp:221` |
| El workflow aún excluye `libreria\.util\.ConexionBDPoolTest` | Referencia muerta: esa clase ya no existe (la reemplazó el pool JNDI) | `JUNIT_EXCLUDE` |
| Medición de carga con generador y servidor en el mismo equipo | Los percentiles son un techo pesimista, no una cifra de producción | [calidad/rendimiento-y-cobertura.md](calidad/rendimiento-y-cobertura.md) |
| El historial de Git previo al saneamiento puede conservar datos viejos | Riesgo residual al publicar | [calidad/seguridad-repositorio.md](calidad/seguridad-repositorio.md) |

## 12. Glosario

Vocabulario del negocio (pedido, venta confirmada, comprobante, cancelar, cupón, stock…):
[producto/glosario.md](producto/glosario.md).
