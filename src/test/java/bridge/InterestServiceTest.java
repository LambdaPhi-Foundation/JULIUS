package bridge;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class InterestServiceTest {

    @Test
    void interest_positive() throws Throwable {
        InterestService service = new InterestService();
        BigDecimal result = service.interest(
            new BigDecimal("1000.00"),
            new BigDecimal("0.0500"),
            10
        );
        assertEquals(new BigDecimal("500.00"), result,
            "COBOL log: principal=1000.00 rate=0.0500 years=10 -> interest=500.00 rc=0");
    }

    @Test
    void interest_negative() throws Throwable {
        InterestService service = new InterestService();
        BigDecimal result = service.interest(
            new BigDecimal("-100.00"),
            new BigDecimal("0.0500"),
            1
        );
        assertEquals(new BigDecimal("-5.00"), result,
            "COBOL log: principal=-100.00 rate=0.0500 years=1 -> interest=-5.00 rc=0");
    }

    @Test
    void interest_zeroRate() throws Throwable {
        InterestService service = new InterestService();
        BigDecimal result = service.interest(
            new BigDecimal("5000.00"),
            new BigDecimal("0.0000"),
            5
        );
        assertEquals(new BigDecimal("0.00"), result,
            "COBOL log: principal=5000.00 rate=0.0000 years=5 -> interest=0.00 rc=0");
    }

    @Test
    void interest_zeroYears() throws Throwable {
        InterestService service = new InterestService();
        BigDecimal result = service.interest(
            new BigDecimal("2500.00"),
            new BigDecimal("0.0750"),
            0
        );
        assertEquals(new BigDecimal("0.00"), result,
            "COBOL log: principal=2500.00 rate=0.0750 years=0 -> interest=0.00 rc=0");
    }

    @Test
    void interest_roundingHalfUpPositive() throws Throwable {
        InterestService service = new InterestService();
        BigDecimal result = service.interest(
            new BigDecimal("1.00"),
            new BigDecimal("0.0050"),
            1
        );
        assertEquals(new BigDecimal("0.01"), result,
            "COBOL log: principal=1.00 rate=0.0050 years=1 -> interest=0.01 rc=0");
    }

    @Test
    void interest_roundingHalfUpNegative() throws Throwable {
        InterestService service = new InterestService();
        BigDecimal result = service.interest(
            new BigDecimal("-1.00"),
            new BigDecimal("0.0050"),
            1
        );
        assertEquals(new BigDecimal("-0.01"), result,
            "COBOL log: principal=-1.00 rate=0.0050 years=1 -> interest=-0.01 rc=0");
    }

    @Test
    void interest_maxValues() throws Throwable {
        InterestService service = new InterestService();
        BigDecimal result = service.interest(
            new BigDecimal("10000.00"),
            new BigDecimal("1.0000"),
            100
        );
        assertEquals(new BigDecimal("1000000.00"), result,
            "COBOL log: principal=10000.00 rate=1.0000 years=100 -> interest=1000000.00 rc=0");
    }

    @Test
    void interest_onSizeErrorThenValid() throws Throwable {
        InterestService service = new InterestService();

        // Trigger ON SIZE ERROR
        assertThrows(CobolException.class, () ->
            service.interest(
                new BigDecimal("999999999.99"),
                new BigDecimal("9.9999"),
                99999
            )
        );

        // Valid call after overflow - RETURN-CODE is now reset to 0 by CALCINT
        BigDecimal result = service.interest(
            new BigDecimal("1000.00"),
            new BigDecimal("0.0500"),
            10
        );
        assertEquals(new BigDecimal("500.00"), result,
            "Valid call after ON SIZE ERROR should succeed");
    }

    @Test
    void years_outsidePic9_rejected() {
        for (int years : new int[] {1_000_000_000, -1_000_000_000}) {
            CobolException e = assertThrows(CobolException.class, () ->
                    new InterestService().interest(
                            new BigDecimal("100.00"), new BigDecimal("0.0000"), years));
            assertTrue(e.getMessage().contains("S9(9)"), e.getMessage());
        }
    }
}
