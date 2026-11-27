package exception;

public class LimiteDePerguntasExcedidoException extends GraphyteException {
    private final int limiteDiario;

    public LimiteDePerguntasExcedidoException(int limiteDiario) {
        super("Você já fez as " + limiteDiario + " perguntas permitidas hoje. Tente novamente amanhã.");
        this.limiteDiario = limiteDiario;
    }

    public int getLimiteDiario() {
        return limiteDiario;
    }
}
