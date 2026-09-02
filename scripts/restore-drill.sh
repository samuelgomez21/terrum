#!/usr/bin/env bash
set -Eeuo pipefail

umask 077

ROOT_DIR=$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)
DRILL_ID=${DRILL_ID:-$(date -u +%Y%m%d%H%M%S)}
PROJECT_SRC="terrum-restore-drill-src-${DRILL_ID}"
PROJECT_DST="terrum-restore-drill-dst-${DRILL_ID}"
TMP_DIR="/tmp/terrum-restore-drill-${DRILL_ID}"
BACKUP_DIR="${TMP_DIR}/backups"
COMPOSE_FILE="${TMP_DIR}/compose.yml"
POSTGRES_DB="terrum_drill"
POSTGRES_USER="terrum_drill_user"
POSTGRES_PASSWORD="drill_password_not_secret"
SRC_MEDIA_VOLUME="${PROJECT_SRC}_media"
DST_MEDIA_VOLUME="${PROJECT_DST}_media"
SYNTHETIC_FILE="projects/drill/synthetic-media.txt"
SYNTHETIC_CONTENT="Terrum restore drill synthetic media ${DRILL_ID}"

log() { printf '[drill] %s\n' "$*"; }
die() { printf '[drill][ERROR] %s\n' "$*" >&2; exit 1; }

command -v docker >/dev/null 2>&1 || die "Docker no disponible"
command -v sha256sum >/dev/null 2>&1 || die "sha256sum no disponible"
mkdir -p "$BACKUP_DIR"

latest_flyway_version() {
  local migration_dir="${ROOT_DIR}/backend/src/main/resources/db/migration"
  local latest=""
  local file version
  for file in "$migration_dir"/V*__*.sql; do
    [[ -e "$file" ]] || die "No se encontraron migraciones Flyway en $migration_dir"
    version=$(basename "$file")
    version=${version#V}
    version=${version%%__*}
    latest=$(printf '%s\n%s\n' "$latest" "$version" | sed '/^$/d' | sort -V | tail -n 1)
  done
  [[ -n "$latest" ]] || die "No se pudo calcular la última versión Flyway"
  printf '%s\n' "$latest"
}

EXPECTED_FLYWAY_VERSION=$(latest_flyway_version)

cat > "$COMPOSE_FILE" <<YAML
services:
  postgres:
    image: postgres:16-alpine
    environment:
      POSTGRES_DB: ${POSTGRES_DB}
      POSTGRES_USER: ${POSTGRES_USER}
      POSTGRES_PASSWORD: ${POSTGRES_PASSWORD}
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U ${POSTGRES_USER} -d ${POSTGRES_DB}"]
      interval: 2s
      timeout: 3s
      retries: 20
    volumes:
      - postgres_data:/var/lib/postgresql/data
  backend:
    image: alpine:3.20
    command: ["sh", "-c", "sleep 600"]
    volumes:
      - media:/app/storage/uploads
volumes:
  postgres_data:
  media:
YAML

compose_src() { docker compose --project-name "$PROJECT_SRC" -f "$COMPOSE_FILE" "$@"; }
compose_dst() { docker compose --project-name "$PROJECT_DST" -f "$COMPOSE_FILE" "$@"; }

cleanup() {
  local exit_code=$?
  log "Cleanup solo de recursos temporales del drill"
  docker compose --project-name "$PROJECT_SRC" -f "$COMPOSE_FILE" down --volumes --remove-orphans >/dev/null 2>&1 || true
  docker compose --project-name "$PROJECT_DST" -f "$COMPOSE_FILE" down --volumes --remove-orphans >/dev/null 2>&1 || true
  rm -rf "$TMP_DIR"
  exit "$exit_code"
}
trap cleanup EXIT

wait_db() {
  local project=$1
  for _ in {1..40}; do
    if docker compose --project-name "$project" -f "$COMPOSE_FILE" exec -T postgres pg_isready -U "$POSTGRES_USER" -d "$POSTGRES_DB" >/dev/null 2>&1; then
      return 0
    fi
    sleep 1
  done
  return 1
}

log "A. Creando PostgreSQL y media aislados: $PROJECT_SRC"
compose_src up -d postgres backend >/dev/null
wait_db "$PROJECT_SRC" || die "PostgreSQL source no quedó listo"

log "B. Aplicando migraciones reales con Flyway"
docker run --rm --network "${PROJECT_SRC}_default" -v "${ROOT_DIR}/backend/src/main/resources/db/migration:/flyway/sql:ro" flyway/flyway:10-alpine -url="jdbc:postgresql://postgres:5432/${POSTGRES_DB}" -user="$POSTGRES_USER" -password="$POSTGRES_PASSWORD" migrate >/dev/null

log "C. Insertando dataset sintético"
compose_src exec -T postgres psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -v ON_ERROR_STOP=1 <<SQL
INSERT INTO projects (name, slug, location, description, status, starting_price, area_range, short_description, featured, published, sort_order)
VALUES ('DRILL_PROJECT_${DRILL_ID}', 'drill-project-${DRILL_ID}', 'Drill City', 'Synthetic restore drill project', 'ACTIVE', 123456.00, '100 m2 - 200 m2', 'Synthetic', false, true, 0);
INSERT INTO lots (project_id, code, area_square_meters, price, status, topography, commercial_note)
SELECT id, 'DRILL-LOT-${DRILL_ID}', 150.00, 123456.00, 'AVAILABLE', 'FLAT', 'Synthetic FK check'
FROM projects WHERE slug = 'drill-project-${DRILL_ID}';
SQL

log "C2. Probando backup con media vacía"
empty_backup_dir="${TMP_DIR}/empty-media-backup"
mkdir -p "$empty_backup_dir"
POSTGRES_DB="$POSTGRES_DB" POSTGRES_USER="$POSTGRES_USER" COMPOSE_FILE="$COMPOSE_FILE" COMPOSE_PROJECT_NAME="$PROJECT_SRC" ENV_FILE="/no-env-file" BACKUP_DIR="$empty_backup_dir" "$ROOT_DIR/scripts/backup-prod.sh" >/tmp/terrum-drill-empty-media-backup.log
empty_media_archive=$(ls "$empty_backup_dir"/terrum-media-*.tar.gz)
tar -tzf "$empty_media_archive" >/dev/null

log "D. Creando media sintética"
docker run --rm -v "${SRC_MEDIA_VOLUME}:/media" alpine:3.20 sh -c "set -eu; mkdir -p /media/projects/drill; printf '%s' '$SYNTHETIC_CONTENT' > /media/$SYNTHETIC_FILE"
source_hash=$(docker run --rm -v "${SRC_MEDIA_VOLUME}:/media:ro" alpine:3.20 sha256sum "/media/${SYNTHETIC_FILE}" | awk '{print $1}')
source_size=$(docker run --rm -v "${SRC_MEDIA_VOLUME}:/media:ro" alpine:3.20 stat -c '%s' "/media/${SYNTHETIC_FILE}")

log "E-F. Ejecutando backup"
POSTGRES_DB="$POSTGRES_DB" POSTGRES_USER="$POSTGRES_USER" COMPOSE_FILE="$COMPOSE_FILE" COMPOSE_PROJECT_NAME="$PROJECT_SRC" ENV_FILE="/no-env-file" BACKUP_DIR="$BACKUP_DIR" "$ROOT_DIR/scripts/backup-prod.sh" >/tmp/terrum-drill-backup.log
db_dump=$(ls "$BACKUP_DIR"/terrum-postgres-*.dump)
media_archive=$(ls "$BACKUP_DIR"/terrum-media-*.tar.gz)
manifest=$(ls "$BACKUP_DIR"/terrum-backup-*.manifest)

log "G. Creando destino vacío: $PROJECT_DST"
compose_dst up -d postgres backend >/dev/null
wait_db "$PROJECT_DST" || die "PostgreSQL destino no quedó listo"

log "H-I. Restaurando DB y media en destino nuevo"
"$ROOT_DIR/scripts/restore-prod.sh" \
  --compose-file "$COMPOSE_FILE" \
  --project-name "$PROJECT_DST" \
  --postgres-db "$POSTGRES_DB" \
  --postgres-user "$POSTGRES_USER" \
  --db-dump "$db_dump" \
  --media-archive "$media_archive" \
  --manifest "$manifest" \
  --target-media-volume "$DST_MEDIA_VOLUME" \
  --i-understand-destructive-restore >/tmp/terrum-drill-restore.log

log "J. Verificando datos restaurados, FKs y Flyway"
verification=$(compose_dst exec -T postgres psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Atqc "SELECT (SELECT COUNT(*) FROM projects WHERE slug = 'drill-project-${DRILL_ID}') || ',' || (SELECT COUNT(*) FROM lots l JOIN projects p ON p.id = l.project_id WHERE p.slug = 'drill-project-${DRILL_ID}' AND l.code = 'DRILL-LOT-${DRILL_ID}') || ',' || (SELECT version FROM flyway_schema_history WHERE success = true ORDER BY installed_rank DESC LIMIT 1);")
[[ "$verification" == "1,1,${EXPECTED_FLYWAY_VERSION}" ]] || die "Verificación de datos/Flyway inesperada: $verification; esperado 1,1,${EXPECTED_FLYWAY_VERSION}"

log "K. Verificando media byte-for-byte"
restored_hash=$(docker run --rm -v "${DST_MEDIA_VOLUME}:/media:ro" alpine:3.20 sha256sum "/media/${SYNTHETIC_FILE}" | awk '{print $1}')
restored_size=$(docker run --rm -v "${DST_MEDIA_VOLUME}:/media:ro" alpine:3.20 stat -c '%s' "/media/${SYNTHETIC_FILE}")
[[ "$source_hash" == "$restored_hash" ]] || die "Hash de media no coincide"
[[ "$source_size" == "$restored_size" ]] || die "Tamaño de media no coincide"

log "Failure mode: backup inexistente"
if "$ROOT_DIR/scripts/restore-prod.sh" --compose-file "$COMPOSE_FILE" --project-name "$PROJECT_DST" --postgres-db "$POSTGRES_DB" --postgres-user "$POSTGRES_USER" --db-dump "$BACKUP_DIR/missing.dump" --media-archive "$media_archive" --manifest "$manifest" --target-media-volume "$DST_MEDIA_VOLUME" --i-understand-destructive-restore >/tmp/terrum-drill-missing.log 2>&1; then
  die "Restore aceptó dump inexistente"
fi

log "Failure mode: volumen destino inexistente"
missing_volume="${PROJECT_DST}_missing_media_typo"
if docker volume inspect "$missing_volume" >/dev/null 2>&1; then
  die "El volumen de prueba ya existe y no fue creado por este drill: $missing_volume"
fi
if "$ROOT_DIR/scripts/restore-prod.sh" --compose-file "$COMPOSE_FILE" --project-name "$PROJECT_DST" --postgres-db "$POSTGRES_DB" --postgres-user "$POSTGRES_USER" --db-dump "$db_dump" --media-archive "$media_archive" --manifest "$manifest" --target-media-volume "$missing_volume" --i-understand-destructive-restore >/tmp/terrum-drill-missing-volume.log 2>&1; then
  die "Restore aceptó volumen destino inexistente"
fi
if docker volume inspect "$missing_volume" >/dev/null 2>&1; then
  die "Restore creó silenciosamente un volumen inexistente: $missing_volume"
fi

log "Failure mode: checksum corrupto"
bad_manifest="$BACKUP_DIR/bad.manifest"
cp "$manifest" "$bad_manifest"
sed -i 's/^db_dump_sha256=.*/db_dump_sha256=0000000000000000000000000000000000000000000000000000000000000000/' "$bad_manifest"
if "$ROOT_DIR/scripts/restore-prod.sh" --compose-file "$COMPOSE_FILE" --project-name "$PROJECT_DST" --postgres-db "$POSTGRES_DB" --postgres-user "$POSTGRES_USER" --db-dump "$db_dump" --media-archive "$media_archive" --manifest "$bad_manifest" --target-media-volume "$DST_MEDIA_VOLUME" --i-understand-destructive-restore >/tmp/terrum-drill-badchecksum.log 2>&1; then
  die "Restore aceptó checksum corrupto"
fi

log "Failure mode: path traversal en tar"
evil_tar="$BACKUP_DIR/evil.tar.gz"
evil_manifest="$BACKUP_DIR/evil.manifest"
mkdir -p "$TMP_DIR/evil"
printf 'evil' > "$TMP_DIR/evil/file.txt"
tar -czf "$evil_tar" -C "$TMP_DIR" --transform='s|^evil|../evil|' evil
cp "$manifest" "$evil_manifest"
evil_sha=$(sha256sum "$evil_tar" | awk '{print $1}')
sed -i "s|^media_archive_sha256=.*|media_archive_sha256=${evil_sha}|" "$evil_manifest"
if "$ROOT_DIR/scripts/restore-prod.sh" --compose-file "$COMPOSE_FILE" --project-name "$PROJECT_DST" --postgres-db "$POSTGRES_DB" --postgres-user "$POSTGRES_USER" --db-dump "$db_dump" --media-archive "$evil_tar" --manifest "$evil_manifest" --target-media-volume "$DST_MEDIA_VOLUME" --i-understand-destructive-restore >/tmp/terrum-drill-eviltar.log 2>&1; then
  die "Restore aceptó tar inseguro"
fi

log "Failure mode: dump estructuralmente inválido con checksum coherente"
invalid_dump="$BACKUP_DIR/invalid.dump"
invalid_manifest="$BACKUP_DIR/invalid.manifest"
printf 'not a postgres custom dump' > "$invalid_dump"
cp "$manifest" "$invalid_manifest"
invalid_sha=$(sha256sum "$invalid_dump" | awk '{print $1}')
sed -i "s|^db_dump_sha256=.*|db_dump_sha256=${invalid_sha}|" "$invalid_manifest"
before_invalid_restore=$(compose_dst exec -T postgres psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Atqc "SELECT COUNT(*) FROM projects WHERE slug = 'drill-project-${DRILL_ID}';")
if "$ROOT_DIR/scripts/restore-prod.sh" --compose-file "$COMPOSE_FILE" --project-name "$PROJECT_DST" --postgres-db "$POSTGRES_DB" --postgres-user "$POSTGRES_USER" --db-dump "$invalid_dump" --media-archive "$media_archive" --manifest "$invalid_manifest" --target-media-volume "$DST_MEDIA_VOLUME" --i-understand-destructive-restore >/tmp/terrum-drill-invalid-dump.log 2>&1; then
  die "Restore aceptó dump PostgreSQL inválido"
fi
after_invalid_restore=$(compose_dst exec -T postgres psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Atqc "SELECT COUNT(*) FROM projects WHERE slug = 'drill-project-${DRILL_ID}';")
[[ "$before_invalid_restore" == "$after_invalid_restore" ]] || die "El dump inválido alteró la DB destino"
restored_hash_after_invalid=$(docker run --rm -v "${DST_MEDIA_VOLUME}:/media:ro" alpine:3.20 sha256sum "/media/${SYNTHETIC_FILE}" | awk '{print $1}')
[[ "$restored_hash" == "$restored_hash_after_invalid" ]] || die "El dump inválido alteró la media destino"

log "RESULTADO: PASS"
log "Dump: $db_dump"
log "Media archive: $media_archive"
log "Manifest: $manifest"
log "Media hash origen/destino: $source_hash / $restored_hash"
