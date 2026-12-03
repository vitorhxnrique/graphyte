package bo;

import balanceamento.EstrategiaBalanceamento;
import exception.AcessoNegadoException;
import exception.DadosInvalidosException;
import exception.FalhaNoProvedorException;
import exception.NenhumWorkerDisponivelException;
import provedor.ProvedorIA;
import vo.Pedido;
import vo.SituacaoDoLaboratorio;
import vo.Usuario;
import vo.Worker;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class Coordenador {
    private final ProvedorIA provedor;
    private final EstrategiaBalanceamento estrategia;
    private final int capacidadePorWorker;
    private final List<Worker> workers = new ArrayList<>();
    private final Queue<Pedido> fila = new ArrayDeque<>();
    private final Map<Long, String> motivosOffline = new HashMap<>();
    private final List<ObservadorDeWorker> observadores = new CopyOnWriteArrayList<>();
    private ScheduledExecutorService monitor;

    public Coordenador(ProvedorIA provedor, EstrategiaBalanceamento estrategia, int capacidadePorWorker)
            throws DadosInvalidosException {
        if (provedor == null || estrategia == null) {
            throw new DadosInvalidosException("O coordenador precisa de um provedor e de uma estratégia.");
        }
        if (capacidadePorWorker < 1) {
            throw new DadosInvalidosException("Cada computador deve atender pelo menos 1 pedido por vez.");
        }
        this.provedor = provedor;
        this.estrategia = estrategia;
        this.capacidadePorWorker = capacidadePorWorker;
    }

    public void adicionarObservador(ObservadorDeWorker observador) {
        observadores.add(observador);
    }

    public void atender(Pedido pedido, OuvinteDeResposta ouvinte)
            throws NenhumWorkerDisponivelException, DadosInvalidosException {
        Set<Worker> jaTentados = new HashSet<>();
        while (true) {
            Worker worker = aguardarVaga(pedido, jaTentados);
            try {
                pedido.iniciar(worker);
                ouvinte.atendimentoIniciado(worker);
                pedido.concluir(provedor.responder(worker, pedido.getPergunta(), ouvinte::trechoRecebido));
                return;
            } catch (FalhaNoProvedorException e) {
                jaTentados.add(worker);
                pedido.devolverParaFila();
                atualizarEstado(worker, false, e.getMessage());
            } finally {
                liberar(worker);
            }
        }
    }

    private synchronized Worker aguardarVaga(Pedido pedido, Set<Worker> jaTentados)
            throws NenhumWorkerDisponivelException {
        fila.add(pedido);
        try {
            while (true) {
                List<Worker> candidatos = workers.stream()
                        .filter(Worker::estaDisponivel)
                        .filter(worker -> !jaTentados.contains(worker))
                        .toList();
                if (candidatos.isEmpty()) {
                    throw new NenhumWorkerDisponivelException();
                }
                if (fila.peek() == pedido) {
                    List<Worker> comVaga = candidatos.stream()
                            .filter(worker -> worker.getPedidosAtivos() < capacidadePorWorker)
                            .toList();
                    Optional<Worker> escolhido = estrategia.escolher(comVaga);
                    if (escolhido.isPresent()) {
                        escolhido.get().iniciarAtendimento();
                        return escolhido.get();
                    }
                }
                wait(1000);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new NenhumWorkerDisponivelException();
        } finally {
            fila.remove(pedido);
            notifyAll();
        }
    }

    private synchronized void liberar(Worker worker) {
        worker.finalizarAtendimento();
        notifyAll();
    }

    public void sincronizar(List<Worker> salvosNoBanco) throws DadosInvalidosException {
        synchronized (this) {
            Map<Long, Worker> atuais = new HashMap<>();
            for (Worker worker : workers) {
                atuais.put(worker.getId(), worker);
            }
            List<Worker> atualizados = new ArrayList<>();
            for (Worker salvo : salvosNoBanco) {
                Worker atual = atuais.get(salvo.getId());
                if (atual == null) {
                    atualizados.add(salvo);
                    continue;
                }
                boolean mudouEndereco = !atual.getUrlBase().equals(salvo.getUrlBase());
                atual.setNome(salvo.getNome());
                atual.setHost(salvo.getHost());
                atual.setPorta(salvo.getPorta());
                if (salvo.isAtivo()) {
                    atual.ativar();
                } else {
                    atual.desativar();
                }
                if (mudouEndereco || !salvo.isAtivo()) {
                    atual.marcarOffline();
                }
                atualizados.add(atual);
            }
            workers.clear();
            workers.addAll(atualizados);
            motivosOffline.keySet().retainAll(atualizados.stream().map(Worker::getId).toList());
            notifyAll();
        }
        verificarAgora();
    }

    public synchronized void iniciarMonitor(int intervaloSegundos) {
        if (monitor != null) {
            return;
        }
        monitor = Executors.newSingleThreadScheduledExecutor(Thread.ofVirtual().factory());
        monitor.scheduleWithFixedDelay(this::verificarTodos, 0, intervaloSegundos, TimeUnit.SECONDS);
    }

    public synchronized void verificarAgora() {
        if (monitor != null) {
            monitor.execute(this::verificarTodos);
        }
    }

    public synchronized void encerrar() {
        if (monitor != null) {
            monitor.shutdownNow();
        }
    }

    private void verificarTodos() {
        List<Worker> ativos = listarWorkers().stream().filter(Worker::isAtivo).toList();
        try (ExecutorService verificacoes = Executors.newVirtualThreadPerTaskExecutor()) {
            for (Worker worker : ativos) {
                verificacoes.execute(() -> verificar(worker));
            }
        }
    }

    private void verificar(Worker worker) {
        try {
            Set<String> modelos = provedor.listarModelos(worker);
            String modelo = provedor.getModelo();
            if (modelos.contains(modelo) || modelos.contains(modelo + ":latest")) {
                atualizarEstado(worker, true, null);
            } else {
                atualizarEstado(worker, false, "o modelo " + modelo + " não está instalado (rode: ollama pull "
                        + modelo + ")");
            }
        } catch (FalhaNoProvedorException e) {
            atualizarEstado(worker, false, e.getMessage());
        }
    }

    private void atualizarEstado(Worker worker, boolean online, String motivo) {
        boolean mudou;
        synchronized (this) {
            mudou = worker.isOnline() != online;
            if (online) {
                worker.marcarOnline();
                motivosOffline.remove(worker.getId());
            } else {
                worker.marcarOffline();
                motivosOffline.put(worker.getId(), motivo == null ? "sem resposta" : motivo);
            }
            notifyAll();
        }
        if (!mudou) {
            return;
        }
        for (ObservadorDeWorker observador : observadores) {
            if (online) {
                observador.workerFicouOnline(worker);
            } else {
                observador.workerFicouOffline(worker, motivo);
            }
        }
    }

    public synchronized List<Worker> listarWorkers() {
        return List.copyOf(workers);
    }

    public synchronized SituacaoDoLaboratorio obterSituacao(Usuario solicitante) throws AcessoNegadoException {
        Permissoes.exigirPainel(solicitante);
        return new SituacaoDoLaboratorio(workers, motivosOffline, fila.size(), capacidadePorWorker,
                provedor.getModelo(), provedor.getNome(), estrategia.getNome(), provedor.getTotalRespostas(), provedor.getTotalFalhas(),
                provedor.getTempoMedioSegundos());
    }
}
