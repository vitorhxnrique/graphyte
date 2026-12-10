package bo;

import apoio.BancoDeTeste;
import apoio.OuvinteMudo;
import apoio.ProvedorFalso;
import balanceamento.MenosOcupado;
import config.ConexaoBanco;
import dao.ConversaDAO;
import dao.PedidoDAO;
import dao.UsuarioDAO;
import dao.WorkerDAO;
import exception.AcessoNegadoException;
import exception.DadosInvalidosException;
import exception.LimiteDePerguntasExcedidoException;
import exception.NenhumWorkerDisponivelException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vo.Administrador;
import vo.Pedido;
import vo.StatusPedido;
import vo.Usuario;
import vo.UsuarioAvancado;
import vo.UsuarioComum;
import vo.Worker;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PedidoBOTest {
    private PedidoBO bo;
    private PedidoDAO pedidoDAO;
    private ConversaBO conversaBO;
    private Coordenador coordenador;
    private ProvedorFalso provedor;
    private Worker worker;
    private Usuario usuario;

    @BeforeEach
    void preparar() throws Exception {
        ConexaoBanco conexao = BancoDeTeste.criar();
        usuario = new UsuarioDAO(conexao).inserir(new UsuarioComum("Ana", "ana", "hash"));
        worker = new WorkerDAO(conexao).inserir(new Worker("PC 01", "lab-pc01"));
        worker.marcarOnline();
        provedor = new ProvedorFalso();
        coordenador = new Coordenador(provedor, new MenosOcupado());
        coordenador.sincronizar(List.of(worker));
        pedidoDAO = new PedidoDAO(conexao);
        conversaBO = new ConversaBO(new ConversaDAO(conexao), pedidoDAO);
        bo = new PedidoBO(pedidoDAO, conversaBO, coordenador);
    }

    @Test
    @DisplayName("pergunta respondida fica salva")
    void pergunta() throws Exception {
        Pedido pedido = bo.perguntar(usuario, null, "Quanto é 2+2?", false, new OuvinteMudo());

        assertEquals("resposta para: Quanto é 2+2?", pedido.getResposta());
        assertEquals(StatusPedido.CONCLUIDO, pedidoDAO.listarTodos().get(0).getStatus());
        assertEquals(1, bo.perguntasFeitasHoje(usuario));
    }

    @Test
    @DisplayName("o usuário comum faz exatamente o limite diário e a próxima é recusada")
    void respeitaLimite() throws Exception {
        for (int i = 0; i < UsuarioComum.LIMITE_DIARIO; i++) {
            bo.perguntar(usuario, null, "pergunta " + i, false, new OuvinteMudo());
        }

        assertThrows(LimiteDePerguntasExcedidoException.class,
                () -> bo.perguntar(usuario, null, "mais uma", false, new OuvinteMudo()));
        assertEquals(UsuarioComum.LIMITE_DIARIO, pedidoDAO.listarTodos().size());
    }

    @Test
    @DisplayName("o limite continua valendo depois de reiniciar o sistema")
    void limiteSobreviveAoReinicio() throws Exception {
        bo.perguntar(usuario, null, "a", false, new OuvinteMudo());
        bo.perguntar(usuario, null, "b", false, new OuvinteMudo());

        PedidoBO depoisDeReiniciar = new PedidoBO(pedidoDAO, conversaBO, coordenador);

        assertEquals(2, depoisDeReiniciar.perguntasFeitasHoje(usuario));
    }

    @Test
    @DisplayName("sem PC disponível, salva o erro e não gasta a pergunta do usuário")
    void semComputador() throws Exception {
        worker.marcarOffline();

        assertThrows(NenhumWorkerDisponivelException.class,
                () -> bo.perguntar(usuario, null, "alguém aí?", false, new OuvinteMudo()));
        assertEquals(StatusPedido.ERRO, pedidoDAO.listarTodos().get(0).getStatus());
        assertEquals(0, bo.perguntasFeitasHoje(usuario));
    }

    @Test
    @DisplayName("a escolha de pensar antes de responder chega até a IA")
    void escolheSePensa() throws Exception {
        bo.perguntar(usuario, null, "a", true, new OuvinteMudo());
        bo.perguntar(usuario, null, "b", false, new OuvinteMudo());

        assertEquals(List.of(true, false), provedor.getPensamentos());
    }

    @Test
    @DisplayName("pergunta vazia é recusada antes de chegar ao banco")
    void perguntaVazia() throws Exception {
        assertThrows(DadosInvalidosException.class, () -> bo.perguntar(usuario, null, "   ", false, new OuvinteMudo()));
        assertEquals(0, pedidoDAO.listarTodos().size());
    }

    @Test
    @DisplayName("só o administrador vê as perguntas de todos")
    void recentesExigePainel() throws Exception {
        bo.perguntar(usuario, null, "a", false, new OuvinteMudo());

        assertThrows(AcessoNegadoException.class, () -> bo.recentes(usuario));
        assertThrows(AcessoNegadoException.class,
                () -> bo.recentes(new UsuarioAvancado("Bruno", "bruno", "hash")));
        assertEquals(1, bo.recentes(Administrador.doPrograma()).size());
    }
}
