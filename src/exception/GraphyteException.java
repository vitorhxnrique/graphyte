package exception;

public abstract class GraphyteException extends Exception {
    protected GraphyteException(String mensagem) {
        super(mensagem);
    }

    protected GraphyteException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
