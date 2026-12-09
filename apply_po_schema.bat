@echo off
cd /d "%~dp0"
echo ========================================================
echo   Setting up Database Schema: Suppliers, Requisitions, POs
echo ========================================================
echo.

"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -proot < "%~dp0docs\schema.sql"

if %errorlevel% equ 0 (
    echo.
    echo ========================================================
    echo   SUCCESS! Database and all tables created successfully!
    echo ========================================================
) else (
    echo.
    echo [ERROR] Failed to run schema.sql.
    echo Please verify MySQL service is running and password is root.
)
pause
