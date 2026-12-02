@echo off
chcp 65001 >nul
title CampusRide - stop
cd /d "%~dp0"

echo.
echo  CampusRide toqtatyluda...
docker compose down
echo.
echo  Toqtatyldy. Kelesi start.bat demo-derekterdi janadan jasaydy.
echo  (Derekterdi saqtap iske qosu: start.bat keep)
timeout /t 5 >nul
