# Casos de uso por actor

> Actores: **Visitante** (sin sesión), **Cliente** (autenticado), **Administrador**,
> **Sistema externo** (orquestación n8n). Los IDs son estables y ligan con
> [requisitos.md](requisitos.md) y con los sprints en que se entregaron.

> Cada capacidad tiene su verificación en el README del sprint correspondiente:
> [01 Identidad](../sprints/01-identidad/README.md), [02 Catálogo](../sprints/02-catalogo/README.md),
> [03 Compra](../sprints/03-compra/README.md) y [04 Administración](../sprints/04-administracion/README.md).

## Visitante

| ID | Caso de uso | Descripción |
|---|---|---|
| CU-V-01 | Explorar catálogo | Ver productos activos con precio, imagen, categoría y stock sin iniciar sesión. |
| CU-V-02 | Buscar / filtrar productos | Filtrar el catálogo por texto o categoría. |
| CU-V-03 | Registrarse | Crear cuenta de cliente con datos válidos y únicos (RF-01). |
| CU-V-04 | Iniciar sesión | Autenticarse como cliente o admin; con bloqueo tras 5 fallos (RF-02, RF-03). |
| CU-V-05 | Consultar al asistente | Chatear con el asistente IA sobre productos y stock (RF-17). |

## Cliente

| ID | Caso de uso | Descripción |
|---|---|---|
| CU-C-01 | Gestionar carrito | Agregar/quitar ítems y ajustar cantidades con recálculo de servidor (RF-07). |
| CU-C-02 | Aplicar cupón | Validar y aplicar un código promocional al carrito (RF-08, D4). |
| CU-C-03 | Confirmar pedido | Checkout transaccional con reserva de stock (RF-09, D6). |
| CU-C-04 | Ver historial de pedidos | Consultar sus pedidos con detalle de ítems (RF-10). |
| CU-C-05 | Cancelar pedido pendiente | Cancelar su pedido PENDIENTE con reposición de stock y liberación de cupón (RF-11, D2). |
| CU-C-06 | Configurar accesibilidad | Elegir modo de daltonismo y lectura por voz (RF-12). |
| CU-C-07 | Cerrar sesión | Invalidar su sesión (RF-04). |

Diagrama de casos de uso — Visitante y Cliente:

```mermaid
flowchart LR
    VIS(("Visitante"))
    CLI(("Cliente"))

    subgraph SIS["Sistema Web – Librería Brenda"]
        direction TB
        CU1(["CU-V-01<br/>Explorar catálogo"])
        CU2(["CU-V-02<br/>Buscar / filtrar productos"])
        CU3(["CU-V-03<br/>Registrarse"])
        CU4(["CU-V-04<br/>Iniciar sesión"])
        CU5(["CU-V-05<br/>Consultar al asistente"])
        CC1(["CU-C-01<br/>Gestionar carrito"])
        CC2(["CU-C-02<br/>Aplicar cupón"])
        CC3(["CU-C-03<br/>Confirmar pedido"])
        CC4(["CU-C-04<br/>Ver historial de pedidos"])
        CC5(["CU-C-05<br/>Cancelar pedido pendiente"])
        CC6(["CU-C-06<br/>Configurar accesibilidad"])
        CC7(["CU-C-07<br/>Cerrar sesión"])
        BLQ(["Bloquear 2 min tras<br/>5 intentos fallidos (RF-03)"])
        CHK(["Reservar stock, registrar ítems<br/>y cupón en una transacción (D6)"])
        EFF(["Efectos de D2: repone stock,<br/>libera cupón, anula comprobante"])
    end

    VIS --- CU1
    VIS --- CU2
    VIS --- CU3
    VIS --- CU4
    VIS --- CU5
    CLI --- CC1
    CLI --- CC2
    CLI --- CC3
    CLI --- CC4
    CLI --- CC5
    CLI --- CC6
    CLI --- CC7

    BLQ -. "«extend»" .-> CU3
    BLQ -. "«extend»" .-> CU4
    CC3 -. "«include»" .-> CC2
    CC3 -. "«include»" .-> CHK
    CC5 -. "«include»" .-> EFF
```

## Administrador

| ID | Caso de uso | Descripción |
|---|---|---|
| CU-A-01 | Ver dashboard | Métricas resumidas del negocio en el panel (RF-16). |
| CU-A-02 | Gestionar productos | CRUD con validaciones y subida de imagen segura (RF-13). |
| CU-A-03 | Consultar directorio de clientes | Ver clientes con resumen de actividad y distintivo VIP (RF-14). |
| CU-A-04 | Despachar pedidos | Listar (paginado) y avanzar estados según D1 (RF-15). |
| CU-A-05 | Emitir comprobante | Al confirmar venta, emisión idempotente de Boleta/Factura (D5). |
| CU-A-06 | Cancelar pedido | Cancelar PENDIENTE o CONFIRMADO con los efectos completos de D2. |
| CU-A-07 | Consultar reportes | Ingresos, top productos/clientes, ventas por categoría y día (RF-16). |
| CU-A-08 | Chat de soporte | Canal propio con el asistente n8n (RF-17). |

## Sistema externo (n8n)

| ID | Caso de uso | Descripción |
|---|---|---|
| CU-S-01 | Responder consultas del chat | Recibe mensajes del widget, consulta stock/productos y responde al cliente (caja negra vía proxies HTTP propios). |
| CU-S-02 | Asistir al panel admin | Canal de soporte para el administrador (RF-17). |

Diagrama de casos de uso — Administrador y Sistema externo:

```mermaid
flowchart LR
    ADM(("Administrador"))
    N8N(("Sistema externo n8n"))

    subgraph SIS["Sistema Web – Librería Brenda"]
        direction TB
        A1(["CU-A-01<br/>Ver dashboard"])
        A2(["CU-A-02<br/>Gestionar productos"])
        A3(["CU-A-03<br/>Directorio de clientes"])
        A4(["CU-A-04<br/>Despachar pedidos"])
        A5(["CU-A-05<br/>Emitir comprobante"])
        A6(["CU-A-06<br/>Cancelar pedido"])
        A7(["CU-A-07<br/>Consultar reportes"])
        A8(["CU-A-08<br/>Chat de soporte"])
        S1(["CU-S-01<br/>Responder consultas del chat"])
        S2(["CU-S-02<br/>Asistir al panel admin"])
        EFF(["Efectos completos de D2:<br/>stock, cupón y comprobante"])
    end

    ADM --- A1
    ADM --- A2
    ADM --- A3
    ADM --- A4
    ADM --- A5
    ADM --- A6
    ADM --- A7
    ADM --- A8
    N8N --- S1
    N8N --- S2

    A4 -. "«include»" .-> A5
    A6 -. "«include»" .-> EFF
```

## Relaciones clave

- CU-V-03 (registrarse) y CU-V-04 (login) **extienden** el bloqueo temporal (RF-03).
- CU-C-03 (checkout) **incluye** la validación de cupón (CU-C-02) cuando hay código.
- CU-A-04 (despachar) **incluye** la emisión de comprobante (CU-A-05) al pasar a venta confirmada.
- CU-C-05 y CU-A-06 son **el mismo caso de negocio** (cancelación transaccional), con distinto permiso de estado (D2).
