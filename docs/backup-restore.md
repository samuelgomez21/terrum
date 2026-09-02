# Backup, restore y drill de recuperación

Esta fase cubre los datos críticos actuales de Terrum:

- PostgreSQL productivo: servicio lógico `postgres`, datos en `postgres_data_prod:/var/lib/postgresql/data`.
- Media local persistida: `backend_media_prod:/app/storage/uploads`.

No se implementa S3/R2 todavía. El backup local no reemplaza una copia offsite ni storage cifrado.

## Backup operativo

```bash
POSTGRES_DB=terrum_prod \
POSTGRES_USER=terrum_prod_user \
BACKUP_DIR=backups \
./scripts/backup-prod.sh
```

Genera archivos con timestamp UTC:

- `terrum-postgres-YYYYMMDD-HHMMSS.dump`: dump lógico `pg_dump -Fc`.
- `terrum-media-YYYYMMDD-HHMMSS.tar.gz`: contenido relativo de `/app/storage/uploads`.
- `terrum-backup-YYYYMMDD-HHMMSS.manifest`: metadata, tamaños y SHA-256.

La carpeta `backups/` está ignorada por Git. Los scripts usan `umask 077` para que los archivos no queden world-readable.

## Restore seguro

El restore es destructivo: borra el schema `public` destino y reemplaza la media destino. Por eso no asume producción por defecto y exige flags explícitos.

Ejemplo para un ambiente aislado:

```bash
./scripts/restore-prod.sh \
  --compose-file /tmp/compose.yml \
  --project-name terrum-restore-target \
  --postgres-db terrum_drill \
  --postgres-user terrum_drill_user \
  --db-dump backups/terrum-postgres-YYYYMMDD-HHMMSS.dump \
  --media-archive backups/terrum-media-YYYYMMDD-HHMMSS.tar.gz \
  --manifest backups/terrum-backup-YYYYMMDD-HHMMSS.manifest \
  --target-media-volume terrum-restore-target_media \
  --i-understand-destructive-restore
```

Guardrails:

- Valida que dump, media y manifest existan.
- Rechaza dump/media vacíos.
- Verifica SHA-256 contra el manifest.
- Valida el dump con `pg_restore --list` antes de borrar el schema destino.
- Rechaza extracción tar con paths absolutos o `..`.
- Exige que el volumen de media destino exista para evitar restores sobre volúmenes creados por typo.
- Bloquea nombres `prod`/`dev` salvo `--allow-prod-dev-restore` para una restauración real planificada.

## Restore en producción real: política

No ejecutar sin ventana controlada. Procedimiento recomendado:

1. Detener escrituras de la aplicación.
2. Crear un backup previo de rollback.
3. Seleccionar backup y verificar manifest/checksums.
4. Restaurar en un ambiente aislado primero.
5. Restaurar DB y media sobre producción solo con aprobación explícita.
6. Validar schema, `flyway_schema_history`, conteos y archivos críticos.
7. Arrancar servicios y hacer smoke test.
8. Conservar backup de rollback.

## Drill aislado

```bash
./scripts/restore-drill.sh
```

El drill crea dos proyectos Compose temporales, uno origen y uno destino, con volúmenes propios. Inserta datos sintéticos, crea media dummy, ejecuta backup, restaura en un destino vacío y verifica:

- persistencia de filas PostgreSQL;
- FK proyecto/lote;
- `flyway_schema_history` contra la última migración real del proyecto;
- filename, tamaño y SHA-256 de la media;
- fallos seguros para backup inexistente, volumen destino inexistente, checksum corrupto, tar inseguro y dump PostgreSQL inválido con checksum coherente.

No toca `terrum-postgres-dev`, `terrum-backend-dev`, `terrum-frontend-dev`, `terrum-mailpit-dev`, `postgres_data_dev`, `postgres_data_prod` ni `backend_media_prod`.

## Retention, cifrado y offsite

`/backups/` local es un backup operativo para recuperación cercana, no un plan completo de disaster recovery. Si se pierde el host principal, también se pueden perder estos archivos.

Política mínima recomendada mientras no exista automatización probada:

- conservar localmente al menos los últimos 7 backups diarios y 4 backups semanales, ajustando según tamaño real de DB/media y espacio disponible;
- revisar espacio libre antes y después de cada backup operativo;
- no borrar automáticamente backups sin una política validada y con modo dry-run/verificación previa;
- ejecutar el restore drill de forma periódica y después de cambios en migraciones o volúmenes;
- copiar backups críticos a almacenamiento durable fuera del host antes de producción real.

Para producción real, los backups deben copiarse a almacenamiento cifrado y fuera del host principal. S3/R2 u otro proveedor queda pendiente para una fase futura.
