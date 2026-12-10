package provedor;

import exception.FalhaNoProvedorException;
import vo.Mensagem;
import vo.Worker;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

public abstract class ProvedorIABase implements ProvedorIA {
    private volatile String modelo;
    private final AtomicInteger totalRespostas = new AtomicInteger();
    private final AtomicInteger totalFalhas = new AtomicInteger();
    private final AtomicLong tempoTotalMilissegundos = new AtomicLong();

    protected ProvedorIABase(String modelo) {
        this.modelo = validarModelo(modelo);
    }

    @Override
    public final String responder(Worker worker, List<Mensagem> mensagens, boolean pensar,
                                  Consumer<String> aoReceberTrecho) throws FalhaNoProvedorException {
        long inicio = System.currentTimeMillis();
        try {
            String resposta = gerarResposta(worker, mensagens, pensar, aoReceberTrecho);
            totalRespostas.incrementAndGet();
            tempoTotalMilissegundos.addAndGet(System.currentTimeMillis() - inicio);
            return resposta;
        } catch (FalhaNoProvedorException e) {
            totalFalhas.incrementAndGet();
            throw e;
        }
    }

    protected abstract String gerarResposta(Worker worker, List<Mensagem> mensagens, boolean pensar,
                                            Consumer<String> aoReceberTrecho) throws FalhaNoProvedorException;

    @Override
    public String getModelo() {
        return modelo;
    }

    @Override
    public void setModelo(String modelo) {
        this.modelo = validarModelo(modelo);
    }

    @Override
    public boolean sabePensar() {
        return false;
    }

    @Override
    public int getTotalRespostas() {
        return totalRespostas.get();
    }

    @Override
    public int getTotalFalhas() {
        return totalFalhas.get();
    }

    @Override
    public double getTempoMedioSegundos() {
        int respostas = totalRespostas.get();
        return respostas == 0 ? 0 : tempoTotalMilissegundos.get() / 1000.0 / respostas;
    }

    private static String validarModelo(String modelo) {
        if (modelo == null || modelo.isBlank()) {
            throw new IllegalArgumentException("O modelo é obrigatório.");
        }
        return modelo.strip();
    }
}
