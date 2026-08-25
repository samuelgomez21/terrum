#!/bin/sh
set -eu

if [ -f .env.dev.local ]; then
  docker compose --env-file .env.dev.local -f docker-compose.dev.yml up -d
else
  docker compose -f docker-compose.dev.yml up -d
fi

echo "Terrum desarrollo levantándose:"
echo "- Frontend:   http://localhost:8081"
echo "- Backend:    http://localhost:8080"
echo "- PostgreSQL: localhost:5433 -> postgres:5432"
echo "- Mailpit UI: http://localhost:8026"
