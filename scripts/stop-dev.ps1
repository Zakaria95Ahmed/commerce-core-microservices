Set-StrictMode -Version Latest
$ErrorActionPreference = "SilentlyContinue"

foreach ($port in @(8080, 4200, 4300)) {
    $listeners = Get-NetTCPConnection -LocalPort $port -State Listen
    if ($listeners) {
        $pids = $listeners | Select-Object -ExpandProperty OwningProcess -Unique
        foreach ($procId in $pids) {
            Write-Host "Stopping process on port $port (PID: $procId)..." -ForegroundColor Yellow
            Stop-Process -Id $procId -Force
        }
    } else {
        Write-Host "Port $port is already free." -ForegroundColor DarkGray
    }
}
Write-Host "[OK] All local dev ports (8080, 4200, 4300) stopped." -ForegroundColor Green