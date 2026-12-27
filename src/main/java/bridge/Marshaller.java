package bridge;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.math.BigDecimal;

public class Marshaller {

    private Marshaller() {}

    public static MemorySegment pack(BigDecimal value, int digits, int scale, Arena arena) {
        return Comp3Marshaller.pack(value, digits, scale, arena);
    }

    public static BigDecimal unpack(MemorySegment segment, int digits, int scale) {
        return Comp3Marshaller.unpack(segment, digits, scale);
    }

    public static MemorySegment pack(int value, Arena arena) {
        return Comp5Marshaller.pack(value, arena);
    }

    public static int unpack(MemorySegment segment) {
        return Comp5Marshaller.unpack(segment);
    }
}
