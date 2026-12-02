# Saneamiento de datos del repositorio

**Fecha de saneamiento del árbol:** 2026-10-21. **Actualización del historial:** 2026-10-23.
**Estado:** el árbol y el historial de `main` fueron saneados y publicados; el **2026-10-29 el propietario volvió a hacer público el repositorio** de forma consciente. **Persisten referencias y objetos históricos accesibles mediante GitHub**, por lo que los riesgos de la sección 4 se mantienen aunque el repositorio sea público.
**Alcance:** respaldo SQL, datos antiguos en `WebContent/clientes.jsp`, documentación de credenciales locales e historial de las ramas publicables.

## 1. Confirmación del propietario

El propietario revisó visualmente los clientes y confirmó:

- Los datos del respaldo son **ficticios**, salvo su nombre y su correo personal,
  usados para registrar una cuenta de prueba.
- Su DNI y teléfono mostrados también son ficticios.
- El propietario advirtió que no podía garantizar que todos los DNI fueran
  ficticios, por eso se pidió reemplazar todos los DNI.
- El **21 de octubre** se autorizó inicialmente un saneamiento mínimo sin reescribir
  el historial. **El 23 de octubre**, una autorización posterior permitió la
  reescritura controlada de las ramas publicables y su publicación privada.

## 2. Cambios aplicados en el árbol actual

| Dato | Tratamiento | Resultado |
|---|---|---|
| DNI de clientes | reemplazados por el rango de demostración `99900001`–`99900016` | 16 DNI únicos, ninguno aportado por usuarios |
| Correos de clientes | reemplazados por `cliente<id>@example.com` | 16 correos únicos |
| Correo de administrador | reemplazado por `admin@example.com` | 1 correo |
| Nombre personal | reemplazado por `Cliente Sintetico 22` | sin nombre personal en el árbol |
| Hashes de clientes | los 16 reemplazados por el hash sintético de los fixtures | sin contraseñas originales |
| Hash del administrador | reemplazado por el hash sintético de los fixtures | sin contraseña original |
| IDs, fechas, montos, teléfonos, direcciones y claves foráneas | **sin cambios** | relaciones y demo intactos |
| Backup completo | **conservado** | 587 líneas, mismo formato y CRLF |

También se retiraron las menciones literales de usuario y clave por defecto de la documentación
que hoy se conserva. Las credenciales se describen como valores locales por defecto o viven en
`db.properties`, que no se versiona.

## 3. Verificación ejecutada

El backup saneado se importó en una instancia MariaDB 11.8 aislada. Resultado:

| Comprobación | Resultado |
|---|---|
| Importación SQL | exit 0 |
| Clientes / administradores / pedidos / ítems / comprobantes / productos / cupones | 16 / 1 / 16 / 31 / 8 / 11 / 3 |
| DNI únicos / DNI en rango `999` | 16 / 16 |
| Correos de clientes únicos / `@example.com` | 16 / 16 |
| Correo de administrador `@example.com` | 1 |
| Hashes BCrypt válidos (clientes / admin) | 16 / 1 |
| Hashes de clientes distintos | 1 (todos sintéticos) |
| Pedidos, ítems y comprobantes huérfanos | 0 |
| Nombres o correos personales en el backup actual | 0 |
| Credenciales en texto plano en el backup | 0 |

Evidencia agregada (sin datos personales):
[`evidencias/saneamiento-2026-10-21.txt`](evidencias/saneamiento-2026-10-21.txt).

Las suites de regresión se volvieron a ejecutar después del cambio:
**72/72 JUnit sin BD, 91/91 JUnit con BD, 62/62 HTTP RF02 y 80/80 HTTP general**.

## 4. Reescritura histórica ejecutada el 2026-10-23 y riesgo residual

Con autorización expresa, se creó un espejo privado de respaldo y se reescribió
el historial de las ramas publicables. El saneamiento histórico sustituyó **41
valores identificados** en `database/backup/libreria_brenda_backup.sql` y
`WebContent/clientes.jsp`, preservando las pruebas, el código y las evidencias.

El 2026-10-23 se publicaron **en una única transacción atómica** las ramas:

- `main` → `965b34bc5a435c938a70620fdb4e859608a7beb8`.
- `qa/rf02-login` → `7cec57b145cfc32050ec9a76d9789e5b65eebd47`.

Se utilizó `git push --atomic` con candados `--force-with-lease` explícitos,
sin `--force` simple. El repositorio **permaneció privado**.
El PR #3 recalculó su comparación: **cero coincidencias de los 41 valores
buscados** y ninguna ruta de archivos de LibaaS; conservó el código y las
evidencias de RF02. Las ejecuciones nuevas de GitHub Actions #9, #10 y #11
terminaron correctamente, con sus dos jobs cada una.

**Importante: esto no equivale a una purga completa de GitHub.** Aunque las
puntas actuales están saneadas, el commit original de `main` seguía siendo
consultable con autenticación después de la reescritura. Las referencias
internas de los PR #1 y #2 todavía apuntaban a commits antiguos. También
pueden subsistir diffs cacheados, ejecuciones anteriores de Actions, clones y
copias externas. El escaneo de 41 valores conocidos tampoco demuestra la
ausencia de cualquier otro dato personal.

Los respaldos que conservaban el historial anterior y los mapas de sustitución
estuvieron **fuera del repositorio rastreado** y nunca se publicaron. El
2026-10-29 el propietario eliminó esa carpeta de respaldo local (espejo del
historial anterior, mapas de sustitución y entorno de pruebas aislado); los
commits antiguos solo subsisten en ramas locales no publicadas de este clon
(`respaldo-pre-saneamiento-*`, `backup/*`, `recovery/*`, `audit/*`).

## 5. Riesgos aceptados al publicar el repositorio (2026-10-29)

El propietario decidió publicar el repositorio una vez cerrado RF03. Los puntos
siguientes dejan de ser bloqueadores y pasan a ser riesgos asumidos:

1. Comprobar y tratar los **objetos antiguos todavía accesibles en GitHub**,
   especialmente por SHA y referencias internas de PR. Evaluar una solicitud a
   GitHub Support; no asumir que la reescritura o el cierre de un PR los elimina.
2. Coordinar con los colaboradores la sustitución de clones antiguos después
   de respaldar su trabajo propio. No republicar ramas `backup/*` o `recovery/*`.
3. Revisar `screenshots/` antes de versionarla. Al cierre de este saneamiento
   seguía fuera de Git.
4. Mantener la decisión consciente sobre metadatos de autor y datos sintéticos
   de demostración (nombres, teléfonos y direcciones). Los metadatos de autor
   se conservaron; las credenciales demo no deben reutilizarse.
5. Conservar las evidencias históricas tal como fueron capturadas. Algunos SHA
   originales allí mencionados ya no resuelven mediante las ramas nuevas; el
   mapeo de equivalencias se eliminó junto con la carpeta de respaldo y no se
   publicó en ningún momento.

La publicación actual no revoca clones, forks, cachés ni objetos ya servidos:
el riesgo residual sigue siendo el descrito en esta sección.

## 6. Restauración del entorno local (09/11/2026)

El **09 de noviembre de 2026**, durante el Sprint 4, se detectó que la base de datos local del
proyecto había vuelto a una versión **anterior al saneamiento**: el contenedor
`libreria-brenda-mariadb` (MariaDB 12.3.3, puerto 3306) contenía 17 clientes con correos
electrónicos personales y documentos de identidad reales, en lugar del conjunto sintético del
respaldo. El repositorio y su historial no estaban afectados: el árbol ya estaba saneado y la
divergencia estaba únicamente en la base local.

Acciones ejecutadas:

1. **Respaldo de seguridad** del estado previo, depositado **fuera del repositorio**
   (`C:\Users\kevin\_respaldo-libreriabrend\`), para no perder información en caso de
   necesidad.
2. **Restauración** del esquema `libreria_brenda` a partir de `database/backup/libreria_brenda_backup.sql`, que
   es el respaldo saneado versionado en el repositorio (DNI en el rango `99900001`–`99900016`,
   correos `clienteN@example.com`, hash BCrypt sintético).
3. **Auditoría** del resultado: 0 correos fuera de `@example.com`, 0 documentos de identidad
   fuera del rango de demostración y 0 correos de dominio real. Evidencia en
   [`evidencias/sprint4-auditoria-datos-motor-2026-11-09.txt`](evidencias/sprint4-auditoria-datos-motor-2026-11-09.txt).
4. **Fijación de la configuración local** para que la aplicación no vuelva a apuntar por
   defecto a un esquema con datos reales (ver sección 7).

La copia de demostración `libreria_brenda_demo` (16 clientes íntegramente sintéticos: «Cliente
Demo / Apellido NN») se conservó sin cambios y es la base que usa ahora la aplicación en el
entorno de trabajo.

## 7. Configuración del entorno de trabajo (09/11/2026)

Para que el botón de ejecución de VS Code no arrancara la aplicación contra una base con datos
personales, se corrigieron tres puntos:

| Elemento | Antes | Ahora |
|---|---|---|
| Base de datos de la aplicación | `libreria_brenda` (restaurada, saneada) | `libreria_brenda_demo` (100 % sintética), fijada en `WebContent/WEB-INF/db.properties` |
| Copiloto n8n (chat con IA) | clave solo en variable de entorno (`bin/setenv.bat`), que la extensión Tomcat de VS Code no ejecuta | clave en `WebContent/WEB-INF/n8n.properties` (no versionado), resuelta por `ConfigN8n` con prioridad propiedad del sistema > variable de entorno > archivo > valor por defecto |
| Tomcat de la extensión Tomcat | apontando al Tomcat de otro proyecto | Tomcat propio del proyecto: `.tools-libreria/apache-tomcat-11.0.26`, puerto HTTP 8082, apagado 8006 |
| Ajustes de VS Code | `tomcat.home` global con ruta ajena | `tomcat.home`, `tomcat.base` y `tomcat.port` en los ajustes de usuario; ajustes de proyecto en `.vscode/settings.json` |

Notas relevantes:

- Los ajustes `tomcat.home`, `tomcat.base`, `tomcat.port` y `tomcat.javaHome` están declarados
  por la extensión con alcance `machine`, por lo que VS Code **los ignora en el ámbito del
  proyecto**: deben configurarse en los ajustes de usuario. El archivo `.vscode/settings.json`
  del proyecto solo fija los ajustes de alcance `window` (tipo de compilación, navegador y
  nivel de registro).
- La carpeta `.tools` de este repositorio es un **enlace simbólico** al directorio `.tools` de
  otro proyecto de la máquina. Por eso el Tomcat propio del proyecto vive en `.tools-libreria`
  y no en `.tools`: son instalaciones físicas distintas.
- `WebContent/WEB-INF/db.properties` está excluido de Git por la regla `*.properties` del
  `.gitignore`, de modo que las credenciales locales nunca se versionan. La plantilla pública
  del repositorio es `db.properties.example`.
- `WebContent/WEB-INF/n8n.properties` (con la `X-API-Key` del copiloto de administración) está
  excluido de Git por regla propia del `.gitignore`. La plantilla pública es
  `n8n.properties.example`, que contiene un marcador, nunca una clave real.

## 8. Comandos de verificación no destructivos

```bash
# Confirmar las dos puntas remotas sin alterar el repositorio
git ls-remote --heads origin

# Comprobar la rama local y los cambios pendientes
git status -sb

# Verificar integridad del repositorio local
git fsck --full
```

Las pruebas SQL de importación se realizaron previamente **en instancias
aisladas**, no en la base comercial ni en la demo. No ejecutar importaciones
sobre un puerto o servidor preexistente sin verificar expresamente que sea un
entorno de pruebas desechable.

No pegar datos personales ni resultados sensibles en issues, PR o capturas.

## 9. Instancia única MySQL 8.4 (19/11/2026)

El **19 de noviembre de 2026**, con autorización del propietario, se eliminaron los dos contenedores
MariaDB del equipo (`libreria-brenda-mariadb`, puerto 3306, y `libreria-brenda-db`, puerto 3310)
junto con sus volúmenes anónimos, y se sustituyeron por **una sola instancia MySQL 8.4.11**
(`mysql:8.4`) en el puerto `3306`, contenedor `libreria-brenda-mysql` con `--restart unless-stopped`.

| Elemento | Estado desde el 19/11/2026 |
|---|---|
| Motor | MySQL 8.4.11 (`@@version_comment` = MySQL Community Server - GPL) |
| Contenedor / puerto | `libreria-brenda-mysql` / `3306` |
| Esquemas en esa instancia | `libreria_brenda` (16 clientes saneados), `libreria_brenda_demo` (16 sintéticos), `libreria_brenda_test` (3 fixtures) |
| Base de la aplicación | `libreria_brenda` (antes `libreria_brenda_demo`) |
| Credenciales locales | `root` / `root`, solo para el entorno de desarrollo del curso |
| CI | Servicio `mysql:8.4` en `.github/workflows/junit.yml` |

Notas técnicas de la migración:

- El respaldo saneado está hecho con `mariadb-dump` 12.3.3 e incluye la colación
  `utf8mb4_uca1400_ai_ci`, propia de MariaDB 11/12. MySQL no la reconoce, así que la importación se
  hizo traduciéndola a `utf8mb4_0900_ai_ci` (comando en el README). `database/schema_test.sql` ya
  usa la colación de MySQL para que CI y el entorno local carguen sin traducción.
- Verificación posterior: **117/117** pruebas JUnit en verde contra `libreria_brenda_test` en MySQL
  8.4 y conexión correcta de `ConexionBD` con la configuración real (`libreria_brenda`).
- La base de carga del Sprint 4 (309 clientes y 2.328 pedidos sintéticos en el puerto 3310) no se
  conservó: era desechable y reproducible desde `database/schema_test.sql` y `database/fixtures_test.sql`.
- Las evidencias conservadas en [`evidencias/`](evidencias/) mantienen la mención a MariaDB porque
  registran ejecuciones reales anteriores a esta fecha; no se reescribieron. El entorno vigente es
  MySQL 8.4, como describe el [README principal](../../README.md).
