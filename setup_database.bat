@echo off
cd /d "%~dp0"
echo ========================================================
echo   Setting up Database: smart_procurement_db
echo ========================================================
echo.

"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -proot < "%~dp0docs\schema.sql"

if %errorlevel% equ 0 (
    echo.
    echo ========================================================
    echo   SUCCESS! Database and tables created successfully!
    echo ========================================================
) else (
    echo.
    echo [ERROR] Failed to run schema.sql. Please verify MySQL service is running.
)
pause
