#Requires -RunAsAdministrator
<#
.SYNOPSIS
    Uninstalls GameLog.

.DESCRIPTION
    Stops the running process, removes the scheduled task, and optionally
    deletes the installation directory (including your gamelog.db database).
#>

$ErrorActionPreference = "Stop"

$TaskName   = "GameLog"
$InstallDir = "$env:LOCALAPPDATA\GameLog"
$JarName    = "GameLog-0.0.1-SNAPSHOT.jar"

# ── Stop running process ─────────────────────────────────────────────────────
Write-Host "`n>> Stopping GameLog..." -ForegroundColor Cyan
Stop-ScheduledTask -TaskName $TaskName -ErrorAction SilentlyContinue

$proc = Get-Process -Name "java" -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -like "*$JarName*" }
if ($proc) {
    $proc | Stop-Process -Force
    Write-Host "   Process stopped." -ForegroundColor Gray
} else {
    Write-Host "   Not running." -ForegroundColor Gray
}

# ── Remove scheduled task ────────────────────────────────────────────────────
Write-Host "`n>> Removing startup task..." -ForegroundColor Cyan
Unregister-ScheduledTask -TaskName $TaskName -Confirm:$false -ErrorAction SilentlyContinue
Write-Host "   Task removed." -ForegroundColor Gray

# ── Optionally remove data ───────────────────────────────────────────────────
Write-Host ""
$answer = Read-Host "Delete installation directory and database at '$InstallDir'? [y/N]"
if ($answer -match "^[Yy]$") {
    Remove-Item -Path $InstallDir -Recurse -Force -ErrorAction SilentlyContinue
    Write-Host "   Installation directory deleted." -ForegroundColor Gray
} else {
    Write-Host "   Data preserved at: $InstallDir" -ForegroundColor Gray
}

Write-Host ""
Write-Host "GameLog uninstalled." -ForegroundColor Green
