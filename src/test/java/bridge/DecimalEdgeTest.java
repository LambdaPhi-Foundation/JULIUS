package bridge;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DecimalEdgeTest {

    @Test
    void interest_maxPrincipalRateOne() throws Throwable {
        InterestService service = new InterestService();
        BigDecimal result = service.interest(
            new BigDecimal("999999999.99"),
            new BigDecimal("1.0000"),
            1
        );
        assertEquals(new BigDecimal("999999999.99"), result,
            "COBOL log: principal=999999999.99 rate=1.0000 years=1 -> interest=+000999999999.99 rc=+000000000");
    }

    @Test
    void interest_minPrincipalRateOne() throws Throwable {
        InterestService service = new InterestService();
        BigDecimal result = service.interest(
            new BigDecimal("-999999999.99"),
            new BigDecimal("1.0000"),
            1
        );
        assertEquals(new BigDecimal("-999999999.99"), result,
            "COBOL log: principal=-999999999.99 rate=1.0000 years=1 -> interest=-000999999999.99 rc=+000000000");
    }

    @Test
    void interest_rateJustOverOne_overflow() throws Throwable {
        InterestService service = new InterestService();
        assertThrows(CobolException.class, () ->
            service.interest(
                new BigDecimal("999999999.99"),
                new BigDecimal("1.0001"),
                1
            )
        );
    }

    @Test
    void interest_tinyPrincipalMaxRate() throws Throwable {
        InterestService service = new InterestService();
        BigDecimal result = service.interest(
            new BigDecimal("0.01"),
            new BigDecimal("9.9999"),
            1
        );
        assertEquals(new BigDecimal("0.10"), result,
            "COBOL log: principal=0.01 rate=9.9999 years=1 -> interest=+000000000000.10 rc=+000000000");
    }

    @Test
    void interest_halfwayPositive0_0050() throws Throwable {
        InterestService service = new InterestService();
        BigDecimal result = service.interest(
            new BigDecimal("1.00"),
            new BigDecimal("0.0050"),
            1
        );
        assertEquals(new BigDecimal("0.01"), result,
            "COBOL log: principal=1.00 rate=0.0050 years=1 -> interest=+000000000000.01 rc=+000000000");
    }

    @Test
    void interest_belowHalfwayPositive0_0049() throws Throwable {
        InterestService service = new InterestService();
        BigDecimal result = service.interest(
            new BigDecimal("1.00"),
            new BigDecimal("0.0049"),
            1
        );
        assertEquals(new BigDecimal("0.00"), result,
            "COBOL log: principal=1.00 rate=0.0049 years=1 -> interest=+000000000000.00 rc=+000000000");
    }

    @Test
    void interest_halfwayNegative0_0050() throws Throwable {
        InterestService service = new InterestService();
        BigDecimal result = service.interest(
            new BigDecimal("-1.00"),
            new BigDecimal("0.0050"),
            1
        );
        assertEquals(new BigDecimal("-0.01"), result,
            "COBOL log: principal=-1.00 rate=0.0050 years=1 -> interest=-000000000000.01 rc=+000000000");
    }

    @Test
    void interest_belowHalfwayNegative0_0049() throws Throwable {
        InterestService service = new InterestService();
        BigDecimal result = service.interest(
            new BigDecimal("-1.00"),
            new BigDecimal("0.0049"),
            1
        );
        assertEquals(new BigDecimal("0.00"), result,
            "COBOL log: principal=-1.00 rate=0.0049 years=1 -> interest=+000000000000.00 rc=+000000000");
    }
}
