#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")" && pwd)"
cd "$ROOT_DIR"

if ! command -v docker >/dev/null 2>&1; then
  echo "Docker is required but was not found in PATH."
  exit 1
fi

if ! docker info >/dev/null 2>&1; then
  echo "Docker is not running. Start Docker Desktop or the Docker daemon and try again."
  exit 1
fi

echo "Starting Fleet Management services..."
docker-compose up --build -d

start_time=$(date +%s)
health=""
while true; do
  if curl -fsS http://localhost:8080/actuator/health >/tmp/fleet-health.txt 2>/dev/null; then
    health=$(grep -o '"status":"[^"]*"' /tmp/fleet-health.txt | head -n 1 | cut -d '"' -f 4 || true)
    if [[ "$health" == "UP" ]]; then
      echo "Backend is healthy."
      break
    fi
  fi
  if (( $(date +%s) - start_time >= 90 )); then
    echo "Timed out waiting for backend health to become UP."
    exit 1
  fi
  sleep 3
done

if command -v python3 >/dev/null 2>&1; then
  echo "Seeding demo data..."
  python3 -m pip install -r scripts/requirements.txt >/dev/null 2>&1 || true
  python3 scripts/seed_demo_data.py || echo "Demo data seeding skipped or failed gracefully."
else
  echo "Python not found; skipping demo data seeding."
fi

if command -v open >/dev/null 2>&1; then
  open http://localhost:3001 >/dev/null 2>&1 || true
  open http://localhost:3000 >/dev/null 2>&1 || true
elif command -v xdg-open >/dev/null 2>&1; then
  xdg-open http://localhost:3001 >/dev/null 2>&1 || true
  xdg-open http://localhost:3000 >/dev/null 2>&1 || true
fi

echo ""
echo "URLs"
echo "- Frontend: http://localhost:3001"
echo "- Backend health: http://localhost:8080/actuator/health"
echo "- Prometheus: http://localhost:9090"
echo "- Grafana: http://localhost:3000 (admin/admin123)"
