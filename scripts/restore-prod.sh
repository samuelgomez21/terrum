#!/usr/bin/env bash
set -Eeuo pipefail

umask 077

COMPOSE_FILE=""
PROJECT_NAME=""
ENV_FILE=""
POSTGRES_SERVICE="postgres"
POSTGRES_DB_VALUE="${POSTGRES_DB:-}"
POSTGRES_USER_VALUE="${POSTGRES_USER:-}"
DB_DUMP=""
MEDIA_ARCHIVE=""
MANIFEST=""
TARGET_MEDIA_VOLUME=""
CONFIRM_DESTRUCTIVE="false"
ALLOW_PROD_DEV="false"

log() { printf '[restore] %s\n' "$*"; }
die() { printf '[restore][ERROR] %s\n' "$*" >&2; exit 1; }

usage() {
  cat <<'USAGE'
Uso seguro:
  scripts/restore-prod.sh \
    --compose-file <compose.yml> \
    --project-name <compose_project> \
    --postgres-db <db> \
    --postgres-user <user> \
    --db-dump <archivo.dump> \
    --media-archive <archivo.tar.gz> \
    --manifest <manifest> \
    --target-media-volume <volume> \
    --i-understand-destructive-restore

Opcional:
  --env-file <archivo.env>
  --allow-prod-dev-restore   Solo para restauración real planificada. No usar en drills.
USAGE
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --compose-file) COMPOSE_FILE=${2:-}; shift 2 ;;
    --project-name) PROJECT_NAME=${2:-}; shift 2 ;;
    --env-file) ENV_FILE=${2:-}; shift 2 ;;
    --postgres-service) POSTGRES_SERVICE=${2:-}; shift 2 ;;
    --postgres-db) POSTGRES_DB_VALUE=${2:-}; shift 2 ;;
    --postgres-user) POSTGRES_USER_VALUE=${2:-}; shift 2 ;;
    --db-dump) DB_DUMP=${2:-}; shift 2 ;;
    --media-archive) MEDIA_ARCHIVE=${2:-}; shift 2 ;;
    --manifest) MANIFEST=${2:-}; shift 2 ;;
    --target-media-volume) TARGET_MEDIA_VOLUME=${2:-}; shift 2 ;;
    --i-understand-destructive-restore) CONFIRM_DESTRUCTIVE="true"; shift ;;
    --allow-prod-dev-restore) ALLOW_PROD_DEV="true"; shift ;;
    -h|--help) usage; exit 0 ;;
    *) die "Argumento no reconocido: $1" ;;
  esac
done

[[ "$CONFIRM_DESTRUCTIVE" == "true" ]] || { usage; die "Falta confirmación explícita destructiva"; }
[[ -n "$COMPOSE_FILE" && -f "$COMPOSE_FILE" ]] || die "--compose-file requerido y existente"
[[ -n "$PROJECT_NAME" ]] || die "--project-name requerido para no asumir ambiente"
[[ -n "$POSTGRES_DB_VALUE" ]] || die "--postgres-db requerido"
[[ -n "$POSTGRES_USER_VALUE" ]] || die "--postgres-user requerido"
[[ -n "$DB_DUMP" && -f "$DB_DUMP" ]] || die "--db-dump requerido y existente"
[[ -n "$MEDIA_ARCHIVE" && -f "$MEDIA_ARCHIVE" ]] || die "--media-archive requerido y existente"
[[ -n "$MANIFEST" && -f "$MANIFEST" ]] || die "--manifest requerido y existente"
[[ -n "$TARGET_MEDIA_VOLUME" ]] || die "--target-media-volume requerido"
[[ -s "$DB_DUMP" ]] || die "Dump vacío: $DB_DUMP"
[[ -s "$MEDIA_ARCHIVE" ]] || die "Media archive vacío: $MEDIA_ARCHIVE"

if [[ "$ALLOW_PROD_DEV" != "true" ]]; then
  [[ "$PROJECT_NAME" != *prod* ]] || die "Guardrail: no se restaura sobre proyecto prod sin --allow-prod-dev-restore"
  [[ "$PROJECT_NAME" != *dev* ]] || die "Guardrail: no se restaura sobre proyecto dev sin --allow-prod-dev-restore"
  [[ "$TARGET_MEDIA_VOLUME" != *prod* ]] || die "Guardrail: no se restaura sobre volumen prod sin --allow-prod-dev-restore"
  [[ "$TARGET_MEDIA_VOLUME" != *dev* ]] || die "Guardrail: no se restaura sobre volumen dev sin --allow-prod-dev-restore"
fi

command -v docker >/dev/null 2>&1 || die "Docker no disponible"
command -v sha256sum >/dev/null 2>&1 || die "sha256sum no disponible"
command -v tar >/dev/null 2>&1 || die "tar no disponible"

compose() {
  local args=(compose --project-name "$PROJECT_NAME")
  if [[ -n "$ENV_FILE" ]]; then
    args+=(--env-file "$ENV_FILE")
  fi
  args+=(-f "$COMPOSE_FILE")
  docker "${args[@]}" "$@"
}

manifest_value() {
  local key=$1
  awk -F= -v k="$key" '$1 == k {print substr($0, length(k) + 2)}' "$MANIFEST" | tail -n 1
}

verify_sha() {
  local file=$1 expected=$2 label=$3
  [[ -n "$expected" ]] || die "Manifest sin checksum para $label"
  local actual
  actual=$(sha256sum "$file" | awk '{print $1}')
  [[ "$actual" == "$expected" ]] || die "Checksum inválido para $label: esperado $expected, actual $actual"
}

verify_tar_safe() {
  local archive=$1
  tar -tzf "$archive" >/dev/null
  while IFS= read -r entry; do
    [[ -n "$entry" ]] || continue
    [[ "$entry" != /* ]] || die "Archive inseguro: path absoluto $entry"
    [[ "$entry" != *'..'* ]] || die "Archive inseguro: contiene '..' en $entry"
  done < <(tar -tzf "$archive")
}

verify_pg_dump() {
  local dump=$1
  local dump_abs
  dump_abs=$(cd "$(dirname "$dump")" && pwd)/$(basename "$dump")
  docker run --rm -v "${dump_abs}:/backup/db.dump:ro" postgres:16-alpine pg_restore --list /backup/db.dump >/dev/null
}

verify_sha "$DB_DUMP" "$(manifest_value db_dump_sha256)" "db_dump"
verify_sha "$MEDIA_ARCHIVE" "$(manifest_value media_archive_sha256)" "media_archive"
verify_tar_safe "$MEDIA_ARCHIVE"

log "Validando formato PostgreSQL del dump antes de cualquier acción destructiva"
verify_pg_dump "$DB_DUMP" || die "Dump PostgreSQL inválido o no legible con pg_restore --list"

log "Validando que el volumen destino de media exista: $TARGET_MEDIA_VOLUME"
docker volume inspect "$TARGET_MEDIA_VOLUME" >/dev/null || die "Volumen destino inexistente: $TARGET_MEDIA_VOLUME"

log "Validando servicio destino $POSTGRES_SERVICE en proyecto $PROJECT_NAME"
compose ps "$POSTGRES_SERVICE" >/dev/null || die "Servicio destino no encontrado: $POSTGRES_SERVICE"

log "Restaurando PostgreSQL en DB limpia: $POSTGRES_DB_VALUE"
compose exec -T "$POSTGRES_SERVICE" psql -U "$POSTGRES_USER_VALUE" -d "$POSTGRES_DB_VALUE" -v ON_ERROR_STOP=1 -c 'DROP SCHEMA IF EXISTS public CASCADE; CREATE SCHEMA public;'
compose exec -T "$POSTGRES_SERVICE" pg_restore -U "$POSTGRES_USER_VALUE" -d "$POSTGRES_DB_VALUE" --no-owner --no-acl < "$DB_DUMP"

media_abs=$(cd "$(dirname "$MEDIA_ARCHIVE")" && pwd)/$(basename "$MEDIA_ARCHIVE")
log "Restaurando media en volumen destino: $TARGET_MEDIA_VOLUME"
docker run --rm -v "${TARGET_MEDIA_VOLUME}:/restore-target" -v "${media_abs}:/backup/media.tar.gz:ro" alpine:3.20 sh -c 'set -eu; find /restore-target -mindepth 1 -maxdepth 1 -exec rm -rf -- {} +; test -z "$(find /restore-target -mindepth 1 -maxdepth 1 -print -quit)"; tar -xzf /backup/media.tar.gz -C /restore-target'

log "Restore terminado correctamente"
