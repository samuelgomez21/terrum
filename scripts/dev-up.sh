#!/bin/sh
set -eu

docker compose -f docker-compose.dev.yml up -d

echo "Terrum desarrollo levantándose:"
echo "- Frontend:   http://localhost:8081"
echo "- Backend:    http://localhost:8080"
echo "- PostgreSQL: localhost:5433 -> postgres:5432"
