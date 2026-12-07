package exception;

public class InvalidPlayerNameException extends GameException {
    public InvalidPlayerNameException(String message) {
        super(message);
    }
}