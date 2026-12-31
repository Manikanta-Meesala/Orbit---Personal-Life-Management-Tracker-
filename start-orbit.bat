@echo off
title ORBIT Launcher
setlocal enabledelayedexpansion

set "ORBIT_ROOT=%~dp0"
if "%ORBIT_ROOT:~-1%"=="\" set "ORBIT_ROOT=%ORBIT_ROOT:~0,-1%"
cd /d "%ORBIT_ROOT%"

echo.
echo   ==========================================
echo     ORBIT - Personal Life Management System
echo   ==========================================
echo.

:: 1. Ensure Docker Desktop and PostgreSQL are running
docker info >nul 2>&1
if not errorlevel 1 goto docker_ready

if not exist "C:\Program Files\Docker\Docker\Docker Desktop.exe" (
    echo [ERROR] Docker is not running and Docker Desktop was not found.
    echo         Start PostgreSQL manually on port 5432, then press any key to continue.
    pause
    goto start_services
)

echo [1/4] Starting Docker Desktop...
start "" "C:\Program Files\Docker\Docker\Docker Desktop.exe"
echo Waiting for Docker engine to become ready...
set /a tries=0

:wait_docker
set /a tries+=1
timeout /t 2 /nobreak >nul
docker info >nul 2>&1
if not errorlevel 1 goto docker_ready
if !tries! lss 30 goto wait_docker
echo.
echo [WARN] Docker Desktop did not become ready in time.
echo        Please finish starting Docker Desktop, then double-click ORBIT again.
echo.
pause
exit /b 1

:docker_ready
echo [2/4] Starting PostgreSQL database...
docker compose up -d postgres
if errorlevel 1 (
    echo [WARN] Could not start postgres container automatically. Continuing anyway...
)

set /a pgtries=0
:wait_pg
set /a pgtries+=1
powershell -NoProfile -Command "try { $c = New-Object Net.Sockets.TcpClient('localhost', 5432); $c.Close(); exit 0 } catch { exit 1 }" >nul 2>&1
if not errorlevel 1 goto start_services
if !pgtries! lss 20 (
    timeout /t 1 /nobreak >nul
    goto wait_pg
)

:start_services
:: 3. Start Spring Boot backend (skip if already listening on 8080)
powershell -NoProfile -Command "try { $c = New-Object Net.Sockets.TcpClient('localhost', 8080); $c.Close(); exit 0 } catch { exit 1 }" >nul 2>&1
if errorlevel 1 (
    echo [3/4] Starting Spring Boot backend on http://localhost:8080 ...
    start "ORBIT Backend" cmd /k "cd /d ""%ORBIT_ROOT%"" && backend\mvnw.cmd -f backend\pom.xml spring-boot:run -Dspring-boot.run.profiles=dev"
) else (
    echo [3/4] Backend already running on http://localhost:8080
)

:: 4. Start Vite frontend (skip if already listening on 5173)
powershell -NoProfile -Command "try { $c = New-Object Net.Sockets.TcpClient('localhost', 5173); $c.Close(); exit 0 } catch { exit 1 }" >nul 2>&1
if errorlevel 1 (
    echo [4/4] Starting React PWA frontend on http://localhost:5173 ...
    start "ORBIT Frontend" cmd /k "cd /d ""%ORBIT_ROOT%\frontend"" && npm run dev"
) else (
    echo [4/4] Frontend already running on http://localhost:5173
)

:: 5. Wait for Backend /actuator/health AND Frontend port before opening browser
echo.
echo Waiting for backend API to finish starting...
set /a btries=0
:wait_be
set /a btries+=1
powershell -NoProfile -Command "try { $r = Invoke-WebRequest -UseBasicParsing -TimeoutSec 2 http://localhost:8080/actuator/health; if ($r.StatusCode -eq 200) { exit 0 } else { exit 1 } } catch { exit 1 }" >nul 2>&1
if not errorlevel 1 goto wait_fe_start
if !btries! lss 60 (
    timeout /t 1 /nobreak >nul
    goto wait_be
)

:wait_fe_start
echo Waiting for frontend server...
set /a ftries=0
:wait_fe
set /a ftries+=1
powershell -NoProfile -Command "try { $c = New-Object Net.Sockets.TcpClient('localhost', 5173); $c.Close(); exit 0 } catch { exit 1 }" >nul 2>&1
if not errorlevel 1 goto open_browser
if !ftries! lss 30 (
    timeout /t 1 /nobreak >nul
    goto wait_fe
)

:open_browser
start "" "http://localhost:5173"
echo.
echo ORBIT is ready! Keep the "ORBIT Backend" and "ORBIT Frontend" windows open.
echo Run stop-orbit.bat anytime to shut everything down cleanly.
timeout /t 3 /nobreak >nul
exit /b 0
