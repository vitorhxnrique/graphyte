package exception;

public class ConversaNaoEncontradaException extends RegistroNaoEncontradoException {
    public ConversaNaoEncontradaException() {
        super("Essa conversa não existe mais.");
    }
}
