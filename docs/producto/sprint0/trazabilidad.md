# Sprint 0 — Matriz de trazabilidad

> HU ↔ RF ↔ Caso de uso ↔ cobertura de pruebas. **Estado FINAL (tras el
> refactor 2026, Fase 5)**: todo lo planificado en Fases 1-2 existe y corre.

| HU | RF | Caso de uso | Test que lo cubre (estado final) |
|---|---|---|---|
| HU-01 | RF-01 | CU-V-03 | RegistroServlet: límites y rechazos en humo IT-01 |
| HU-02 | RF-02 | CU-V-04 | `rf02-login-tests.sh` (62 checks), `ClienteDAOLoginTest`, `AdministradorDAOLoginTest` |
| HU-03 | RF-03 | CU-V-04 | `rf03-bloqueo-tests.sh` (29), `ControlIntentosLoginTest` |
| HU-04 | RF-04 | CU-C-07 | humo `http-tests.sh` (114) |
| HU-05 | RF-05 | CU-V-01 | humo (catálogo real, demo fuera desde F2) |
| HU-06 | RF-06 | CU-V-02 | humo (búsqueda) |
| HU-07 | RF-13 | CU-A-02 | humo IT-04 (CRUD con validaciones) + **IT-08 (subida de imagen con firma binaria)** |
| HU-08 | RF-07 | CU-C-01 | **F1: `PedidoDAODineroTest` crear con stock insuficiente → rollback total**; límites de carrito en humo |
| HU-09 | RF-08 | CU-C-02 | **F1: `CodigoPromoDAOValidarTest`** (vigencia, límite, anti-envío, vacío) |
| HU-10 | RF-09 | CU-C-03 | **F1: `PedidoDAODineroTest`** checkout transaccional + cupón ya usado → rollback |
| HU-11 | RF-10 | CU-C-04 | humo + **F4: `ReporteDAOTest.listarPedidos`** (DTO completo) |
| HU-12 | RF-11 | CU-C-05 | **F1: `PedidoDAODineroTest` cancelar cliente → repone stock, libera cupón** + rechazos (ajeno, confirmado) |
| HU-13 | RF-12 | CU-C-06 | **F4: humo IT-08** (guardar preferencia, persistencia BD, tipo inválido, anónimo sin perfil) |
| HU-14 | RF-16 | CU-A-01, CU-A-07 | **F4: humo IT-08** (ReporteServlet 4 periodos, stats D5) + **`ReporteDAOTest`** (6 tests) |
| HU-15 | RF-15 | CU-A-04 | **F1: cambiarEstado admin ≡ cancelar cliente (D2)** + **estado inválido/inexistente/ENVIADO rechazados**; QA-S4-03 (61) |
| HU-16 | RF-15, D5 | CU-A-05 | **F1: CONFIRMADO emite 1 comprobante, no duplica**; stats D5 en IT-08 |
| HU-17 | RF-11 | CU-A-06 | **F1: cancelar admin (verde desde F2)** — mismos efectos D2 que el cliente |
| HU-18 | RF-14 | CU-A-03 | humo (directorio clientes, VIP) |
| HU-19 | RF-17 | CU-V-05, CU-S-01/02 | **F4: humo IT-08** (chat passthrough con/sin sesión; webhook n8n verificado vivo) |

Diagrama de la cadena de trazabilidad del flujo de dinero (los 4 tests existen y estan verdes desde F2):

```mermaid
flowchart LR
    subgraph HU["Historias de usuario"]
        direction TB
        H10["HU-10 Confirmar pedido"]
        H16["HU-16 Emitir comprobantes"]
        H12["HU-12 Cancelar (cliente)"]
        H17["HU-17 Cancelar (admin)"]
    end
    subgraph RF["Requerimientos"]
        direction TB
        R09["RF-09 Checkout"]
        R15["RF-15 Pedidos y comprobantes"]
        R11["RF-11 Cancelar pedido"]
    end
    subgraph CU["Casos de uso"]
        direction TB
        C03["CU-C-03 Confirmar pedido"]
        A05["CU-A-05 Emitir comprobante"]
        C05["CU-C-05 Cancelar pendiente"]
        A06["CU-A-06 Cancelar pedido"]
    end
    subgraph TEST["Tests del flujo de dinero (F1-F2)"]
        direction TB
        T1["Checkout transaccional:<br/>pedido + stock + cupón"]
        T2["CONFIRMADO emite 1 comprobante,<br/>no duplica"]
        T3["Cancelar cliente: repone stock,<br/>libera cupón"]
        T4["Cancelar admin = cancelar cliente<br/>(mismos efectos D2)"]
    end

    H10 --> R09 --> C03 --> T1
    H16 --> R15 --> A05 --> T2
    H12 --> R11 --> C05 --> T3
    H17 --> R11
    R11 --> A06 --> T4
    C05 -. "mismo caso de negocio (D2)" .- A06
```

## Trazabilidad RNF (estado final)

| RNF | Vigilado por | Estado |
|---|---|---|
| RNF-01 (BCrypt) | tests DAO login | ✓ cubierto |
| RNF-02 (RBAC) | `rf02-login-tests.sh` + AuthFilter | ✓ cubierto |
| RNF-03 (XSS) | `HtmlUtilTest` + greps de auditoría de fase | ✓ cubierto |
| RNF-04 (SQLi) | revisión + PreparedStatement en 100% de consultas | ✓ cubierto |
| RNF-05 (error-page) | `web.xml` + error.jsp (auditor F2) | ✓ cubierto |
| RNF-06 (rendimiento) | JMeter re-medido en F3 y F5; pool nativo JNDI | ✓ referencia vigente |
| RNF-09 (dinero transaccional) | **F1: red completa** + logging JUL desde F4 | ✓ cubierto |
