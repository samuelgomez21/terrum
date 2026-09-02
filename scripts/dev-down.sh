#!/bin/sh
set -eu

if [ -f .env.dev.local ]; then
  docker compose --env-file .env.dev.local -f docker-compose.dev.yml down
else
  docker compose -f docker-compose.dev.yml down
fi

echo "Terrum desarrollo detenido. Los volúmenes se conservaron."
