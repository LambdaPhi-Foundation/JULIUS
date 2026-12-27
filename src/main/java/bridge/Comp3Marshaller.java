package bridge;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.math.BigDecimal;
import java.math.RoundingMode;

public class Comp3Marshaller {

    private Comp3Marshaller() {}

    public static MemorySegment pack(BigDecimal value, int digits, int scale, Arena arena) {
        if (value == null) {
            throw new CobolException("Null value for COMP-3 field with digits=" + digits + ", scale=" + scale);
        }

        // Validate precision does not exceed declared digits
        if (value.precision() > digits) {
            throw new CobolException(
                "COMP-3 overflow: value precision " + value.precision()
                + " exceeds declared digits " + digits
            );
        }

        // Validate scale does not exceed declared scale
        if (value.scale() > scale) {
            throw new CobolException(
                "COMP-3 overflow: value scale " + value.scale()
                + " exceeds declared scale " + scale
            );
        }

        // Scale to integer: 123.45 with scale=2 -> 12345
        BigDecimal scaled = value.multiply(BigDecimal.TEN.pow(scale));
        long unscaled;
        try {
            unscaled = scaled.longValueExact();
        } catch (ArithmeticException e) {
            throw new CobolException(
                "COMP-3 overflow: value cannot fit in 64-bit integer", e
            );
        }

        int byteCount = digits / 2 + 1;
        MemorySegment seg = arena.allocate(byteCount);
        byte[] bytes = new byte[byteCount];

        boolean negative = unscaled < 0;
        unscaled = Math.abs(unscaled);

        // Extract digits into array (most significant first)
        int[] digitsArray = new int[digits];
        long temp = unscaled;
        for (int i = digits - 1; i >= 0; i--) {
            digitsArray[i] = (int) (temp % 10);
            temp /= 10;
        }

        // Pack digits into bytes (MSB first)
        int digitIdx = 0;
        for (int i = 0; i < byteCount; i++) {
            int high = digitsArray[digitIdx++];
            int low;
            if (i == byteCount - 1) {
                // Last byte: low nibble = sign
                low = negative ? 0xD : 0xC;
            } else {
                low = digitsArray[digitIdx++];
            }
            bytes[i] = (byte) ((high << 4) | low);
        }

        seg.copyFrom(MemorySegment.ofArray(bytes));
        return seg;
    }

    public static BigDecimal unpack(MemorySegment seg, int digits, int scale) {
        if (seg == null) {
            throw new CobolException("Null memory segment for COMP-3 unpack");
        }

        int byteCount = digits / 2 + 1;
        byte[] bytes = seg.toArray(ValueLayout.JAVA_BYTE);

        StringBuilder sb = new StringBuilder();
        boolean negative = false;

        for (int i = 0; i < bytes.length; i++) {
            int high = (bytes[i] >> 4) & 0xF;
            int low = bytes[i] & 0xF;

            if (i == bytes.length - 1) {
                // Last byte: high nibble = digit, low nibble = sign
                sb.append(high);
                if (low == 0xD) {
                    negative = true;
                }
            } else {
                sb.append(high).append(low);
            }
        }

        String s = sb.toString();
        int intDigits = digits - scale;

        // Insert decimal point
        String withPoint;
        if (s.length() <= intDigits) {
            withPoint = "0." + "0".repeat(intDigits - s.length()) + s;
        } else {
            withPoint = s.substring(0, s.length() - scale) + "." + s.substring(s.length() - scale);
        }

        if (negative) {
            withPoint = "-" + withPoint;
        }

        try {
            return new BigDecimal(withPoint);
        } catch (NumberFormatException e) {
            throw new CobolException("Invalid COMP-3 packed decimal bytes", e);
        }
    }
}
