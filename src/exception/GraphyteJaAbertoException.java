package exception;

public class GraphyteJaAbertoException extends GraphyteException {
    public GraphyteJaAbertoException() {
        super("O Graphyte já está aberto neste PC. Feche o outro antes de abrir de novo.");
    }
}
