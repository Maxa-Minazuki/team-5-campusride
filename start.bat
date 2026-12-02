@echo off
chcp 65001 >nul
title CampusRide - start
cd /d "%~dp0"

echo.
echo  CampusRide iske qosyluda...
echo  ---------------------------

docker info >nul 2>&1
if errorlevel 1 (
  echo  Docker Desktop iske qosyluda, kute turynyz...
  if exist "%LOCALAPPDATA%\Programs\DockerDesktop\Docker Desktop.exe" start "" "%LOCALAPPDATA%\Programs\DockerDesktop\Docker Desktop.exe"
  if exist "%ProgramFiles%\Docker\Docker\Docker Desktop.exe" start "" "%ProgramFiles%\Docker\Docker\Docker Desktop.exe"
  for /l %%i in (1,1,60) do (
    docker info >nul 2>&1 && goto docker_ready
    timeout /t 3 /nobreak >nul
  )
  echo  [!] Docker iske qosylmady. Docker Desktop-ty qolmen ashyp, qaita koriniz.
  pause
  exit /b 1
)
:docker_ready

rem Demo trips are created relative to start time, so every start gets fresh demo data.
rem "start.bat keep" keeps the current database instead.
if /i not "%~1"=="keep" (
  echo  Demo-derekter janadan jasalady...
  docker compose down -v >nul 2>&1
)

echo  Konteynerler iske qosyluda (birinshi ret 3-5 minut)...
docker compose up -d --build --wait
if errorlevel 1 (
  echo  [!] Zhoba iske qosylmady. Tekseru: docker compose logs backend
  pause
  exit /b 1
)

echo.
echo  Dayin!  Sait:     http://localhost:3000
echo          Swagger:  http://localhost:8080/swagger-ui.html
echo          Barlyq demo-akkaunttardyn qupiyasozi: Campus2026
echo.
echo  Toqtatu ushin: stop.bat
start "" http://localhost:3000
timeout /t 5 >nul
