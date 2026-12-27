package bridge;

import java.math.BigDecimal;

public class LoopCalcService {

    @CobolBacked("LOOPCALC")
    @Comp3(digits = 11, scale = 2)
    public BigDecimal loopCalc(
            @Comp3(digits = 11, scale = 2) BigDecimal startVal,
            @Binary int lc,
            @Comp3(digits = 11, scale = 2) BigDecimal stepVal) {
        throw new UnsupportedOperationException("COBOL agent not loaded");
    }
}
