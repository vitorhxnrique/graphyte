package dao;

import apoio.BancoDeTeste;
import config.ConexaoBanco;
import config.InicializadorBanco;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vo.Conversa;
import vo.Pedido;
import vo.StatusPedido;
import vo.Usuario;
import vo.UsuarioComum;

import java.sql.Connection;
import java.sql.Statement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConversaDAOTest {
    private ConexaoBanco conexao;
    private ConversaDAO dao;
    private PedidoDAO pedidoDAO;
    private UsuarioDAO usuarioDAO;
    private Usuario ana;
    private Usuario bia;

    @BeforeEach
    void preparar() throws Exception {
        conexao = BancoDeTeste.criar();
        dao = new ConversaDAO(conexao);
        pedidoDAO = new PedidoDAO(conexao);
        usuarioDAO = new UsuarioDAO(conexao);
        ana = usuarioDAO.inserir(new UsuarioComum("Ana", "ana", "hash"));
        bia = usuarioDAO.inserir(new UsuarioComum("Bia", "bia", "hash"));
    }

    @Test
    @DisplayName("salva e lê a conversa com o dono")
    void insereELe() throws Exception {
        Conversa salva = dao.inserir(new Conversa(ana, "Quem foi Machado de Assis?"));

        Conversa lida = dao.buscarPorId(salva.getId()).orElseThrow();
        assertEquals("Quem foi Machado de Assis?", lida.getTitulo());
        assertTrue(lida.pertenceA(ana));
        assertFalse(lida.pertenceA(bia));
    }

    @Test
    @DisplayName("lista só as conversas da pessoa, a usada por último primeiro")
    void listaPorDono() throws Exception {
        Conversa primeira = dao.inserir(new Conversa(ana, "primeira"));
        dao.inserir(new Conversa(ana, "segunda"));
        dao.inserir(new Conversa(bia, "da Bia"));
        Thread.sleep(5);
        primeira.registrarUso();
        dao.atualizar(primeira);

        assertEquals(List.of("primeira", "segunda"),
                dao.listarPorDono(ana.getId()).stream().map(Conversa::getTitulo).toList());
    }

    @Test
    @DisplayName("DELETE apaga a conversa")
    void remove() throws Exception {
        Conversa conversa = dao.inserir(new Conversa(ana, "oi"));

        assertTrue(dao.remover(conversa.getId()));
        assertTrue(dao.buscarPorId(conversa.getId()).isEmpty());
    }

    @Test
    @DisplayName("excluir o usuário apaga as conversas dele")
    void excluirDono() throws Exception {
        dao.inserir(new Conversa(ana, "oi"));

        usuarioDAO.remover(ana.getId());

        assertTrue(dao.listarTodos().isEmpty());
    }

    @Test
    @DisplayName("pergunta que ficou no meio quando o sistema desligou vira erro ao ligar de novo")
    void perguntaInterrompida() throws Exception {
        Pedido pedido = pedidoDAO.inserir(new Pedido("oi", dao.inserir(new Conversa(ana, "oi"))));

        new InicializadorBanco(conexao).criarTabelas();

        assertEquals(StatusPedido.ERRO, pedidoDAO.buscarPorId(pedido.getId()).orElseThrow().getStatus());
    }

    @Test
    @DisplayName("perguntas de antes das conversas vão para 'perguntas antigas', uma vez só")
    void migraPerguntasAntigas() throws Exception {
        for (Usuario usuario : List.of(ana, bia)) {
            Conversa conversa = dao.inserir(new Conversa(usuario, "qualquer"));
            pedidoDAO.inserir(new Pedido("de " + usuario.getNome(), conversa));
        }
        try (Connection banco = conexao.abrir(); Statement comando = banco.createStatement()) {
            comando.execute("UPDATE pedidos SET conversa_id = NULL");
            comando.execute("DELETE FROM conversas");
        }

        new InicializadorBanco(conexao).criarTabelas();
        new InicializadorBanco(conexao).criarTabelas();

        assertEquals(2, dao.listarTodos().size());
        Conversa daAna = dao.listarPorDono(ana.getId()).get(0);
        assertEquals("perguntas antigas", daAna.getTitulo());
        assertEquals(List.of("de Ana"),
                pedidoDAO.listarPorConversa(daAna.getId()).stream().map(Pedido::getPergunta).toList());
    }
}
