package bo;

import apoio.BancoDeTeste;
import apoio.OuvinteMudo;
import apoio.ProvedorFalso;
import balanceamento.MenosOcupado;
import config.ConexaoBanco;
import dao.PedidoDAO;
import dao.TurmaDAO;
import dao.UsuarioDAO;
import dao.WorkerDAO;
import exception.AcessoNegadoException;
import exception.DadosInvalidosException;
import exception.LimiteDePerguntasExcedidoException;
import exception.NenhumWorkerDisponivelException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vo.Aluno;
import vo.Pedido;
import vo.Professor;
import vo.StatusPedido;
import vo.Turma;
import vo.Usuario;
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
    private Usuario aluno;

    @BeforeEach
    void preparar() throws Exception {
        ConexaoBanco conexao = BancoDeTeste.criar();
        Turma turma = new TurmaDAO(conexao).inserir(new Turma("2º ano A", 2026));
        aluno = new UsuarioDAO(conexao).inserir(new Aluno("Ana", "ana", "hash", turma));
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
        Pedido pedido = bo.perguntar(aluno, "Quanto é 2+2?", new OuvinteMudo());

        assertEquals("resposta para: Quanto é 2+2?", pedido.getResposta());
        assertEquals(StatusPedido.CONCLUIDO, bo.historico(aluno).get(0).getStatus());
        assertEquals(1, bo.perguntasFeitasHoje(aluno));
    }

    @Test
    @DisplayName("aluno faz exatamente o limite diário e a próxima é recusada")
    void respeitaLimite() throws Exception {
        for (int i = 0; i < Aluno.LIMITE_DIARIO; i++) {
            bo.perguntar(aluno, "pergunta " + i, new OuvinteMudo());
        }

        assertThrows(LimiteDePerguntasExcedidoException.class,
                () -> bo.perguntar(aluno, "mais uma", new OuvinteMudo()));
        assertEquals(Aluno.LIMITE_DIARIO, bo.historico(aluno).size());
    }

    @Test
    @DisplayName("o limite continua valendo depois de reiniciar o sistema")
    void limiteSobreviveAoReinicio() throws Exception {
        bo.perguntar(aluno, "a", new OuvinteMudo());
        bo.perguntar(aluno, "b", new OuvinteMudo());

        PedidoBO depoisDeReiniciar = new PedidoBO(pedidoDAO, coordenador);

        assertEquals(2, depoisDeReiniciar.perguntasFeitasHoje(aluno));
    }

    @Test
    @DisplayName("sem PC disponível, salva o erro e não gasta a pergunta do aluno")
    void semComputador() throws Exception {
        worker.marcarOffline();

        assertThrows(NenhumWorkerDisponivelException.class,
                () -> bo.perguntar(aluno, "alguém aí?", new OuvinteMudo()));
        assertEquals(StatusPedido.ERRO, bo.historico(aluno).get(0).getStatus());
        assertEquals(0, bo.perguntasFeitasHoje(aluno));
    }

    @Test
    @DisplayName("pergunta vazia é recusada antes de chegar ao banco")
    void perguntaVazia() throws Exception {
        assertThrows(DadosInvalidosException.class, () -> bo.perguntar(aluno, "   ", new OuvinteMudo()));
        assertEquals(0, bo.historico(aluno).size());
    }

    @Test
    @DisplayName("só quem acessa o painel vê as perguntas de todos")
    void recentesExigePainel() throws Exception {
        bo.perguntar(aluno, "a", new OuvinteMudo());

        assertThrows(AcessoNegadoException.class, () -> bo.recentes(aluno));
        assertEquals(1, bo.recentes(new Professor("Bruno", "bruno", "hash")).size());
    }
}
