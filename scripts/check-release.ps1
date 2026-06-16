$ErrorActionPreference = "Stop"
$Root = Resolve-Path (Join-Path $PSScriptRoot "..")

function Invoke-ReleaseStep {
    param(
        [string]$Name,
        [string]$WorkingDirectory,
        [string]$CommandLine
    )

    Write-Host ""
    Write-Host "==> $Name"
    Write-Host "    $CommandLine"

    Push-Location $WorkingDirectory
    try {
        Invoke-Expression $CommandLine
        if ($LASTEXITCODE -ne 0) {
            throw "$Name failed with exit code $LASTEXITCODE"
        }
    } finally {
        Pop-Location
    }
}

$backendDir = Join-Path $Root "backend"
$frontendDir = Join-Path $Root "frontend"
$adminDir = Join-Path $Root "admin-frontend"

# First verify release scripts and docs so startup instructions stay usable.
Invoke-ReleaseStep `
    -Name "Release script structure test" `
    -WorkingDirectory $Root `
    -CommandLine 'node scripts\tests\releaseScripts.structure.test.mjs'

# Backend tests use a project-local Maven repository.
Invoke-ReleaseStep `
    -Name "Backend clean test" `
    -WorkingDirectory $backendDir `
    -CommandLine 'mvn "-Dmaven.repo.local=.m2" clean test'

# User frontend checks keep npm artifacts inside the frontend project.
Invoke-ReleaseStep `
    -Name "User frontend map config test" `
    -WorkingDirectory $frontendDir `
    -CommandLine 'npm run test:map-config'

Invoke-ReleaseStep `
    -Name "User frontend plan display test" `
    -WorkingDirectory $frontendDir `
    -CommandLine 'npm run test:plan-display'

Invoke-ReleaseStep `
    -Name "User frontend build" `
    -WorkingDirectory $frontendDir `
    -CommandLine 'npm run build'

# Admin frontend checks verify the retained admin surface.
Invoke-ReleaseStep `
    -Name "Admin frontend tests" `
    -WorkingDirectory $adminDir `
    -CommandLine 'npm test'

Invoke-ReleaseStep `
    -Name "Admin frontend build" `
    -WorkingDirectory $adminDir `
    -CommandLine 'npm run build'

Write-Host ""
Write-Host "Release checks completed."
