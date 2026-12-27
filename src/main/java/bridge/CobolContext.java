package bridge;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.util.HashMap;
import java.util.Map;

public class CobolContext {
    private final Map<String, Object> state;
    private final MemorySegment buffer;

    public CobolContext(int bytes) {
        this.state = new HashMap<>();
        this.buffer = Arena.ofAuto().allocate(bytes);
    }

    public MemorySegment buffer() {
        return buffer;
    }

    public int bytes() {
        return (int) buffer.byteSize();
    }

    public Object get(String key) {
        return state.get(key);
    }

    public void put(String key, Object value) {
        state.put(key, value);
    }
}
