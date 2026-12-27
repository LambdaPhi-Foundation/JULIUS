# Build COBOL DLLs using cobc
# Set up environment
$env:Path = "C:\Users\BISWARAJ LENKA\projects\JULIUS\cobol-bridge/tools/gnucobol-3.2/bin;C:\msys64\ucrt64\bin;C:\msys64\ucrt64\lib\gcc\x86_64-w64-mingw32\16.2.0;$env:Path"
$env:COB_CONFIG_DIR = "C:\Users\BISWARAJ LENKA\projects\JULIUS\cobol-bridge/tools/gnucobol-3.2/share/gnucobol/config"
$env:COB_CFLAGS = "-IC:\msys64\ucrt64\include"

Write-Host "=== Starting Gradle buildCobol ===" -ForegroundColor Cyan
.\gradlew.bat buildCobol