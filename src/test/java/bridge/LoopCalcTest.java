package bridge;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LoopCalcTest {

    @Test
    void loopCalc_basic() throws Throwable {
        // start=100.00, count=5, step=10.50 → 100.00 + 5*10.50 = 152.50
        BigDecimal startVal = new BigDecimal("100.00");
        int count = 5;
        BigDecimal stepVal = new BigDecimal("10.50");
        BigDecimal result = BigDecimal.ZERO;

        Object[] results = CobolBridge.invokeTyped(
            this.getClass().getDeclaredMethod("loopCalc", BigDecimal.class, int.class, BigDecimal.class, BigDecimal.class),
            new Object[]{startVal, count, stepVal, result}
        );

        BigDecimal actualResult = (BigDecimal) results[3];
        assertEquals(new BigDecimal("152.50"), actualResult,
            "Result should be 100.00 + 5*10.50 = 152.50");
    }

    @SuppressWarnings("unused")
    private void loopCalc(
        @Comp3(digits = 11, scale = 2) BigDecimal startVal,
        @Binary int lc,
        @Comp3(digits = 11, scale = 2) BigDecimal stepVal,
        @Comp3(digits = 11, scale = 2) BigDecimal result
    ) {
        throw new UnsupportedOperationException("COBOL agent not loaded");
    }
}
