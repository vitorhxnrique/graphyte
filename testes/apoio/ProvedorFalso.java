package apoio;

import exception.FalhaNoProvedorException;
import provedor.ProvedorIABase;
import vo.Mensagem;
import vo.Worker;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.function.Consumer;

public class ProvedorFalso extends ProvedorIABase {
    private final Set<String> hostsQuebrados = Collections.synchronizedSet(new HashSet<>());
    private final Map<String, Set<String>> modelosPorHost = new ConcurrentHashMap<>();
    private final List<String> atendimentos = new CopyOnWriteArrayList<>();
    private final List<Boolean> pensamentos = new CopyOnWriteArrayList<>();
    private volatile List<Mensagem> ultimasMensagens = List.of();
    private volatile CountDownLatch espera = new CountDownLatch(0);

    public ProvedorFalso() {
        super("modelo-de-teste");
    }

    public void quebrar(String host) {
        hostsQuebrados.add(host);
    }

    public void instalarModelos(String host, String... modelos) {
        modelosPorHost.put(host, Set.of(modelos));
    }

    public void segurarRespostas() {
        espera = new CountDownLatch(1);
    }

    public void soltarRespostas() {
        espera.countDown();
    }

    public List<Mensagem> getUltimasMensagens() {
        return ultimasMensagens;
    }

    public List<Boolean> getPensamentos() {
        return pensamentos;
    }

    public List<String> getAtendimentos() {
        return atendimentos;
    }

    @Override
    protected String gerarResposta(Worker worker, List<Mensagem> mensagens, boolean pensar,
                                   Consumer<String> aoReceberTrecho) throws FalhaNoProvedorException {
        atendimentos.add(worker.getNome());
        pensamentos.add(pensar);
        ultimasMensagens = List.copyOf(mensagens);
        try {
            espera.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new FalhaNoProvedorException("interrompido", e);
        }
        if (hostsQuebrados.contains(worker.getHost())) {
            throw new FalhaNoProvedorException(worker.getNome() + " quebrou");
        }
        String resposta = "resposta para: " + mensagens.getLast().texto();
        aoReceberTrecho.accept(resposta);
        return resposta;
    }

    @Override
    public Set<String> listarModelos(Worker worker) throws FalhaNoProvedorException {
        if (hostsQuebrados.contains(worker.getHost())) {
            throw new FalhaNoProvedorException("sem conexão");
        }
        return modelosPorHost.getOrDefault(worker.getHost(), Set.of("modelo-de-teste"));
    }

    @Override
    public String getNome() {
        return "Falso";
    }
}
