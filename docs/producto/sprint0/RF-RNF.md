# Sprint 0 — Matriz de Requerimientos (RF / RNF)

> Requisitos **estables bajo refactors**: describen QUÉ hace el sistema, no cómo.
> Numeración fija; las fases de refactor solo agregan o corrigen la columna de cobertura.
> Fuente de verdad de comportamiento: [decisiones-negocio.md](decisiones-negocio.md).

## Requerimientos Funcionales

| ID | Requerimiento | Detalle / criterio de aceptación | Actor |
|---|---|---|---|
| RF-01 | Registrarse como cliente | Nombres, apellidos, DNI (8 dígitos), email (formato válido, único), teléfono, dirección y contraseña (mín. 8 caracteres) obligatorios; email y DNI no repetibles. | Visitante |
| RF-02 | Iniciar sesión | Cliente y admin se autentican con email + contraseña (BCrypt); sesión creada con rol; el ID de sesión se **regenera** tras login/registro (anti fijación de sesión). | Visitante / Admin |
| RF-03 | Bloqueo por fuerza bruta | Tras 5 intentos fallidos consecutivos, la cuenta se bloquea 2 minutos; el sistema informa el tiempo restante; el bloqueo expira solo. | Sistema |
| RF-04 | Cerrar sesión | Invalida la sesión actual y redirige al catálogo público. | Cliente / Admin |
| RF-05 | Explorar catálogo público | Lista productos activos con imagen, precio, categoría y stock; visitante puede ver sin sesión. | Visitante |
| RF-06 | Buscar y filtrar productos | Búsqueda por nombre/descripción y filtro por categoría; resultados solo productos activos. | Visitante |
| RF-07 | Gestionar carrito | Agregar/quitar ítems, cambiar cantidades (limitadas por stock), máximo 10 productos distintos; subtotal, envío (D3) y total recalculados **en el servidor** en cada cambio. | Cliente |
| RF-08 | Aplicar cupón | Valida existencia, estado activo, vigencia (inclusive, zona Lima), uso previo del cliente y regla anti-envío (D4); el descuento se registra con el pedido. | Cliente |
| RF-09 | Confirmar pedido (checkout) | Crea pedido con ID único (`PED-…`), reserva stock, registra ítems y uso de cupón **en una sola transacción** (D6); falla total → no queda rastro ni stock tocado. | Cliente |
| RF-10 | Ver historial de pedidos | El cliente ve sus pedidos con ítems, montos, estado, dirección y método de pago. | Cliente |
| RF-11 | Cancelar pedido | Cliente: solo sus `PENDIENTE`. Admin: también `CONFIRMADO`. Siempre transaccional: repone stock + libera cupón + anula comprobante (D2); rechazo informado sin efectos. | Cliente / Admin |
| RF-12 | Preferencias de accesibilidad | Por cliente: tipo de daltonismo (ninguno/protanopia/deuteranopia/tritanopia) y lectura por voz activable; persisten entre sesiones. | Cliente |
| RF-13 | Gestionar productos (admin) | Crear/editar/activar/eliminar productos con validación (nombre, precio > 0, stock ≥ 0, categoría existente); subida de imagen validada por MIME y firma binaria (JPG/PNG/GIF/WEBP). | Admin |
| RF-14 | Directorio de clientes | El admin consulta clientes registrados con resumen de pedidos y total gastado (solo ventas con comprobante); distintivo VIP ≥ S/400. | Admin |
| RF-15 | Gestionar pedidos (admin) | Lista paginada de todos los pedidos con datos del cliente; cambio de estado según máquina D1 con validación contra enum; emisión de comprobante idempotente (D5). | Admin |
| RF-16 | Reportes | Panel con stats del periodo (pedidos, ingresos, ticket promedio, clientes nuevos), ventas por día, pedidos por estado, ventas por categoría, top productos y top clientes — **ingresos solo de ventas con comprobante** (D5). | Admin |
| RF-17 | Chat con asistente IA | Visitante/cliente consulta al asistente (stock, productos) vía widget que delega a la orquestación n8n externa; el admin tiene su propio canal de soporte. | Todos / Sistema externo |

## Requerimientos No Funcionales

| ID | Requerimiento | Criterio verificable |
|---|---|---|
| RNF-01 | Contraseñas jamás en claro | Hash BCrypt con salt; nunca en log, sesión ni respuesta. |
| RNF-02 | Autorización por rol centralizada | `AuthFilter` bloquea recursos privados según rol `CLIENTE`/`ADMINISTRADOR`; sesión via solo en cookie (tracking-mode COOKIE). |
| RNF-03 | Sin XSS reflejado ni almacenado | Todo texto ingresado por usuario se escapa al renderizar (Java y JS) y se acota su longitud; nunca `innerHTML` con datos crudos. |
| RNF-04 | Sin inyección SQL | 100 % de consultas con `PreparedStatement` parametrizado. |
| RNF-05 | Tolerancia a fallos visible | Caída de BD u error interno → página de error genérica (error-page 500/Throwable), nunca stacktrace al usuario ni redirect "de éxito". |
| RNF-06 | Rendimiento académico | Decenas de usuarios concurrentes sin degradación (referencia JMeter QA-S4-03); pool de conexiones gestionado por el contenedor (Tomcat JNDI). |
| RNF-07 | Accesibilidad | Modos de daltonismo y soporte preliminar de lectura de pantalla; etiquetas ARIA en controles. |
| RNF-08 | Compatibilidad | Java 21, Tomcat 11, Jakarta Servlet 6.0, MySQL 8.4, navegadores modernos con JS activado. |
| RNF-09 | Integridad del dinero | Toda operación de dinero (crear/cancelar/emitir) es transaccional y tiene test automatizado (red de seguridad de Fase 1); errores de BD nunca se silencian como `return false`. |
| RNF-10 | Auditabilidad | El comprobante registra qué administrador confirmó la venta; el ID de pedido es único y monotónico. |

## Cobertura actual (parcial, se completa en Fase 1+)

| RF | Cobertura existente hoy | Brecha |
|---|---|---|
| RF-02, RF-03 | `rf02-login-tests.sh`, `rf03-bloqueo-tests.sh` + DAO login tests | — |
| RF-05..RF-17 | Solo humo HTTP (`http-tests.sh`) y matrices RF02/RF03 | **Sin tests del flujo de dinero** (RF-07..RF-11, RF-15): llega en Fase 1 |
| RNF-03, RNF-05 | No cubiertos hoy (XSS y error-page son hallazgos de auditoría) | Fase 2 |
