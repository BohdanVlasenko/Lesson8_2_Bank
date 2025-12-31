package exceptions;

public class BankingOperationException extends RuntimeException {
    public BankingOperationException(String message) {
        super(message);
    }
}
