# Sprint 0 — Modelo de entidades

> Fuente única de verdad: `database/schema_test.sql` (DDL idéntico en los 3 esquemas)
> + `src/libreria/models/`. Este modelo describe QUÉ existe, no el código que lo accede.

## Entidades y relaciones

| Entidad | Significado | Campos clave |
|---|---|---|
| `clientes` | Persona registrada; puede comprar. | id, dni (único), email (único), password_hash, activo |
| `administradores` | Usuario interno con panel; identificado por email y código de empleado únicos. | id, email (único), codigo_empleado (único), password_hash |
| `categorias` | Clasificación de productos (nombre único, ícono). | id, nombre |
| `productos` | Artículo vendible; pertenece a una categoría. | id, precio, stock, categoria_id (FK), activo, imagen, etiqueta |
| `pedidos` | Intención de compra de un cliente en un momento dado. | id (PK varchar `PED-…`), cliente_id (FK), estado (enum), subtotal, descuento, envio, total, direccion_entrega, metodo_pago |
| `pedido_items` | Líneas de un pedido: producto, cantidad y precio unitario congelado al comprar. | pedido_id (FK CASCADE), producto_id (FK), cantidad, precio_unitario |
| `codigos_promo` | Código de descuento (PORCENTAJE/MONTO_FIJO, valor > 0, % ≤ 100). | codigo (PK), tipo, valor, activo, fecha_expiracion |
| `codigos_promo_usos` | Registro de que un cliente usó un código en un pedido (PK codigo+cliente_id → 1 uso por cliente). | codigo (FK), cliente_id (FK CASCADE), pedido_id |
| `comprobantes` | Venta realizada; único por pedido (emisión idempotente, D5). | id (correlativo), pedido_id (único, FK CASCADE), tipo (BOLETA/FACTURA), serie, monto, administrador_id (FK) |
| `preferencias_accesibilidad` | Ajustes de daltonismo/lectura por cliente (1 a 1). | cliente_id (PK, FK CASCADE), tipo_daltonismo, lectura_voz_activa |

Vistas (solo lectura, alimentan reportes): `vista_clientes_resumen`, `vista_top_productos`,
`vista_ventas_categoria` — todas filtran ingresos por existencia de comprobante (D5).

Diagrama ER derivado de `database/schema_test.sql` (FK y cardinalidades reales del DDL):

```mermaid
erDiagram
    clientes {
        int id PK
        varchar dni UK
        varchar email UK
        varchar password_hash
        tinyint activo
    }
    administradores {
        int id PK
        varchar email UK
        varchar codigo_empleado UK
        varchar password_hash
    }
    categorias {
        int id PK
        varchar nombre UK
        varchar icono
    }
    productos {
        int id PK
        decimal precio
        int stock
        int categoria_id FK
        tinyint activo
        varchar imagen
        varchar etiqueta
    }
    pedidos {
        varchar id PK
        int cliente_id FK
        enum estado
        decimal subtotal
        decimal descuento
        decimal envio
        decimal total
        varchar direccion_entrega
        varchar metodo_pago
    }
    pedido_items {
        int id PK
        varchar pedido_id FK
        int producto_id FK
        int cantidad
        decimal precio_unitario
    }
    codigos_promo {
        varchar codigo PK
        enum tipo
        decimal valor
        tinyint activo
        date fecha_expiracion
    }
    codigos_promo_usos {
        varchar codigo PK, FK
        int cliente_id PK, FK
        varchar pedido_id
    }
    comprobantes {
        int id PK
        varchar pedido_id UK, FK
        enum tipo_comprobante
        varchar serie
        decimal monto
        int administrador_id FK
        datetime fecha_emision
    }
    preferencias_accesibilidad {
        int cliente_id PK, FK
        enum tipo_daltonismo
        tinyint lectura_voz_activa
    }

    clientes ||--o{ pedidos : "realiza"
    clientes ||--o| preferencias_accesibilidad : "configura"
    clientes ||--o{ codigos_promo_usos : "usa"
    administradores |o--o{ comprobantes : "emite"
    categorias ||--o{ productos : "clasifica"
    productos ||--o{ pedido_items : "se vende en"
    pedidos ||--|{ pedido_items : "contiene"
    pedidos ||--o| comprobantes : "respalda"
    codigos_promo ||--o{ codigos_promo_usos : "registra uso en"
```

## Reglas de integridad

- `pedido_items.precio_unitario` congela el precio al momento de la compra: editar un producto no reescribe la historia.
- `comprobantes` tiene FK a `pedidos` con ON DELETE CASCADE, pero **la cancelación no borra pedidos**: el pedido queda CANCELADO y el comprobante se anula explícitamente en la transacción (D2).
- `codigos_promo_usos` limita 1 uso por cliente y código a nivel de base de datos (PK), no solo en código.
- El pedido referencia al cliente por `cliente_id` (nunca por email); el email es solo credencial.

## Máquina de estados del pedido (D1)

PENDIENTE (nace) → CONFIRMADO → ENVIADO → ENTREGADO; rama CANCELADO desde PENDIENTE
(cliente/admin) y desde CONFIRMADO (solo admin). Ver [decisiones-negocio.md](decisiones-negocio.md).
