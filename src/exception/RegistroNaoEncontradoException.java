package exception;

public class RegistroNaoEncontradoException extends GraphyteException {
    public RegistroNaoEncontradoException(String entidade, Long id) {
        super(entidade + " com id " + id + " não encontrado(a).");
    }

    protected RegistroNaoEncontradoException(String mensagem) {
        super(mensagem);
    }
}
