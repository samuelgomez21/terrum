#!/usr/bin/env bash
set -Eeuo pipefail

umask 077

COMPOSE_FILE=${COMPOSE_FILE:-docker-compose.prod.yml}
PROJECT_NAME=${COMPOSE_PROJECT_NAME:-}
ENV_FILE=${ENV_FILE:-.env}
POSTGRES_SERVICE=${POSTGRES_SERVICE:-postgres}
BACKEND_SERVICE=${BACKEND_SERVICE:-backend}
MEDIA_ROOT=${TERRUM_STORAGE_LOCAL_ROOT:-/app/storage/uploads}
BACKUP_DIR=${BACKUP_DIR:-backups}

log() { printf '[backup] %s\n' "$*"; }
die() { printf '[backup][ERROR] %s\n' "$*" >&2; exit 1; }

compose() {
  local args=(compose)
  if [[ -n "$PROJECT_NAME" ]]; then
    args+=(--project-name "$PROJECT_NAME")
  fi
  if [[ -f "$ENV_FILE" ]]; then
    args+=(--env-file "$ENV_FILE")
  fi
  args+=(-f "$COMPOSE_FILE")
  docker "${args[@]}" "$@"
}

require_command() { command -v "$1" >/dev/null 2>&1 || die "Comando requerido no disponible: $1"; }
require_var() { [[ -n "${!1:-}" ]] || die "Variable requerida ausente: $1"; }

require_command docker
require_command sha256sum
require_var POSTGRES_DB
require_var POSTGRES_USER

[[ -f "$COMPOSE_FILE" ]] || die "No existe compose file: $COMPOSE_FILE"
mkdir -p "$BACKUP_DIR"
BACKUP_DIR_ABS=$(cd "$BACKUP_DIR" && pwd)

timestamp=$(date -u +%Y%m%d-%H%M%S)
db_file="terrum-postgres-${timestamp}.dump"
media_file="terrum-media-${timestamp}.tar.gz"
manifest_file="terrum-backup-${timestamp}.manifest"
db_tmp="${BACKUP_DIR_ABS}/.${db_file}.tmp"
media_tmp="${BACKUP_DIR_ABS}/.${media_file}.tmp"
manifest_tmp="${BACKUP_DIR_ABS}/.${manifest_file}.tmp"
db_path="${BACKUP_DIR_ABS}/${db_file}"
media_path="${BACKUP_DIR_ABS}/${media_file}"
manifest_path="${BACKUP_DIR_ABS}/${manifest_file}"

cleanup_tmp() { rm -f "$db_tmp" "$media_tmp" "$manifest_tmp"; }
trap cleanup_tmp ERR INT TERM

log "Validando servicios Docker Compose en $COMPOSE_FILE"
compose ps "$POSTGRES_SERVICE" >/dev/null || die "Servicio PostgreSQL no encontrado: $POSTGRES_SERVICE"
compose ps "$BACKEND_SERVICE" >/dev/null || die "Servicio backend no encontrado: $BACKEND_SERVICE"

log "Creando dump PostgreSQL custom format: $db_path"
compose exec -T "$POSTGRES_SERVICE" pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Fc --no-owner --no-acl > "$db_tmp"
[[ -s "$db_tmp" ]] || die "El dump quedó vacío; no se considera backup válido"

log "Creando archivo de media desde ${BACKEND_SERVICE}:${MEDIA_ROOT}: $media_path"
compose exec -T "$BACKEND_SERVICE" sh -c "cd \"\$1\" && tar -czf - ." sh "$MEDIA_ROOT" > "$media_tmp"
[[ -s "$media_tmp" ]] || die "El archivo de media quedó vacío; no se considera backup válido"

db_sha=$(sha256sum "$db_tmp" | awk '{print $1}')
media_sha=$(sha256sum "$media_tmp" | awk '{print $1}')
db_size=$(stat -c '%s' "$db_tmp")
media_size=$(stat -c '%s' "$media_tmp")
pg_version=$(compose exec -T "$POSTGRES_SERVICE" psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Atqc "SHOW server_version;" | tr -d '\r')

cat > "$manifest_tmp" <<MANIFEST
timestamp_utc=${timestamp}
backup_type=postgres_custom_and_local_media
compose_file=${COMPOSE_FILE}
compose_project=${PROJECT_NAME:-default}
postgres_service=${POSTGRES_SERVICE}
backend_service=${BACKEND_SERVICE}
postgres_db=${POSTGRES_DB}
postgres_user=${POSTGRES_USER}
postgres_version=${pg_version}
media_root=${MEDIA_ROOT}
db_dump_file=${db_file}
db_dump_format=pg_dump_custom_Fc
db_dump_sha256=${db_sha}
db_dump_size_bytes=${db_size}
media_archive_file=${media_file}
media_archive_format=tar_gzip_relative_paths
media_archive_sha256=${media_sha}
media_archive_size_bytes=${media_size}
MANIFEST

mv "$db_tmp" "$db_path"
mv "$media_tmp" "$media_path"
mv "$manifest_tmp" "$manifest_path"

log "Backup completo"
log "DB dump: $db_path"
log "Media:   $media_path"
log "Manifest: $manifest_path"
