# COBOL-on-JVM Bridge: One-Pager

## Problem

Many organisations still rely on COBOL for business calculations. Rewriting it in Java is risky,
expensive, and loses decades of business logic encoded in COMP-3 decimals and COMP-5
binary fields. There is no maintained, zero-dependency bridge that lets ordinary Java
call existing COBOL programs by annotation alone.

## How it works

Developers write ordinary Java. A method annotated `@CobolBacked("PROGRAM-ID")`
declares a COBOL function. At class load, a `-javaagent` (JDK Instrumentation API)
rewrites the method body into an `invokedynamic` instruction whose bootstrap method
is `CobolBridge.bootstrap`. On first invocation, the bootstrap:

1. reads the method's `@CobolBacked`, `@Comp3`, `@Binary`, and `@Context`
   annotations via reflection,
2. loads `PROGRAM-ID.dll` from `cobol.dir` (produced by `cobc -m`),
3. resolves the program symbol through the Foreign Function & Memory API,
4. returns a `ConstantCallSite` whose target calls COBOL through FFM on every
   subsequent invocation.

COBOL `USING` order maps to Java parameter order, followed by the result field.
Every parameter is passed by reference (a `MemorySegment` address). `@Comp3`
packs/unpacks `BigDecimal` as COMP-3; `@Binary` packs/unpacks `int` as COMP-5;
`@Context(bytes=N)` passes a caller-owned `CobolContext` buffer.

## What runs today

| Milestone | Status | Evidence |
|-----------|--------|----------|
| M0 Environment ready | Done | `buildCobol` builds all six `.cbl` programs to DLLs |
| M1 Call boundary proven | Done | `CobolBridgeTest.hello_noParams()` calls HELLO via FFM |
| M2 Marshalling trusted | Done | `HardeningTest` covers COMP-3 precision/scale overflow, negative round-trip, COMP-5 INT_MIN/INT_MAX, COMP-3 rounding |
| M3 Runtime linking | Done | `javap -c` before/after dumps saved in `build/transformed/` |
| M4 Breadth | Done | `BreadthTest` covers ACCTSTATE, LOOPCALC, @Context persistence/separation, 8-thread concurrent calls |
| M5 Demo service | Done | `demo.ps1` runs `gradlew.bat clean run` from a clean shell |

Verified results from real COBOL runs (`contracts/test-vectors/cobol-output.log`):

- `interest(1000.00, 0.0500, 10)` → `500.00` (rc=0)
- `interest(-100.00, 0.0500, 1)` → `-5.00` (rc=0)
- `interest(1.00, 0.0050, 1)` → `0.01` (COBOL ROUNDED, rc=0)
- `interest(999999999.99, 9.9999, 99999)` → RETURN-CODE 1 (ON SIZE ERROR)
- `acctState(1, ctx)` → ACCT-NUM `001001`, ACCT-BAL `0.00`, ACCT-STAT `IN` (rc=0)
- `loopCalc(100.00, 5, 10.50)` → `152.50` (rc=0)

**61 tests pass, 0 failures** (`.\gradlew.bat clean test --rerun-tasks`).

## Limitations

- **Native code, no sandbox:** COBOL DLLs run inside the JVM process via FFM. A
  fatal libcob error can terminate the JVM (acknowledged in NEPSPEC.md).
- **Single global lock:** All COBOL calls serialize on one `ReentrantLock` because
  libcob keeps global state. No concurrent native execution.
- **Windows x64 only:** Requires x64 JDK 25 and x64 GnuCOBOL 3.2. DLL bitness must
  match the JVM bitness.
- **No production readiness:** See `docs/BENCHMARK.md` for the single-thread measurement (numbers are deliberately not otherwise claimed),
  no DLL unloading, no hot reload.
- **COBOL `DISPLAY` is invisible:** It writes through the C runtime, not
  `System.out`, so it does not appear in Java output or test reports.
- **Three programs only:** CALCINT, ACCTSTATE, LOOPCALC (plus helper DLLs HELLO,
  BINTEST, PACKTEST used by DriverVectorTest).
- **No `@Context` wrong-type test through compiled Java:** The wrong-type path
  (`String` instead of `CobolContext`) is unreachable through compiled method
  signatures; only wrong-size is tested (`context_wrongSizeThrows`).
