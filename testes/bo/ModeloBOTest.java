package bo;

import apoio.BancoDeTeste;
import apoio.OuvinteMudo;
import apoio.ProvedorFalso;
import balanceamento.MenosOcupado;
import config.ConexaoBanco;
import dao.PreferenciaDAO;
import exception.AcessoNegadoException;
import exception.DadosInvalidosException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import vo.Administrador;
import vo.Conversa;
import vo.Pedido;
import vo.SituacaoDosComputadores;
import vo.Usuario;
import vo.UsuarioComum;
import vo.Worker;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Timeout(20)
class ModeloBOTest {
    private static final String PADRAO = "modelo-de-teste";

    private ConexaoBanco conexao;
    private ProvedorFalso provedor;
    private Coordenador coordenador;
    private ModeloBO bo;
    private Usuario admin;

    @BeforeEach
    void preparar() throws Exception {
        conexao = BancoDeTeste.criar();
        provedor = new ProvedorFalso();
        provedor.instalarModelos("lab-pc02", PADRAO, "grande");
        coordenador = new Coordenador(provedor, new MenosOcupado());
        coordenador.sincronizar(List.of(criarPc(1L, "PC 01", "lab-pc01"), criarPc(2L, "PC 02", "lab-pc02")));
        bo = new ModeloBO(new PreferenciaDAO(conexao), coordenador);
        admin = Administrador.doPrograma();
        coordenador.iniciarMonitor(1);
        aguardar(situacao -> situacao.workersOnline() == 2);
    }

    @AfterEach
    void encerrar() {
        coordenador.encerrar();
    }

    private static Worker criarPc(Long id, String nome, String host) throws Exception {
        Worker worker = new Worker(nome, host);
        worker.setId(id);
        return worker;
    }

    private void aguardar(Predicate<SituacaoDosComputadores> condicao) throws Exception {
        while (!condicao.test(coordenador.obterSituacao(admin))) {
            Thread.sleep(10);
        }
    }

    @Test
    @DisplayName("conta quantos PCs têm cada modelo")
    void contaPcs() throws Exception {
        assertEquals(Map.of(PADRAO, 2, "grande", 1), coordenador.obterSituacao(admin).pcsPorModelo());
    }

    @Test
    @DisplayName("depois da troca, só responde quem tem o modelo novo")
    void troca() throws Exception {
        bo.escolher(admin, "grande");
        aguardar(situacao -> situacao.workersOnline() == 1);

        Pedido pedido = new Pedido("oi", new Conversa(new UsuarioComum("Ana", "ana", "hash"), "oi"));
        coordenador.atender(pedido, new OuvinteMudo());

        assertEquals("grande", provedor.getModelo());
        assertEquals("PC 02", pedido.getWorker().getNome());
    }

    @Test
    @DisplayName("o modelo escolhido continua depois de reiniciar")
    void continuaDepoisDeReiniciar() throws Exception {
        bo.escolher(admin, "grande");
        bo.escolher(admin, PADRAO);
        bo.escolher(admin, "grande");

        ProvedorFalso novoProvedor = new ProvedorFalso();
        Coordenador novoCoordenador = new Coordenador(novoProvedor, new MenosOcupado());
        new ModeloBO(new PreferenciaDAO(conexao), novoCoordenador).carregarSalvo();

        assertEquals("grande", novoProvedor.getModelo());
    }

    @Test
    @DisplayName("sem escolha salva, usa o modelo da configuração")
    void semEscolha() throws Exception {
        bo.carregarSalvo();

        assertEquals(PADRAO, provedor.getModelo());
    }

    @Test
    @DisplayName("modelo que nenhum PC tem é recusado e nada muda")
    void recusaInexistente() {
        assertThrows(DadosInvalidosException.class, () -> bo.escolher(admin, "nao-existe"));
        assertEquals(PADRAO, provedor.getModelo());
    }

    @Test
    @DisplayName("só o administrador troca o modelo")
    void exigeAdministrador() throws Exception {
        Usuario comum = new UsuarioComum("Ana", "ana", "hash");

        assertThrows(AcessoNegadoException.class, () -> bo.escolher(comum, "grande"));
    }
}
