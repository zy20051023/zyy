$ErrorActionPreference = "Stop"
$Root = Resolve-Path (Join-Path $PSScriptRoot "..")
$RuntimeDir = Join-Path $Root "runtime"
$PidDir = Join-Path $RuntimeDir "pids"

if (-not (Test-Path $PidDir)) {
    Write-Host "No runtime/pids directory found. Nothing to stop."
    exit 0
}

Get-ChildItem -Path $PidDir -Filter "*.pid" | ForEach-Object {
    $serviceName = $_.BaseName
    $pidValue = Get-Content $_.FullName -ErrorAction SilentlyContinue

    if (-not $pidValue) {
        Write-Host "$serviceName has an empty pid file."
        return
    }

    $process = Get-Process -Id $pidValue -ErrorAction SilentlyContinue
    if ($process) {
        # Stop only processes that were recorded by start-local.ps1.
        Stop-Process -Id $pidValue -Force
        Write-Host "$serviceName stopped. PID: $pidValue"
    } else {
        Write-Host "$serviceName is not running. PID file was stale: $pidValue"
    }

    Remove-Item -LiteralPath $_.FullName -Force
}
