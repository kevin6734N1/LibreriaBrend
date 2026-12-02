# Sprint 0 — Matriz de trazabilidad

> HU ↔ RF ↔ Caso de uso ↔ cobertura de pruebas. La columna de tests crece en Fase 1+;
> hoy registra lo que ya existe (RF02/RF03) y lo pendiente.

| HU | RF | Caso de uso | Test existente hoy | Test planificado (Fase 1/2) |
|---|---|---|---|---|
| HU-01 | RF-01 | CU-V-03 | — | F1: registro DAO (email/DNI únicos) |
| HU-02 | RF-02 | CU-V-04 | `rf02-login-tests.sh`, `ClienteDAOLoginTest`, `AdministradorDAOLoginTest` | — |
| HU-03 | RF-03 | CU-V-04 | `rf03-bloqueo-tests.sh`, `ControlIntentosLoginTest` | — |
| HU-04 | RF-04 | CU-C-07 | humo `http-tests.sh` | — |
| HU-05 | RF-05 | CU-V-01 | humo `http-tests.sh` | — |
| HU-06 | RF-06 | CU-V-02 | humo `http-tests.sh` | — |
| HU-07 | RF-13 | CU-A-02 | humo `http-tests.sh` | F1: validador producto; F2: imagen MIME |
| HU-08 | RF-07 | CU-C-01 | — | **F1: crear con stock insuficiente → rollback total** |
| HU-09 | RF-08 | CU-C-02 | — | **F1: cupón vigencia + límite de uso** |
| HU-10 | RF-09 | CU-C-03 | — | **F1: checkout transaccional (pedido+stock+cupón)** |
| HU-11 | RF-10 | CU-C-04 | — | — |
| HU-12 | RF-11 | CU-C-05 | — | **F1: cancelar cliente → repone stock, libera cupón** |
| HU-13 | RF-12 | CU-C-06 | — | — |
| HU-14 | RF-16 | CU-A-01, CU-A-07 | — | F2: reportes sin datos falsos |
| HU-15 | RF-15 | CU-A-04 | — | **F1: cambiarEstado admin ≡ cancelar cliente**; F2: Estado.valueOf + filas>0 |
| HU-16 | RF-15, D5 | CU-A-05 | — | **F1: CONFIRMADO emite 1 comprobante, no duplica** |
| HU-17 | RF-11 | CU-A-06 | — | **F1: cancelar admin → mismo resultado que cliente** |
| HU-18 | RF-14 | CU-A-03 | — | — |
| HU-19 | RF-17 | CU-V-05, CU-S-01/02 | — | caja negra (n8n externo) |

Diagrama de la cadena de trazabilidad del flujo de dinero (hoy sin tests; llegan en Fase 1):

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
    subgraph TEST["Tests planificados Fase 1"]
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

## Trazabilidad RNF

| RNF | Vigilado por | Estado hoy |
|---|---|---|
| RNF-01 (BCrypt) | tests DAO login | cubierto |
| RNF-02 (RBAC) | `rf02-login-tests.sh` | cubierto |
| RNF-03 (XSS) | — | **Fase 2** (auditoría #1) |
| RNF-04 (SQLi) | revisión + PreparedStatement | cubierto por convención; grep en Fase 2 |
| RNF-05 (error-page) | — | **Fase 2** (auditoría #4) |
| RNF-06 (rendimiento) | JMeter QA-S4-03 | referencia existe; re-medir en Fase 3 |
| RNF-09 (dinero transaccional) | — | **Fase 1** (red de seguridad) |
