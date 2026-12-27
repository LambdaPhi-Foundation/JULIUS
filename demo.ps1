# demo.ps1 — COBOL-on-JVM Bridge Demo
# Builds and runs the complete bridge from a clean PowerShell window
# Run: .\demo.ps1

$ErrorActionPreference = "Stop"
$projectRoot = $PSScriptRoot

# Set JAVA_HOME for this process (no hardcoded user folder)

# Add GnuCOBOL to PATH for this process
$env:PATH = "C:\msys64\ucrt64\bin;" + $env:PATH
$env:COB_CONFIG_DIR = "C:\msys64\ucrt64\share\gnucobol\config"

Write-Host "=== COBOL-on-JVM Bridge Demo ===" -ForegroundColor Cyan
Write-Host "JAVA_HOME=$env:JAVA_HOME" -ForegroundColor Gray
Write-Host ""

# Step 1: Verify toolchain
Write-Host "[1/2] Verifying toolchain..." -ForegroundColor Yellow
if (!(Get-Command cobc -ErrorAction SilentlyContinue)) {
    Write-Error "cobc not found. Install GnuCOBOL 3.2 x64 first."
    exit 1
}
if (!(Get-Command java -ErrorAction SilentlyContinue)) {
    Write-Error "java not found. Install JDK 25 first."
    exit 1
}
Write-Host "  Java and COBOL are available." -ForegroundColor Green

# Step 2: Build and run via Gradle
Write-Host ""
Write-Host "[2/2] Building and running with Gradle..." -ForegroundColor Yellow
& "$projectRoot/gradlew.bat" clean run
if ($LASTEXITCODE -ne 0) {
    Write-Error "Gradle build/run failed."
    exit 1
}
Write-Host "  Gradle build and run succeeded." -ForegroundColor Green

Write-Host ""
Write-Host "=== Demo Complete ===" -ForegroundColor Cyan
