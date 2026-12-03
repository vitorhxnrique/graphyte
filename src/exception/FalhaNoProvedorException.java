package exception;

public class FalhaNoProvedorException extends GraphyteException {
    public FalhaNoProvedorException(String mensagem) {
        super(mensagem);
    }

    public FalhaNoProvedorException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
