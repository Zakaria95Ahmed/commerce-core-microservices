param(
    [string]$ApiDocsUrl = "http://127.0.0.1:8080/v3/api-docs"
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$RepoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
$ContractFile = Join-Path $RepoRoot "contracts\openapi\openapi.json"
$UtilScript = Join-Path $RepoRoot "scripts\openapi-util.mjs"

node $UtilScript check $ApiDocsUrl $ContractFile
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }