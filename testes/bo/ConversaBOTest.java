package bo;

import apoio.BancoDeTeste;
import apoio.OuvinteMudo;
import apoio.ProvedorFalso;
import balanceamento.MenosOcupado;
import config.ConexaoBanco;
import config.InicializadorBanco;
import dao.ConversaDAO;
import dao.PedidoDAO;
import dao.UsuarioDAO;
import dao.WorkerDAO;
import exception.ConversaNaoEncontradaException;
import exception.NenhumWorkerDisponivelException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vo.Administrador;
import vo.Conversa;
import vo.Mensagem;
import vo.Usuario;
import vo.UsuarioAvancado;
import vo.Worker;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConversaBOTest {
    private ConexaoBanco conexao;
    private ConversaBO bo;
    private PedidoBO pedidoBO;
    private PedidoDAO pedidoDAO;
    private Coordenador coordenador;
    private ProvedorFalso provedor;
    private Worker worker;
    private Usuario ana;
    private Usuario bia;

    @BeforeEach
    void preparar() throws Exception {
        conexao = BancoDeTeste.criar();
        UsuarioDAO usuarioDAO = new UsuarioDAO(conexao);
        ana = usuarioDAO.inserir(new UsuarioAvancado("Ana", "ana", "hash"));
        bia = usuarioDAO.inserir(new UsuarioAvancado("Bia", "bia", "hash"));
        worker = new WorkerDAO(conexao).inserir(new Worker("PC 01", "lab-pc01"));
        worker.marcarOnline();
        provedor = new ProvedorFalso();
        coordenador = new Coordenador(provedor, new MenosOcupado());
        coordenador.sincronizar(List.of(worker));
        pedidoDAO = new PedidoDAO(conexao);
        bo = new ConversaBO(new ConversaDAO(conexao), pedidoDAO);
        pedidoBO = new PedidoBO(pedidoDAO, bo, coordenador);
    }

    private Long perguntar(Usuario quem, Long conversa, String pergunta) throws Exception {
        return pedidoBO.perguntar(quem, conversa, pergunta, false, new OuvinteMudo()).getConversa().getId();
    }

    private static Mensagem pessoa(String texto) {
        return new Mensagem(Mensagem.Autor.PESSOA, texto);
    }

    private static Mensagem ia(String texto) {
        return new Mensagem(Mensagem.Autor.IA, texto);
    }

    @Test
    @DisplayName("a IA recebe o que já foi dito na conversa, na ordem")
    void lembra() throws Exception {
        Long conversa = perguntar(ana, null, "um");
        perguntar(ana, conversa, "dois");
        perguntar(ana, conversa, "três");

        assertEquals(List.of(pessoa("um"), ia("resposta para: um"), pessoa("dois"), ia("resposta para: dois"),
                pessoa("três")), provedor.getUltimasMensagens());
    }

    @Test
    @DisplayName("conversas diferentes não se misturam")
    void naoMistura() throws Exception {
        perguntar(ana, null, "assunto A");
        perguntar(ana, null, "assunto B");

        assertEquals(List.of(pessoa("assunto B")), provedor.getUltimasMensagens());
        assertEquals(List.of("assunto B", "assunto A"),
                bo.listar(ana).stream().map(Conversa::getTitulo).toList());
    }

    @Test
    @DisplayName("a IA lembra só das últimas perguntas")
    void limiteDePerguntas() throws Exception {
        Long conversa = perguntar(ana, null, "pergunta 0");
        for (int i = 1; i <= ConversaBO.PERGUNTAS_LEMBRADAS + 2; i++) {
            perguntar(ana, conversa, "pergunta " + i);
        }

        List<Mensagem> mensagens = provedor.getUltimasMensagens();
        assertEquals(ConversaBO.PERGUNTAS_LEMBRADAS * 2 + 1, mensagens.size());
        assertEquals(pessoa("pergunta 2"), mensagens.get(0));
    }

    @Test
    @DisplayName("mensagens enormes são encurtadas e cabem no limite de letras")
    void limiteDeLetras() throws Exception {
        Long conversa = perguntar(ana, null, "a".repeat(4000));
        perguntar(ana, conversa, "b".repeat(4000));
        perguntar(ana, conversa, "fim");

        List<Mensagem> mensagens = provedor.getUltimasMensagens();
        assertEquals(3, mensagens.size());
        assertTrue(mensagens.get(0).texto().startsWith("bbb"));
        assertEquals(ConversaBO.LETRAS_POR_MENSAGEM, mensagens.get(0).texto().length());
    }

    @Test
    @DisplayName("pergunta que deu erro não entra na memória")
    void erroNaoEntra() throws Exception {
        Long conversa = perguntar(ana, null, "um");
        worker.marcarOffline();
        assertThrows(NenhumWorkerDisponivelException.class, () -> perguntar(ana, conversa, "falhou"));
        worker.marcarOnline();
        perguntar(ana, conversa, "dois");

        assertEquals(List.of(pessoa("um"), ia("resposta para: um"), pessoa("dois")),
                provedor.getUltimasMensagens());
    }

    @Test
    @DisplayName("ninguém lê, continua ou apaga a conversa de outra pessoa")
    void conversaDeOutraPessoa() throws Exception {
        Long daAna = perguntar(ana, null, "segredo");

        assertThrows(ConversaNaoEncontradaException.class, () -> bo.listarPedidos(bia, daAna));
        assertThrows(ConversaNaoEncontradaException.class, () -> perguntar(bia, daAna, "o que falaram?"));
        assertThrows(ConversaNaoEncontradaException.class, () -> bo.apagar(bia, daAna));
        assertTrue(bo.listar(bia).isEmpty());
        assertEquals(1, bo.listarPedidos(ana, daAna).size());
        assertEquals(0, pedidoBO.perguntasFeitasHoje(bia));
    }

    @Test
    @DisplayName("apagar some com a conversa, mas não devolve as perguntas do dia")
    void apaga() throws Exception {
        Long conversa = perguntar(ana, null, "um");
        perguntar(ana, conversa, "dois");

        bo.apagar(ana, conversa);
        new InicializadorBanco(conexao).criarTabelas();

        assertTrue(bo.listar(ana).isEmpty());
        assertTrue(pedidoBO.recentes(Administrador.doPrograma()).isEmpty());
        assertEquals(2, new PedidoBO(pedidoDAO, bo, coordenador).perguntasFeitasHoje(ana));
        assertTrue(pedidoDAO.listarTodos().stream().noneMatch(pedido -> pedido.getResposta() != null));
    }

    @Test
    @DisplayName("o nome da conversa é o começo da primeira pergunta")
    void titulo() throws Exception {
        assertEquals("Oi?", new Conversa(ana, "  Oi?  ").getTitulo());
        assertEquals("Explique com detalhes o que foi a…",
                new Conversa(ana, "Explique com detalhes\no que foi a independência do Brasil").getTitulo());
        assertEquals("x".repeat(40) + "…", new Conversa(ana, "x".repeat(100)).getTitulo());
    }
}
