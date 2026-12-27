package bridge;

public class CobolException extends RuntimeException {
    public CobolException(String message) {
        super(message);
    }

    public CobolException(String message, Throwable cause) {
        super(message, cause);
    }
}
