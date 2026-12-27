package bridge;

import java.nio.file.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import static org.junit.jupiter.api.Assertions.*;

class LinkingFailureTest {

    static class Broken {
        @CobolBacked("NOSUCHDLL")
        void missingDll() { throw new UnsupportedOperationException(); }

        @CobolBacked("NOSYMBOL")
        void missingSymbol() { throw new UnsupportedOperationException(); }

        @CobolBacked("HELLO")
        void unsupportedType(String s) { throw new UnsupportedOperationException(); }
    }

    private static void assertFails(String reason, String method, Executable call) {
        String message = assertThrows(CobolException.class, call).getMessage();
        assertTrue(message.contains(reason) && message.contains(method), message);
    }

    @Test
    void missingDll() {
        assertFails("DLL not found", "missingDll", () -> new Broken().missingDll());
    }

    @Test
    void missingSymbol() throws Exception {
        Path dir = Path.of(System.getProperty("cobol.dir"));
        Files.copy(dir.resolve("HELLO.dll"), dir.resolve("NOSYMBOL.dll"),
                StandardCopyOption.REPLACE_EXISTING);
        assertFails("Symbol not found", "missingSymbol", () -> new Broken().missingSymbol());
    }

    @Test
    void unsupportedType() {
        assertFails("Unsupported parameter type", "unsupportedType",
                () -> new Broken().unsupportedType("x"));
    }
}
