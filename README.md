# COBOL-on-JVM Bridge

Call COBOL programs from Java with an annotation. Windows 10/11 x64 only.

## 1. Install the tools

```powershell
winget install EclipseAdoptium.Temurin.25.JDK
winget install MSYS2.MSYS2
C:\msys64\usr\bin\pacman.exe -Syu
C:\msys64\usr\bin\pacman.exe -S --needed mingw-w64-ucrt-x86_64-gcc mingw-w64-ucrt-x86_64-gnucobol
```

If the `-Syu` step closes or asks to restart, run it again. Keep the default folder `C:\msys64`.

## 2. Set user variables

```powershell
$jdk = Get-ChildItem "C:\Program Files\Eclipse Adoptium" -Filter "jdk-25*" | Select-Object -First 1
$u = "C:/msys64/ucrt64"
$vars = @{
    JAVA_HOME      = $jdk.FullName
    COB_CC         = "$u/bin/gcc.exe"
    COB_CONFIG_DIR = "$u/share/gnucobol/config"
    COB_COPY_DIR   = "$u/share/gnucobol/copy"
    COB_CFLAGS     = "-pipe -I$u/include"
    COB_LIBS       = "-L$u/lib -lcob"
}
$vars.GetEnumerator() | ForEach-Object { [Environment]::SetEnvironmentVariable($_.Key, $_.Value, "User") }
$old = [Environment]::GetEnvironmentVariable("Path", "User")
[Environment]::SetEnvironmentVariable("Path", "C:\msys64\ucrt64\bin;$old", "User")
```

Restart the PC, then check `java -version` (25) and `cobc --version` (3.2).

## 3. Run

Unzip the project to `C:\dev\cobol-bridge`, then:

```powershell
cd C:\dev\cobol-bridge
.\gradlew.bat clean test
powershell -NoProfile -ExecutionPolicy Bypass -File .\demo.ps1
```

Benchmark results are in `docs\BENCHMARK.md`.
