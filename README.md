# COBOL-on-JVM Bridge

Call existing COBOL programs from ordinary Java with an annotation — no rewriting, no manual marshalling.

## Prerequisites (Windows x64)

Install the JDK and MSYS2:

```powershell
winget install EclipseAdoptium.Temurin.25.JDK
winget install MSYS2.MSYS2
```

Update MSYS2 and install GnuCOBOL:

```powershell
pacman -Syu
pacman -S --needed mingw-w64-ucrt-x86_64-gcc mingw-w64-ucrt-x86_64-gnucobol
```

## Environment variables

Set these as **user variables** (PowerShell):

```powershell
[Environment]::SetEnvironmentVariable("JAVA_HOME", "C:\Program Files\Eclipse Adoptium\jdk-25.0.5.10002-hotspot", "User")
[Environment]::SetEnvironmentVariable("Path", [Environment]::GetEnvironmentVariable("Path","User") + ";C:\msys64\ucrt64\bin", "User")
[Environment]::SetEnvironmentVariable("COB_CC", "gcc", "User")
[Environment]::SetEnvironmentVariable("COB_CONFIG_DIR", "C:\msys64\ucrt64\share\gnucob\config", "User")
[Environment]::SetEnvironmentVariable("COB_COPY_DIR", "C:\msys64\ucrt64\share\gnucob\copy", "User")
[Environment]::SetEnvironmentVariable("COB_CFLAGS", "", "User")
[Environment]::SetEnvironmentVariable("COB_LIBS", "", "User")
```

Close and **open a new terminal** so the variables take effect, then verify:

```powershell
java -version
cobc --version
```

## Run the tests

```powershell
.\gradlew.bat clean test --rerun-tasks
```

## Run the demo

```powershell
.\demo.ps1
```

## Benchmarks

See `docs/BENCHMARK.md` for the single-thread `InterestService.interest` measurement.
