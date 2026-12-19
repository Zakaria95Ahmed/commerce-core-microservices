Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$RepoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
$BackendDir = Join-Path $RepoRoot "backend"
$FrontendDir = Join-Path $RepoRoot "frontend"
$KafkaCompose = Join-Path $RepoRoot "deploy\docker-compose.kafka.yml"

function Test-PortListening([int]$Port) {
    $conn = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue
    return $null -ne $conn
}

function Wait-Port([string]$Name, [int]$Port, [int]$Attempts = 45) {
    Write-Host "Waiting for $Name (port $Port)..." -ForegroundColor DarkGray
    for ($i = 0; $i -lt $Attempts; $i++) {
        if (Test-PortListening $Port) {
            Write-Host "[OK] $Name is listening on port $Port" -ForegroundColor Green
            return
        }
        Start-Sleep -Seconds 2
    }
    throw "$Name did not start listening on port $Port in time."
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

# 0. Pre-flight check: PostgreSQL (5432)
if (-not (Test-PortListening 5432)) {
    Write-Host "[0/7] PostgreSQL (port 5432) is not listening. Attempting auto-start..." -ForegroundColor Yellow
    $pgSvc = Get-Service -Name "postgresql*" -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($pgSvc -and $pgSvc.Status -ne "Running") {
        try { Start-Service -Name $pgSvc.Name -ErrorAction Stop; Start-Sleep -Seconds 3 } catch { }
    }
    if (-not (Test-PortListening 5432) -and (Get-Command docker -ErrorAction SilentlyContinue)) {
        $pgContainer = docker ps -a --format "{{.Names}}" 2>$null | Where-Object { $_ -match "postgres" } | Select-Object -First 1
        if ($pgContainer) { docker start $pgContainer | Out-Null; Start-Sleep -Seconds 3 }
    }
    if (-not (Test-PortListening 5432)) {
        throw "PostgreSQL is NOT running on localhost:5432. Start PostgreSQL first."
    }
}
Write-Host "[OK] PostgreSQL is listening on port 5432." -ForegroundColor Green

# 1. Apache Kafka (KRaft, port 9092) + Kafka UI (port 8090)
if (-not (Test-PortListening 9092)) {
    Write-Host "[1/7] Starting Apache Kafka (KRaft) and Kafka UI via Docker Compose..." -ForegroundColor Cyan
    docker compose -f $KafkaCompose up -d
    if ($LASTEXITCODE -ne 0) { throw "Failed to start Apache Kafka via docker compose." }
    Wait-Port "Apache Kafka (KRaft)" 9092 60
    Start-Sleep -Seconds 4
} else {
    Write-Host "[OK] Apache Kafka already listening on port 9092." -ForegroundColor Green
}

# 2. Core Platform Service (port 8081 with Kafka Outbox Producer enabled)
if (-not (Test-PortListening 8081)) {
    Write-Host "[2/7] Starting Core Platform Service (platform-app) on port 8081 (Kafka Outbox ON)..." -ForegroundColor Cyan
    Start-Process powershell -ArgumentList @(
        "-NoExit",
        "-Command",
        "`$env:SERVER_PORT = '8081'; `$env:MICROSERVICES_KAFKA_ENABLED = 'true'; `$env:KAFKA_BOOTSTRAP_SERVERS = 'localhost:9092'; `$env:MEDIA_STORAGE_DIR = Join-Path '$BackendDir' 'storage\media'; Set-Location '$BackendDir'; .\mvnw.cmd -pl platform-app spring-boot:run '-Dspring-boot.run.profiles=dev'"
    )
    Wait-HttpHealth "Core Platform (8081)" "http://localhost:8081/actuator/health"
} else {
    Write-Host "[OK] Core Platform already running on port 8081." -ForegroundColor Green
}

# 3. Standalone Notification Microservice (port 8082 consuming Kafka + streaming SSE)
if (-not (Test-PortListening 8082)) {
    Write-Host "[3/7] Starting Notification Microservice on port 8082 (Kafka Consumer + SSE)..." -ForegroundColor Cyan
    Start-Process powershell -ArgumentList @(
        "-NoExit",
        "-Command",
        "`$env:NOTIFICATION_SERVICE_PORT = '8082'; `$env:KAFKA_BOOTSTRAP_SERVERS = 'localhost:9092'; Set-Location '$BackendDir'; .\mvnw.cmd -pl services/notification-service spring-boot:run"
    )
    Wait-HttpHealth "Notification Service (8082)" "http://localhost:8082/actuator/health"
} else {
    Write-Host "[OK] Notification Service already running on port 8082." -ForegroundColor Green
}

# 4. Standalone Reporting Microservice (port 8083 - KPIs, SXSSF Excel/Word/PDF Exports -> Kafka)
if (-not (Test-PortListening 8083)) {
    Write-Host "[4/7] Starting Reporting Microservice on port 8083 (Heavy Exports + Kafka Producer)..." -ForegroundColor Cyan
    Start-Process powershell -ArgumentList @(
        "-NoExit",
        "-Command",
        "`$env:REPORTING_SERVICE_PORT = '8083'; `$env:KAFKA_BOOTSTRAP_SERVERS = 'localhost:9092'; `$env:EXPORT_STORAGE_DIR = Join-Path '$BackendDir' 'storage\exports'; Set-Location '$BackendDir'; .\mvnw.cmd -pl services/reporting-service spring-boot:run"
    )
    Wait-HttpHealth "Reporting Service (8083)" "http://localhost:8083/actuator/health"
} else {
    Write-Host "[OK] Reporting Service already running on port 8083." -ForegroundColor Green
}

# 5. API Gateway (port 8080 -> routes /notifications/** to 8082, /reports/** to 8083, rest to 8081)
if (-not (Test-PortListening 8080)) {
    Write-Host "[5/7] Starting API Gateway on port 8080..." -ForegroundColor Cyan
    Start-Process powershell -ArgumentList @(
        "-NoExit",
        "-Command",
        "`$env:GATEWAY_PORT = '8080'; `$env:CORE_PLATFORM_URL = 'http://localhost:8081'; `$env:NOTIFICATION_SERVICE_URL = 'http://localhost:8082'; `$env:REPORTING_SERVICE_URL = 'http://localhost:8083'; Set-Location '$BackendDir'; .\mvnw.cmd -pl services/api-gateway spring-boot:run"
    )
    Wait-HttpHealth "API Gateway (8080)" "http://localhost:8080/actuator/health"
} else {
    Write-Host "[OK] API Gateway already running on port 8080." -ForegroundColor Green
}

# 6. Storefront (port 4200 - untouched Angular app talking to Gateway :8080)
if (-not (Test-PortListening 4200)) {
    Write-Host "[6/7] Starting Storefront (Angular 22 SSR) on port 4200..." -ForegroundColor Cyan
    Start-Process powershell -ArgumentList @(
        "-NoExit",
        "-Command",
        "Set-Location '$FrontendDir'; npx nx serve storefront --port 4200"
    )
} else {
    Write-Host "[OK] Storefront already running on port 4200." -ForegroundColor Green
}

# 7. Admin Portal (port 4300 - untouched Angular app talking to Gateway :8080)
if (-not (Test-PortListening 4300)) {
    Write-Host "[7/7] Starting Admin Portal (Angular 22 CSR) on port 4300..." -ForegroundColor Cyan
    Start-Process powershell -ArgumentList @(
        "-NoExit",
        "-Command",
        "Set-Location '$FrontendDir'; npx nx serve admin --port 4300"
    )
} else {
    Write-Host "[OK] Admin Portal already running on port 4300." -ForegroundColor Green
}

Write-Host "`n==========================================================================" -ForegroundColor Green
Write-Host " MICROSERVICES TOPOLOGY (M3 - Kafka + Notification + Reporting Services)" -ForegroundColor Cyan
Write-Host "--------------------------------------------------------------------------" -ForegroundColor DarkGray
Write-Host " API Gateway          : http://localhost:8080  (/api/v1/gateway/routes)" -ForegroundColor White
Write-Host " Core Platform        : http://localhost:8081  (Kafka Outbox Producer)" -ForegroundColor White
Write-Host " Notification Service : http://localhost:8082  (Kafka Consumer + SSE)" -ForegroundColor White
Write-Host " Reporting Service    : http://localhost:8083  (KPIs + XLSX/DOCX/PDF)" -ForegroundColor White
Write-Host " Apache Kafka (KRaft) : localhost:9092         (Kafka UI: http://localhost:8090)" -ForegroundColor Yellow
Write-Host " Storefront (Angular) : http://localhost:4200  (Zero Frontend Changes)" -ForegroundColor White
Write-Host " Admin Portal         : http://localhost:4300  (Live SSE + Reports)" -ForegroundColor White
Write-Host "==========================================================================" -ForegroundColor Green