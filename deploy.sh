#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
command -v docker >/dev/null || { echo "Install Docker first"; exit 1; }
docker compose version >/dev/null
if [ ! -f .env ]; then
  umask 077
  printf 'DB_PASSWORD=%s\nJWT_SECRET=%s\n' "$(openssl rand -hex 32)" "$(openssl rand -hex 32)" > .env
fi
docker compose up -d --build
echo "Waiting for backend tables..."
for attempt in $(seq 1 120); do
  if docker compose exec -T db psql -U app -d my_collection -v ON_ERROR_STOP=1 -c "INSERT INTO my_collection.role (name, is_deleted) VALUES ('ROLE_USER', false) ON CONFLICT (name) DO NOTHING;" >/dev/null 2>&1; then
    docker compose ps
    echo "Open http://YOUR_SERVER_IP and check registration."
    exit 0
  fi
  sleep 3
done
docker compose logs --tail=80 backend
exit 1
