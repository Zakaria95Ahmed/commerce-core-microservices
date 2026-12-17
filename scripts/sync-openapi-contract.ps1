param(
    [string]$ApiDocsUrl = "http://127.0.0.1:8080/v3/api-docs",
    [switch]$SkipClientGen
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$RepoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
$ContractFile = Join-Path $RepoRoot "contracts\openapi\openapi.json"
$UtilScript = Join-Path $RepoRoot "scripts\openapi-util.mjs"

Write-Host "[INFO] Fetching OpenAPI contract from $ApiDocsUrl ..." -ForegroundColor Cyan
node $UtilScript sync $ApiDocsUrl $ContractFile
if ($LASTEXITCODE -ne 0) { throw "Failed to sync OpenAPI contract." }

if (-not $SkipClientGen) {
    Push-Location (Join-Path $RepoRoot "frontend")
    npm run api:gen
    $genExit = $LASTEXITCODE
    Pop-Location
    if ($genExit -ne 0) { throw "Angular OpenAPI client generation failed ($genExit)." }
    Write-Host "[OK] Regenerated Angular OpenAPI client in frontend/libs/api-client/src/generated" -ForegroundColor Green
}