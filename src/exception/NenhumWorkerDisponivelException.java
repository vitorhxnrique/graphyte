package exception;

public class NenhumWorkerDisponivelException extends GraphyteException {
    public NenhumWorkerDisponivelException() {
        super("Nenhum computador do laboratório está disponível no momento. Tente novamente em instantes.");
    }
}
