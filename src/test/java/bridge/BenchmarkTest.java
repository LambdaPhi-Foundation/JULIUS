package bridge;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

import bridge.CobolBacked;
import bridge.Comp3;
import bridge.Binary;

import static org.junit.jupiter.api.Assertions.*;

class BenchmarkTest {

    @Test
    void callOverheadBenchmark() throws Throwable {
        // Warm up
        for (int i = 0; i < 100; i++) {
            BigDecimal principal = new BigDecimal("100.00");
            BigDecimal rate = new BigDecimal("0.0500");
            Integer years = 1;
            BigDecimal out = BigDecimal.ZERO;
            CobolBridge.invokeTyped(
                this.getClass().getDeclaredMethod("calcint", BigDecimal.class, BigDecimal.class, Integer.class, BigDecimal.class),
                new Object[]{principal, rate, years, out}
            );
        }

        // Benchmark: 10000 calls
        int iterations = 10000;
        long start = System.nanoTime();

        for (int i = 0; i < iterations; i++) {
            BigDecimal principal = new BigDecimal("100.00");
            BigDecimal rate = new BigDecimal("0.0500");
            Integer years = i % 100 + 1;
            BigDecimal out = BigDecimal.ZERO;
            CobolBridge.invokeTyped(
                this.getClass().getDeclaredMethod("calcint", BigDecimal.class, BigDecimal.class, Integer.class, BigDecimal.class),
                new Object[]{principal, rate, years, out}
            );
        }

        long end = System.nanoTime();
        long totalNs = end - start;
        double avgNsPerCall = (double) totalNs / iterations;

        System.out.println("Benchmark: " + iterations + " COBOL calls via FFM");
        System.out.println("Total time: " + (totalNs / 1_000_000) + " ms");
        System.out.printf("Average per call: %.2f ns (%.2f µs)%n", avgNsPerCall, avgNsPerCall / 1000.0);
        System.out.printf("Calls per second: %,.0f%n", 1_000_000_000.0 / avgNsPerCall);

        // Just verify correctness doesn't degrade
        BigDecimal principal = new BigDecimal("100.00");
        BigDecimal rate = new BigDecimal("0.0500");
        Integer years = 10;
        BigDecimal out = BigDecimal.ZERO;
        Object[] results = CobolBridge.invokeTyped(
            this.getClass().getDeclaredMethod("calcint", BigDecimal.class, BigDecimal.class, Integer.class, BigDecimal.class),
            new Object[]{principal, rate, years, out}
        );
        assertEquals(new BigDecimal("50.00"), results[3]);
    }

    @SuppressWarnings("unused")
    @CobolBacked("CALCINT")
    private void calcint(
        @Comp3(digits = 11, scale = 2) BigDecimal principal,
        @Comp3(digits = 5, scale = 4) BigDecimal rate,
        @Binary Integer years,
        @Comp3(digits = 11, scale = 2) BigDecimal interest
    ) {
        throw new UnsupportedOperationException("COBOL agent not loaded");
    }
}
