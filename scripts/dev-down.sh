#!/bin/sh
set -eu

docker compose -f docker-compose.dev.yml down

echo "Terrum desarrollo detenido. Los volúmenes se conservaron."
