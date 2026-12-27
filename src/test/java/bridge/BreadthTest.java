package bridge;

import java.math.BigDecimal;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.util.Arrays;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BreadthTest {

    // ---------- ACCTSTATE through AcctStateService (agent path) ----------

    @Test
    void acctState_init() throws Throwable {
        AcctStateService service = new AcctStateService();
        CobolContext ctx = new CobolContext(64);

        service.acctState(1, ctx);

        // ACCT-NUM = 1001 (bytes 0-5: PIC 9(6))
        byte[] ctxBytes = ctx.buffer().toArray(ValueLayout.JAVA_BYTE);
        String acctNum = new String(ctxBytes, 0, 6);
        assertEquals("001001", acctNum,
            "COBOL log: action=1 -> acctNum=001001 rc=0");

        // ACCT-BAL = 0 (bytes 6-10: COMP-3 S9(7)V99)
        BigDecimal bal = Comp3Marshaller.unpack(
            MemorySegment.ofArray(Arrays.copyOfRange(ctxBytes, 6, 11)), 7, 2
        );
        assertEquals(0, bal.compareTo(BigDecimal.ZERO),
            "COBOL log: action=1 -> acctBal=0.00 rc=0");

        // ACCT-STAT = "IN" (bytes 11-12: PIC X(2))
        String acctStat = new String(ctxBytes, 11, 2);
        assertEquals("IN", acctStat,
            "COBOL log: action=1 -> acctStat=IN rc=0");
    }

    @Test
    void acctState_read() throws Throwable {
        AcctStateService service = new AcctStateService();
        CobolContext ctx = new CobolContext(64);

        service.acctState(1, ctx);  // INIT first
        service.acctState(2, ctx);  // READ

        byte[] ctxBytes = ctx.buffer().toArray(ValueLayout.JAVA_BYTE);
        String acctStat = new String(ctxBytes, 11, 2);
        assertEquals("RD", acctStat,
            "COBOL log: action=2 -> acctStat=RD rc=0");
    }

    @Test
    void acctState_update() throws Throwable {
        AcctStateService service = new AcctStateService();
        CobolContext ctx = new CobolContext(64);

        service.acctState(1, ctx);  // INIT first
        service.acctState(3, ctx);  // UPDATE

        byte[] ctxBytes = ctx.buffer().toArray(ValueLayout.JAVA_BYTE);
        String acctStat = new String(ctxBytes, 11, 2);
        assertEquals("UP", acctStat,
            "COBOL log: action=3 -> acctStat=UP rc=0");
    }

    @Test
    void acctState_invalidAction() throws Throwable {
        AcctStateService service = new AcctStateService();
        CobolContext ctx = new CobolContext(64);

        service.acctState(1, ctx);  // INIT first
        service.acctState(99, ctx); // Invalid

        byte[] ctxBytes = ctx.buffer().toArray(ValueLayout.JAVA_BYTE);
        String acctStat = new String(ctxBytes, 11, 2);
        assertEquals("ER", acctStat,
            "COBOL log: action=99 -> acctStat=ER rc=0");
    }

    // ---------- LOOPCALC through LoopCalcService (agent path) ----------

    @Test
    void loopCalc_basic() throws Throwable {
        LoopCalcService service = new LoopCalcService();
        BigDecimal result = service.loopCalc(
            new BigDecimal("100.00"), 5, new BigDecimal("10.50")
        );
        assertEquals(new BigDecimal("152.50"), result,
            "COBOL log: start=100.00 lc=5 step=10.50 -> result=152.50 rc=0");
    }

    @Test
    void loopCalc_zeroCount() throws Throwable {
        LoopCalcService service = new LoopCalcService();
        BigDecimal result = service.loopCalc(
            new BigDecimal("42.50"), 0, new BigDecimal("1.00")
        );
        assertEquals(new BigDecimal("42.50"), result,
            "COBOL log: start=42.50 lc=0 step=1.00 -> result=42.50 rc=0");
    }

    @Test
    void loopCalc_zeroStep() throws Throwable {
        LoopCalcService service = new LoopCalcService();
        BigDecimal result = service.loopCalc(
            new BigDecimal("50.00"), 10, new BigDecimal("0.00")
        );
        assertEquals(new BigDecimal("50.00"), result,
            "COBOL log: start=50.00 lc=10 step=0.00 -> result=50.00 rc=0");
    }

    // ---------- @Context persistence and separation ----------

    @Test
    void context_statePersistsAcrossCalls() throws Throwable {
        AcctStateService service = new AcctStateService();
        CobolContext ctx = new CobolContext(64);

        // INIT
        service.acctState(1, ctx);
        byte[] bytes1 = ctx.buffer().toArray(ValueLayout.JAVA_BYTE);
        assertEquals("IN", new String(bytes1, 11, 2), "INIT sets ACCT-STAT=IN");

        // READ on same context - state should persist
        service.acctState(2, ctx);
        byte[] bytes2 = ctx.buffer().toArray(ValueLayout.JAVA_BYTE);
        assertEquals("001001", new String(bytes2, 0, 6), "ACCT-NUM persists after READ");
        assertEquals("RD", new String(bytes2, 11, 2), "READ sets ACCT-STAT=RD");

        // UPDATE on same context
        service.acctState(3, ctx);
        byte[] bytes3 = ctx.buffer().toArray(ValueLayout.JAVA_BYTE);
        assertEquals("UP", new String(bytes3, 11, 2), "UPDATE sets ACCT-STAT=UP");
    }

    @Test
    void context_stateSeparateBetweenContexts() throws Throwable {
        AcctStateService service = new AcctStateService();
        CobolContext ctx1 = new CobolContext(64);
        CobolContext ctx2 = new CobolContext(64);

        // INIT ctx1 only
        service.acctState(1, ctx1);

        // ctx1 should have INIT state
        byte[] bytes1 = ctx1.buffer().toArray(ValueLayout.JAVA_BYTE);
        assertEquals("IN", new String(bytes1, 11, 2), "ctx1: INIT sets ACCT-STAT=IN");

        // ctx2 should still be empty (all zeros) - INIT on ctx1 didn't touch it
        byte[] bytes2 = ctx2.buffer().toArray(ValueLayout.JAVA_BYTE);
        boolean allZeros = true;
        for (int i = 0; i < 64; i++) {
            if (bytes2[i] != 0) { allZeros = false; break; }
        }
        assertTrue(allZeros, "ctx2: untouched context should be all zeros after INIT on ctx1");

        // READ on ctx1 - ctx1 state should persist
        service.acctState(2, ctx1);
        byte[] bytes1b = ctx1.buffer().toArray(ValueLayout.JAVA_BYTE);
        assertEquals("RD", new String(bytes1b, 11, 2), "ctx1: READ sets ACCT-STAT=RD");
        assertEquals("001001", new String(bytes1b, 0, 6), "ctx1: ACCT-NUM persists after READ");

        // ctx2 should still be all zeros
        byte[] bytes2b = ctx2.buffer().toArray(ValueLayout.JAVA_BYTE);
        boolean allZeros2 = true;
        for (int i = 0; i < 64; i++) {
            if (bytes2b[i] != 0) { allZeros2 = false; break; }
        }
        assertTrue(allZeros2, "ctx2: still untouched after operations on ctx1");
    }

    @Test
    void context_wrongSizeThrows() throws Throwable {
        AcctStateService service = new AcctStateService();

        // CobolContext with wrong byte size should throw
        CobolContext wrongSize = new CobolContext(32);
        assertThrows(CobolException.class, () ->
            service.acctState(1, wrongSize)
        );
    }

    // ---------- Concurrent test through annotated methods ----------

    @Test
    void concurrentCalcintCalls() throws Throwable {
        InterestService service = new InterestService();
        int threadCount = 8;
        int callsPerThread = 25;
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicReference<Throwable> error = new AtomicReference<>(null);

        Thread[] threads = new Thread[threadCount];
        for (int t = 0; t < threadCount; t++) {
            final int threadIdx = t;
            threads[t] = new Thread(() -> {
                try {
                    for (int c = 0; c < callsPerThread; c++) {
                        BigDecimal principal = new BigDecimal("100.00");
                        BigDecimal rate = new BigDecimal("0.0500");
                        int years = threadIdx + 1;
                        BigDecimal result = service.interest(principal, rate, years);
                        BigDecimal expected = principal.multiply(rate)
                            .multiply(new BigDecimal(years));
                        if (result.compareTo(expected) != 0) {
                            throw new AssertionError(
                                "Thread " + threadIdx + " call " + c +
                                ": expected " + expected + " got " + result
                            );
                        }
                    }
                } catch (Throwable e) {
                    error.set(e);
                } finally {
                    latch.countDown();
                }
            });
            threads[t].start();
        }

        latch.await();
        if (error.get() != null) {
            throw new AssertionError("Concurrent test failed", error.get());
        }
    }

    @Test
    void concurrentLoopCalcCalls() throws Throwable {
        LoopCalcService service = new LoopCalcService();
        int threadCount = 8;
        int callsPerThread = 25;
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicReference<Throwable> error = new AtomicReference<>(null);

        Thread[] threads = new Thread[threadCount];
        for (int t = 0; t < threadCount; t++) {
            final int threadIdx = t;
            threads[t] = new Thread(() -> {
                try {
                    for (int c = 0; c < callsPerThread; c++) {
                        BigDecimal startVal = new BigDecimal("100.00");
                        int lc = threadIdx + 1;
                        BigDecimal stepVal = new BigDecimal("10.50");
                        BigDecimal result = service.loopCalc(startVal, lc, stepVal);
                        BigDecimal expected = startVal.add(
                            stepVal.multiply(new BigDecimal(lc))
                        );
                        if (result.compareTo(expected) != 0) {
                            throw new AssertionError(
                                "Thread " + threadIdx + " call " + c +
                                ": expected " + expected + " got " + result
                            );
                        }
                    }
                } catch (Throwable e) {
                    error.set(e);
                } finally {
                    latch.countDown();
                }
            });
            threads[t].start();
        }

        latch.await();
        if (error.get() != null) {
            throw new AssertionError("Concurrent test failed", error.get());
        }
    }
}
