package bridge;

import java.lang.instrument.Instrumentation;

public class CobolAgent {
    public static void premain(String agentArgs, Instrumentation inst) {
        inst.addTransformer(new CobolTransformer());
    }
}
