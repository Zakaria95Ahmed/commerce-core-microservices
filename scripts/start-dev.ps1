Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$RepoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
$BackendDir = Join-Path $RepoRoot "backend"
$FrontendDir = Join-Path $RepoRoot "frontend"

function Test-PortListening([int]$Port) {
    $conn = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue
    return $null -ne $conn
}

if (-not (Test-PortListening 8080)) {
    Write-Host "[1/3] Starting Backend (Spring Boot 4.2 - dev profile) on port 8080..." -ForegroundColor Cyan
    Start-Process powershell -ArgumentList @(
        "-NoExit",
        "-Command",
        "$env:MEDIA_STORAGE_DIR = Join-Path '$BackendDir' 'storage\media'; Set-Location '$BackendDir'; .\mvnw.cmd -pl platform-app spring-boot:run '-Dspring-boot.run.profiles=dev'"
    )
    Write-Host "Waiting for backend readiness (/actuator/health)..." -ForegroundColor DarkGray
    $ready = $false
    for ($i = 0; $i -lt 45; $i++) {
        Start-Sleep -Seconds 2
        try {
            $null = Invoke-RestMethod -Uri "http://localhost:8080/actuator/health" -TimeoutSec 2
            $ready = $true
            break
        } catch { }
    }
    if (-not $ready) {
        Write-Warning "Backend is still starting; check the Backend terminal window."
    } else {
        Write-Host "[OK] Backend is UP on http://localhost:8080" -ForegroundColor Green
    }
} else {
    Write-Host "[OK] Backend already running on port 8080." -ForegroundColor Green
}

if (-not (Test-PortListening 4200)) {
    Write-Host "[2/3] Starting Storefront (Angular 22 SSR) on port 4200..." -ForegroundColor Cyan
    Start-Process powershell -ArgumentList @(
        "-NoExit",
        "-Command",
        "Set-Location '$FrontendDir'; npx nx serve storefront --port 4200"
    )
} else {
    Write-Host "[OK] Storefront already running on port 4200." -ForegroundColor Green
}

if (-not (Test-PortListening 4300)) {
    Write-Host "[3/3] Starting Admin Portal (Angular 22) on port 4300..." -ForegroundColor Cyan
    Start-Process powershell -ArgumentList @(
        "-NoExit",
        "-Command",
        "Set-Location '$FrontendDir'; npx nx serve admin --port 4300"
    )
} else {
    Write-Host "[OK] Admin Portal already running on port 4300." -ForegroundColor Green
}

Write-Host "`n============================================================" -ForegroundColor Green
Write-Host " Storefront : http://localhost:4200" -ForegroundColor White
Write-Host " Admin      : http://localhost:4300" -ForegroundColor White
Write-Host " Swagger UI : http://localhost:8080/swagger-ui.html" -ForegroundColor White
Write-Host "------------------------------------------------------------" -ForegroundColor DarkGray
Write-Host " Super Admin: superadmin / Admin@12345" -ForegroundColor Yellow
Write-Host " Customer   : customer   / Customer@12345" -ForegroundColor Yellow
Write-Host " Coupons    : WELCOME10  | SAVE150" -ForegroundColor Yellow
Write-Host "============================================================" -ForegroundColor Green