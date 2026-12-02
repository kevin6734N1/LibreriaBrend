# Sprint 3 — Compra

Objetivo: el corazón del negocio. Carrito con totales calculados en el servidor, cupones,
checkout atómico, historial, cancelación con reposición y preferencias de accesibilidad.

## Historias

| HU | Historia | Criterio de aceptación | RF |
|---|---|---|---|
| HU-08 | Como cliente, quiero gestionar mi carrito, para armar mi compra antes de pagar. | Cantidades ≤ stock; máximo 10 productos distintos; subtotal, envío y total recalculados en el servidor. | RF-07 |
| HU-09 | Como cliente, quiero aplicar un cupón, para pagar menos. | Vigencia (inclusive el día de expiración, zona Lima), un uso por cliente, regla anti-envío (D4). | RF-08 |
| HU-10 | Como cliente, quiero confirmar mi pedido, para que me despachen la compra. | Una transacción: pedido + ítems + stock + cupón; si algo falla no queda nada (D6). | RF-09 |
| HU-11 | Como cliente, quiero ver mi historial de pedidos, para seguir el estado de mis compras. | Cada pedido con ítems, montos, estado, dirección y método de pago. | RF-10 |
| HU-12 | Como cliente, quiero cancelar un pedido pendiente, para deshacer una compra a tiempo. | Solo `PENDIENTE`; repone stock, libera cupón y anula comprobante (D2); no-op si ya no aplica. | RF-11 |
| HU-13 | Como cliente con daltonismo, quiero ajustar colores y lectura por voz, para usar la tienda sin barreras. | Preferencias persistidas por cliente y aplicadas al volver. | RF-12 |

## Piezas del sistema

| Pieza | Archivo |
|---|---|
| Carrito, checkout, cupón y cancelación | `src/libreria/servlets/PedidoServlet.java` |
| Transacciones de dinero | `src/libreria/dao/PedidoDAO.java` |
| Cupones | `src/libreria/dao/CodigoPromoDAO.java`, `CodigoPromoInvalidoException.java` |
| Stock insuficiente | `src/libreria/dao/StockInsuficienteException.java` |
| Modelo del pedido | `src/libreria/models/Pedido.java` (identificador único, totales) |
| Accesibilidad | `src/libreria/servlets/PreferenciaAccesibilidadServlet.java`, `PreferenciaAccesibilidadDAO.java` |
| Vistas | `WebContent/carrito.jsp`, `WebContent/pedidos.jsp`, `WebContent/js/util.js` |
| Reglas y constantes | `src/libreria/util/NegocioConstantes.java` |

Acciones de `PedidoServlet`: `validarPromo` (valida el cupón sin consumirlo), `guardarDB`
(checkout), `cancelarPedido` (cliente) y `cambiarEstado` (admin, ver Sprint 4).

### Las tres reglas que sostienen el dinero

1. **El navegador no decide precios.** El servidor recalcula subtotal, descuento, envío y total
   en cada cambio; lo que llega del carrito son cantidades, no importes.
2. **Todo o nada.** `PedidoDAO.crear` abre una transacción, inserta pedido e ítems, descuenta
   stock y registra el uso del cupón. Ante cualquier fallo, *rollback* completo y stock intacto.
3. **Cancelar es una sola operación.** Reponer stock, liberar el cupón y anular el comprobante
   ocurren en la misma transacción; si el pedido ya estaba cancelado, no se toca nada.

Detalle de las reglas D2, D3, D4 y D6 en
[../../producto/decisiones.md](../../producto/decisiones.md).

## Cómo se verifica

| Prueba | Qué cubre |
|---|---|
| `test/libreria/dao/PedidoDAODineroTest.java` | Checkout con stock insuficiente → rollback total; cupón ya usado → rollback; cancelación cliente con reposición y liberación; cancelación admin equivalente; comprobante único e idempotente; estados inválidos rechazados. |
| `test/libreria/dao/CodigoPromoDAOValidarTest.java` | Vigencia, límite de un uso por cliente, regla anti-envío, código vacío o inactivo. |
| `test/libreria/models/PedidoTest.java`, `CodigoPromoTest.java` | Cálculo de totales y redondeo de descuentos. |
| `test/libreria/dao/ClienteDAOPedidosTest.java` | Historial de pedidos del cliente contra la base de pruebas. |
| `test/integration/http-tests.sh` | Carrito, cupón, checkout, pedidos propios, cancelación y preferencias de accesibilidad sobre Tomcat. |
| `docs/diagramas/arquitectura.html` §6 | Diagramas de secuencia de checkout y cancelación. |

```bash
DB_HOST=127.0.0.1 DB_PORT=3306 DB_NAME=libreria_brenda_test \
DB_USER=root DB_PASSWORD=tu_clave bash test/run-junit-tests.sh
```

## Límite conocido

El carrito vive en la sesión: si el cliente abre dos pestañas, cada una mantiene su propia
selección y la última escritura gana. No hay reserva temporal de stock (D6): el stock se
descuenta al confirmar, así que dos clientes pueden competir por la última unidad y el segundo
recibe el rechazo con *rollback*.
