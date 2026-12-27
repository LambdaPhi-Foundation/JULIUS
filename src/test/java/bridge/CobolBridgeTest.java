package bridge;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CobolBridgeTest {

    @Test
    void hello_noParams() throws Throwable {
        Object result = CobolBridge.invoke("HELLO", new Object[0]);
        assertNull(result);
    }

    @Test
    void calcint_basic() throws Throwable {
        BigDecimal principal = new BigDecimal("1000.00");
        BigDecimal rate = new BigDecimal("0.0500");
        Integer years = 10;
        BigDecimal interestOut = BigDecimal.ZERO;

        Object[] results = CobolBridge.invokeTyped(
            this.getClass().getDeclaredMethod("calcint", BigDecimal.class, BigDecimal.class, Integer.class, BigDecimal.class),
            new Object[]{principal, rate, years, interestOut}
        );

        BigDecimal actualInterest = (BigDecimal) results[3];
        assertEquals(new BigDecimal("500.00"), actualInterest,
            "Interest should be 1000.00 * 0.0500 * 10 = 500.00");
    }

    @SuppressWarnings("unused")
    private void calcint(
        @Comp3(digits = 11, scale = 2) BigDecimal principal,
        @Comp3(digits = 5, scale = 4) BigDecimal rate,
        @Binary Integer years,
        @Comp3(digits = 11, scale = 2) BigDecimal interestOut
    ) {
        throw new UnsupportedOperationException("COBOL agent not loaded");
    }
}
