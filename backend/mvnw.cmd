@echo off
setlocal

:: 1. Check if mvn is installed and in PATH
where mvn >nul 2>&1
if %errorlevel% equ 0 (
    mvn %*
    exit /b %errorlevel%
)

:: 2. Check if local portable maven already exists
set "PORTABLE_MVN=%~dp0.maven\apache-maven-3.9.9\bin\mvn.cmd"
if exist "%PORTABLE_MVN%" (
    call "%PORTABLE_MVN%" %*
    exit /b %errorlevel%
)

:: 3. Download & setup portable Maven automatically
echo ========================================================
echo Maven is not installed on this machine.
echo Automatically downloading portable Apache Maven 3.9.9...
echo ========================================================
echo.

set "MAVEN_URL=https://archive.apache.org/dist/maven/maven-3/3.9.9/binaries/apache-maven-3.9.9-bin.zip"
set "MAVEN_ZIP=%TEMP%\apache-maven-bin.zip"

powershell -Command "[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12; (New-Object System.Net.WebClient).DownloadFile('%MAVEN_URL%', '%MAVEN_ZIP%')"

if not exist "%MAVEN_ZIP%" (
    echo [ERROR] Could not download Maven. Please check your internet connection.
    pause
    exit /b 1
)

echo Extracting Maven into backend\.maven...
if not exist "%~dp0.maven" mkdir "%~dp0.maven"
powershell -Command "Expand-Archive -Path '%MAVEN_ZIP%' -DestinationPath '%~dp0.maven' -Force"
del /f /q "%MAVEN_ZIP%" >nul 2>&1

if exist "%PORTABLE_MVN%" (
    echo ========================================================
    echo Maven setup complete! Running command...
    echo ========================================================
    echo.
    call "%PORTABLE_MVN%" %*
    exit /b %errorlevel%
) else (
    echo [ERROR] Maven installation failed.
    pause
    exit /b 1
)
