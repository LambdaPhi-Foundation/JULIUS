package bridge;

import java.lang.foreign.ValueLayout;
import java.math.BigDecimal;

public class Main {

    public static void main(String[] args) {
        System.out.println("=== COBOL-on-JVM Bridge Demo ===");
        System.out.println();

        // 1. CALCINT through InterestService (agent path)
        InterestService interestService = new InterestService();
        try {
            BigDecimal result = interestService.interest(
                new BigDecimal("1000.00"),
                new BigDecimal("0.0500"),
                10
            );
            System.out.println("InterestService.interest(1000.00, 0.0500, 10) = " + result);
        } catch (CobolException e) {
            System.out.println("InterestService failed: " + e.getMessage());
        }

        // 2. Overflow should throw CobolException
        try {
            interestService.interest(
                new BigDecimal("999999999.99"),
                new BigDecimal("9.9999"),
                99999
            );
            System.out.println("ERROR: Overflow should have thrown CobolException");
        } catch (CobolException e) {
            System.out.println("Overflow correctly threw CobolException: " + e.getMessage());
        }

        // 3. ACCTSTATE through AcctStateService with context persistence
        AcctStateService acctService = new AcctStateService();
        CobolContext ctx = new CobolContext(64);

        acctService.acctState(1, ctx);  // INIT
        byte[] bytes = ctx.buffer().toArray(ValueLayout.JAVA_BYTE);
        String acctNum = new String(bytes, 0, 6);
        System.out.println("ACCTSTATE action=1 (INIT): ACCT-NUM=" + acctNum);

        acctService.acctState(2, ctx);  // READ - state persists
        bytes = ctx.buffer().toArray(ValueLayout.JAVA_BYTE);
        String acctStat = new String(bytes, 11, 2);
        System.out.println("ACCTSTATE action=2 (READ): ACCT-STAT=" + acctStat);

        acctService.acctState(3, ctx);  // UPDATE
        bytes = ctx.buffer().toArray(ValueLayout.JAVA_BYTE);
        acctStat = new String(bytes, 11, 2);
        System.out.println("ACCTSTATE action=3 (UPDATE): ACCT-STAT=" + acctStat);

        // 4. LOOPCALC through LoopCalcService
        LoopCalcService loopService = new LoopCalcService();
        BigDecimal loopResult = loopService.loopCalc(
            new BigDecimal("100.00"), 5, new BigDecimal("10.50")
        );
        System.out.println("LoopCalcService.loopCalc(100.00, 5, 10.50) = " + loopResult);

        System.out.println();
        System.out.println("=== Demo Complete ===");
    }
}
