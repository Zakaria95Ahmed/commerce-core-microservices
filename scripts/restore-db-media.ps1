param(
    [Parameter(Mandatory = $true)][string]$BackupDir,
    [string]$ContainerName = "ecommerce-postgres",
    [string]$DbName = "ecommerce",
    [string]$DbUser = "ecommerce"
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$ResolvedBackup = (Resolve-Path $BackupDir).Path
$ManifestPath = Join-Path $ResolvedBackup "SHA256SUMS.txt"
$DbDumpFile = Join-Path $ResolvedBackup "database.dump"

if (-not (Test-Path $DbDumpFile)) { throw "Missing database.dump in $ResolvedBackup" }

if (Test-Path $ManifestPath) {
    Write-Host "[1/3] Verifying SHA-256 checksums..." -ForegroundColor Cyan
    foreach ($line in Get-Content $ManifestPath) {
        if (-not $line.Trim()) { continue }
        $parts = $line -split "\s+", 2
        $expected = $parts[0].Trim()
        $file = Join-Path $ResolvedBackup $parts[1].Trim()
        $actual = (Get-FileHash -Algorithm SHA256 -Path $file).Hash
        if ($actual -ne $expected) { throw "Checksum mismatch for $($parts[1])!" }
    }
    Write-Host "[OK] Checksums verified." -ForegroundColor Green
}

Write-Host "[2/3] Restoring PostgreSQL database '$DbName'..." -ForegroundColor Cyan
docker cp $DbDumpFile "${ContainerName}:/tmp/restore.dump"
docker exec $ContainerName pg_restore -U $DbUser -d $DbName --clean --if-exists --no-owner /tmp/restore.dump
if ($LASTEXITCODE -ne 0) { throw "pg_restore failed ($LASTEXITCODE)" }
docker exec $ContainerName rm -f /tmp/restore.dump

$MediaZip = Join-Path $ResolvedBackup "media.zip"
if (Test-Path $MediaZip) {
    Write-Host "[3/3] Restoring media files..." -ForegroundColor Cyan
    $RepoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
    $MediaDir = Join-Path $RepoRoot "backend\storage\media"
    New-Item -ItemType Directory -Force -Path $MediaDir | Out-Null
    Expand-Archive -Path $MediaZip -DestinationPath $MediaDir -Force
}

Write-Host "[OK] Verification query (schema count):" -ForegroundColor Cyan
docker exec $ContainerName psql -U $DbUser -d $DbName -c "SELECT count(*) AS migrated_schemas FROM information_schema.schemata WHERE schema_name IN ('identity','catalog','ordering','payment','customer','reporting');"
Write-Host "[PASS] Restore drill completed successfully." -ForegroundColor Green