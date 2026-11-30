#!/usr/bin/env bash
# QA-S4-03 - Paginación del panel administrativo (admin-pedidos.jsp) y guardianes.
# Pruebas HTTP de integración contra:
#   - Tomcat aislado en http://localhost:8091/LibreriaBrend
#   - base de datos libreria_brenda_test
# Ejecutar siempre mediante:
#   bash output/ciclo-QA-S4-03/run-suite.sh test/integration/qa-s4-03-pagination-tests.sh
set -u

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
BASE="${BASE:-http://localhost:8091/LibreriaBrend}"
DB_HOST="${DB_HOST:-127.0.0.1}"
DB_PORT="${DB_PORT:-3306}"
DB_NAME="${DB_NAME:-libreria_brenda_test}"
DB_USER="${DB_USER:-root}"
DB_PASSWORD="${DB_PASSWORD:-}"

MYSQL=(mysql -h "$DB_HOST" -P "$DB_PORT" -u "$DB_USER")
[ -n "$DB_PASSWORD" ] && MYSQL+=("-p$DB_PASSWORD")
MYSQL+=(-N -B "$DB_NAME")
q() { "${MYSQL[@]}" -e "$1" 2>/dev/null; }

PASS=0
FAIL=0
FAILS=()
TMP="$(mktemp -d)"

ok()  { PASS=$((PASS+1)); echo "PASS  $1"; }
ko()  { FAIL=$((FAIL+1)); FAILS+=("$1"); echo "FAIL  $1 | esperado=[$2] actual=[$3]"; }
eq()  { if [ "$2" = "$3" ]; then ok "$1"; else ko "$1" "$2" "$3"; fi; }
contains()    { case "$3" in *"$2"*) ok "$1";; *) ko "$1" "contiene '$2'" "$3";; esac; }
notcontains() { case "$3" in *"$2"*) ko "$1" "NO contiene '$2'" "$3";; *) ok "$1";; esac; }

abortar() { echo "FATAL: $1 (precondicion de aislamiento no cumplida; no se escribe nada)" >&2; exit 2; }

reset_fixtures() {
  "${MYSQL[@]}" < "$ROOT/database/fixtures_test.sql" 2>/dev/null
}

# H-05: deja la BD de test como estaba (solo filas del ciclo) y borra el temporal.
cleanup() {
  q "DELETE FROM pedido_items WHERE pedido_id LIKE 'PED-Q3-%'"
  q "DELETE FROM pedidos WHERE id LIKE 'PED-Q3-%'"
  rm -rf "$TMP"
}

login() { # jar email pass rol [codigo]
  local jar=$1 email=$2 pass=$3 rol=$4 codigo=${5:-}
  local args=(--data-urlencode "email=$email" --data-urlencode "password=$pass" --data-urlencode "rol=$rol")
  [ -n "$codigo" ] && args+=(--data-urlencode "codigo=$codigo")
  curl -s -c "$jar" -b "$jar" -X POST "$BASE/LoginServlet" "${args[@]}"
}

count_rows() { # html_file
  local c
  c=$(grep -c 'data-label="N° pedido"' "$1" 2>/dev/null || true)
  echo "$c"
}

extract_ids() { # html_file
  tr -d '\r' < "$1" | sed -n 's/.*data-label="N° pedido"><strong>\([^<]*\)<\/strong>.*/\1/p'
}

join_lines() {
  tr '\n' ',' | sed 's/,$//'
}

echo "== Precondiciones de aislamiento (fatales, antes de escribir nada) =="

# 1) El esquema exigido es literal, no la propia variable.
if [ "$DB_NAME" != "libreria_brenda_test" ]; then
  abortar "DB_NAME='$DB_NAME' (se exige literalmente libreria_brenda_test)"
fi
ok "DB_NAME literalmente libreria_brenda_test"

# 2) El Tomcat debe ser el de pruebas aislado (:8091).
case "$BASE" in
  *:8091*) ok "BASE apunta al Tomcat de pruebas aislado (:8091)" ;;
  *) abortar "BASE='$BASE' no apunta al Tomcat de pruebas :8091" ;;
esac

# 3) La conexion activa debe devolver ese mismo esquema.
DB_ACTUAL="$(q 'SELECT DATABASE()')"
if [ "$DB_ACTUAL" != "libreria_brenda_test" ]; then
  abortar "SELECT DATABASE()='$DB_ACTUAL' (se exige libreria_brenda_test)"
fi
ok "SELECT DATABASE() = libreria_brenda_test"

# 4) Fixtures de la base de pruebas presentes.
[ "$(q 'SELECT COUNT(*) FROM clientes')" = "3" ] \
  || abortar "fixtures de clientes ausentes o alterados en libreria_brenda_test"
ok "Fixture de clientes cargado (3)"
[ "$(q 'SELECT COUNT(*) FROM administradores')" = "1" ] \
  || abortar "fixtures de administradores ausentes o alterados en libreria_brenda_test"
ok "Fixture de administradores cargado (1)"

# Precondiciones superadas: a partir de aqui si se instala el trap de limpieza (H-05).
trap cleanup EXIT

echo
echo "== Preparacion: reiniciar fixtures y sembrar 25 pedidos deterministas =="
reset_fixtures
eq "BD inicia sin pedidos" "0" "$(q 'SELECT COUNT(*) FROM pedidos')"

# Siembra anti-colineal (H-01/H-02): el orden correcto por fecha DESC, id DESC NO
# coincide ni con id ASC, ni con id DESC, ni con el orden de insercion; y hay un
# empate deliberado (PED-Q3-002 y PED-Q3-025 comparten 12:07) que solo el
# desempate id DESC resuelve (PED-Q3-025 debe quedar antes que PED-Q3-002).
SQL_SEED="INSERT INTO pedidos (id, cliente_id, fecha, estado, subtotal, descuento, envio, total, direccion_entrega, metodo_pago) VALUES "
# %s y no %02d: los minutos ya llegan con cero a la izquierda y %02d los leeria como octal (H-08).
seed_row() { # id minuto
  printf "('%s', 1, '2026-11-29 12:%s:00', 'PENDIENTE', 50.00, 0.00, 0.00, 50.00, 'Av. Pruebas 100, Lima', 'Yape')" "$1" "$2"
}
i=0
for par in \
  "001 41" "002 07" "003 53" "004 22" "005 50" "006 11" "007 58" "008 35" "009 03" "010 47" \
  "011 19" "012 56" "013 08" "014 42" "015 15" "016 30" "017 05" "018 38" "019 12" "020 59" \
  "021 26" "022 44" "023 09" "024 51" "025 07"; do
  id="PED-Q3-${par% *}"; min="${par#* }"
  [ "$i" -gt 0 ] && SQL_SEED+=", "
  SQL_SEED+="$(seed_row "$id" "$min")"
  i=$((i+1))
done
q "$SQL_SEED"
eq "25 pedidos sembrados en BD" "25" "$(q 'SELECT COUNT(*) FROM pedidos')"

# Orden correcto (fecha DESC, id DESC) con la siembra anti-colineal de arriba.
EXPECTED_P1="PED-Q3-020,PED-Q3-007,PED-Q3-012,PED-Q3-003,PED-Q3-024,PED-Q3-005,PED-Q3-010,PED-Q3-022,PED-Q3-014,PED-Q3-001,PED-Q3-018,PED-Q3-008,PED-Q3-016,PED-Q3-021,PED-Q3-004,PED-Q3-011,PED-Q3-015,PED-Q3-019,PED-Q3-006,PED-Q3-023"
EXPECTED_P2="PED-Q3-013,PED-Q3-025,PED-Q3-002,PED-Q3-017,PED-Q3-009"

echo
echo "== Criterio 8 (Guardian): sin sesion admin.jsp y admin-pedidos.jsp -> 302 a login.jsp =="
code_anon_dash=$(curl -s -D "$TMP/hdr_anon_dash.txt" -o "$TMP/anon_dash.html" -w "%{http_code}" "$BASE/admin.jsp")
eq "admin.jsp sin sesion -> 302" "302" "$code_anon_dash"
contains "admin.jsp sin sesion redirige a login.jsp" "login.jsp" "$(tr -d '\r' < "$TMP/hdr_anon_dash.txt" | grep -i '^Location:' || true)"
notcontains "admin.jsp sin sesion no expone pedidos" "PED-Q3-" "$(cat "$TMP/anon_dash.html")"

code_anon_ped=$(curl -s -D "$TMP/hdr_anon_ped.txt" -o "$TMP/anon_ped.html" -w "%{http_code}" "$BASE/admin-pedidos.jsp")
eq "admin-pedidos.jsp sin sesion -> 302" "302" "$code_anon_ped"
contains "admin-pedidos.jsp sin sesion redirige a login.jsp" "login.jsp" "$(tr -d '\r' < "$TMP/hdr_anon_ped.txt" | grep -i '^Location:' || true)"
notcontains "admin-pedidos.jsp sin sesion no expone tabla de pedidos" 'data-label="N° pedido"' "$(cat "$TMP/anon_ped.html")"
notcontains "admin-pedidos.jsp sin sesion no expone IDs" "PED-Q3-" "$(cat "$TMP/anon_ped.html")"

echo
echo "== Autenticacion como administrador =="
J_ADMIN="$TMP/admin.jar"
LOGIN_BODY=$(login "$J_ADMIN" "admin@test.local" "Admin#2026" "admin" "EMP-TEST")
contains "Login admin con EMP-TEST -> ok" '"ok":true' "$LOGIN_BODY"

echo
echo "== Criterio 1: GET admin-pedidos.jsp?page=1 -> 200 y exactamente 20 IDs distintos =="
code_p1=$(curl -s -b "$J_ADMIN" -o "$TMP/p1.html" -w "%{http_code}" "$BASE/admin-pedidos.jsp?page=1")
eq "page=1 -> HTTP 200" "200" "$code_p1"
rows_p1=$(count_rows "$TMP/p1.html")
eq "page=1 renderiza exactamente 20 filas" "20" "$rows_p1"
extract_ids "$TMP/p1.html" > "$TMP/ids_p1.txt"
distinct_p1=$(sort -u "$TMP/ids_p1.txt" | wc -l | tr -d ' ')
eq "page=1 tiene 20 IDs distintos" "20" "$distinct_p1"
eq "page=1 contiene los 20 pedidos mas recientes en orden" "$EXPECTED_P1" "$(join_lines < "$TMP/ids_p1.txt")"

echo
echo "== Criterio 2: GET admin-pedidos.jsp?page=2 -> 5 restantes sin repetidos =="
code_p2=$(curl -s -b "$J_ADMIN" -o "$TMP/p2.html" -w "%{http_code}" "$BASE/admin-pedidos.jsp?page=2")
eq "page=2 -> HTTP 200" "200" "$code_p2"
rows_p2=$(count_rows "$TMP/p2.html")
eq "page=2 renderiza exactamente 5 filas" "5" "$rows_p2"
extract_ids "$TMP/p2.html" > "$TMP/ids_p2.txt"
distinct_p2=$(sort -u "$TMP/ids_p2.txt" | wc -l | tr -d ' ')
eq "page=2 tiene 5 IDs distintos" "5" "$distinct_p2"
eq "page=2 contiene los 5 pedidos restantes" "$EXPECTED_P2" "$(join_lines < "$TMP/ids_p2.txt")"
overlap=$(comm -12 <(sort -u "$TMP/ids_p1.txt") <(sort -u "$TMP/ids_p2.txt") | wc -l | tr -d ' ')
eq "page=1 y page=2 no comparten IDs repetidos" "0" "$overlap"
total_union=$(cat "$TMP/ids_p1.txt" "$TMP/ids_p2.txt" | sort -u | wc -l | tr -d ' ')
eq "page=1 + page=2 cubren los 25 pedidos distintos" "25" "$total_union"

echo
echo "== Criterio 3: page=0, page=-1, page=abc -> HTTP 200 y pagina 1 (20 filas) sin excepcion =="
for bad_page in "0" "-1" "abc"; do
  f="$TMP/bad_${bad_page}.html"
  code_bad=$(curl -s -b "$J_ADMIN" -o "$f" -w "%{http_code}" "$BASE/admin-pedidos.jsp?page=${bad_page}")
  eq "page=${bad_page} -> HTTP 200" "200" "$code_bad"
  notcontains "page=${bad_page} sin stacktrace ni Exception" "Exception" "$(cat "$f")"
  eq "page=${bad_page} cae a pagina 1 (20 filas)" "20" "$(count_rows "$f")"
  eq "page=${bad_page} muestra mismos IDs que pagina 1" "$EXPECTED_P1" "$(extract_ids "$f" | join_lines)"
done

echo
echo "== Criterio 4: page=9999 -> HTTP 200 y ultima pagina (5 filas) sin error ni duplicados =="
code_9999=$(curl -s -b "$J_ADMIN" -o "$TMP/p9999.html" -w "%{http_code}" "$BASE/admin-pedidos.jsp?page=9999")
eq "page=9999 -> HTTP 200" "200" "$code_9999"
notcontains "page=9999 sin stacktrace ni Exception" "Exception" "$(cat "$TMP/p9999.html")"
eq "page=9999 renderiza ultima pagina (5 filas)" "5" "$(count_rows "$TMP/p9999.html")"
eq "page=9999 muestra mismos IDs que pagina 2" "$EXPECTED_P2" "$(extract_ids "$TMP/p9999.html" | join_lines)"

echo
echo "== Criterio 5: pageSize=1000 se ignora (con pagina implicita y explicita) =="
code_ps=$(curl -s -b "$J_ADMIN" -o "$TMP/ps1000.html" -w "%{http_code}" "$BASE/admin-pedidos.jsp?pageSize=1000")
eq "pageSize=1000 -> HTTP 200" "200" "$code_ps"
eq "pageSize=1000 ignorado -> 20 filas" "20" "$(count_rows "$TMP/ps1000.html")"
eq "pageSize=1000 muestra mismos 20 IDs de pagina 1" "$EXPECTED_P1" "$(extract_ids "$TMP/ps1000.html" | join_lines)"

# H-03: el pageSize del request tampoco puede colarse en el calculo del OFFSET
# ni en el tamano de pagina (?page=2&pageSize=1000 y ?page=1&pageSize=5).
code_ps2=$(curl -s -b "$J_ADMIN" -o "$TMP/ps1000_p2.html" -w "%{http_code}" "$BASE/admin-pedidos.jsp?page=2&pageSize=1000")
eq "page=2&pageSize=1000 -> HTTP 200" "200" "$code_ps2"
eq "page=2&pageSize=1000 ignorado -> 5 filas" "5" "$(count_rows "$TMP/ps1000_p2.html")"
eq "page=2&pageSize=1000 muestra mismos IDs que pagina 2" "$EXPECTED_P2" "$(extract_ids "$TMP/ps1000_p2.html" | join_lines)"

code_ps5=$(curl -s -b "$J_ADMIN" -o "$TMP/ps5_p1.html" -w "%{http_code}" "$BASE/admin-pedidos.jsp?page=1&pageSize=5")
eq "page=1&pageSize=5 -> HTTP 200" "200" "$code_ps5"
eq "page=1&pageSize=5 ignorado -> 20 filas (no 5)" "20" "$(count_rows "$TMP/ps5_p1.html")"
eq "page=1&pageSize=5 muestra mismos IDs que pagina 1" "$EXPECTED_P1" "$(extract_ids "$TMP/ps5_p1.html" | join_lines)"

echo
echo "== Criterio 6 (Guardian): encabezado Pedidos (N) muestra total real (25) =="
contains "page=1 muestra encabezado Pedidos (25)" "Pedidos (25)" "$(cat "$TMP/p1.html")"
contains "page=2 muestra encabezado Pedidos (25)" "Pedidos (25)" "$(cat "$TMP/p2.html")"

echo
echo "== Criterio 7 (Guardian): admin.jsp muestra exactamente 5 pedidos recientes =="
code_dash=$(curl -s -b "$J_ADMIN" -o "$TMP/dash.html" -w "%{http_code}" "$BASE/admin.jsp")
eq "admin.jsp con sesion -> HTTP 200" "200" "$code_dash"
contains "admin.jsp muestra seccion Pedidos recientes" "Pedidos recientes" "$(cat "$TMP/dash.html")"
dash_rows=$(grep -c 'class="btn-accion btn-ver"' "$TMP/dash.html" 2>/dev/null || true)
eq "admin.jsp renderiza exactamente 5 pedidos recientes" "5" "$dash_rows"
# Los 5 mas recientes de la siembra anti-colineal: 020, 007, 012, 003, 024 (el 6.º es 005).
for id_rec in PED-Q3-020 PED-Q3-007 PED-Q3-012 PED-Q3-003 PED-Q3-024; do
  contains "admin.jsp incluye pedido reciente $id_rec" "$id_rec" "$(cat "$TMP/dash.html")"
done
notcontains "admin.jsp no muestra el 6to pedido (PED-Q3-005)" "PED-Q3-005" "$(cat "$TMP/dash.html")"

echo
echo "=============================================="
echo "RESULTADO: PASS=$PASS FAIL=$FAIL"
if [ "$FAIL" -gt 0 ]; then
  printf 'FALLIDOS:\n'
  printf ' - %s\n' "${FAILS[@]}"
  exit 1
fi
exit 0
