package exceptions;

public class ObserverException extends Exception {
    public ObserverException(String message) {
        super(message);
    }
    public ObserverException(String message, Throwable ex) {
        super(message, ex);
    }

}
