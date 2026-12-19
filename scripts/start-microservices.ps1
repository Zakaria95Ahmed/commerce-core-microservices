Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$RepoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
$BackendDir = Join-Path $RepoRoot "backend"
$FrontendDir = Join-Path $RepoRoot "frontend"

function Test-PortListening([int]$Port) {
    $conn = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue
    return $null -ne $conn
}

function Wait-HttpHealth([string]$Name, [string]$Url, [int]$Attempts = 45) {
    Write-Host "Waiting for $Name ($Url)..." -ForegroundColor DarkGray
    for ($i = 0; $i -lt $Attempts; $i++) {
        Start-Sleep -Seconds 2
        try {
            $null = Invoke-RestMethod -Uri $Url -TimeoutSec 2
            Write-Host "[OK] $Name is UP ($Url)" -ForegroundColor Green
            return
        } catch { }
    }
    throw "$Name did not become ready at $Url in time."
}

# 0. Pre-flight check: PostgreSQL on port 5432
if (-not (Test-PortListening 5432)) {
    Write-Host "[0/4] PostgreSQL (port 5432) is not listening. Attempting auto-start..." -ForegroundColor Yellow
    $pgSvc = Get-Service -Name "postgresql*" -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($pgSvc -and $pgSvc.Status -ne "Running") {
        try {
            Start-Service -Name $pgSvc.Name -ErrorAction Stop
            Start-Sleep -Seconds 3
        } catch {
            Write-Warning "Could not start Windows service '$($pgSvc.Name)' (may require Admin PowerShell)."
        }
    }
    if (-not (Test-PortListening 5432) -and (Get-Command docker -ErrorAction SilentlyContinue)) {
        $pgContainer = docker ps -a --format "{{.Names}}" 2>$null | Where-Object { $_ -match "postgres" } | Select-Object -First 1
        if ($pgContainer) {
            Write-Host "Starting Docker container '$pgContainer'..." -ForegroundColor Cyan
            docker start $pgContainer | Out-Null
            Start-Sleep -Seconds 3
        }
    }
    if (-not (Test-PortListening 5432)) {
        throw "PostgreSQL is NOT running on localhost:5432. Start Docker Desktop / PostgreSQL service first, then re-run start-microservices.ps1."
    }
}
Write-Host "[OK] PostgreSQL is listening on port 5432." -ForegroundColor Green

# 1. Core Platform Service (port 8081)
if (-not (Test-PortListening 8081)) {
    Write-Host "[1/4] Starting Core Platform Service (platform-app) on port 8081..." -ForegroundColor Cyan
    Start-Process powershell -ArgumentList @(
        "-NoExit",
        "-Command",
        "`$env:SERVER_PORT = '8081'; `$env:MEDIA_STORAGE_DIR = Join-Path '$BackendDir' 'storage\media'; Set-Location '$BackendDir'; .\mvnw.cmd -pl platform-app spring-boot:run '-Dspring-boot.run.profiles=dev'"
    )
    Wait-HttpHealth "Core Platform (8081)" "http://localhost:8081/actuator/health"
} else {
    Write-Host "[OK] Core Platform already running on port 8081." -ForegroundColor Green
}

# 2. API Gateway (port 8080 -> routes to 8081 in M1)
if (-not (Test-PortListening 8080)) {
    Write-Host "[2/4] Starting API Gateway on port 8080..." -ForegroundColor Cyan
    Start-Process powershell -ArgumentList @(
        "-NoExit",
        "-Command",
        "`$env:GATEWAY_PORT = '8080'; `$env:CORE_PLATFORM_URL = 'http://localhost:8081'; Set-Location '$BackendDir'; .\mvnw.cmd -pl services/api-gateway spring-boot:run"
    )
    Wait-HttpHealth "API Gateway (8080)" "http://localhost:8080/actuator/health"
} else {
    Write-Host "[OK] API Gateway already running on port 8080." -ForegroundColor Green
}

# 3. Storefront (port 4200 - untouched Angular app talking to Gateway :8080)
if (-not (Test-PortListening 4200)) {
    Write-Host "[3/4] Starting Storefront (Angular 22 SSR) on port 4200..." -ForegroundColor Cyan
    Start-Process powershell -ArgumentList @(
        "-NoExit",
        "-Command",
        "Set-Location '$FrontendDir'; npx nx serve storefront --port 4200"
    )
} else {
    Write-Host "[OK] Storefront already running on port 4200." -ForegroundColor Green
}

# 4. Admin Portal (port 4300 - untouched Angular app talking to Gateway :8080)
if (-not (Test-PortListening 4300)) {
    Write-Host "[4/4] Starting Admin Portal (Angular 22 CSR) on port 4300..." -ForegroundColor Cyan
    Start-Process powershell -ArgumentList @(
        "-NoExit",
        "-Command",
        "Set-Location '$FrontendDir'; npx nx serve admin --port 4300"
    )
} else {
    Write-Host "[OK] Admin Portal already running on port 4300." -ForegroundColor Green
}

Write-Host "`n================================================================" -ForegroundColor Green
Write-Host " MICROSERVICES TOPOLOGY (M1 - Strangler Fig via API Gateway)" -ForegroundColor Cyan
Write-Host "----------------------------------------------------------------" -ForegroundColor DarkGray
Write-Host " API Gateway   : http://localhost:8080  (Routes: /api/v1/gateway/routes)" -ForegroundColor White
Write-Host " Core Platform : http://localhost:8081  (Upstream behind Gateway)" -ForegroundColor White
Write-Host " Storefront    : http://localhost:4200  (Connects to :8080)" -ForegroundColor White
Write-Host " Admin Portal  : http://localhost:4300  (Connects to :8080)" -ForegroundColor White
Write-Host "================================================================" -ForegroundColor Green