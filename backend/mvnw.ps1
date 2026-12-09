$ErrorActionPreference = "Stop"

if (Get-Command mvn -ErrorAction SilentlyContinue) {
    & mvn $args
    exit $LASTEXITCODE
}

$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$portableMvn = Join-Path $scriptDir ".maven\apache-maven-3.9.9\bin\mvn.cmd"

if (-not (Test-Path $portableMvn)) {
    Write-Host "========================================================" -ForegroundColor Cyan
    Write-Host "Maven not found. Automatically downloading Apache Maven..." -ForegroundColor Cyan
    Write-Host "========================================================" -ForegroundColor Cyan
    
    $zipPath = Join-Path $env:TEMP "apache-maven-bin.zip"
    $url = "https://archive.apache.org/dist/maven/maven-3/3.9.9/binaries/apache-maven-3.9.9-bin.zip"
    
    [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
    (New-Object System.Net.WebClient).DownloadFile($url, $zipPath)
    
    $targetDir = Join-Path $scriptDir ".maven"
    if (-not (Test-Path $targetDir)) {
        New-Item -ItemType Directory -Force -Path $targetDir | Out-Null
    }
    
    Write-Host "Extracting Maven into backend\.maven..." -ForegroundColor Yellow
    Expand-Archive -Path $zipPath -DestinationPath $targetDir -Force
    Remove-Item $zipPath -Force
    Write-Host "Maven setup complete!" -ForegroundColor Green
}

& $portableMvn $args
exit $LASTEXITCODE
