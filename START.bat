@echo off
setlocal enableextensions

where docker >nul 2>nul
if errorlevel 1 (
  echo Docker is required but was not found in PATH.
  exit /b 1
)

docker info >nul 2>nul
if errorlevel 1 (
  echo Docker is not running. Start Docker Desktop or the Docker daemon and try again.
  exit /b 1
)

echo Starting Fleet Management services...
docker compose up --build -d
if errorlevel 1 (
  echo docker compose failed. Trying docker-compose...
  docker-compose up --build -d
)

echo Waiting for backend health...
set "health="
for /l %%i in (1,1,40) do (
  powershell -NoProfile -Command "try { $r = Invoke-RestMethod -Uri 'http://localhost:8080/actuator/health' -TimeoutSec 5; if ($r.status -eq 'UP') { exit 0 } } catch { }; exit 1" >nul 2>nul
  if not errorlevel 1 (
    set "health=UP"
    goto :donecheck
  )
  echo   attempt %%i/40 - backend not ready yet...
  timeout /t 3 /nobreak >nul
)
:donecheck

if not defined health (
  echo Timed out waiting for backend health.
  echo Will still try to open the demo UI if the frontend is up...
) else (
  echo Backend is healthy.
)

where python >nul 2>nul
if not errorlevel 1 (
  echo Seeding demo data...
  python -m pip install -r scripts\requirements.txt >nul 2>nul
  python scripts\seed_demo_data.py || echo Demo data seeding skipped or failed gracefully.
) else (
  echo Python not found; skipping demo data seeding.
)

echo Waiting for demo UI on port 3001...
set "frontend="
for /l %%i in (1,1,20) do (
  powershell -NoProfile -Command "try { $r = Invoke-WebRequest -UseBasicParsing -Uri 'http://localhost:3001' -TimeoutSec 5; if ($r.StatusCode -ge 200 -and $r.StatusCode -lt 500) { exit 0 } } catch { }; exit 1" >nul 2>nul
  if not errorlevel 1 (
    set "frontend=UP"
    goto :frontendready
  )
  echo   attempt %%i/20 - frontend not ready yet...
  timeout /t 2 /nobreak >nul
)
:frontendready

echo.
echo Opening DEMO UI first: http://localhost:3001
REM Empty title "" is required so Windows "start" does not swallow the URL
start "" "http://localhost:3001"
timeout /t 2 /nobreak >nul

echo Opening Grafana second: http://localhost:3000
start "" "http://localhost:3000"

echo.
echo ============================================================
echo  DEMO / EVALUATOR UI  =  http://localhost:3001
echo  Grafana monitoring   =  http://localhost:3000  (admin / admin123)
echo  Backend health       =  http://localhost:8080/actuator/health
echo  Prometheus           =  http://localhost:9090
echo ============================================================
echo.
echo If the demo tab did not open, paste this in your browser:
echo   http://localhost:3001
echo.
pause
