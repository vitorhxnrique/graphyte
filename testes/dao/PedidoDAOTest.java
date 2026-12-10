package dao;

import apoio.BancoDeTeste;
import config.ConexaoBanco;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vo.Conversa;
import vo.Pedido;
import vo.StatusPedido;
import vo.Usuario;
import vo.UsuarioComum;
import vo.Worker;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PedidoDAOTest {
    private PedidoDAO dao;
    private UsuarioDAO usuarioDAO;
    private WorkerDAO workerDAO;
    private ConversaDAO conversaDAO;
    private Usuario autor;
    private Conversa conversa;
    private Worker worker;

    @BeforeEach
    void preparar() throws Exception {
        ConexaoBanco conexao = BancoDeTeste.criar();
        dao = new PedidoDAO(conexao);
        usuarioDAO = new UsuarioDAO(conexao);
        workerDAO = new WorkerDAO(conexao);
        autor = usuarioDAO.inserir(new UsuarioComum("Bruno", "bruno", "hash"));
        conversaDAO = new ConversaDAO(conexao);
        conversa = conversaDAO.inserir(new Conversa(autor, "conversa"));
        worker = workerDAO.inserir(new Worker("PC 01", "lab-pc01"));
    }

    private Pedido salvarRespondido(String pergunta) throws Exception {
        Pedido pedido = dao.inserir(new Pedido(pergunta, conversa));
        pedido.iniciar(worker);
        pedido.concluir("resposta");
        dao.atualizar(pedido);
        return pedido;
    }

    @Test
    @DisplayName("pedido novo é salvo como AGUARDANDO e sem PC")
    void insere() throws Exception {
        Pedido pedido = dao.inserir(new Pedido("Oi?", conversa));

        Pedido lido = dao.buscarPorId(pedido.getId()).orElseThrow();
        assertEquals(StatusPedido.AGUARDANDO, lido.getStatus());
        assertEquals("bruno", lido.getAutor().getLogin());
        assertNull(lido.getWorker());
    }

    @Test
    @DisplayName("UPDATE guarda resposta, PC e horários")
    void guardaResposta() throws Exception {
        Pedido pedido = salvarRespondido("Oi?");

        Pedido lido = dao.buscarPorId(pedido.getId()).orElseThrow();
        assertEquals(StatusPedido.CONCLUIDO, lido.getStatus());
        assertEquals("resposta", lido.getResposta());
        assertEquals("PC 01", lido.getWorker().getNome());
        assertNotNull(lido.getConcluidoEm());
    }

    @Test
    @DisplayName("cada conversa traz só os pedidos dela, na ordem")
    void pedidosDaConversa() throws Exception {
        Usuario outro = usuarioDAO.inserir(new UsuarioComum("Carla", "carla", "hash"));
        dao.inserir(new Pedido("de outra pessoa", conversaDAO.inserir(new Conversa(outro, "oi"))));
        salvarRespondido("a");
        salvarRespondido("b");
        dao.inserir(new Pedido("sem resposta", conversa));

        assertEquals(List.of("a", "b", "sem resposta"),
                dao.listarPorConversa(conversa.getId()).stream().map(Pedido::getPergunta).toList());
        assertEquals("b", dao.listarUltimosRespondidos(conversa.getId(), 1).get(0).getPergunta());
        assertEquals(4, dao.listarRecentes(10).size());
    }

    @Test
    @DisplayName("conta só os pedidos concluídos hoje")
    void contaConcluidosDeHoje() throws Exception {
        salvarRespondido("respondida");
        dao.inserir(new Pedido("sem resposta", conversa));

        assertEquals(1, dao.contarRespondidosNoDia(autor.getId(), LocalDate.now()));
        assertEquals(0, dao.contarRespondidosNoDia(autor.getId(), LocalDate.now().minusDays(1)));
    }

    @Test
    @DisplayName("excluir o PC mantém o histórico")
    void excluirWorkerMantemPedido() throws Exception {
        Pedido pedido = salvarRespondido("Oi?");

        workerDAO.remover(worker.getId());

        assertNull(dao.buscarPorId(pedido.getId()).orElseThrow().getWorker());
    }

    @Test
    @DisplayName("excluir o usuário apaga os pedidos dele")
    void excluirAutorApagaPedidos() throws Exception {
        salvarRespondido("Oi?");

        usuarioDAO.remover(autor.getId());

        assertTrue(dao.listarTodos().isEmpty());
    }
}
