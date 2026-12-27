package bridge;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.CallSite;
import java.lang.invoke.ConstantCallSite;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.math.BigDecimal;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

public class CobolBridge {

    private static final Linker LINKER = Linker.nativeLinker();
    private static final Arena GLOBAL = Arena.global();
    private static final ReentrantLock LOCK = new ReentrantLock();
    private static volatile boolean libcobInitialized = false;

    // Per-program DLL/symbol/downcall caches, loaded once under LOCK
    private static final Map<String, SymbolLookup> DLL_CACHE = new ConcurrentHashMap<>();
    private static final Map<String, MemorySegment> ENTRY_CACHE = new ConcurrentHashMap<>();
    private static final Map<String, MethodHandle> DOWNCALL_CACHE = new ConcurrentHashMap<>();

    private CobolBridge() {}

    public static CallSite bootstrap(MethodHandles.Lookup lookup, String name, MethodType type) {
        try {
            return link(lookup, name, type);
        } catch (Throwable t) {
            CobolException error = t instanceof CobolException c ? c
                : new CobolException("Linking failed (method " + name + "): " + t.getMessage(), t);
            MethodHandle thrower = MethodHandles.throwException(type.returnType(), CobolException.class).bindTo(error);
            return new ConstantCallSite(MethodHandles.dropArguments(thrower, 0, type.parameterList()));
        }
    }

    private static CallSite link(MethodHandles.Lookup lookup, String name, MethodType type) throws Throwable {
        Class<?> clazz = lookup.lookupClass();
        Method method = clazz.getDeclaredMethod(name, type.parameterArray());
        String program = extractProgramName(method);
        String methodName = method.getName();
        String where = " (method " + methodName + ", program " + program + ")";

        ensureLibcobInit();

        // Load DLL and find symbol
        Path cobolDir = Path.of(System.getProperty("cobol.dir", "build/cobol"));
        Path dllPath = cobolDir.resolve(program + ".dll");
        if (!dllPath.toFile().exists()) {
            throw new CobolException("DLL not found: " + dllPath + where);
        }
        SymbolLookup dll = SymbolLookup.libraryLookup(dllPath.toAbsolutePath(), GLOBAL);
        MemorySegment entry = dll.find(program)
            .orElseThrow(() -> new CobolException("Symbol not found" + where));

        // Validate parameters
        Parameter[] params = method.getParameters();
        int[] paramKinds = new int[params.length];
        int[] paramDigits = new int[params.length];
        int[] paramScales = new int[params.length];

        for (int i = 0; i < params.length; i++) {
            Parameter p = params[i];
            Class<?> expected = p.isAnnotationPresent(Context.class) ? CobolContext.class
                    : p.isAnnotationPresent(Comp3.class) ? BigDecimal.class
                    : p.isAnnotationPresent(Binary.class) ? int.class : null;
            if (p.getType() != expected) {
                throw new CobolException("Unsupported parameter type: " + p.getType().getName() + where);
            }
            if (p.isAnnotationPresent(Context.class)) {
                paramKinds[i] = 2;
                paramDigits[i] = p.getAnnotation(Context.class).bytes();
            } else if (p.isAnnotationPresent(Comp3.class)) {
                Comp3 c = p.getAnnotation(Comp3.class);
                paramKinds[i] = 0;
                paramDigits[i] = c.digits();
                paramScales[i] = c.scale();
            } else if (p.isAnnotationPresent(Binary.class)) {
                paramKinds[i] = 1;
            } else {
                throw new CobolException("Unsupported parameter type: " + p.getType().getName() + where);
            }
        }

        // Validate result
        boolean hasResult = method.getReturnType() != void.class;
        int resultDigits = 0, resultScale = 0;
        if (hasResult) {
            Comp3 resultAnn = method.getAnnotation(Comp3.class);
            if (resultAnn == null) {
                throw new CobolException("Missing @Comp3 on result" + where);
            }
            if (method.getReturnType() != BigDecimal.class) {
                throw new CobolException("Unsupported result type" + where);
            }
            resultDigits = resultAnn.digits();
            resultScale = resultAnn.scale();
        }

        // Populate caches
        DLL_CACHE.putIfAbsent(program, dll);
        ENTRY_CACHE.putIfAbsent(program, entry);
        int paramCount = type.parameterCount();
        String downcallKey = program + ":" + paramCount;
        if (!DOWNCALL_CACHE.containsKey(downcallKey)) {
            ValueLayout[] layouts = new ValueLayout[paramCount];
            Arrays.fill(layouts, ValueLayout.ADDRESS);
            MethodHandle downcall = LINKER.downcallHandle(entry, FunctionDescriptor.of(ValueLayout.JAVA_INT, layouts));
            DOWNCALL_CACHE.put(downcallKey, downcall);
        }

        MethodHandle call = MethodHandles.lookup().findStatic(CobolBridge.class, "invokeAgentDirect",
            MethodType.methodType(Object.class, Object[].class, String.class, String.class,
                int.class, int.class, boolean.class, int[].class, int[].class, int[].class));
        MethodHandle bound = MethodHandles.insertArguments(call, 1, program, methodName,
            resultDigits, resultScale, hasResult, paramKinds, paramDigits, paramScales);
        return new ConstantCallSite(bound.asCollector(Object[].class, type.parameterCount()).asType(type));
    }

    /**
     * Dispatch entry point invoked by bootstrap MethodHandle.
     * programName is pre-bound via insertArguments; args are collected
     * by asVarArgsCollector into Object[].
     */
    public static Object invokeDispatch(String programName, Object[] args) throws Throwable {
        return invoke(programName, args);
    }

    /**
     * Generic entry point: load DLL, marshal args, call COBOL, unmarshal result.
     */
    public static Object invoke(String programName, Object[] args) throws Throwable {
        ensureLibcobInit();
        LOCK.lock();
        try {
            Path cobolDir = Path.of(System.getProperty("cobol.dir", "build/cobol"));
            Path dllPath = cobolDir.resolve(programName + ".dll");
            if (!dllPath.toFile().exists()) {
                throw new CobolException("COBOL DLL not found: " + dllPath);
            }

            SymbolLookup dll = DLL_CACHE.get(programName);
            if (dll == null) {
                dll = SymbolLookup.libraryLookup(dllPath.toAbsolutePath(), GLOBAL);
                DLL_CACHE.put(programName, dll);
            }
            MemorySegment entry = ENTRY_CACHE.get(programName);
            if (entry == null) {
                entry = dll.find(programName).orElseThrow(
                    () -> new CobolException("Symbol not found in " + programName + ".dll: " + programName)
                );
                ENTRY_CACHE.put(programName, entry);
            }
            int paramCount = args.length;
            String downcallKey = programName + ":" + paramCount;
            MethodHandle downcall = DOWNCALL_CACHE.get(downcallKey);
            if (downcall == null) {
                ValueLayout[] paramLayouts = new ValueLayout[paramCount];
                Arrays.fill(paramLayouts, ValueLayout.ADDRESS);
                downcall = LINKER.downcallHandle(entry, FunctionDescriptor.of(ValueLayout.JAVA_INT, paramLayouts));
                DOWNCALL_CACHE.put(downcallKey, downcall);
            }

            MemorySegment[] argSegments = new MemorySegment[args.length];
            for (int i = 0; i < args.length; i++) {
                argSegments[i] = marshalArgSimple(args[i]);
            }

            MethodHandle bound = downcall;
            for (int i = 0; i < argSegments.length; i++) {
                bound = MethodHandles.insertArguments(bound, 0, argSegments[i]);
            }
            int returnCode = (int) bound.invokeExact();

            if (returnCode != 0) {
                throw new CobolException("COBOL program " + programName + " returned error code: " + returnCode);
            }

            if (args.length > 0) {
                return unmarshalResultSimple(args[args.length - 1], argSegments[argSegments.length - 1]);
            }

            return null;
        } finally {
            LOCK.unlock();
        }
    }

    /**
     * Typed invocation that reads @Comp3/@Binary annotations from the method.
     */
    public static Object[] invokeTyped(Method method, Object[] javaArgs) throws Throwable {
        ensureLibcobInit();
        LOCK.lock();
        try {
            return invokeTypedLocked(method, javaArgs);
        } finally {
            LOCK.unlock();
        }
    }

    private static Object[] invokeTypedLocked(Method method, Object[] javaArgs) throws Throwable {
        java.lang.reflect.Parameter[] params = method.getParameters();
        if (params.length != javaArgs.length) {
            throw new CobolException(
                "Parameter count mismatch: method has " + params.length
                + " but " + javaArgs.length + " args provided"
            );
        }

        Path cobolDir = Path.of(System.getProperty("cobol.dir", "build/cobol"));
        String programName = extractProgramName(method);
        Path dllPath = cobolDir.resolve(programName + ".dll");
        if (!dllPath.toFile().exists()) {
            throw new CobolException("COBOL DLL not found: " + dllPath);
        }

        SymbolLookup dll = DLL_CACHE.get(programName);
        if (dll == null) {
            dll = SymbolLookup.libraryLookup(dllPath.toAbsolutePath(), GLOBAL);
            DLL_CACHE.put(programName, dll);
        }
        MemorySegment entry = ENTRY_CACHE.get(programName);
        if (entry == null) {
            entry = dll.find(programName).orElseThrow(
                () -> new CobolException("Symbol not found in " + programName + ".dll: " + programName)
            );
            ENTRY_CACHE.put(programName, entry);
        }
        int paramCount = javaArgs.length;
        String downcallKey = programName + ":" + paramCount;
        MethodHandle downcall = DOWNCALL_CACHE.get(downcallKey);
        if (downcall == null) {
            ValueLayout[] paramLayouts = new ValueLayout[paramCount];
            Arrays.fill(paramLayouts, ValueLayout.ADDRESS);
            downcall = LINKER.downcallHandle(entry, FunctionDescriptor.of(ValueLayout.JAVA_INT, paramLayouts));
            DOWNCALL_CACHE.put(downcallKey, downcall);
        }

        MemorySegment[] argSegments = new MemorySegment[javaArgs.length];
        for (int i = 0; i < javaArgs.length; i++) {
            argSegments[i] = marshalTypedArg(javaArgs[i], params[i], GLOBAL);
        }

        MethodHandle bound = downcall;
        for (int i = 0; i < argSegments.length; i++) {
            bound = MethodHandles.insertArguments(bound, 0, argSegments[i]);
        }
        int returnCode = (int) bound.invokeExact();

        if (returnCode != 0) {
            throw new CobolException("COBOL program " + programName + " returned error code: " + returnCode);
        }

        Object[] results = new Object[javaArgs.length];
        for (int i = 0; i < javaArgs.length; i++) {
            results[i] = unmarshalTypedArg(javaArgs[i], params[i], argSegments[i]);
        }

        return results;
    }

    private static String extractProgramName(Method method) {
        CobolBacked ann = method.getAnnotation(CobolBacked.class);
        if (ann != null && !ann.value().isEmpty()) {
            return ann.value();
        }
        return method.getName().toUpperCase();
    }

    private static void ensureLibcobInit() {
        if (libcobInitialized) {
            return;
        }
        synchronized (CobolBridge.class) {
            if (libcobInitialized) {
                return;
            }
            try {
                SymbolLookup libcob = SymbolLookup.libraryLookup("libcob-4", GLOBAL);
                MemorySegment cobInit = libcob.find("cob_init").orElseThrow(
                    () -> new CobolException("libcob-4.dll not found: cob_init symbol missing")
                );
                MethodHandle initHandle = LINKER.downcallHandle(
                    cobInit,
                    FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS)
                );
                int rc = (int) initHandle.invokeExact(0, MemorySegment.NULL);
                libcobInitialized = true;
            } catch (Throwable t) {
                throw new CobolException("Failed to initialize libcob: " + t.getMessage(), t);
            }
        }
    }

    /**
     * Direct invocation used by the agent-transformed invokedynamic call site.
     * All static annotation info is bound by bootstrap; only the actual Java
     * args are passed dynamically.
     */
    private static Object invokeAgentDirect(
            Object[] args,
            String programName,
            String methodName,
            int resultDigits,
            int resultScale,
            boolean hasResult,
            int[] paramKinds,
            int[] paramDigits,
            int[] paramScales
    ) throws Throwable {
        String where = " (method " + methodName + ", program " + programName + ")";
        ensureLibcobInit();
        LOCK.lock();
        try (Arena arena = Arena.ofConfined()) {
            Path cobolDir = Path.of(System.getProperty("cobol.dir", "build/cobol"));
            Path dllPath = cobolDir.resolve(programName + ".dll");
            if (!dllPath.toFile().exists()) {
                throw new CobolException("COBOL DLL not found: " + dllPath + where);
            }

            SymbolLookup dll = DLL_CACHE.get(programName);
            if (dll == null) {
                dll = SymbolLookup.libraryLookup(dllPath.toAbsolutePath(), GLOBAL);
                DLL_CACHE.put(programName, dll);
            }
            MemorySegment entry = ENTRY_CACHE.get(programName);
            if (entry == null) {
                entry = dll.find(programName).orElseThrow(
                    () -> new CobolException("Symbol not found in " + programName + ".dll: " + programName + where)
                );
                ENTRY_CACHE.put(programName, entry);
            }
            int paramCount = args.length + (hasResult ? 1 : 0);
            String downcallKey = programName + ":" + paramCount;
            MethodHandle downcall = DOWNCALL_CACHE.get(downcallKey);
            if (downcall == null) {
                ValueLayout[] paramLayouts = new ValueLayout[paramCount];
                Arrays.fill(paramLayouts, ValueLayout.ADDRESS);
                downcall = LINKER.downcallHandle(entry, FunctionDescriptor.of(ValueLayout.JAVA_INT, paramLayouts));
                DOWNCALL_CACHE.put(downcallKey, downcall);
            }

            MemorySegment[] argSegments = new MemorySegment[args.length + (hasResult ? 1 : 0)];
            for (int i = 0; i < args.length; i++) {
                argSegments[i] = marshalArgByKind(args[i], paramKinds[i], paramDigits[i], paramScales[i], arena);
            }
            if (hasResult) {
                argSegments[args.length] = Marshaller.pack(BigDecimal.ZERO, resultDigits, resultScale, arena);
            }

            ValueLayout[] paramLayouts = new ValueLayout[argSegments.length];
            Arrays.fill(paramLayouts, ValueLayout.ADDRESS);

            MethodHandle bound = downcall;
            for (int i = 0; i < argSegments.length; i++) {
                bound = MethodHandles.insertArguments(bound, 0, argSegments[i]);
            }
            int returnCode = (int) bound.invokeExact();

            if (returnCode != 0) {
                throw new CobolException("COBOL program " + programName + " returned error code: " + returnCode + where);
            }

            if (hasResult && args.length > 0) {
                return Marshaller.unpack(argSegments[argSegments.length - 1], resultDigits, resultScale);
            }

            return null;
        } finally {
            LOCK.unlock();
        }
    }

    private static MemorySegment marshalArgByKind(Object arg, int kind, int digits, int scale, Arena arena) {
        switch (kind) {
            case 0:
                return Marshaller.pack((BigDecimal) arg, digits, scale, arena);
            case 1:
                return Marshaller.pack((Integer) arg, arena);
            case 2:
                if (arg instanceof CobolContext) {
                    MemorySegment seg = ((CobolContext) arg).buffer();
                    if (seg.byteSize() != digits) {
                        throw new CobolException("@Context buffer size " + seg.byteSize()
                            + " does not match declared " + digits + " bytes");
                    }
                    return seg;
                }
                return (MemorySegment) arg;
            default:
                throw new CobolException("Unknown parameter kind: " + kind);
        }
    }

    private static MemorySegment marshalArgSimple(Object arg) {
        if (arg instanceof BigDecimal) {
            return Comp3Marshaller.pack((BigDecimal) arg, 18, 2, GLOBAL);
        }
        if (arg instanceof Integer) {
            return Comp5Marshaller.pack((Integer) arg, GLOBAL);
        }
        if (arg instanceof MemorySegment) {
            return (MemorySegment) arg;
        }
        throw new CobolException("Unsupported argument type: " + arg.getClass().getName());
    }

    private static Object unmarshalResultSimple(Object original, MemorySegment segment) {
        if (original instanceof Integer) {
            return Comp5Marshaller.unpack(segment);
        }
        if (original instanceof BigDecimal) {
            return Comp3Marshaller.unpack(segment, 18, 2);
        }
        return segment;
    }

    private static MemorySegment marshalTypedArg(Object arg, java.lang.reflect.Parameter param, Arena arena) {
        // @Context takes precedence: caller-owned byte buffer passed as-is
        if (param.isAnnotationPresent(Context.class)) {
            Context ctx = param.getAnnotation(Context.class);
            if (arg instanceof CobolContext) {
                MemorySegment seg = ((CobolContext) arg).buffer();
                if (seg.byteSize() != ctx.bytes()) {
                    throw new CobolException("@Context buffer size " + seg.byteSize()
                        + " does not match declared " + ctx.bytes() + " bytes");
                }
                return seg;
            }
            if (arg instanceof MemorySegment) {
                MemorySegment seg = (MemorySegment) arg;
                if (seg.byteSize() != ctx.bytes()) {
                    throw new CobolException("@Context buffer size " + seg.byteSize()
                        + " does not match declared " + ctx.bytes() + " bytes");
                }
                return seg;
            }
            throw new CobolException("@Context parameter " + param.getName()
                + " must be CobolContext or MemorySegment, got "
                + (arg == null ? "null" : arg.getClass().getName()));
        }

        if (arg instanceof BigDecimal) {
            Comp3 comp3 = param.getAnnotation(Comp3.class);
            if (comp3 == null) {
                throw new CobolException("BigDecimal parameter " + param.getName()
                    + " missing @Comp3 annotation");
            }
            return Comp3Marshaller.pack((BigDecimal) arg, comp3.digits(), comp3.scale(), arena);
        }
        if (arg instanceof Integer) {
            if (!param.isAnnotationPresent(Binary.class)) {
                throw new CobolException("Integer parameter " + param.getName()
                    + " missing @Binary annotation");
            }
            return Comp5Marshaller.pack((Integer) arg, arena);
        }
        if (arg instanceof MemorySegment) {
            return (MemorySegment) arg;
        }
        throw new CobolException("Unsupported argument type: " + arg.getClass().getName());
    }

    @SuppressWarnings("unchecked")
    private static Object unmarshalTypedArg(Object original, java.lang.reflect.Parameter param, MemorySegment segment) {
        if (param.isAnnotationPresent(Context.class)) {
            // Context is caller-owned buffer; return as-is for inspection
            return segment;
        }

        if (original instanceof BigDecimal) {
            Comp3 comp3 = param.getAnnotation(Comp3.class);
            if (comp3 == null) {
                throw new CobolException("BigDecimal parameter " + param.getName()
                    + " missing @Comp3 annotation");
            }
            return Comp3Marshaller.unpack(segment, comp3.digits(), comp3.scale());
        }
        if (original instanceof Integer) {
            return Comp5Marshaller.unpack(segment);
        }
        return segment;
    }
}
