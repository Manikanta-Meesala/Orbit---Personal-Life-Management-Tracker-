@echo off
title Stop ORBIT
echo Stopping ORBIT Frontend and Backend windows...
taskkill /FI "WINDOWTITLE eq ORBIT Frontend*" /T /F >nul 2>&1
taskkill /FI "WINDOWTITLE eq ORBIT Backend*" /T /F >nul 2>&1
echo Stopping PostgreSQL container...
cd /d "%~dp0"
docker compose stop postgres >nul 2>&1
echo ORBIT stopped.
timeout /t 2 /nobreak >nul

