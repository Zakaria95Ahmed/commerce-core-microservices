param(
    [string]$ApiBase = "http://127.0.0.1:8080",
    [string]$StorefrontUrl = "http://localhost:4200",
    [string]$AdminUrl = "http://localhost:4300"
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

function Invoke-WebWithFallback([string]$Url, [int]$TimeoutSec = 8) {
    try {
        return Invoke-WebRequest -Uri $Url -UseBasicParsing -TimeoutSec $TimeoutSec
    } catch {
        if ($Url -match "://localhost:") {
            $alt = $Url -replace "://localhost:", "://127.0.0.1:"
            return Invoke-WebRequest -Uri $alt -UseBasicParsing -TimeoutSec $TimeoutSec
        }
        if ($Url -match "://127\.0\.0\.1:") {
            $alt = $Url -replace "://127\.0\.0\.1:", "://localhost:"
            return Invoke-WebRequest -Uri $alt -UseBasicParsing -TimeoutSec $TimeoutSec
        }
        throw
    }
}

$api = $ApiBase.Trim().TrimEnd('/')
$sf  = $StorefrontUrl.Trim().TrimEnd('/')
$adm = $AdminUrl.Trim().TrimEnd('/')

Write-Host "[1/5] Checking Backend Health ($api/actuator/health)..." -ForegroundColor Cyan
$health = Invoke-RestMethod -Uri ($api + "/actuator/health") -TimeoutSec 5
if ($health.status -ne "UP") { throw "Backend health is not UP" }

Write-Host "[2/5] Checking Public Payment Providers..." -ForegroundColor Cyan
$providers = Invoke-RestMethod -Uri ($api + "/api/v1/payments/providers/public") -TimeoutSec 5
if (-not ($providers | Where-Object { $_.code -eq "COD" })) { throw "Default COD payment provider missing" }

Write-Host "[3/5] Checking OpenAPI Zero-Drift..." -ForegroundColor Cyan
powershell -ExecutionPolicy Bypass -File .\scripts\check-openapi-drift.ps1 -ApiDocsUrl ($api + "/v3/api-docs")
if ($LASTEXITCODE -ne 0) { throw "OpenAPI drift detected" }

Write-Host "[4/5] Checking Storefront HTTP 200 ($sf)..." -ForegroundColor Cyan
$sfResp = Invoke-WebWithFallback -Url $sf
if ($sfResp.StatusCode -ne 200) { throw "Storefront returned $($sfResp.StatusCode)" }

Write-Host "[5/5] Checking Admin Portal HTTP 200 + noindex ($adm)..." -ForegroundColor Cyan
$admResp = Invoke-WebWithFallback -Url $adm
if ($admResp.StatusCode -ne 200 -or $admResp.Content -notmatch "noindex") {
    throw "Admin portal failed health/noindex check"
}

Write-Host "[PASS] End-to-End Smoke Test Passed!" -ForegroundColor Green