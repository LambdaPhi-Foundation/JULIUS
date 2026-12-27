$scriptDir = Split-Path -Parent $PSCommandPath
$projectRoot = Split-Path -Parent $scriptDir
$jdkDir = Get-Item -Path "$projectRoot\tools\jdk-25"
$cobolDir = Get-ChildItem -Path "$projectRoot\tools" -Directory | Where-Object { $_.Name -like "gnucobol*" } | Select-Object -First 1
$msysBin = "C:\msys64\ucrt64\bin"

$env:JAVA_HOME = $jdkDir.FullName
$env:Path = "$($jdkDir.FullName)\bin;$env:Path"

if ($cobolDir) {
    $env:Path = "$($cobolDir.FullName)\bin;$env:Path"
    Write-Host "GnuCOBOL found at: $($cobolDir.FullName)" -ForegroundColor Green
} else {
    Write-Host "WARNING: GnuCOBOL not found in tools/ - download it manually" -ForegroundColor Yellow
}

if (Test-Path $msysBin) {
    $env:Path = "$msysBin;$env:Path"
    Write-Host "MSYS2 UCRT64 on PATH: $msysBin" -ForegroundColor Green
}

Write-Host "JAVA_HOME=$env:JAVA_HOME" -ForegroundColor Green
Write-Host "GnuCOBOL and JDK 25 are on PATH." -ForegroundColor Green
