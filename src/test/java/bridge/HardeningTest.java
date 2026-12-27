package bridge;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

import bridge.CobolBacked;

import static org.junit.jupiter.api.Assertions.*;

class HardeningTest {

    // ---------- COMP-3 overflow ----------
    @Test
    void comp3_precisionOverflow() throws Throwable {
        // digits=11, scale=2 means max precision 11 digits total
        // 1234567890.12 has precision 13 → should throw
        BigDecimal tooBig = new BigDecimal("1234567890.12");
        BigDecimal rate = new BigDecimal("0.0500");
        Integer years = 1;
        BigDecimal out = BigDecimal.ZERO;

        assertThrows(CobolException.class, () ->
            CobolBridge.invokeTyped(
                this.getClass().getDeclaredMethod("overflowCalc", BigDecimal.class, BigDecimal.class, Integer.class, BigDecimal.class),
                new Object[]{tooBig, rate, years, out}
            )
        );
    }

    @Test
    void comp3_scaleOverflow() throws Throwable {
        // scale=2 means max 2 decimal places for principal
        // 0.123 has scale 3 → should throw
        BigDecimal tooManyDecimals = new BigDecimal("0.123");
        BigDecimal rate = new BigDecimal("0.0500");
        Integer years = 1;
        BigDecimal out = BigDecimal.ZERO;

        assertThrows(CobolException.class, () ->
            CobolBridge.invokeTyped(
                this.getClass().getDeclaredMethod("overflowCalc", BigDecimal.class, BigDecimal.class, Integer.class, BigDecimal.class),
                new Object[]{tooManyDecimals, rate, years, out}
            )
        );
    }

    @Test
    void comp3_negativeValue() throws Throwable {
        // NEWSPEC uses signed PIC S9 fields: negatives round-trip, not rejected
        BigDecimal principal = new BigDecimal("-100.00");
        BigDecimal rate = new BigDecimal("0.0500");
        Integer years = 1;
        BigDecimal out = BigDecimal.ZERO;

        Object[] results = CobolBridge.invokeTyped(
            this.getClass().getDeclaredMethod("overflowCalc", BigDecimal.class, BigDecimal.class, Integer.class, BigDecimal.class),
            new Object[]{principal, rate, years, out}
        );

        BigDecimal actual = (BigDecimal) results[3];
        assertEquals(new BigDecimal("-5.00"), actual,
            "Negative round-trip: -100.00 * 0.0500 * 1 = -5.00");
    }

    // ---------- COMP-5 overflow ----------
    @Test
    void comp5_intMin() throws Throwable {
        BigDecimal principal = new BigDecimal("100.00");
        BigDecimal rate = new BigDecimal("0.0500");
        Integer years = Integer.MIN_VALUE;
        BigDecimal out = BigDecimal.ZERO;

        assertThrows(CobolException.class, () ->
            CobolBridge.invokeTyped(
                this.getClass().getDeclaredMethod("overflowCalc", BigDecimal.class, BigDecimal.class, Integer.class, BigDecimal.class),
                new Object[]{principal, rate, years, out}
            )
        );
    }

    @Test
    void comp5_intMax() throws Throwable {
        BigDecimal principal = new BigDecimal("100.00");
        BigDecimal rate = new BigDecimal("0.0500");
        Integer years = Integer.MAX_VALUE;
        BigDecimal out = BigDecimal.ZERO;

        assertThrows(CobolException.class, () ->
            CobolBridge.invokeTyped(
                this.getClass().getDeclaredMethod("overflowCalc", BigDecimal.class, BigDecimal.class, Integer.class, BigDecimal.class),
                new Object[]{principal, rate, years, out}
            )
        );
    }

    // ---------- Concurrency ----------
    @Test
    void concurrentCalls() throws Throwable {
        int threadCount = 10;
        int callsPerThread = 5;
        Thread[] threads = new Thread[threadCount];
        Throwable[] errors = new Throwable[threadCount];

        for (int t = 0; t < threadCount; t++) {
            final int threadIdx = t;
            threads[t] = new Thread(() -> {
                try {
                    for (int c = 0; c < callsPerThread; c++) {
                        BigDecimal principal = new BigDecimal("100.00");
                        BigDecimal rate = new BigDecimal("0.0500");
                        Integer years = threadIdx + 1;
                        BigDecimal out = BigDecimal.ZERO;

                        Object[] results = CobolBridge.invokeTyped(
                            this.getClass().getDeclaredMethod("overflowCalc", BigDecimal.class, BigDecimal.class, Integer.class, BigDecimal.class),
                            new Object[]{principal, rate, years, out}
                        );

                        BigDecimal expected = principal.multiply(rate).multiply(new BigDecimal(years));
                        BigDecimal actual = (BigDecimal) results[3];
                        if (actual.compareTo(expected) != 0) {
                            throw new AssertionError(
                                "Thread " + threadIdx + " call " + c + ": expected " + expected + " got " + actual
                            );
                        }
                    }
                } catch (Throwable e) {
                    errors[threadIdx] = e;
                }
            });
            threads[t].start();
        }

        for (Thread t : threads) {
            t.join();
        }

        for (int t = 0; t < threadCount; t++) {
            if (errors[t] != null) {
                throw new AssertionError("Thread " + t + " failed", errors[t]);
            }
        }
    }
    @Test
    void missingDll() throws Throwable {
        assertThrows(CobolException.class, () ->
            CobolBridge.invoke("NONEXISTENT_PROGRAM", new Object[0])
        );
    }

    // ---------- Rounding ----------
    @Test
    void comp3_roundingHalfUp() throws Throwable {
        // 1.00 * 0.0050 * 1 = 0.0050 → ROUNDED to scale=2 → 0.01
        BigDecimal principal = new BigDecimal("1.00");
        BigDecimal rate = new BigDecimal("0.0050");
        Integer years = 1;
        BigDecimal out = BigDecimal.ZERO;

        Object[] results = CobolBridge.invokeTyped(
            this.getClass().getDeclaredMethod("roundingCalc", BigDecimal.class, BigDecimal.class, Integer.class, BigDecimal.class),
            new Object[]{principal, rate, years, out}
        );

        BigDecimal actual = (BigDecimal) results[3];
        assertEquals(new BigDecimal("0.01"), actual, "0.005 should round to 0.01");
    }

    @SuppressWarnings("unused")
    @CobolBacked("CALCINT")
    private void overflowCalc(
        @Comp3(digits = 11, scale = 2) BigDecimal principal,
        @Comp3(digits = 5, scale = 4) BigDecimal rate,
        @Binary Integer years,
        @Comp3(digits = 11, scale = 2) BigDecimal out
    ) {
        throw new UnsupportedOperationException("COBOL agent not loaded");
    }

    @SuppressWarnings("unused")
    @CobolBacked("CALCINT")
    private void roundingCalc(
        @Comp3(digits = 11, scale = 2) BigDecimal principal,
        @Comp3(digits = 5, scale = 4) BigDecimal rate,
        @Binary Integer years,
        @Comp3(digits = 11, scale = 2) BigDecimal out
    ) {
        throw new UnsupportedOperationException("COBOL agent not loaded");
    }
}
