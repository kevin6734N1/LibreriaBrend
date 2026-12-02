# Sprint 0 — Historias de usuario

> La narrativa que el curso debió tener: cada sprint agrega capacidad real y verificable.
> Estas HU describen el producto FINAL (estado post-refactor), no el histórico de código.
> Formato: **Como** actor, **quiero** capacidad, **para** valor. Criterios ligados a RF.

## Sprint 1 — Identidad y seguridad

| HU | Historia | Criterio de aceptación | RF |
|---|---|---|---|
| HU-01 | Como visitante, quiero registrarme con mis datos, para comprar en la tienda. | Email/DNI únicos; contraseña ≥ 8; sesión iniciada al terminar. | RF-01 |
| HU-02 | Como visitante, quiero iniciar sesión con email y contraseña, para acceder a mi cuenta. | BCrypt; sesión con rol; ID de sesión nuevo (anti fijación). | RF-02 |
| HU-03 | Como sistema, quiero bloquear cuentas tras intentos fallidos, para frenar fuerza bruta. | 5 fallos → 2 min bloqueados con tiempo restante visible. | RF-03 |
| HU-04 | Como usuario, quiero cerrar sesión, para proteger mi cuenta en equipos compartidos. | Sesión invalidada; vuelvo al catálogo público. | RF-04 |

## Sprint 2 — Catálogo

| HU | Historia | Criterio de aceptación | RF |
|---|---|---|---|
| HU-05 | Como visitante, quiero explorar el catálogo, para conocer la oferta sin registrarme. | Solo productos activos; imagen, precio, stock visibles. | RF-05 |
| HU-06 | Como visitante, quiero buscar y filtrar por categoría, para encontrar rápido un libro. | Filtro por texto y categoría combinables. | RF-06 |
| HU-07 | Como admin, quiero gestionar productos (CRUD + imagen), para mantener el catálogo al día. | Validaciones de precio/stock/categoría; imagen solo JPG/PNG/GIF/WEBP verificada por firma. | RF-13 |

## Sprint 3 — Comprar

| HU | Historia | Criterio de aceptación | RF |
|---|---|---|---|
| HU-08 | Como cliente, quiero gestionar mi carrito, para armar mi compra antes de pagar. | Cantidades ≤ stock; máx 10 productos distintos; totales recalculados en servidor. | RF-07 |
| HU-09 | Como cliente, quiero aplicar un cupón, para pagar menos. | Vigencia, 1 uso por cliente, regla anti-envío (D4); descuento persistido con el pedido. | RF-08 |
| HU-10 | Como cliente, quiero confirmar mi pedido, para que me despachen la compra. | Transacción única: pedido + ítems + stock + cupón; si algo falla no queda nada. | RF-09 |
| HU-11 | Como cliente, quiero ver mi historial de pedidos, para seguir el estado de mis compras. | Cada pedido con ítems, montos, estado y dirección. | RF-10 |
| HU-12 | Como cliente, quiero cancelar un pedido pendiente, para deshacer una compra a tiempo. | Solo PENDIENTE; repone stock y libera cupón; sin efectos si ya no aplica. | RF-11 |
| HU-13 | Como cliente con daltonismo, quiero ajustar los colores y la lectura por voz, para usar la tienda sin barreras. | Preferencias persistentes por cliente. | RF-12 |

## Sprint 4 — Administrar

| HU | Historia | Criterio de aceptación | RF |
|---|---|---|---|
| HU-14 | Como admin, quiero ver un dashboard del negocio, para decidir con datos reales. | Stats del periodo sin datos inventados; ingresos solo de ventas con comprobante. | RF-16 |
| HU-15 | Como admin, quiero despachar pedidos cambiando su estado, para reflejar la operación real. | Máquina de estados D1; estados inválidos rechazados; nunca "éxito" a ciegas. | RF-15 |
| HU-16 | Como admin, quiero emitir comprobantes al confirmar la venta, para tener respaldo contable. | 1 comprobante por pedido (idempotente); registra quién confirmó; anulado si luego se cancela. | RF-15, D5 |
| HU-17 | Como admin, quiero cancelar pedidos pendientes o confirmados, para revertir ventas con los efectos completos. | Transaccional: stock + cupón + comprobante (D2), idéntico a la cancelación del cliente. | RF-11 |
| HU-18 | Como admin, quiero consultar clientes con su actividad, para conocer a mi clientela. | Resumen por cliente con total gastado real y distintivo VIP ≥ S/400. | RF-14 |
| HU-19 | Como visitante, quiero consultar al asistente IA, para resolver dudas de stock y productos. | Respuestas vía n8n sin exponer datos privados. | RF-17 |
