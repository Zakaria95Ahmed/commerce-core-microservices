param(
    [string]$ContainerName = "ecommerce-postgres",
    [string]$DbName = "ecommerce",
    [string]$DbUser = "ecommerce",
    [string]$BackupRoot = ".\backups"
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$RepoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
$Stamp = (Get-Date).ToUniversalTime().ToString("yyyyMMdd-HHmmssZ")
$TargetDir = Join-Path (Join-Path $RepoRoot $BackupRoot) $Stamp
New-Item -ItemType Directory -Force -Path $TargetDir | Out-Null

$DbDumpFile = Join-Path $TargetDir "database.dump"
Write-Host "[1/3] Dumping PostgreSQL database '$DbName' from container '$ContainerName'..." -ForegroundColor Cyan
docker exec $ContainerName pg_dump -U $DbUser -d $DbName -Fc -f /tmp/ecommerce.dump
if ($LASTEXITCODE -ne 0) { throw "pg_dump failed ($LASTEXITCODE)" }
docker cp "${ContainerName}:/tmp/ecommerce.dump" $DbDumpFile
docker exec $ContainerName rm -f /tmp/ecommerce.dump

$MediaDir = Join-Path $RepoRoot "backend\storage\media"
$MediaZip = Join-Path $TargetDir "media.zip"
Write-Host "[2/3] Archiving local media storage..." -ForegroundColor Cyan
if (Test-Path $MediaDir) {
    Compress-Archive -Path (Join-Path $MediaDir "*") -DestinationPath $MediaZip -Force
} else {
    Write-Host "[WARN] No local media directory at $MediaDir (skipping media archive)." -ForegroundColor Yellow
}

Write-Host "[3/3] Writing SHA-256 checksum manifest..." -ForegroundColor Cyan
$manifest = New-Object System.Collections.Generic.List[string]
Get-ChildItem $TargetDir -File | ForEach-Object {
    $hash = (Get-FileHash -Algorithm SHA256 -Path $_.FullName).Hash
    $manifest.Add("$hash  $($_.Name)")
}
[System.IO.File]::WriteAllText((Join-Path $TargetDir "SHA256SUMS.txt"), ($manifest -join "`n") + "`n", (New-Object System.Text.UTF8Encoding($false)))

Write-Host "[OK] Backup complete: $TargetDir" -ForegroundColor Green