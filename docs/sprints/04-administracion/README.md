# Sprint 4 — Administración y calidad no funcional

Objetivo: operar el negocio con datos reales y demostrar que el sistema aguanta. Panel con
dashboard, despacho de pedidos, comprobantes, directorio de clientes, reportes, chat con el
asistente y la campaña de rendimiento y cobertura.

## Historias

| HU | Historia | Criterio de aceptación | RF |
|---|---|---|---|
| HU-14 | Como admin, quiero un dashboard del negocio, para decidir con datos reales. | Stats del periodo sin datos inventados; ingresos solo de ventas con comprobante (D5). | RF-16 |
| HU-15 | Como admin, quiero despachar pedidos cambiando su estado, para reflejar la operación real. | Máquina de estados D1; estados inválidos rechazados; nunca "éxito" a ciegas. | RF-15 |
| HU-16 | Como admin, quiero emitir comprobantes al confirmar la venta, para tener respaldo contable. | Un comprobante por pedido (idempotente); registra quién confirmó; se anula si el pedido se cancela. | RF-15, D5 |
| HU-17 | Como admin, quiero cancelar pedidos pendientes o confirmados, para revertir ventas con todos los efectos. | Transaccional: stock + cupón + comprobante (D2), idéntico a la cancelación del cliente. | RF-11 |
| HU-18 | Como admin, quiero consultar clientes con su actividad, para conocer a mi clientela. | Resumen por cliente con total gastado real y distintivo VIP ≥ S/400. | RF-14 |
| HU-19 | Como visitante, quiero consultar al asistente IA, para resolver dudas de stock y productos. | Respuestas vía n8n sin exponer datos privados; la tienda sigue funcionando si el asistente cae. | RF-17 |

## Piezas del sistema

| Pieza | Archivo |
|---|---|
| Dashboard y panel de pedidos | `src/libreria/servlets/AdminDashboardServlet.java` → `WEB-INF/jsp/admin.jsp`, `admin-pedidos.jsp` |
| Despacho y cancelación | `PedidoServlet` (`cambiarEstado`) + `PedidoDAO` (máquina D1, cancelación D2) |
| Comprobantes | `src/libreria/dao/ComprobanteDAO.java`, `models/Comprobante.java` |
| Directorio de clientes | `src/libreria/servlets/ClienteServlet.java` → `WebContent/clientes.jsp` |
| Reportes | `src/libreria/servlets/ReporteServlet.java`, `dao/ReporteDAO.java` → `WebContent/reportes.jsp` |
| Paginación del panel | `PedidoDAO.contarTodos()`, `listarPagina(limite, offset)`, `listarRecientes(n)`; `ComprobanteDAO.buscarPorPedidos(...)` |
| Chat n8n | `ChatTiendaServlet`, `AdminChatServlet`, `util/ProxyN8n.java` |
| Menú y navegación | `WebContent/WEB-INF/jspf/admin-sidebar.jspf` |

### Reglas que el panel no puede saltarse

- **Un pedido es intención, un comprobante es venta (D5).** Los ingresos de dashboard y
  reportes cuentan solo pedidos con comprobante; `PENDIENTE` y `CANCELADO` nunca suman.
- **La máquina de estados es del servidor (D1).** Las transiciones válidas viven en `PedidoDAO`;
  un valor fuera del enum o un retroceso se rechazan con error, no con un "listo".
- **Páginas de 20, tamaño fijo.** `admin-pedidos.jsp` ignora cualquier `pageSize` del request,
  normaliza páginas inválidas y muestra el total real en el encabezado.

## Cómo se verifica

| Prueba | Qué cubre | Resultado vigente |
|---|---|---|
| `test/libreria/dao/ReporteDAOTest.java` | Stats con la regla D5, rankings, DTO `PedidoResumen`, series por día y categoría | verde |
| `test/integration/qa-s4-03-pagination-tests.sh` | 61 comprobaciones HTTP/BD: páginas 20+5, página inválida, `pageSize` ignorado, encabezado con total, 302 sin sesión | 61/61 |
| `test/integration/http-tests.sh` | Panel, despacho, comprobantes, clientes, reportes y chat sobre Tomcat | 114/114 |
| JMeter (10 escenarios) | Login, catálogo, checkout y carga mixta de panel; 327.764 muestras | 19/19 servicios sin error, 0,00 % |
| JaCoCo 0.8.12 (suite + tráfico HTTP) | 41 clases de producción | 57,55 % líneas · 41,66 % ramas · 72,60 % métodos |

Resultados completos, hallazgos (QA-S4-01, QA-S4-02, QA-S4-03) y límites:
[../../calidad/rendimiento-y-cobertura.md](../../calidad/rendimiento-y-cobertura.md).

## Lo que la campaña encontró y obligó a corregir

| Hallazgo | Síntoma medido | Corrección |
|---|---|---|
| QA-S4-01 identificador no único | 101 `Duplicate entry` y 15,83 % de error en picos de checkout | Secuencia monotónica + prueba de 1.600 pedidos en 64 hilos |
| QA-S4-02 sin pool de conexiones | 15.698 sockets en `TIME_WAIT`, latencia máxima de 49 s | Pool nativo JNDI de Tomcat |
| QA-S4-03 panel sin paginación | `admin.jsp` 85,83 % de error, p95 51 s; 3,86 MB de HTML | Paginación 20 fija + conteo + comprobantes en lote |

Esto es la parte del proyecto que más se puede estudiar: cada corrección quedó con una prueba
que falla si el defecto vuelve.
