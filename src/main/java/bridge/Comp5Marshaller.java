package bridge;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;

public class Comp5Marshaller {

    private Comp5Marshaller() {}

    public static MemorySegment pack(int value, Arena arena) {
        if (value < -999_999_999 || value > 999_999_999) {
            throw new CobolException("Value " + value + " does not fit PIC S9(9)");
        }
        MemorySegment seg = arena.allocate(ValueLayout.JAVA_INT);
        seg.set(ValueLayout.JAVA_INT, 0, value);
        return seg;
    }

    public static int unpack(MemorySegment seg) {
        if (seg == null) {
            throw new CobolException("Null memory segment for COMP-5 unpack");
        }
        return seg.get(ValueLayout.JAVA_INT, 0);
    }
}
