# Sprint 0 — Refactorización 2026

El sistema funcionaba, pero no era seguro ni verificable: cualquiera podía abrir el panel
administrativo escribiendo la URL, cada consulta abría una conexión nueva al motor, la
cancelación del administrador no devolvía stock ni liberaba cupones, y el flujo de dinero no
tenía pruebas. Este sprint no agregó funcionalidades nuevas: **dejó el sistema en un estado
que se puede defender**, y es la base sobre la que se leen los sprints 1 a 4.

Rama del trabajo: `refactor/fase-2-seguridad-bugs` (historial completo en Git).

## Qué se encontró

| Hallazgo | Consecuencia real |
|---|---|
| Ningún control de rol en las páginas del panel | `admin.jsp`, `clientes.jsp` (DNI, teléfono y dirección de todos los clientes) y `reportes.jsp` se servían a cualquiera con la URL, con o sin sesión. |
| Conexión física nueva por consulta | Bajo carga se acumularon 15.698 sockets en `TIME_WAIT`, se agotó el rango de puertos y el sistema dejó de responder con `CommunicationsException`. |
| Cancelación del admin incompleta | Cambiaba el estado a `CANCELADO` sin reponer stock ni liberar el cupón: el inventario quedaba inflado y el cupón perdido. |
| Identificador de pedido por reloj | Dos checkouts en el mismo milisegundo chocaban en la clave primaria; el servidor lo reportaba como error de negocio. |
| Panel de pedidos sin paginación | Con 2.485 pedidos generaba 3,86 MB de HTML y p95 de 49 s; las dos únicas páginas con error en carga. |
| Sin pruebas del flujo de dinero | Nada impedía que un cambio en `PedidoDAO` rompiera stock, cupones o comprobantes. |
| Texto dinámico sin escapar y codificación mixta | Riesgo de XSS y acentos corruptos (*mojibake*) en varias vistas. |

## Qué se hizo

1. **Red de seguridad primero.** Pruebas de caracterización sobre el flujo de dinero
   (checkout, cupón, cancelación cliente/admin, comprobante único) y sobre login, antes de
   tocar la implementación.
2. **Seguridad.** `AuthFilter` como único punto de RBAC (`CLIENTE`/`ADMINISTRADOR`), rotación
   del ID de sesión al autenticar, bloqueo tras 5 intentos fallidos, `error-page` 500 y
   escapado obligatorio en Java (`HtmlUtil`) y JavaScript (`escaparHtml`).
3. **Infraestructura.** Sustitución del pool casero por el **pool nativo de Tomcat (JNDI)**;
   `ConexionBD` conserva la misma API y cae a `DriverManager` fuera del contenedor.
4. **Vistas y datos.** Vistas de panel servidas solo por sus servlets, fragmentos compartidos
   (`navbar.jspf`, `admin-sidebar.jspf`), DTOs tipados (`PedidoResumen`, `Reportes.*`) en lugar
   de `Map` crudos y paginación real en el panel (`LIMIT ?/OFFSET ?`).
5. **Documentación.** Requisitos, decisiones de negocio (D1–D6), casos de uso, modelo de datos
   y esta organización por sprints, con la arquitectura en formato arc42.

## Antes y después

| Área | Antes | Ahora |
|---|---|---|
| Acceso al panel | URL directa sin sesión | `AuthFilter` responde 302 a `login.jsp` o 401 JSON según el recurso |
| Conexiones | `DriverManager` por consulta | Pool JNDI acotado por Tomcat (37 conexiones con 45 hilos en la campaña) |
| Cancelar (admin) | Solo cambiaba el estado | Misma transacción que el cliente: stock + cupón + comprobante (D2) |
| ID de pedido | `System.currentTimeMillis()` | Secuencia monotónica; prueba con 1.600 pedidos en 64 hilos |
| Panel de pedidos | `listarTodos()` sin límite | Página fija de 20 con total; 36 KB y p95 de 275 ms en la re-medición |
| Dinero | Sin pruebas | 124 casos JUnit + 266 comprobaciones HTTP |
| Errores | Posible *stacktrace* al usuario | `error.jsp` + `error-page` 500/`Throwable` |
| Documentación | Dispersa en el ciclo de trabajo | Documento arc42 + un README por sprint |

## Cómo se comprueba que sigue en pie

```bash
# Suite JUnit sin base de datos
JUNIT_EXCLUDE='libreria\.dao\..*' bash test/run-junit-tests.sh

# Suite completa sobre la base de pruebas
DB_HOST=127.0.0.1 DB_PORT=3306 DB_NAME=libreria_brenda_test \
DB_USER=root DB_PASSWORD=tu_clave bash test/run-junit-tests.sh

# Suites HTTP con Tomcat arriba (contexto /LibreriaBrend)
BASE=http://localhost:8080/LibreriaBrend DB_NAME=libreria_brenda_test \
  bash test/integration/rf02-login-tests.sh
```

Resultados vigentes, cobertura y límites: [../../calidad/README.md](../../calidad/README.md).
Arquitectura resultante: [../../arquitectura.md](../../arquitectura.md).

## Lo que este sprint no hizo

- No agregó pagos reales, logística ni facturación electrónica.
- No llevó las suites HTTP a la CI (solo JUnit corre en GitHub Actions).
- No cerró la cobertura de ramas: queda en 41,66 % sobre las 41 clases de producción.
  La deuda abierta está listada en [../../arquitectura.md §11](../../arquitectura.md).
