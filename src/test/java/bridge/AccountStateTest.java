package bridge;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AccountStateTest {

    @Test
    void acctState_init_read_update() throws Throwable {
        // 64-byte caller-owned context buffer
        MemorySegment ctx = Arena.global().allocate(64);

        // Clear context
        for (int i = 0; i < 64; i++) {
            ctx.set(ValueLayout.JAVA_BYTE, i, (byte) 0);
        }

        Object[] results = CobolBridge.invokeTyped(
            this.getClass().getDeclaredMethod("acctState", int.class, MemorySegment.class),
            new Object[]{1, ctx}
        );

        // Verify INIT set ACCT-NUM = 1001 (bytes 0-5: PIC 9(6))
        byte[] ctxBytes = ctx.toArray(ValueLayout.JAVA_BYTE);
        String acctNum = new String(ctxBytes, 0, 6);
        assertEquals("001001", acctNum, "ACCT-NUM should be 1001 after INIT");

        // Verify ACCT-BAL = 0 (bytes 6-10: COMP-3 S9(7)V99, 5 bytes)
        BigDecimal bal = Comp3Marshaller.unpack(
            MemorySegment.ofArray(java.util.Arrays.copyOfRange(ctxBytes, 6, 11)), 7, 2
        );
        assertEquals(0, bal.compareTo(BigDecimal.ZERO), "ACCT-BAL should be 0 after INIT");

        // Verify ACCT-STAT = "IN" (bytes 11-12: PIC X(2))
        String acctStat = new String(ctxBytes, 11, 2);
        assertEquals("IN", acctStat, "ACCT-STAT should be IN after INIT");

        // READ
        results = CobolBridge.invokeTyped(
            this.getClass().getDeclaredMethod("acctState", int.class, MemorySegment.class),
            new Object[]{2, ctx}
        );
        ctxBytes = ctx.toArray(ValueLayout.JAVA_BYTE);
        acctStat = new String(ctxBytes, 11, 2);
        assertEquals("RD", acctStat, "ACCT-STAT should be RD after READ");

        // UPDATE
        results = CobolBridge.invokeTyped(
            this.getClass().getDeclaredMethod("acctState", int.class, MemorySegment.class),
            new Object[]{3, ctx}
        );
        ctxBytes = ctx.toArray(ValueLayout.JAVA_BYTE);
        acctStat = new String(ctxBytes, 11, 2);
        assertEquals("UP", acctStat, "ACCT-STAT should be UP after UPDATE");

        // Invalid action code
        results = CobolBridge.invokeTyped(
            this.getClass().getDeclaredMethod("acctState", int.class, MemorySegment.class),
            new Object[]{99, ctx}
        );
        ctxBytes = ctx.toArray(ValueLayout.JAVA_BYTE);
        acctStat = new String(ctxBytes, 11, 2);
        assertEquals("ER", acctStat, "ACCT-STAT should be ER for invalid action");
    }

    @SuppressWarnings("unused")
    private void acctState(@Binary int actionCode, @Context(bytes = 64) MemorySegment ctxData) {
        throw new UnsupportedOperationException("COBOL agent not loaded");
    }
}
