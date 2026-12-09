@echo off
cd /d "%~dp0"
echo ========================================================
echo   Applying Authentication Schema (Users Table)
echo ========================================================
echo.

"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -proot < "%~dp0docs\auth_schema.sql"

if %errorlevel% equ 0 (
    echo.
    echo ========================================================
    echo   SUCCESS! Users table created successfully!
    echo ========================================================
) else (
    echo.
    echo [ERROR] Failed to apply auth_schema.sql.
    echo Please verify MySQL is running and password is root.
)
pause
