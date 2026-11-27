package exception;

public class CredenciaisInvalidasException extends GraphyteException {
    public CredenciaisInvalidasException() {
        super("Login ou senha inválidos.");
    }
}
