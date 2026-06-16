param(
    [switch]$Install
)

$ErrorActionPreference = "Stop"
$Root = Resolve-Path (Join-Path $PSScriptRoot "..")
$RuntimeDir = Join-Path $Root "runtime"
$LogDir = Join-Path $RuntimeDir "logs"
$PidDir = Join-Path $RuntimeDir "pids"

New-Item -ItemType Directory -Force -Path $LogDir, $PidDir | Out-Null

function Start-TravelService {
    param(
        [string]$Name,
        [string]$WorkingDirectory,
        [string]$Command,
        [string]$LogFile
    )

    $pidFile = Join-Path $PidDir "$Name.pid"
    if (Test-Path $pidFile) {
        $existingPid = Get-Content $pidFile -ErrorAction SilentlyContinue
        if ($existingPid -and (Get-Process -Id $existingPid -ErrorAction SilentlyContinue)) {
            Write-Host "$Name is already running. PID: $existingPid"
            return
        }
    }

    # Keep service output inside the project so local startup does not pollute the machine.
    $wrappedCommand = "Set-Location '$WorkingDirectory'; $Command *> '$LogFile'"
    $process = Start-Process `
        -FilePath "powershell" `
        -ArgumentList @("-NoProfile", "-ExecutionPolicy", "Bypass", "-Command", $wrappedCommand) `
        -PassThru `
        -WindowStyle Hidden

    Set-Content -Path $pidFile -Value $process.Id
    Write-Host "$Name started. PID: $($process.Id), log: $LogFile"
}

$backendDir = Join-Path $Root "backend"
$frontendDir = Join-Path $Root "frontend"
$adminDir = Join-Path $Root "admin-frontend"

if ($Install) {
    Push-Location $frontendDir
    npm install --cache .npm-cache
    Pop-Location

    Push-Location $adminDir
    npm install --cache .npm-cache
    Pop-Location
}

Start-TravelService `
    -Name "backend" `
    -WorkingDirectory $backendDir `
    -Command "mvn.cmd '-Dmaven.repo.local=.m2' spring-boot:run" `
    -LogFile (Join-Path $LogDir "backend.log")

Start-TravelService `
    -Name "frontend" `
    -WorkingDirectory $frontendDir `
    -Command 'npm run dev' `
    -LogFile (Join-Path $LogDir "frontend.log")

Start-TravelService `
    -Name "admin-frontend" `
    -WorkingDirectory $adminDir `
    -Command 'npm run dev' `
    -LogFile (Join-Path $LogDir "admin-frontend.log")

Write-Host ""
Write-Host "Local services are starting:"
Write-Host "backend:        http://localhost:8080"
Write-Host "user frontend:  http://127.0.0.1:5173"
Write-Host "admin frontend: http://127.0.0.1:5174"
Write-Host "Logs: $LogDir"
Write-Host "Stop: .\scripts\stop-local.ps1"
