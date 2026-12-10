package bo;

import apoio.BancoDeTeste;
import apoio.OuvinteMudo;
import apoio.ProvedorFalso;
import balanceamento.MenosOcupado;
import config.ConexaoBanco;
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
        bo = new PedidoBO(pedidoDAO, coordenador);
    }

    @Test
    @DisplayName("pergunta respondida fica salva no histórico")
    void pergunta() throws Exception {
        Pedido pedido = bo.perguntar(usuario, "Quanto é 2+2?", false, new OuvinteMudo());

        assertEquals("resposta para: Quanto é 2+2?", pedido.getResposta());
        assertEquals(StatusPedido.CONCLUIDO, bo.historico(usuario).get(0).getStatus());
        assertEquals(1, bo.perguntasFeitasHoje(usuario));
    }

    @Test
    @DisplayName("o usuário comum faz exatamente o limite diário e a próxima é recusada")
    void respeitaLimite() throws Exception {
        for (int i = 0; i < UsuarioComum.LIMITE_DIARIO; i++) {
            bo.perguntar(usuario, "pergunta " + i, false, new OuvinteMudo());
        }

        assertThrows(LimiteDePerguntasExcedidoException.class,
                () -> bo.perguntar(usuario, "mais uma", false, new OuvinteMudo()));
        assertEquals(UsuarioComum.LIMITE_DIARIO, bo.historico(usuario).size());
    }

    @Test
    @DisplayName("o limite continua valendo depois de reiniciar o sistema")
    void limiteSobreviveAoReinicio() throws Exception {
        bo.perguntar(usuario, "a", false, new OuvinteMudo());
        bo.perguntar(usuario, "b", false, new OuvinteMudo());

        PedidoBO depoisDeReiniciar = new PedidoBO(pedidoDAO, coordenador);

        assertEquals(2, depoisDeReiniciar.perguntasFeitasHoje(usuario));
    }

    @Test
    @DisplayName("sem PC disponível, salva o erro e não gasta a pergunta do usuário")
    void semComputador() throws Exception {
        worker.marcarOffline();

        assertThrows(NenhumWorkerDisponivelException.class,
                () -> bo.perguntar(usuario, "alguém aí?", false, new OuvinteMudo()));
        assertEquals(StatusPedido.ERRO, bo.historico(usuario).get(0).getStatus());
        assertEquals(0, bo.perguntasFeitasHoje(usuario));
    }

    @Test
    @DisplayName("a escolha de pensar antes de responder chega até a IA")
    void escolheSePensa() throws Exception {
        bo.perguntar(usuario, "a", true, new OuvinteMudo());
        bo.perguntar(usuario, "b", false, new OuvinteMudo());

        assertEquals(List.of(true, false), provedor.getPensamentos());
    }

    @Test
    @DisplayName("pergunta vazia é recusada antes de chegar ao banco")
    void perguntaVazia() throws Exception {
        assertThrows(DadosInvalidosException.class, () -> bo.perguntar(usuario, "   ", false, new OuvinteMudo()));
        assertEquals(0, bo.historico(usuario).size());
    }

    @Test
    @DisplayName("só o administrador vê as perguntas de todos")
    void recentesExigePainel() throws Exception {
        bo.perguntar(usuario, "a", false, new OuvinteMudo());

        assertThrows(AcessoNegadoException.class, () -> bo.recentes(usuario));
        assertThrows(AcessoNegadoException.class,
                () -> bo.recentes(new UsuarioAvancado("Bruno", "bruno", "hash")));
        assertEquals(1, bo.recentes(Administrador.doPrograma()).size());
    }
}
