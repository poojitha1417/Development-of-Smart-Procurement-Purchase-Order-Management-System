@echo off
title Smart Procurement Backend
cd /d "%~dp0backend"
echo ========================================================
echo   Starting Smart Procurement Backend (Spring Boot)
echo   API Base: http://localhost:8080/api
echo ========================================================
echo.

call mvnw.cmd spring-boot:run
pause
