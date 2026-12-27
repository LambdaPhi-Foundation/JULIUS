# COBOL-on-JVM Bridge: Specification

## Goal
Developers write ordinary Java. A method annotated with `@CobolBacked` declares a COBOL function; its implementation is linked to the compiled COBOL module at runtime.

**Flow:** `cobc -m` builds one DLL per program → `-javaagent` rewrites annotated methods at class load → first call links the method to the DLL through FFM → later calls reuse the link.

All commands are PowerShell on native Windows 10/11 x64. No WSL, no SDKMAN.

## Programming model

```java
public class InterestService {
    @CobolBacked("CALCINT")
    @Comp3(digits = 11, scale = 2)          // result
    public BigDecimal interest(
            @Comp3(digits = 11, scale = 2) BigDecimal principal,
            @Comp3(digits = 5, scale = 4) BigDecimal rate,
            @Binary int years) {
        throw new UnsupportedOperationException("COBOL agent not loaded");
    }
}
```

```cobol
       IDENTIFICATION DIVISION.
       PROGRAM-ID. CALCINT.
       DATA DIVISION.
       LINKAGE SECTION.
       01 PRINCIPAL     PIC S9(9)V99 COMP-3.
       01 RATE          PIC S9V9(4)  COMP-3.
       01 YEARS         PIC S9(9)    COMP-5.
       01 INTEREST-OUT  PIC S9(9)V99 COMP-3.
       PROCEDURE DIVISION USING PRINCIPAL RATE YEARS INTEREST-OUT.
           COMPUTE INTEREST-OUT ROUNDED = PRINCIPAL * RATE * YEARS
               ON SIZE ERROR MOVE 1 TO RETURN-CODE
           END-COMPUTE
           GOBACK.
```

## Binding rules
1. The annotation value, `PROGRAM-ID`, `.cbl` file name and DLL name are identical. Use letters and digits only.
2. COBOL `USING` order is the Java parameter order, followed by the result field (omitted for `void`).
3. Every parameter is passed by reference.
4. Type mapping:

| Java | Annotation | COBOL | Bytes |
|---|---|---|---|
| `BigDecimal` | `@Comp3(digits, scale)` | `PIC S9(digits-scale)V9(scale) COMP-3` | `digits / 2 + 1` |
| `int` | `@Binary` | `PIC S9(9) COMP-5` | 4 |
| `CobolContext` | `@Context(bytes)` | group item in `LINKAGE SECTION` | `bytes` |

5. A value that does not fit its declared digits or scale throws before the call. Java never rounds silently.
6. `RETURN-CODE` 0 means success; anything else throws `CobolException`.
7. Programs end with `GOBACK`, never `STOP RUN`, which would end the JVM.
8. State lives in a `CobolContext` owned by the caller, not in `WORKING-STORAGE`. Programs with state take an action code so they can initialise a new context.

## Runtime linking

| Component | Responsibility |
|---|---|
| `CobolAgent` | `premain`; registers the transformer |
| `CobolTransformer` | Replaces each `@CobolBacked` body with an `invokedynamic` instruction; saves output to `build\transformed\` |
| `CobolBridge.bootstrap` | Runs on first call: reads the method's annotations, loads the DLL from `cobol.dir`, validates the signature, returns a `CallSite` |
| `Marshaller` | Converts Java values to and from `MemorySegment` |

- `cob_init(0, NULL)` runs once before any module call.
- A missing DLL, missing symbol or unsupported type fails on the first call with the method and program named.
- libcob keeps global state, so all COBOL calls go through one lock.
- A fatal libcob error can still terminate the JVM. This is a known limitation.

---

## Part 1 — Dev Environment Setup

### Ground rule: everything is 64-bit

The JVM can only load DLLs of its own bitness. Use an **x64 JDK** and an **x64 GnuCOBOL build** (MinGW-w64 or MSVC x64). A 32-bit GnuCOBOL is the most common cause of DLL load failures.

### JDK: Eclipse Temurin 25 (LTS)

Temurin is the free, TCK-certified OpenJDK build. Version 25 is the current LTS, and the Foreign Function & Memory API has been a final, non-preview feature since JDK 22, so the bridge targets a stable API.

```powershell
winget install EclipseAdoptium.Temurin.25.JDK
# open a NEW terminal so PATH/JAVA_HOME refresh, then:
java -version     # should report Temurin 25
echo $env:JAVA_HOME
```

If `JAVA_HOME` isn't set by the installer (use the actual folder name under `C:\Program Files\Eclipse Adoptium\`):

```powershell
[Environment]::SetEnvironmentVariable("JAVA_HOME", "C:\Program Files\Eclipse Adoptium\jdk-25.x.y-hotspot", "User")
```

### Build tool: Gradle (via the wrapper)

Gradle's task graph handles the non-standard step (run `cobc` to produce the DLL before Java needs it). Commit the **wrapper** so nobody depends on a system-wide Gradle.

```powershell
winget install Gradle.Gradle        # only to run `gradle init` once
gradle init --type java-application
.\gradlew.bat --version             # confirms the JDK 25 toolchain is picked up
```

### GnuCOBOL (the COBOL compiler)

There's no official one-click Windows installer. Pick **one** route and have the whole team use the same one:

| Route | Notes |
|---|---|
| **Prebuilt Windows binaries** (3.2, x64) | Fastest. Download a 3.2 x64 build from the GnuCOBOL project's Windows binary links and unzip to e.g. `C:\gnucobol`. |
| **MSYS2 / MinGW-w64** | Check the package exists first: `pacman -Ss gnucobol` in a UCRT64 shell. |

Use the **stable 3.x** line, not the 4.0 early-release branch.

Put its `bin` folder on `PATH`. This matters twice: for `cobc` itself and for the `libcob-*.dll` that your compiled module needs at load time.

```powershell
$cob = "C:\gnucobol\bin"      # adjust to your install
[Environment]::SetEnvironmentVariable("Path", "$env:Path;$cob", "User")
```

If your build is MSVC-based, `cobc` also needs the Visual Studio compiler environment: run builds from an **x64 Native Tools** prompt or have Gradle call `vcvars64.bat` first. A MinGW-based build avoids this.

Verify it produces a loadable module:

```powershell
cobc --version
"       IDENTIFICATION DIVISION.`n       PROGRAM-ID. HELLO.`n       PROCEDURE DIVISION.`n           DISPLAY 'HELLO'.`n           GOBACK." | Set-Content hello.cbl
cobc -m -o hello.dll hello.cbl
```

If `hello.dll` appears, the toolchain works. Note which `libcob-*.dll` ships in your `bin` folder; you'll need that name for the bridge.

### Bytecode library

None to install. Use the JDK's built-in **ClassFile API** (`java.lang.classfile`, final since JDK 24).

### Gradle configuration

```groovy
java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

// One cobc task per program; file name must equal PROGRAM-ID
def cobolOut = layout.buildDirectory.dir('cobol')
def buildCobol = tasks.register('buildCobol')
fileTree('src/main/cobol') { include '*.cbl' }.each { src ->
    def name = src.name - '.cbl'
    def one = tasks.register("cobc_$name", Exec) {
        def dll = cobolOut.get().file("${name}.dll").asFile
        inputs.file src
        outputs.file dll
        doFirst { dll.parentFile.mkdirs() }
        commandLine 'cobc', '-m', '-o', dll, src
    }
    buildCobol.configure { dependsOn one }
}

def agentJar = tasks.register('agentJar', Jar) {
    archiveFileName = 'agent.jar'
    from sourceSets.main.output
    manifest { attributes 'Premain-Class': 'bridge.CobolAgent' }
}

def runFlags = {
    dependsOn buildCobol, agentJar
    jvmArgs '--enable-native-access=ALL-UNNAMED',
            "-javaagent:${agentJar.get().archiveFile.get().asFile}",
            "-Dcobol.dir=${cobolOut.get().asFile}"
}
tasks.withType(JavaExec).configureEach(runFlags)
tasks.test(runFlags)
```

### Sanity check

```powershell
java -version          # Temurin 25.x, x64
.\gradlew.bat --version
cobc --version         # GnuCOBOL 3.x
```

### Windows pitfalls to know up front

- **Locked DLLs.** A DLL loaded by a running JVM can't be overwritten. If a rebuild fails on `calcint.dll`, a stale `java.exe` or the Gradle daemon still holds it. Run `.\gradlew.bat --stop` and kill leftover JVMs.
- **DLL dependency search.** Loading the module also needs `libcob-*.dll` and its dependencies resolvable. Keep the GnuCOBOL `bin` on `PATH`, or load `libcob` explicitly first.
- **Antivirus / Defender.** Freshly built unsigned DLLs can be scanned or quarantined mid-build. Exclude the project's `build\` folder if you see random access-denied errors.
- **Paths.** Use `Path`/`Paths` in Java, quote paths in Gradle, and avoid spaces in the GnuCOBOL install path. Keep the repo near the drive root (e.g. `C:\dev\cobol-bridge`) to stay clear of the 260-character limit.
- **Native stdout.** COBOL `DISPLAY` writes through the C runtime, not `System.out`, so it won't appear in Java-captured output or test reports. Return values through arguments instead.

---

# Section A: Milestones

A milestone is done only when its exit criterion is met.

| # | Milestone | Exit criterion |
|---|---|---|
| M0 | Environment ready | `buildCobol` builds `HELLO.dll` on every machine |
| M1 | Call boundary proven | A Java test calls COBOL through FFM and asserts on a returned value |
| M2 | Marshalling trusted | COMP-3 and COMP-5 round-trip, rounding and overflow tests pass against values from real COBOL |
| M3 | Runtime linking | An annotated `CALCINT` returns the COBOL result; before/after `javap -c` dumps saved |
| M4 | Breadth | `CALCINT`, `ACCTSTATE` and `LOOPCALC` work across several classes; concurrent-call test passes |
| M5 | Demo service | `demo.ps1` builds and runs from a clean shell |
| M6 | Screening package (**gate**) | Demo, one-pager, architecture diagram, security answer and pitch ready |
| M7 | Feedback triaged | Unanswered questions written down and ranked |
| M8 | Hardening | Top M7 items resolved; decimal edge cases pass |
| M9 | Polish | Benchmark done; a stranger can run the demo from the README |
| M10 | Feature freeze | Branch tagged; backup video recorded; pitch tested on an outsider |
| M11 | Showcase (**gate**) | Full run-through on the demo machine without code changes |

M2 is the highest risk. Do not start M3 integration until it passes.

---

# Section B: Workstreams (3 people)

## Shared contracts (in `contracts/`, agreed first)
- Annotations: `@CobolBacked`, `@Comp3`, `@Binary`, `@Context`
- Types: `CobolContext`, `CobolException`
- `CobolBridge.bootstrap` signature
- Program catalog: signatures for `CALCINT`, `ACCTSTATE`, `LOOPCALC`
- Test vectors: inputs and expected outputs from real COBOL runs

| Person | Owns | Deliverables | Works alone using |
|---|---|---|---|
| A: Native bridge | COBOL, FFM, `Marshaller`, bootstrap | `buildCobol`, three programs, codec tests, lock and concurrency test (M1, M2, M4) | Plain Java tests, no agent |
| B: Agent | `CobolAgent`, `CobolTransformer` | Method rewriting, bytecode dumps, multi-class and multi-method cases (M3) | Fake `bootstrap` returning test-vector values |
| C: Service and story | Repo, demo, evidence | Annotated service classes, integration tests, `demo.ps1`, benchmark, README, pitch (M5, M6, M9, M10) | Stub methods and fake bridge |

**Sync points:** contracts frozen; fake bootstrap replaced by the real one; integration tests green; clean-checkout dry run before each gate.

If a contract must change, change `contracts/` first and tell the others.
