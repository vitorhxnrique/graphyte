package exception;

public class NenhumWorkerDisponivelException extends GraphyteException {
    public NenhumWorkerDisponivelException() {
        super("Nenhum computador está disponível no momento. Tente novamente em instantes.");
    }
}
