package bo;

import apoio.OuvinteMudo;
import apoio.ProvedorFalso;
import balanceamento.MenosOcupado;
import balanceamento.RoundRobin;
import exception.AcessoNegadoException;
import exception.DadosInvalidosException;
import exception.NenhumWorkerDisponivelException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import vo.Administrador;
import vo.Conversa;
import vo.Pedido;
import vo.StatusPedido;
import vo.Usuario;
import vo.UsuarioAvancado;
import vo.UsuarioComum;
import vo.Worker;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Timeout(20)
class CoordenadorTest {
    private ProvedorFalso provedor;
    private Coordenador coordenador;
    private Worker pc1;
    private Worker pc2;
    private Usuario autor;
    private Usuario admin;
    private long proximoId = 1;

    @BeforeEach
    void preparar() throws Exception {
        provedor = new ProvedorFalso();
        coordenador = new Coordenador(provedor, new MenosOcupado());
        pc1 = criarPc(1L, "PC 01", "lab-pc01");
        pc2 = criarPc(2L, "PC 02", "lab-pc02");
        coordenador.sincronizar(List.of(pc1, pc2));
        autor = new UsuarioAvancado("Bruno", "bruno", "hash");
        admin = Administrador.doPrograma();
    }

    @AfterEach
    void encerrar() {
        provedor.soltarRespostas();
        coordenador.encerrar();
    }

    private static Worker criarPc(Long id, String nome, String host) throws Exception {
        Worker worker = new Worker(nome, host, Worker.PORTA_PADRAO_OLLAMA, 1);
        worker.setId(id);
        worker.marcarOnline();
        return worker;
    }

    private Pedido novoPedido() throws Exception {
        Pedido pedido = new Pedido("pergunta", new Conversa(autor, "pergunta"));
        pedido.setId(proximoId++);
        return pedido;
    }

    private void aguardar(int naFila, int atendendo) throws Exception {
        while (coordenador.obterSituacao(admin).pedidosNaFila() != naFila
                || provedor.getAtendimentos().size() != atendendo) {
            Thread.sleep(10);
        }
    }

    @Test
    @DisplayName("FAILOVER: se um PC falha, o pedido vai para o outro")
    void failover() throws Exception {
        provedor.quebrar("lab-pc01");
        Pedido pedido = novoPedido();

        coordenador.atender(pedido, new OuvinteMudo());

        assertEquals(StatusPedido.CONCLUIDO, pedido.getStatus());
        assertEquals("PC 02", pedido.getWorker().getNome());
        assertEquals(List.of("PC 01", "PC 02"), provedor.getAtendimentos());
        assertFalse(pc1.isOnline());
        assertEquals(0, pc1.getPedidosAtivos());
        assertEquals(0, pc2.getPedidosAtivos());
    }

    @Test
    @DisplayName("se todos os PCs falham, avisa que nenhum está disponível")
    void todosFalham() throws Exception {
        provedor.quebrar("lab-pc01");
        provedor.quebrar("lab-pc02");

        assertThrows(NenhumWorkerDisponivelException.class,
                () -> coordenador.atender(novoPedido(), new OuvinteMudo()));
        assertEquals(0, coordenador.obterSituacao(admin).pedidosNaFila());
    }

    @Test
    @DisplayName("FILA: com os PCs cheios o pedido espera e depois é atendido")
    void fila() throws Exception {
        provedor.segurarRespostas();
        try (ExecutorService pessoas = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Pedido> pedidos = List.of(novoPedido(), novoPedido(), novoPedido());
            List<Future<Object>> envios = new ArrayList<>();
            for (Pedido pedido : pedidos) {
                envios.add(pessoas.submit(() -> {
                    coordenador.atender(pedido, new OuvinteMudo());
                    return null;
                }));
            }

            aguardar(1, 2);
            assertEquals(1, pc1.getPedidosAtivos());
            assertEquals(1, pc2.getPedidosAtivos());

            provedor.soltarRespostas();
            for (Future<Object> envio : envios) {
                envio.get();
            }
            assertTrue(pedidos.stream().allMatch(p -> p.getStatus() == StatusPedido.CONCLUIDO));
            assertEquals(0, coordenador.obterSituacao(admin).pedidosNaFila());
        }
    }

    @Test
    @DisplayName("OBSERVER: avisa quando o PC cai e quando volta, uma vez cada")
    void avisaObservadores() throws Exception {
        List<String> avisos = new CopyOnWriteArrayList<>();
        coordenador.adicionarObservador(new ObservadorDeWorker() {
            @Override
            public void workerFicouOnline(Worker worker) {
                avisos.add(worker.getNome() + " voltou");
            }

            @Override
            public void workerFicouOffline(Worker worker, String motivo) {
                avisos.add(worker.getNome() + " caiu");
            }
        });
        provedor.quebrar("lab-pc01");
        pc2.marcarOffline();

        coordenador.iniciarMonitor(1);
        while (avisos.size() < 2) {
            Thread.sleep(10);
        }

        assertEquals(List.of("PC 01 caiu", "PC 02 voltou"), avisos.stream().sorted().toList());
        assertEquals("sem conexão", coordenador.obterSituacao(admin).motivosOffline().get(1L));
    }

    @Test
    @DisplayName("STRATEGY: menos ocupado escolhe o PC com menor carga")
    void menosOcupado() throws Exception {
        pc1.iniciarAtendimento();
        assertEquals(pc2, new MenosOcupado().escolher(List.of(pc1, pc2)).orElseThrow());
    }

    @Test
    @DisplayName("STRATEGY: round robin reveza e ignora quem está offline")
    void roundRobin() {
        RoundRobin estrategia = new RoundRobin();
        List<Worker> pcs = List.of(pc1, pc2);

        assertEquals(pc1, estrategia.escolher(pcs).orElseThrow());
        assertEquals(pc2, estrategia.escolher(pcs).orElseThrow());
        assertEquals(pc1, estrategia.escolher(pcs).orElseThrow());

        pc1.marcarOffline();
        pc2.marcarOffline();
        assertTrue(estrategia.escolher(pcs).isEmpty());
    }

    @Test
    @DisplayName("só o administrador vê a situação dos computadores")
    void soAdministradorVePainel() throws Exception {
        Usuario comum = new UsuarioComum("Ana", "ana", "hash");

        assertThrows(AcessoNegadoException.class, () -> coordenador.obterSituacao(comum));
        assertThrows(AcessoNegadoException.class, () -> coordenador.obterSituacao(autor));
    }

    @Test
    @DisplayName("não existe coordenador sem provedor ou estratégia")
    void exigeDependencias() {
        assertThrows(DadosInvalidosException.class, () -> new Coordenador(null, new MenosOcupado()));
        assertThrows(DadosInvalidosException.class, () -> new Coordenador(provedor, null));
    }
}
