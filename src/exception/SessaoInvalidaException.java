package exception;

public class SessaoInvalidaException extends GraphyteException {
    public SessaoInvalidaException() {
        super("Sua sessão expirou. Faça login novamente.");
    }
}
