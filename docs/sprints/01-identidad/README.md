# Sprint 1 — Identidad y seguridad

Objetivo: que la puerta de entrada sea confiable. Registro, inicio de sesión de clientes y
administradores, cierre de sesión y defensa contra fuerza bruta y fijación de sesión.

## Historias

| HU | Historia | Criterio de aceptación | RF |
|---|---|---|---|
| HU-01 | Como visitante, quiero registrarme con mis datos, para comprar en la tienda. | Email y DNI únicos; contraseña ≥ 8; sesión iniciada al terminar. | RF-01 |
| HU-02 | Como visitante, quiero iniciar sesión con email y contraseña, para acceder a mi cuenta. | BCrypt; sesión con rol; ID de sesión nuevo (anti fijación). | RF-02 |
| HU-03 | Como sistema, quiero bloquear cuentas tras intentos fallidos, para frenar fuerza bruta. | 5 fallos → 2 minutos de bloqueo, con tiempo restante visible y expiración sola. | RF-03 |
| HU-04 | Como usuario, quiero cerrar sesión, para proteger mi cuenta en equipos compartidos. | Sesión invalidada; vuelta al catálogo público. | RF-04 |

## Piezas del sistema

| Pieza | Archivo |
|---|---|
| Registro | `src/libreria/servlets/RegistroServlet.java` + `WebContent/registro.jsp` |
| Login | `src/libreria/servlets/LoginServlet.java` + `WebContent/login.jsp` |
| Logout | `src/libreria/servlets/LogoutServlet.java` |
| Creación y rotación de sesión | `src/libreria/servlets/SesionAutenticada.java`, `src/libreria/util/Sesion.java` |
| Hash de contraseñas | `src/libreria/util/PasswordUtil.java` (BCrypt, `jbcrypt-0.4.jar`) |
| Validación de correo | `src/libreria/util/ValidadorEmail.java` |
| Bloqueo por intentos | `src/libreria/util/ControlIntentosLogin.java` (reloj inyectable) |
| Persistencia de cuentas | `src/libreria/dao/ClienteDAO.java`, `src/libreria/dao/AdministradorDAO.java` |
| Autorización de recursos | `src/libreria/filtros/AuthFilter.java` |

## Cómo se verifica

| Prueba | Qué cubre | Resultado vigente |
|---|---|---|
| `test/integration/rf02-login-tests.sh` | 62 comprobaciones: login cliente/admin, credenciales inválidas, roles cruzados, rotación de sesión, rutas protegidas | 62/62 |
| `test/integration/rf03-bloqueo-tests.sh` | 29 comprobaciones: bloqueo al quinto fallo, tiempo restante, expiración, aislamiento entre cuentas | 29/29 |
| `test/libreria/dao/ClienteDAOLoginTest.java` | Autenticación real contra `libreria_brenda_test` | verde |
| `test/libreria/dao/AdministradorDAOLoginTest.java` | Login de administrador y código de empleado | verde |
| `test/libreria/util/ControlIntentosLoginTest.java` | Regla de 5 intentos sin esperas reales | verde |
| `test/libreria/util/ControlIntentosLoginExpiracionTest.java` | Fronteras temporales: bloqueo vencido, minutos restantes | verde |
| `test/libreria/util/PasswordUtilTest.java` | Hash y verificación BCrypt | verde |
| `test/libreria/util/ValidadorEmailTest.java` | Formatos válidos, inválidos y límite de longitud | verde |

Reproducción (Tomcat con contexto `/LibreriaBrend` y base de pruebas):

```bash
BASE=http://localhost:8080/LibreriaBrend DB_NAME=libreria_brenda_test \
  bash test/integration/rf02-login-tests.sh
BASE=http://localhost:8080/LibreriaBrend DB_NAME=libreria_brenda_test \
  bash test/integration/rf03-bloqueo-tests.sh
```

## Decisiones que se notan aquí

- **El bloqueo se mide en el servidor**, no en el navegador, y usa un reloj inyectable: las
  pruebas no duermen dos minutos reales. Ver RNF y constantes en
  [../../producto/decisiones.md](../../producto/decisiones.md).
- **La sesión se regenera al autenticar** (anti *session fixation*) y solo viaja en cookie.
- **Un solo guardián:** `AuthFilter` decide por rol; ningún JSP repite el chequeo.
- **Mensajes de error genéricos** en login: no se revela si el correo existe.

## Límite conocido

`rf03-bloqueo-tests.sh` exige una base aislada: se ejecuta contra `libreria_brenda_test` y no
contra la base comercial. Si se corre sobre otra base, los conteos de intentos se contaminan.
