#!/usr/bin/env bash
# ================================================================
#  _lib.sh — encabezado compartido de los scripts de integracion
#  (Fase 3: 4 copias del mismo bloque de variables + helpers).
#
#  Los scripts lo cargan con:
#      source "$(dirname "${BASH_SOURCE[0]}")/_lib.sh"
#
#  Contrato:
#   - BASE/DB_HOST/DB_PORT/DB_NAME/DB_USER/DB_PASSWORD configurables por
#     entorno; DB_NAME por defecto la base ficticia de pruebas.
#   - q() ejecuta SQL contra esa base sin decorar la salida.
#   - ok()/ko()/eq()/contains()/notcontains() cuentan PASS/FAIL; el
#     script imprime su propio resumen y decide su exit.
#   - PASS/FAIL/FAILS son variables del script cargador.
# ================================================================
set -u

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

ok()  { PASS=$((PASS+1)); echo "PASS  $1"; }
ko()  { FAIL=$((FAIL+1)); FAILS+=("$1"); echo "FAIL  $1 | esperado=[$2] actual=[$3]"; }
eq()  { if [ "$2" = "$3" ]; then ok "$1"; else ko "$1" "$2" "$3"; fi; }
contains()    { case "$3" in *"$2"*) ok "$1";; *) ko "$1" "contiene '$2'" "$3";; esac; }
notcontains() { case "$3" in *"$2"*) ko "$1" "NO contiene '$2'" "$3";; *) ok "$1";; esac; }
