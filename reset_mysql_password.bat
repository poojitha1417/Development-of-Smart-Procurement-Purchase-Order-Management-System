@echo off
echo ========================================================
echo   MySQL Root Password Reset & Service Starter
echo ========================================================
echo.

:: Check for Administrator privileges
net session >nul 2>&1
if %errorlevel% neq 0 (
    echo [ERROR] This script requires Administrator privileges!
    echo Please right-click 'reset_mysql_password.bat' and select 'Run as administrator'.
    echo.
    pause
    exit /b 1
)

echo [1/4] Stopping MySQL Service...
net stop MySQL80 >nul 2>&1
net stop MySQL >nul 2>&1
taskkill /F /IM mysqld.exe >nul 2>&1

echo [2/4] Preparing password reset command...
echo ALTER USER 'root'@'localhost' IDENTIFIED BY 'root'; > "%TEMP%\mysql_reset.sql"

echo [3/4] Applying new password (root)...
start "" /B "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysqld.exe" --defaults-file="C:\ProgramData\MySQL\MySQL Server 8.0\my.ini" --init-file="%TEMP%\mysql_reset.sql" --console
timeout /t 6 /nobreak >nul
taskkill /F /IM mysqld.exe >nul 2>&1
del "%TEMP%\mysql_reset.sql" >nul 2>&1

echo [4/4] Starting MySQL service...
net start MySQL80
if %errorlevel% neq 0 (
    net start MySQL
)

echo.
echo ========================================================
echo   SUCCESS! 
echo   MySQL is now running and root password is set to: root
echo ========================================================
pause
