# COBOL-on-JVM Bridge: Security Assessment

## Question: What are the risks of running COBOL inside the JVM?

Running COBOL inside the JVM through the Foreign Function & Memory (FFM) API introduces
native-code risks that a pure-Java application does not have. Each risk below is mapped to
the specific code mechanism in this project.

---

## 1. Native code with no sandbox

**Risk:** COBOL DLLs execute as native machine code inside the JVM process. There is no
sandbox, no bytecode verifier, and no Java security manager boundary between COBOL and
the JVM. A COBOL program can corrupt memory, overwrite the JVM heap, or execute arbitrary
native instructions.

**Where it exists in code:**
- `CobolBridge.invokeAgentDirect` creates a
  downcall to the COBOL entry point. FFM downcalls perform no sandboxing.
- `CobolBridge.invokeLocked` same downcall path for the `invoke` entry point.
- `CobolBridge.invokeAgentDirect` same downcall path for the agent-transformed
  `invokedynamic` path.

**Mitigation in this project:** None beyond code review. COBOL programs are trusted
artifacts built by the team from `src/main/cobol/`.

---

## 2. JVM crashes (fatal libcob errors)

**Risk:** A fatal error in libcob (e.g., segmentation fault, stack corruption, abort)
terminates the entire JVM. There is no way to catch a native crash from Java.

**Where it exists in code:**
- `CobolBridge.ensureLibcobInit` calls `cob_init(0, NULL)` via FFM. If libcob
  initialization crashes, the JVM dies.
- Every downcall through `LINKER.downcallHandle` any native crash
  in the COBOL program kills the JVM.

**Documented limitation:** NEWSPEC.md: *"A fatal libcob error can still terminate
the JVM. This is a known limitation."*

**Mitigation:** None. COBOL programs use `GOBACK`, never `STOP RUN` (NEWSPEC.md),
which avoids ending the JVM under normal conditions, but cannot prevent native crashes.

---

## 3. DLL loading from `cobol.dir`

**Risk:** The bridge loads DLLs from `cobol.dir` (default `build/cobol`). An attacker who
can write to that directory can place a malicious DLL with a matching PROGRAM-ID name that
the bridge will load and execute with the JVM's privileges.

**Where it exists in code:**
- `CobolBridge.invokeAgentDirect`: `Path.of(System.getProperty("cobol.dir", "build/cobol"), program + ".dll")`
- `CobolBridge.invokeLocked`: same path resolution
- `CobolBridge.invokeAgentDirect`: same path resolution

**DLL loading mechanism:** `SymbolLookup.libraryLookup(dllPath.toAbsolutePath(), GLOBAL)`
followed by `.find(program)`. FFM loads the DLL by absolute path.

**Mitigation:** None beyond filesystem permissions on `build/cobol/`. The `demo.ps1` and
Gradle build write DLLs there during `cobc -m`.

---

## 4. `--enable-native-access=ALL-UNNAMED`

**Risk:** The JVM flag `--enable-native-access=ALL-UNNAMED` (passed to all JavaExec tasks
including `test` and `run`) grants the unnamed module unrestricted access to native
memory via FFM. Any code in the unnamed module can call `LINKER.nativeLinker()` and
downcall to arbitrary native functions, not just COBOL.

**Where it exists in code:**
- `build.gradle`: `jvmArgs '--enable-native-access=ALL-UNNAMED'`
  applied to `JavaExec` tasks via `runFlags` and to `test`.

**Mitigation:** This is required by the JDK FFM API for downcall access. The flag is
project-local (passed via Gradle, not a system-wide JVM flag).

---

## 5. Shared libcob state and the single lock

**Risk:** libcob keeps global state. All COBOL calls in the JVM serialize on a single
`ReentrantLock`. This is not a confidentiality issue, but it is a correctness and denial-of-
service risk: a slow or blocking COBOL call blocks all other COBOL calls in the JVM.

**Where it exists in code:**
- `CobolBridge.LOCK`: `private static final ReentrantLock LOCK = new ReentrantLock();`
- `CobolBridge.invokeLocked`: `LOCK.lock()`
- `CobolBridge.invokeAgentDirect`: `LOCK.lock()`

**Documented:** NEWSPEC.md: *"libcob keeps global state, so all COBOL calls go
through one lock."*

**Concurrency tested:** `BreadthTest.concurrentCalcintCalls` and
`BreadthTest.concurrentLoopCalcCalls` (8 threads × 25 calls each) pass, proving the lock
prevents corruption under concurrency.

**DLL/downcall caching:** DLL handles, symbol addresses, and downcall method handles are
cached in `ConcurrentHashMap`s (`DLL_CACHE`, `ENTRY_CACHE`, `DOWNCALL_CACHE`) populated
once under `LOCK`. Subsequent calls reuse the cached handles without re-resolving symbols.

---

## 6. Input validation checks

**Risk:** Malformed or oversized Java values passed to COBOL can cause native buffer
overflows or incorrect computation if not validated before the downcall.

**Where validation exists in code:**
- `Comp3Marshaller.pack`: throws `CobolException` if `value.precision() > digits`
  or `value.scale() > scale`. No silent rounding.
- `Comp3Marshaller.pack`: throws if the scaled value cannot fit in a `long`
  (`longValueExact()`).
- `CobolBridge.marshalTypedArg`: `@Context` parameter must be `CobolContext`
  or `MemorySegment`; wrong size throws `CobolException`.
- `CobolBridge.invokeAgentDirect`: null arguments throw `CobolException`.
- `CobolBridge.invokeAgentDirect`: missing `@Comp3` on a result-returning method
  throws `CobolException`.
- RETURN-CODE check: non-zero RETURN-CODE throws `CobolException`.

**Tested:** `HardeningTest` covers COMP-3 precision overflow, scale overflow, COMP-5
INT_MIN/INT_MAX overflow. `BreadthTest.context_wrongSizeThrows` covers wrong-size `@Context`.

---

## 7. Memory use in the GLOBAL arena

**Risk:** The older `invoke` and `invokeTyped` paths allocate from `Arena.global()` (`CobolBridge.GLOBAL`). The global arena is not
garbage-collected; allocated native memory persists for the JVM lifetime. Repeated calls
that allocate segments without freeing them cause native memory growth.

**Where GLOBAL is used:**
- `CobolBridge.GLOBAL`: shared global arena for DLL loading, symbol lookup,
  and argument/result segment allocation.
- `Comp3Marshaller.pack`: `arena.allocate(byteCount)` — allocates per call
  from the arena passed in (`GLOBAL` for `invokeLocked`, `invokeTypedLocked`;
  `Arena.ofConfined()` for `invokeAgentDirect`).
- `CobolContext` constructor: `Arena.ofAuto().allocate(bytes)` — one allocation
  per `CobolContext` instance, freed automatically when the `CobolContext` is garbage
  collected.

**Mitigation:** `CobolContext` is caller-owned; the caller controls its lifetime via
`Arena.ofAuto()`. Agent-backed calls (`CobolBridge.invokeAgentDirect`) allocate argument
and result segments in a per-call `Arena.ofConfined()` that is freed when the call returns,
so agent calls do not leak native memory. The non-agent paths (`invokeLocked`,
`invokeTypedLocked`) still allocate from `GLOBAL` and persist for the JVM lifetime.

---


## Summary

| Risk | Severity | Addressed in code? |
|------|----------|-------------------|
| Native code, no sandbox | High | No — trusted COBOL only |
| JVM crash from libcob | High | Documented limitation |
| DLL loading from `cobol.dir` | Medium | Filesystem permissions only |
| `--enable-native-access=ALL-UNNAMED` | Medium | Required by FFM API |
| Shared libcob state / single lock | Medium | Lock serializes all calls; tested concurrently |
| Input validation | Low | Validated in `Comp3Marshaller`, `marshalTypedArg` |
| GLOBAL arena memory growth | Low | Agent calls use per-call `Arena.ofConfined()`; older `invoke` and `invokeTyped` paths still use GLOBAL |
