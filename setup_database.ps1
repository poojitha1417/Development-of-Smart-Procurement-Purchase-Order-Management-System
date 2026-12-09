$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$schemaPath = Join-Path $scriptDir "docs\schema.sql"
$mysqlExe = "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"

Write-Host "========================================================" -ForegroundColor Cyan
Write-Host "Creating database and tables for Smart Procurement..." -ForegroundColor Cyan
Write-Host "========================================================" -ForegroundColor Cyan

Get-Content $schemaPath | & $mysqlExe -u root -proot

if ($LASTEXITCODE -eq 0) {
    Write-Host "`nSUCCESS! Database and tables created successfully!" -ForegroundColor Green
} else {
    Write-Host "`nFailed to create database. Please check MySQL service." -ForegroundColor Red
}
