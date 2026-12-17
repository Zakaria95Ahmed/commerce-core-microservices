Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$roots = @("frontend/apps", "frontend/libs")
$forbiddenPattern = '(?<![\w-])(ml|mr|pl|pr|text-left|text-right|border-l|border-r|rounded-l|rounded-r)(?:-[\w\[\]\/\.]+)?(?![\w-])'
$violations = @()

foreach ($root in $roots) {
    if (-not (Test-Path $root)) { continue }
    $files = Get-ChildItem -Path $root -Recurse -File -Include *.html,*.css,*.scss | Where-Object {
        $_.FullName -notmatch '\\generated\\' -and $_.FullName -notmatch '\\dist\\'
    }
    foreach ($file in $files) {
        $matches = Select-String -Path $file.FullName -Pattern $forbiddenPattern -AllMatches
        foreach ($m in $matches) {
            $violations += "$($file.FullName):$($m.LineNumber): $($m.Line.Trim())"
        }
    }
}

if ($violations.Count -gt 0) {
    Write-Host "[FAIL] Physical directional CSS/Tailwind utilities detected (use logical ms-/me-/ps-/pe-/text-start/text-end):" -ForegroundColor Red
    $violations | ForEach-Object { Write-Host "  $_" -ForegroundColor Red }
    exit 1
}

Write-Host "[PASS] RTL logical properties check passed (0 physical directional violations)." -ForegroundColor Green