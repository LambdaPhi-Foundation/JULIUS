# COBOL-on-JVM Bridge: Architecture

## Flow diagram

```mermaid
flowchart TD
    %% Developer writes Java
    Dev[Developer writes Java]
    Dev -->|annotates method| Java[Java class with @CobolBacked]
    
    %% Gradle build
    subgraph Build["Build (Gradle)"]
        direction TB
        CobolSrc[COBOL .cbl sources] --> Cobc[cobc -m]
        Cobc --> DLL[program.dll in build/cobol/]
        JavaSrc[Java sources] --> Javac[javac]
        Javac --> Classes[build/classes/java/main]
        Classes --> AgentJar[agent.jar with Premain-Class: bridge.CobolAgent]
    end
    
    %% Runtime linking
    subgraph Runtime["JVM Runtime"]
        direction LR
        CallSite[invokedynamic call site] --> Bootstrap[CobolBridge.bootstrap]
        Bootstrap -->|reads annotations| Anno[@CobolBacked, @Comp3, @Binary, @Context]
        Bootstrap -->|loads DLL| DLLLoad[SymbolLookup.libraryLookup(dllPath)]
        Bootstrap -->|resolves symbol| Symbol[program entry point]
        Bootstrap -->|returns| ConstantCS[ConstantCallSite]
        ConstantCS -->|first call links| Downcall[FFM downcallHandle]
        Downcall -->|passes MemorySegment args| COBOL[COBOL DLL via FFM]
        COBOL -->|RETURN-CODE| RC{rc == 0?}
        RC -->|yes| Unmarshal[unmarshal result segment]
        RC -->|no| Throw[throw CobolException]
        Unmarshal --> JavaRet[return to Java caller]
    end
    
    %% libcob init
    subgraph Libcob["libcob initialization (once)"]
        LibcobLoad[SymbolLookup.libraryLookup("libcob-4", GLOBAL)]
        LibcobCall[cob_init(0, NULL)]
        LibcobInit[libcobInitialized = true]
    end
    
    %% Locking
    Lock[LOCK: ReentrantLock - single global lock]
    
    %% Connections
    Dev --> Build
    Build --> Runtime
    Bootstrap -->|calls once| LibcobInit
    Lock -->|guards all| Downcall
    Downcall -->|needs| LibcobInit
    
    %% Styling
    classDef default fill:#f9f9f9,stroke:#333,stroke-width:2px;
    classDef native fill:#e1f5e1,stroke:#2e7d32,stroke-width:2px;
    classDef jvm fill:#e3f2fd,stroke:#1565c0,stroke-width:2px;
    classDef build fill:#fff3e0,stroke:#e65100,stroke-width:2px;
    
    class COBOL native;
    class LibcobLoad,LibcobCall native;
    class Java,CallSite,Bootstrap,ConstantCS,Downcall,Unmarshal,JavaRet jvm;
    class Cobc,Cobc jvm; %% actually build but stylistically build
    class Cobc,DLL,Classes,AgentJar build;
```

## Component responsibilities

| Component | File | Responsibility |
|-----------|------|----------------|
| `CobolAgent` | `src/main/java/bridge/CobolAgent.java` | `premain`; registers `CobolTransformer` via `Instrumentation.addTransformer` |
| `CobolTransformer` | `src/main/java/bridge/CobolTransformer.java` | Uses `java.lang.classfile.ClassFile.transformClass` to replace `@CobolBacked` method bodies with `invokedynamic`; saves output to `build/transformed/` |
| `CobolBridge.bootstrap` | `src/main/java/bridge/CobolBridge.java` | Runs on first call: reads annotations via reflection, loads DLL from `cobol.dir`, validates signature, returns `ConstantCallSite`. DLL/symbol/downcall handles cached per program. |
| `CobolBridge.invokeAgentDirect` | `src/main/java/bridge/CobolBridge.java` | FFM downcall target: marshals args (per-call allocation from `Arena.ofConfined()`), invokes COBOL, unmarshals result, checks RETURN-CODE |
| `Marshaller` | `src/main/java/bridge/Marshaller.java` | Thin wrapper delegating to `Comp3Marshaller` / `Comp5Marshaller` |
| `Comp3Marshaller` | `src/main/java/bridge/Comp3Marshaller.java` | Packs/unpacks `BigDecimal` as COMP-3; validates precision/scale before call (no silent rounding) |
| `Comp5Marshaller` | `src/main/java/bridge/Comp5Marshaller.java` | Packs/unpacks `int` as COMP-5 (4 bytes) |
| `CobolContext` | `src/main/java/bridge/CobolContext.java` | Caller-owned state: holds `MemorySegment` buffer (`Arena.ofAuto().allocate(bytes)`) plus `Map<String,Object>` |

## Data flow through FFM

```
Java argument
    │
    ▼
marshalArgByKind() ────► MemorySegment (per-call Arena.ofConfined())
    │
    ▼
ValueLayout.ADDRESS array ─────┐
    │                          │
    ▼                          ▼
LINKER.downcallHandle(entry,  invokeWithArguments(segments)
  FunctionDescriptor.of(JAVA_INT, [ADDRESS, ...]))
    │
    ▼
COBOL program reads/writes segments by reference
    │
    ▼
RETURN-CODE int ─────────────► 0 = success, else CobolException
    │
    ▼
unmarshal last segment ───────► Java return value (BigDecimal or null)
```

**Memory management:** `invokeAgentDirect` allocates argument and result segments in a
per-call `Arena.ofConfined()` which is freed after each call. The older `invoke` and
`invokeTypedLocked` paths allocate from `GLOBAL`. `CobolContext` buffers use
`Arena.ofAuto()` and are caller-owned.

## Threading model

All COBOL calls pass through a single `ReentrantLock` (`LOCK` in `CobolBridge`) because libcob
keeps global state. The `invokedynamic` call site is created once per method and reused on
subsequent calls. Concurrent Java threads serialize on `LOCK`.

DLL handles, symbol addresses, and downcall method handles are cached in
`ConcurrentHashMap`s (`DLL_CACHE`, `ENTRY_CACHE`, `DOWNCALL_CACHE`) populated once under
`LOCK`. Subsequent calls reuse the cached handles without re-resolving symbols or
re-creating downcall handles.

## Verified programs

| Program | PROGRAM-ID | USING order | Result field |
|---------|-----------|-------------|--------------|
| CALCINT | CALCINT | PRINCIPAL, RATE, YEARS | INTEREST-OUT |
| ACCTSTATE | ACCTSTATE | ACTION-CODE, CTX-DATA | none (void) |
| LOOPCALC | LOOPCALC | START-VAL, LC, STEP-VAL | RESULT |

All annotation values match PROGRAM-ID, `.cbl` file name, and DLL name exactly (binding rule 1).
