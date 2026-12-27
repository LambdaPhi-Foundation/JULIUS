package bridge;

import java.lang.classfile.*;
import java.lang.constant.*;
import java.lang.instrument.ClassFileTransformer;
import java.nio.file.*;
import java.security.ProtectionDomain;

public class CobolTransformer implements ClassFileTransformer {

    private static final DirectMethodHandleDesc BOOTSTRAP = ConstantDescs.ofCallsiteBootstrap(
            ClassDesc.of("bridge.CobolBridge"), "bootstrap", ConstantDescs.CD_CallSite);

    @Override
    public byte[] transform(ClassLoader loader, String className, Class<?> redefined,
                            ProtectionDomain domain, byte[] bytes) {
        if (loader == null || className == null) return null;
        try {
            ClassFile cf = ClassFile.of();
            ClassModel model = cf.parse(bytes);
            if (model.methods().stream().noneMatch(CobolTransformer::isCobolBacked)) return null;

            byte[] out = cf.transformClass(model, (cb, element) -> {
                if (element instanceof MethodModel m && isCobolBacked(m)) {
                    cb.transformMethod(m, (mb, part) -> {
                        if (part instanceof CodeModel) mb.withCode(code -> emit(code, m));
                        else mb.with(part);
                    });
                } else {
                    cb.with(element);
                }
            });

            Path file = Path.of("build", "transformed", className + ".class");
            Files.createDirectories(file.getParent());
            Files.write(file, out);
            return out;
        } catch (Throwable t) {
            System.err.println("COBOL transform failed for " + className);
            t.printStackTrace();
            return null;
        }
    }

    private static boolean isCobolBacked(MethodModel m) {
        return m.findAttribute(Attributes.runtimeVisibleAnnotations())
                .map(a -> a.annotations().stream()
                        .anyMatch(x -> x.className().equalsString("Lbridge/CobolBacked;")))
                .orElse(false);
    }

    private static void emit(CodeBuilder code, MethodModel m) {
        MethodTypeDesc type = m.methodTypeSymbol();
        int slot = (m.flags().flagsMask() & ClassFile.ACC_STATIC) != 0 ? 0 : 1;
        for (ClassDesc p : type.parameterList()) {
            TypeKind kind = TypeKind.from(p);
            code.loadLocal(kind, slot);
            slot += kind.slotSize();
        }
        code.invokedynamic(DynamicCallSiteDesc.of(BOOTSTRAP, m.methodName().stringValue(), type));
        code.return_(TypeKind.from(type.returnType()));
    }
}
