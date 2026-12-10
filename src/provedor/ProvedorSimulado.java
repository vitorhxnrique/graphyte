package provedor;

import exception.FalhaNoProvedorException;
import vo.Mensagem;
import vo.Worker;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;

public class ProvedorSimulado extends ProvedorIABase {
    private final Set<String> hostsComFalha;

    public ProvedorSimulado(String modelo, Set<String> hostsComFalha) {
        super(modelo);
        this.hostsComFalha = Set.copyOf(hostsComFalha);
    }

    @Override
    protected String gerarResposta(Worker worker, List<Mensagem> mensagens, boolean pensar,
                                   Consumer<String> aoReceberTrecho) throws FalhaNoProvedorException {
        if (hostsComFalha.contains(worker.getHost())) {
            esperar(500);
            throw new FalhaNoProvedorException(worker.getNome() + " não respondeu (falha simulada).");
        }
        String resposta = "Esta é uma resposta simulada do " + worker.getNome()
                + ". Com o Ollama ligado, o modelo " + getModelo() + " responderia à sua pergunta: \""
                + mensagens.getLast().texto() + "\"";
        String[] palavras = resposta.split("(?<= )");
        long pausa = Math.max(20, ThreadLocalRandom.current().nextLong(1500, 2500) / palavras.length);
        for (String palavra : palavras) {
            esperar(pausa);
            aoReceberTrecho.accept(palavra);
        }
        return resposta;
    }

    @Override
    public Set<String> listarModelos(Worker worker) {
        return Set.of(getModelo());
    }

    @Override
    public String getNome() {
        return "Simulado";
    }

    private static void esperar(long milissegundos) throws FalhaNoProvedorException {
        try {
            Thread.sleep(milissegundos);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new FalhaNoProvedorException("Atendimento interrompido.", e);
        }
    }
}
