package apoio;

import exception.FalhaNoProvedorException;
import provedor.ProvedorIABase;
import vo.Worker;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.function.Consumer;

public class ProvedorFalso extends ProvedorIABase {
    private final Set<String> hostsQuebrados = Collections.synchronizedSet(new HashSet<>());
    private final List<String> atendimentos = new CopyOnWriteArrayList<>();
    private volatile CountDownLatch espera = new CountDownLatch(0);

    public ProvedorFalso() {
        super("modelo-de-teste");
    }

    public void quebrar(String host) {
        hostsQuebrados.add(host);
    }

    public void segurarRespostas() {
        espera = new CountDownLatch(1);
    }

    public void soltarRespostas() {
        espera.countDown();
    }

    public List<String> getAtendimentos() {
        return atendimentos;
    }

    @Override
    protected String gerarResposta(Worker worker, String pergunta, Consumer<String> aoReceberTrecho)
            throws FalhaNoProvedorException {
        atendimentos.add(worker.getNome());
        try {
            espera.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new FalhaNoProvedorException("interrompido", e);
        }
        if (hostsQuebrados.contains(worker.getHost())) {
            throw new FalhaNoProvedorException(worker.getNome() + " quebrou");
        }
        String resposta = "resposta para: " + pergunta;
        aoReceberTrecho.accept(resposta);
        return resposta;
    }

    @Override
    public Set<String> listarModelos(Worker worker) throws FalhaNoProvedorException {
        if (hostsQuebrados.contains(worker.getHost())) {
            throw new FalhaNoProvedorException("sem conexão");
        }
        return Set.of(getModelo());
    }

    @Override
    public String getNome() {
        return "Falso";
    }
}
