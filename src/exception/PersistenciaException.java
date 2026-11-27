package exception;

public class PersistenciaException extends GraphyteException {
    public PersistenciaException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
