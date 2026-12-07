<#
.SYNOPSIS
    Builds GameLog-Setup.exe using NSIS.

.DESCRIPTION
    1. Builds the JAR with Maven (from the project root).
    2. Stages the JAR and application.properties into this folder.
    3. Runs makensis to produce GameLog-Setup.exe at the project root.
#>

$ErrorActionPreference = "Stop"

$InstallerDir = $PSScriptRoot
$ProjectRoot  = "$InstallerDir\.."
$JarName      = "GameLog-0.1.0.jar"
$BuiltJar     = "$ProjectRoot\target\$JarName"
$PropsFile    = "$ProjectRoot\src\main\resources\application.properties"
$NsiScript    = "$InstallerDir\installer.nsi"
$OutExe       = "$ProjectRoot\GameLog-Setup.exe"

function Write-Step($msg) { Write-Host "`n>> $msg" -ForegroundColor Cyan }
function Write-Ok($msg)   { Write-Host "   $msg"   -ForegroundColor Green }
function Write-Info($msg) { Write-Host "   $msg"   -ForegroundColor Gray }

# ── 1. Build JAR ─────────────────────────────────────────────────────────────
Write-Step "Building JAR..."
Push-Location $ProjectRoot
mvn clean package -DskipTests -q
if ($LASTEXITCODE -ne 0) {
    Write-Host "Maven build failed. Run 'mvn package' to see errors." -ForegroundColor Red
    Pop-Location
    exit 1
}
Pop-Location
Write-Ok "Build successful."

# ── 2. Stage files ────────────────────────────────────────────────────────────
Write-Step "Staging files..."
Copy-Item $BuiltJar  "$InstallerDir\$JarName"               -Force
Copy-Item $PropsFile "$InstallerDir\application.properties" -Force
Write-Info "JAR and application.properties ready."

# ── 3. Find makensis ──────────────────────────────────────────────────────────
Write-Step "Locating makensis..."

$makensis = Get-Command makensis -ErrorAction SilentlyContinue |
    Select-Object -ExpandProperty Source

if (-not $makensis) {
    $candidates = @(
        "$env:ProgramFiles\NSIS\makensis.exe",
        "${env:ProgramFiles(x86)}\NSIS\makensis.exe"
    )
    foreach ($c in $candidates) {
        if (Test-Path $c) { $makensis = $c; break }
    }
}

if (-not $makensis) {
    Write-Host "makensis not found. Install NSIS 3.x from https://nsis.sourceforge.io" -ForegroundColor Red
    exit 1
}

Write-Info "makensis: $makensis"

# ── 4. Compile ────────────────────────────────────────────────────────────────
Write-Step "Compiling installer.nsi..."
& $makensis $NsiScript
if ($LASTEXITCODE -ne 0) {
    Write-Host "NSIS compilation failed." -ForegroundColor Red
    exit 1
}

# ── 5. Done ──────────────────────────────────────────────────────────────────
Write-Host ""
Write-Host "============================================" -ForegroundColor Green
Write-Host "  GameLog-Setup.exe is ready!"              -ForegroundColor Green
Write-Host "  $OutExe"                                  -ForegroundColor Gray
Write-Host "============================================" -ForegroundColor Green
