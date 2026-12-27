# COBOL-on-JVM Bridge: Pitch

## 3-minute spoken pitch

**(0:00–0:30) The problem**

"Many organisations still rely on COBOL for business calculations. The logic works,
but fewer developers know the language. Rewriting it is risky, because a new version
has to match the old rounding, overflow and data formats exactly."

**(0:30–1:00) The idea**

"What if you could call existing COBOL programs from ordinary Java with an annotation?
No rewriting. No manual marshalling. You write `@CobolBacked('CALCINT')` on a Java
method, and at class load a Java agent rewrites the body to call the COBOL DLL directly
through the JDK's Foreign Function & Memory API. The logic stays in COBOL, in programs that follow a few binding rules."

**(1:00–1:45) The demo**

"Let me show you. One command: `.\demo.ps1`. It sets JAVA_HOME, verifies cobc and java
are available, then runs Gradle — which compiles the COBOL programs with `cobc -m`,
builds the Java agent, and runs `bridge.Main`."

**[Run demo.ps1]**

"You just saw: interest on 1,000 at 5% for 10 years is 500.00, calculated by a
COBOL program compiled in 2026, called from Java in 2026, through FFM. An overflow
correctly threw CobolException. An ACCTSTATE context initialized, read, and updated —
state persisted across calls on the same buffer, and our tests also show that two contexts stay separate. A
LOOPCALC returned 152.50. All through annotated Java methods, never `invokeTyped`."

**(1:45–2:30) What's proven**

"Sixty-one tests pass. COMP-3 and COMP-5 round-trip against values from real COBOL
runs — we saved the `cobol-output.log` from our compiled COBOL driver and copied the
expected values into Java tests. Rounding, overflow, negative values, zero rate, zero
years — all verified. Concurrency: eight threads, 25 calls each, all correct through
the single libcob lock. The agent transforms bytecode at load time; we saved `javap -c`
dumps before and after."

**(2:30–3:00) The ask**

"This is M5/M6 of an 11-milestone plan. The bridge works for three COBOL programs on
Windows x64 with JDK 25 and GnuCOBOL 3.2. It is not production-ready — see `docs/BENCHMARK.md` for the single-thread measurement,
no DLL unloading. What we need now is the screening package
feedback: what's missing, what's risky, and whether this is worth hardening to M8."

---

## 8 likely questions with honest answers

**Q1: Is this production-ready?**

A: No. It passes 61 tests on Windows x64 with JDK 25 and GnuCOBOL 3.2, but there are no
benchmarks (see `docs/BENCHMARK.md` for the single-thread measurement), no DLL
unloading, and no hot reload. Agent-backed calls use per-call memory (`Arena.ofConfined()`)
that is freed after each call, but non-agent paths (`invoke`, `invokeTyped`) still allocate
from `GLOBAL`. It is a proof of concept at M5/M6, not a production artifact.

**Q2: What happens if COBOL crashes?**

A: The entire JVM terminates. COBOL runs as native code inside the process through FFM;
there is no sandbox. NEWSPEC.md explicitly calls this a known limitation. COBOL programs
use `GOBACK`, never `STOP RUN`, which avoids ending the JVM under normal conditions, but
cannot prevent a native segfault or abort.

**Q3: Is it safe to load DLLs from `build/cobol`?**

A: Only as safe as your filesystem permissions. Anyone who can write to `build/cobol/` can
drop a DLL with a matching PROGRAM-ID name, and the bridge will load and execute it with
the JVM's privileges. We do not sign or verify DLLs.

**Q4: Why `--enable-native-access=ALL-UNNAMED`?**

A: It permits FFM's native calls without JDK warnings; later JDK releases are expected to block them without it. It is passed to all JavaExec tasks
(including `test` and `run`) via Gradle `runFlags`. It is project-local, not a system-wide
JVM flag, but it does grant the unnamed module unrestricted native memory access.

**Q5: Does concurrency work?**

A: Yes, but serialized. All COBOL calls pass through a single `ReentrantLock` because
libcob keeps global state (NEWSPEC.md: `BreadthTest` proves 8 threads × 25
calls each produce correct results for CALCINT and LOOPCALC, but calls do not run in
parallel in native code.

**Q6: What COBOL data types are supported?**

A: Three: `BigDecimal` with `@Comp3(digits, scale)` → COMP-3, `int` with `@Binary` →
COMP-5 (4 bytes), and `CobolContext` with `@Context(bytes=N)` → a caller-owned buffer.
Values exceeding declared digits or scale throw before the call; Java never rounds
silently. No strings, no floats, no arrays beyond the context buffer.

**Q7: How many programs does it support?**

A: Three business programs: CALCINT (interest), ACCTSTATE (account state), LOOPCALC
(loop calculation). Three helper DLLs exist for tests: HELLO, BINTEST, PACKTEST. Adding
a new program means writing the `.cbl`, running `cobc -m`, and writing a Java service
with `@CobolBacked`.

**Q8: What's next after M6?**

A: M7 feedback triage, then M8 hardening: decimal edge cases, then M9 polish (a
benchmark and a stranger running the demo from the README). Full feature freeze and
showcase at M10/M11. No timeline is committed.
