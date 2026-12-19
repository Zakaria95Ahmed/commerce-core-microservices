Set-StrictMode -Version Latest
$ErrorActionPreference = "SilentlyContinue"

foreach ($port in @(8080, 8081, 8082, 8083, 4200, 4300)) {
    $conns = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue
    if ($conns) {
        $pids = $conns | Select-Object -ExpandProperty OwningProcess -Unique
        foreach ($procId in $pids) {
            if ($procId -gt 0) {
                Write-Host "Stopping process on port $port (PID: $procId)..." -ForegroundColor Yellow
                Stop-Process -Id $procId -Force -ErrorAction SilentlyContinue
            }
        }
    }
}
Write-Host "[OK] All local microservices & frontend ports (8080-8083, 4200, 4300) stopped." -ForegroundColor Green