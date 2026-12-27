package bridge;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DriverVectorTest {

    @Test
    void calcint_positive() throws Throwable {
        BigDecimal principal = new BigDecimal("1000.00");
        BigDecimal rate = new BigDecimal("0.0500");
        Integer years = 10;
        BigDecimal interest = BigDecimal.ZERO;

        Object[] results = CobolBridge.invokeTyped(
            this.getClass().getDeclaredMethod("calcint", BigDecimal.class, BigDecimal.class, Integer.class, BigDecimal.class),
            new Object[]{principal, rate, years, interest}
        );
        assertEquals(new BigDecimal("500.00"), results[3],
            "COBOL log: principal=1000.00 rate=0.0500 years=10 -> interest=500.00 rc=0");
    }

    @Test
    void calcint_negative() throws Throwable {
        BigDecimal principal = new BigDecimal("-100.00");
        BigDecimal rate = new BigDecimal("0.0500");
        Integer years = 1;
        BigDecimal interest = BigDecimal.ZERO;

        Object[] results = CobolBridge.invokeTyped(
            this.getClass().getDeclaredMethod("calcint", BigDecimal.class, BigDecimal.class, Integer.class, BigDecimal.class),
            new Object[]{principal, rate, years, interest}
        );
        assertEquals(new BigDecimal("-5.00"), results[3],
            "COBOL log: principal=-100.00 rate=0.0500 years=1 -> interest=-5.00 rc=0");
    }

    @Test
    void calcint_zeroRate() throws Throwable {
        BigDecimal principal = new BigDecimal("5000.00");
        BigDecimal rate = new BigDecimal("0.0000");
        Integer years = 5;
        BigDecimal interest = BigDecimal.ZERO;

        Object[] results = CobolBridge.invokeTyped(
            this.getClass().getDeclaredMethod("calcint", BigDecimal.class, BigDecimal.class, Integer.class, BigDecimal.class),
            new Object[]{principal, rate, years, interest}
        );
        assertEquals(new BigDecimal("0.00"), results[3],
            "COBOL log: principal=5000.00 rate=0.0000 years=5 -> interest=0.00 rc=0");
    }

    @Test
    void calcint_zeroYears() throws Throwable {
        BigDecimal principal = new BigDecimal("2500.00");
        BigDecimal rate = new BigDecimal("0.0750");
        Integer years = 0;
        BigDecimal interest = BigDecimal.ZERO;

        Object[] results = CobolBridge.invokeTyped(
            this.getClass().getDeclaredMethod("calcint", BigDecimal.class, BigDecimal.class, Integer.class, BigDecimal.class),
            new Object[]{principal, rate, years, interest}
        );
        assertEquals(new BigDecimal("0.00"), results[3],
            "COBOL log: principal=2500.00 rate=0.0750 years=0 -> interest=0.00 rc=0");
    }

    @Test
    void calcint_roundingHalfUpPositive() throws Throwable {
        BigDecimal principal = new BigDecimal("1.00");
        BigDecimal rate = new BigDecimal("0.0050");
        Integer years = 1;
        BigDecimal interest = BigDecimal.ZERO;

        Object[] results = CobolBridge.invokeTyped(
            this.getClass().getDeclaredMethod("calcint", BigDecimal.class, BigDecimal.class, Integer.class, BigDecimal.class),
            new Object[]{principal, rate, years, interest}
        );
        assertEquals(new BigDecimal("0.01"), results[3],
            "COBOL log: principal=1.00 rate=0.0050 years=1 -> interest=0.01 rc=0");
    }

    @Test
    void calcint_roundingHalfUpNegative() throws Throwable {
        BigDecimal principal = new BigDecimal("-1.00");
        BigDecimal rate = new BigDecimal("0.0050");
        Integer years = 1;
        BigDecimal interest = BigDecimal.ZERO;

        Object[] results = CobolBridge.invokeTyped(
            this.getClass().getDeclaredMethod("calcint", BigDecimal.class, BigDecimal.class, Integer.class, BigDecimal.class),
            new Object[]{principal, rate, years, interest}
        );
        assertEquals(new BigDecimal("-0.01"), results[3],
            "COBOL log: principal=-1.00 rate=0.0050 years=1 -> interest=-0.01 rc=0");
    }

    @Test
    void calcint_maxValues() throws Throwable {
        BigDecimal principal = new BigDecimal("10000.00");
        BigDecimal rate = new BigDecimal("1.0000");
        Integer years = 100;
        BigDecimal interest = BigDecimal.ZERO;

        Object[] results = CobolBridge.invokeTyped(
            this.getClass().getDeclaredMethod("calcint", BigDecimal.class, BigDecimal.class, Integer.class, BigDecimal.class),
            new Object[]{principal, rate, years, interest}
        );
        assertEquals(new BigDecimal("1000000.00"), results[3],
            "COBOL log: principal=10000.00 rate=1.0000 years=100 -> interest=1000000.00 rc=0");
    }

    @Test
    void calcint_onSizeError() throws Throwable {
        BigDecimal principal = new BigDecimal("999999999.99");
        BigDecimal rate = new BigDecimal("9.9999");
        Integer years = 99999;
        BigDecimal interest = BigDecimal.ZERO;

        assertThrows(CobolException.class, () ->
            CobolBridge.invokeTyped(
                this.getClass().getDeclaredMethod("calcint", BigDecimal.class, BigDecimal.class, Integer.class, BigDecimal.class),
                new Object[]{principal, rate, years, interest}
            )
        );
    }

    @Test
    void bintest_positive() throws Throwable {
        Integer input = 100;
        Integer output = 0;

        Object[] results = CobolBridge.invokeTyped(
            this.getClass().getDeclaredMethod("bintest", int.class, int.class),
            new Object[]{input, output}
        );
        assertEquals(Integer.valueOf(100), results[1],
            "COBOL log: input=100 -> output=100 rc=0");
    }

    @Test
    void bintest_negative() throws Throwable {
        Integer input = -100;
        Integer output = 0;

        Object[] results = CobolBridge.invokeTyped(
            this.getClass().getDeclaredMethod("bintest", int.class, int.class),
            new Object[]{input, output}
        );
        assertEquals(Integer.valueOf(-100), results[1],
            "COBOL log: input=-100 -> output=-100 rc=0");
    }

    @Test
    void bintest_zero() throws Throwable {
        Integer input = 0;
        Integer output = 0;

        Object[] results = CobolBridge.invokeTyped(
            this.getClass().getDeclaredMethod("bintest", int.class, int.class),
            new Object[]{input, output}
        );
        assertEquals(Integer.valueOf(0), results[1],
            "COBOL log: input=0 -> output=0 rc=0");
    }

    @Test
    void bintest_max() throws Throwable {
        Integer input = 999999999;
        Integer output = 0;

        Object[] results = CobolBridge.invokeTyped(
            this.getClass().getDeclaredMethod("bintest", int.class, int.class),
            new Object[]{input, output}
        );
        assertEquals(Integer.valueOf(999999999), results[1],
            "COBOL log: input=999999999 -> output=999999999 rc=0");
    }

    @Test
    void packtest_positive() throws Throwable {
        BigDecimal input = new BigDecimal("12345.67");
        BigDecimal output = BigDecimal.ZERO;

        Object[] results = CobolBridge.invokeTyped(
            this.getClass().getDeclaredMethod("packtest", BigDecimal.class, BigDecimal.class),
            new Object[]{input, output}
        );
        assertEquals(new BigDecimal("12345.67"), results[1],
            "COBOL log: input=12345.67 -> output=12345.67 rc=0");
    }

    @Test
    void packtest_negative() throws Throwable {
        BigDecimal input = new BigDecimal("-12345.67");
        BigDecimal output = BigDecimal.ZERO;

        Object[] results = CobolBridge.invokeTyped(
            this.getClass().getDeclaredMethod("packtest", BigDecimal.class, BigDecimal.class),
            new Object[]{input, output}
        );
        assertEquals(new BigDecimal("-12345.67"), results[1],
            "COBOL log: input=-12345.67 -> output=-12345.67 rc=0");
    }

    @Test
    void packtest_zero() throws Throwable {
        BigDecimal input = BigDecimal.ZERO;
        BigDecimal output = BigDecimal.ZERO;

        Object[] results = CobolBridge.invokeTyped(
            this.getClass().getDeclaredMethod("packtest", BigDecimal.class, BigDecimal.class),
            new Object[]{input, output}
        );
        assertEquals(new BigDecimal("0.00"), results[1],
            "COBOL log: input=0.00 -> output=0.00 rc=0");
    }

    @Test
    void calcint_sizeErrorThenValidCall() throws Throwable {
        // First: trigger ON SIZE ERROR
        BigDecimal tooBig = new BigDecimal("999999999.99");
        BigDecimal rate = new BigDecimal("9.9999");
        Integer years = 99999;
        BigDecimal out = BigDecimal.ZERO;

        assertThrows(CobolException.class, () ->
            CobolBridge.invokeTyped(
                this.getClass().getDeclaredMethod("calcint", BigDecimal.class, BigDecimal.class, Integer.class, BigDecimal.class),
                new Object[]{tooBig, rate, years, out}
            )
        );

        // Then: valid call - before CALCINT fix this fails because RETURN-CODE is not reset
        BigDecimal principal = new BigDecimal("1000.00");
        BigDecimal rate2 = new BigDecimal("0.0500");
        Integer years2 = 10;
        BigDecimal out2 = BigDecimal.ZERO;

        Object[] results = CobolBridge.invokeTyped(
            this.getClass().getDeclaredMethod("calcint", BigDecimal.class, BigDecimal.class, Integer.class, BigDecimal.class),
            new Object[]{principal, rate2, years2, out2}
        );
        assertEquals(new BigDecimal("500.00"), results[3],
            "Valid call after ON SIZE ERROR should succeed");
    }

    @SuppressWarnings("unused")
    private void calcint(
        @Comp3(digits = 11, scale = 2) BigDecimal principal,
        @Comp3(digits = 5, scale = 4) BigDecimal rate,
        @Binary Integer years,
        @Comp3(digits = 11, scale = 2) BigDecimal interest
    ) {
        throw new UnsupportedOperationException("COBOL agent not loaded");
    }

    @SuppressWarnings("unused")
    private void bintest(@Binary int input, @Binary int output) {
        throw new UnsupportedOperationException("COBOL agent not loaded");
    }

    @SuppressWarnings("unused")
    private void packtest(
        @Comp3(digits = 7, scale = 2) BigDecimal input,
        @Comp3(digits = 7, scale = 2) BigDecimal output
    ) {
        throw new UnsupportedOperationException("COBOL agent not loaded");
    }
}
