@echo off
chcp 65001 >nul
title CampusRide - autopilot demo
cd /d "%~dp0"

echo.
echo  CampusRide: tiri demo (avtopilot)
echo  -----------------------------------
echo  1) Docker Desktop qosuly bolu kerek.
echo  2) Demo-derekter jana jasalady (docker compose down -v / up).
echo.

docker info >nul 2>&1
if errorlevel 1 (
  echo  [!] Docker iske qosylmagan. Docker Desktop-ty ashyp, qaita koriniz.
  pause
  exit /b 1
)

echo  Derekqordy tazalap, zhobany iske qosu... (1-3 minut)
docker compose down -v >nul 2>&1
docker compose up -d --build --wait
if errorlevel 1 (
  echo  [!] Zhoba iske qosylmady. "docker compose logs backend" komandasyn tekseriniz.
  pause
  exit /b 1
)

cd frontend
if not exist node_modules (
  echo  Paketter ornatyluda...
  call npm install --no-audit --no-fund
)
call npx playwright install chromium >nul 2>&1

echo  Demo bastaldy. Brauzer terezesin zhappanyz.
node demo/autopilot.mjs
echo.
echo  Demo ayaqtaldy.
pause
