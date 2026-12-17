param(
    [string]$ApiDocsUrl = "http://localhost:8080/v3/api-docs",
    [string]$OutputPath = "contracts/openapi/openapi.json",
    [switch]$CheckDrift
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$fullOutput = Join-Path (Get-Location).Path $OutputPath
$mjsPath = Join-Path $PSScriptRoot "export-openapi.mjs"

$nodeArgs = @($mjsPath, $ApiDocsUrl, $fullOutput)
if ($CheckDrift) {
    $nodeArgs += "--check-drift"
}

& node @nodeArgs
if ($LASTEXITCODE -ne 0) {
    exit $LASTEXITCODE
}