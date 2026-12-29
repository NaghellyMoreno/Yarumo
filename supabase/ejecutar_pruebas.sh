#!/bin/bash
# Corre las pruebas pgTAP en yarumo-dev con psql, sin Docker.
# Uso: ./supabase/ejecutar_pruebas.sh (pide el host y la contraseña)
# Cada prueba termina en rollback: no deja datos ni la extensión pgtap.
set -u

# El usuario del pooler incluye el proyecto: con este nunca se llega al proyecto real.
readonly REF_DEV="xigfsdrgzesdihvfukbc"
export PGUSER="postgres.${REF_DEV}" PGDATABASE="postgres" PGPORT="${PGPORT:-5432}"
export PGSSLMODE="${PGSSLMODE:-require}"

if [ -z "${PGHOST:-}" ]; then
  echo "Host de Yarumo-dev: Connect > Session pooler (termina en .pooler.supabase.com)."
  read -r -p "Host: " PGHOST
  # Si pegan la dirección completa, se toma solo el host.
  PGHOST="${PGHOST##*@}"
  PGHOST="${PGHOST%%[:/]*}"
  case "$PGHOST" in
    *.pooler.supabase.com) export PGHOST ;;
    *)
      echo "Ese no es el host del Session pooler. No se ejecutó nada." >&2
      exit 2
      ;;
  esac
fi
# La contraseña se pide aquí para que no quede en el historial ni en un archivo.
if [ -z "${PGPASSWORD:-}" ]; then
  read -r -s -p "Contraseña de la base de yarumo-dev: " PGPASSWORD
  echo
  export PGPASSWORD
fi

total=0
fallos=0
for archivo in "$(dirname "$0")"/tests/*_test.sql; do
  salida=$(psql -X -A -t -q -v ON_ERROR_STOP=1 -f "$archivo" 2>&1)
  codigo=$?
  previstas=$(printf '%s\n' "$salida" | sed -n 's/^1\.\.\([0-9][0-9]*\)$/\1/p')
  bien=$(printf '%s\n' "$salida" | grep -c '^ok ')
  mal=$(printf '%s\n' "$salida" | grep -c '^not ok ')
  total=$((total + bien + mal))
  if [ "$codigo" -eq 0 ] && [ "$mal" -eq 0 ] && [ "$bien" = "$previstas" ]; then
    echo "BIEN   $(basename "$archivo"): $bien pruebas"
  else
    fallos=$((fallos + 1))
    echo "FALLA  $(basename "$archivo"): $bien de ${previstas:-?} pasaron"
    printf '%s\n' "$salida" | grep -v '^ok '
  fi
done

echo "Total: $total pruebas ejecutadas, $fallos archivos con fallas."
[ "$total" -gt 0 ] && [ "$fallos" -eq 0 ]
