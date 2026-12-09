@echo off
title Smart Procurement Launcher
echo ========================================================
echo   Launching Smart Procurement System
echo ========================================================
echo.

start "Backend (Spring Boot)" cmd /c "%~dp0run_backend.bat"
start "Frontend (React Vite)" cmd /c "%~dp0run_frontend.bat"

echo Backend and Frontend windows launched!
echo.
echo - Backend API: http://localhost:8080/api
echo - Frontend UI:  http://localhost:5173
echo.
pause
