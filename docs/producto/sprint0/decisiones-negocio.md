# Sprint 0 — Decisiones de negocio (la verdad intendada)

> Este documento **decide** el comportamiento del sistema. Donde el código actual difiere,
> gana este documento; la brecha es un bug a corregir (ver `AUDITORIA.md` en
> `output/refactor-2026/`). Nada aquí describe bugs como si fueran requisitos.

---

## D1 — Ciclo de estados de un pedido (máquina de estados)

Estados válidos: `PENDIENTE → CONFIRMADO → ENVIADO → ENTREGADO` y `CANCELADO`.

Transiciones permitidas (y solo estas):

| Desde | Hacia | Quién |
|---|---|---|
| PENDIENTE | CONFIRMADO | Administrador |
| PENDIENTE | CANCELADO | Cliente o Administrador |
| CONFIRMADO | ENVIADO | Administrador |
| CONFIRMADO | CANCELADO | **Solo Administrador** |
| ENVIADO | ENTREGADO | Administrador |

Reglas:
- No hay transiciones hacia atrás (un ENVIADO no vuelve a CONFIRMADO).
- Un pedido ENVIADO o ENTREGADO **no puede cancelarse**: la mercadería ya salió.
- Un estado intermedio omitido es válido hacia adelante (el admin puede marcar ENVIADO → ENTREGADO, o saltar PENDIENTE → ENVIADO si el flujo operativo lo pide); lo prohibido es cancelar tarde y retroceder.
- Todo cambio de estado se hace contra el enum `Estado`; un valor no reconocido se rechaza con error, no se "acepta a ciegas" (auditoría #3).

Diagrama de la máquina de estados (quién dispara cada transición):

```mermaid
stateDiagram-v2
    [*] --> PENDIENTE : confirmar carrito (RF-09)

    PENDIENTE --> CONFIRMADO : confirmar venta
    PENDIENTE --> CANCELADO : cancelar
    CONFIRMADO --> ENVIADO : despachar
    CONFIRMADO --> CANCELADO : cancelar
    ENVIADO --> ENTREGADO : marcar entrega

    ENTREGADO --> [*]
    CANCELADO --> [*]

    note right of PENDIENTE
        Hacia CONFIRMADO: Administrador
        Hacia CANCELADO: Cliente o Administrador
    end note

    note right of CONFIRMADO
        Hacia ENVIADO: Administrador
        Hacia CANCELADO: solo Administrador
    end note

    note right of ENVIADO
        Hacia ENTREGADO: Administrador
        ENVIADO y ENTREGADO no se cancelan
    end note

    note left of CANCELADO
        Cancelar es transaccional (D2):
        repone stock, libera cupón,
        anula comprobante
    end note

    note left of PENDIENTE
        Sin retrocesos. Omitir un estado
        intermedio hacia adelante es válido;
        lo prohibido es cancelar tarde
    end note
```

## D2 — Cancelación (un solo concepto, cliente y admin)

Cancelar un pedido es **una sola operación transaccional** que hace, siempre, todo esto junto:

1. Marca el pedido como `CANCELADO` (solo si su estado actual lo permite, ver D1).
2. **Repone el stock** de cada ítem al inventario.
3. **Libera el cupón** usado (el cliente puede volver a usarlo).
4. **Anula el comprobante** si existía (se elimina; deja de contar como ingreso en reportes).

Reglas:
- Si la cancelación no aplica (pedido inexistente, ajeno, o en estado no cancelable), **no se toca** stock, cupones ni comprobantes, y se informa el rechazo.
- Reintentar una cancelación sobre un pedido ya cancelado es un no-op: el stock no se infla dos veces.
- El **cliente** solo cancela sus propios pedidos en `PENDIENTE`.
- El **admin** puede cancelar además pedidos `CONFIRMADO` (con anulación de comprobante).

*Brecha conocida:* hoy `cambiarEstado(→CANCELADO)` del admin no repone stock ni libera cupón (auditoría #2). Ese es el bug que esta decisión manda a matar.

Diagrama del flujo de cancelación transaccional:

```mermaid
flowchart TD
    IN(["Cancelar pedido<br/>(Cliente o Admin)"]) --> V1{"¿Pedido existe y es<br/>propio / con permiso?"}
    V1 -- "No" --> R(["Rechazo informado: no se toca<br/>stock, cupones ni comprobantes"])
    V1 -- "Sí" --> V2{"¿Estado actual?"}
    V2 -- "Ya CANCELADO" --> NOP(["No-op:<br/>el stock no se infla dos veces"])
    V2 -- "No cancelable<br/>(ENVIADO, ENTREGADO, o<br/>CONFIRMADO siendo cliente)" --> R
    V2 -- "Cancelable: cliente solo PENDIENTE;<br/>admin PENDIENTE o CONFIRMADO" --> TX(("Una sola transacción"))
    TX --> A["Marcar el pedido CANCELADO"]
    TX --> B["Repone el stock de<br/>cada ítem al inventario"]
    TX --> C["Libera el cupón usado<br/>(elimina el registro de uso)"]
    TX --> D["Anula el comprobante<br/>si existía"]
    A & B & C & D --> OK(["Cancelación confirmada"])
```

## D3 — Regla de envío

- **Umbral de envío gratis:** `S/ 30.00`, medido sobre `subtotal − descuento`.
- **Costo de envío:** `S/ 10.00` cuando no se alcanza el umbral.
- `total = subtotal − descuento + envío`.
- Regla anti-abuso del cupón: si el subtotal ya alcanzaba el envío gratis pero el descuento deja el neto por debajo de S/30, el cupón **se rechaza** (pagaría más por el envío que sin cupón).

Estos números son **requisito de negocio** y viven como constantes nombradas compartidas (`ENVIO_GRATIS_DESDE`, `COSTO_ENVIO`), no números mágicos repetidos en Java y JS.

## D4 — Cupones (códigos promocionales)

- **Tipos:** `PORCENTAJE` (1–100 %, descuento redondeado a céntimos) o `MONTO_FIJO` (nunca mayor que el subtotal).
- **Vigencia:** `fecha_expiracion` inclusive el día de expiración, en zona `America/Lima`. Sin fecha = sin vencimiento.
- **Límite de uso:** un código es usable **una vez por cliente** (clave `codigo + cliente_id`). El uso se registra en la misma transacción del pedido: si el pedido falla, el cupón no se consume.
- **Estado:** un código inactivo (`activo = 0`) se rechaza aunque haya sido válido antes.
- **Liberación:** al cancelar el pedido que lo usó, el registro de uso se elimina (ver D2).

## D5 — Comprobante (el punto donde la compra se vuelve venta)

- Un pedido es la **intención de compra**; un comprobante es la **venta realizada**.
- Se emite **una sola vez**, en la primera transición hacia un estado de venta confirmada (`CONFIRMADO`, `ENVIADO` o `ENTREGADO`), si aún no existía (único por pedido).
- Datos: tipo `BOLETA` (default) o `FACTURA`, serie `B001`, correlativo `B001-000NNN`, `monto = total del pedido`, administrador que confirmó.
- Los **reportes de ingresos** cuentan solo pedidos con comprobante; un PENDIENTE o CANCELADO nunca es ingreso.
- Al cancelar un pedido con comprobante, el comprobante se anula en la misma transacción (D2).

## D6 — Stock

- El stock se **reserva al crear el pedido** (descuento transaccional). No hay backorders.
- Si algún ítem supera el stock disponible, **todo el pedido se revierte**: no queda fila en `pedidos`, ni ítems, ni uso de cupón, y el stock queda intacto.
- Umbral de **stock bajo** (aviso visual): menos de 5 unidades.
- No hay reserva temporal: el stock pasa del inventario al pedido en el checkout, y solo vuelve por cancelación.

Diagrama del checkout transaccional (RF-09 / D6):

```mermaid
flowchart TD
    IN(["Confirmar pedido<br/>(checkout)"]) --> TX(("Una sola transacción"))
    TX --> P["Crear pedido con ID único<br/>PED-… en estado PENDIENTE"]
    TX --> I["Registrar pedido_items con<br/>precio_unitario congelado"]
    TX --> S["Reservar stock:<br/>descontar cada ítem"]
    TX --> C["Registrar el uso del cupón<br/>si fue aplicado"]
    S -- "Algún ítem supera el<br/>stock disponible" --> RB
    C -- "Cupón inválido<br/>o ya usado" --> RB
    P & I --> OK
    S -- "OK" --> OK
    C -- "OK" --> OK
    RB(["Rollback total: no queda fila en pedidos,<br/>ni ítems, ni uso de cupón; stock intacto"])
    OK(["Commit: pedido creado<br/>con el stock reservado"])
```

## Constantes de negocio (fuente única)

| Constante | Valor | Significado |
|---|---|---|
| `ENVIO_GRATIS_DESDE` | 30.00 | Umbral de envío gratis sobre `subtotal − descuento` |
| `COSTO_ENVIO` | 10.00 | Costo de envío bajo el umbral |
| `MAX_ITEMS_CARRITO` | 10 | Máximo de productos distintos en el carrito |
| `VIP_UMBRAL` | 400.00 | Cliente VIP: total gastado (ventas con comprobante) ≥ S/400 |
| `STOCK_BAJO` | 5 | Aviso de stock bajo bajo ese número de unidades |
| `MAX_INTENTOS_LOGIN` | 5 | Intentos fallidos antes del bloqueo |
| `BLOQUEO_LOGIN_MS` | 120 000 | Duración del bloqueo: 2 minutos |
