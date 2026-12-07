package exception;

public class DatabaseOperationException extends GameException {
    public DatabaseOperationException(String message, Throwable cause) {
        super(message, cause);
    }
}