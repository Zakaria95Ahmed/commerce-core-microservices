Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$RepoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
Set-Location $RepoRoot

Write-Host "`n[1/4] Backend Maven Verify (21 modules + Enforcer + ArchUnit + Security + 50k Export)..." -ForegroundColor Cyan
mvn -f .\backend\pom.xml verify
if ($LASTEXITCODE -ne 0) { throw "Backend Maven verify failed ($LASTEXITCODE)" }

Write-Host "`n[2/4] Frontend Nx Unit Tests (ui, i18n, platform-auth, platform-http, storefront, admin)..." -ForegroundColor Cyan
Push-Location (Join-Path $RepoRoot "frontend")
npx nx run-many -t test -p ui,i18n,platform-auth,platform-http,storefront,admin --skip-nx-cache
if ($LASTEXITCODE -ne 0) { Pop-Location; throw "Frontend unit tests failed ($LASTEXITCODE)" }

Write-Host "`n[3/4] Frontend Production Builds (Storefront SSR + Admin CSR)..." -ForegroundColor Cyan
npx nx run-many -t build -p storefront,admin --skip-nx-cache
if ($LASTEXITCODE -ne 0) { Pop-Location; throw "Frontend builds failed ($LASTEXITCODE)" }
Pop-Location

Write-Host "`n[4/4] RTL Logical Properties Verification..." -ForegroundColor Cyan
powershell -ExecutionPolicy Bypass -File .\scripts\check-rtl-logical.ps1
if ($LASTEXITCODE -ne 0) { throw "RTL logical properties check failed ($LASTEXITCODE)" }

Write-Host "`n[PASS] ALL VERIFICATION GATES SUCCEEDED!" -ForegroundColor Green