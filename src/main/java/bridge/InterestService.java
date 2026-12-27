package bridge;

import java.math.BigDecimal;

public class InterestService {

    @CobolBacked("CALCINT")
    @Comp3(digits = 11, scale = 2)
    public BigDecimal interest(
            @Comp3(digits = 11, scale = 2) BigDecimal principal,
            @Comp3(digits = 5, scale = 4) BigDecimal rate,
            @Binary int years) {
        throw new UnsupportedOperationException("COBOL agent not loaded");
    }
}
