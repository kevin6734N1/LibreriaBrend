# Glosario del negocio

- **Pedido:** intención de compra de un cliente; nace en `PENDIENTE` al confirmar el carrito. No es una venta.
- **Estado del pedido:** valor del enum (`PENDIENTE`, `CONFIRMADO`, `ENVIADO`, `ENTREGADO`, `CANCELADO`) con transiciones regladas (D1). Nada de estados de texto libre.
- **Venta confirmada:** pedido que pasó a `CONFIRMADO`, `ENVIADO` o `ENTREGADO`; el único momento en que emite comprobante y cuenta como ingreso.
- **Comprobante:** respaldo contable de una venta (BOLETA o FACTURA, serie `B001-000NNN`). Único por pedido. Se anula si el pedido se cancela después.
- **Cancelar:** operación transaccional única: marcar `CANCELADO` + reponer stock + liberar cupón + anular comprobante. Mismo concepto para cliente y admin (D2).
- **Cupón (código promocional):** descuento PORCENTAJE o MONTO_FIJO, con vigencia (inclusive el día de expiración, zona Lima), estado activo y límite de un uso por cliente. Se libera al cancelar el pedido que lo usó.
- **Stock:** unidades disponibles de un producto. Se reserva al crear el pedido (sin backorders) y solo vuelve por cancelación.
- **Stock bajo:** aviso visual cuando quedan menos de 5 unidades.
- **Carrito:** selección de ítems en sesión del cliente; máximo 10 productos distintos; cantidades limitadas por stock.
- **Regla de envío:** gratis si `subtotal − descuento ≥ S/30`; si no, cuesta S/10 (D3).
- **Cliente VIP:** distintivo del directorio admin cuando el total gastado en ventas con comprobante alcanza S/400.
- **Bloqueo de cuenta:** tras 5 intentos de login fallidos consecutivos, 2 minutos sin poder reintentar (RF-03).
- **Dashboard:** vista resumen del panel admin con métricas reales del periodo.
- **Visitante:** cualquier persona sin sesión; solo ve catálogo, búsqueda y chat.
- **AuthFilter:** filtro central que decide por rol (`CLIENTE`/`ADMINISTRADOR`) qué recursos son privados.
- **n8n:** orquestador externo de asistentes IA; el sistema solo expone proxies HTTP a él.
- **BaseDatosPruebas / fixtures:** esquema `libreria_brenda_test` + datos controlados sobre los que corren los tests DAO y la CI.
