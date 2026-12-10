package bo;

import apoio.BancoDeTeste;
import apoio.ProvedorFalso;
import balanceamento.MenosOcupado;
import dao.WorkerDAO;
import exception.AcessoNegadoException;
import exception.DadosInvalidosException;
import exception.RegistroNaoEncontradoException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vo.Administrador;
import vo.Professor;
import vo.Usuario;
import vo.Worker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorkerBOTest {
    private static final int CAPACIDADE_PADRAO = 4;

    private WorkerBO bo;
    private Usuario admin;

    @BeforeEach
    void preparar() throws Exception {
        Coordenador coordenador = new Coordenador(new ProvedorFalso(), new MenosOcupado());
        bo = new WorkerBO(new WorkerDAO(BancoDeTeste.criar()), coordenador, CAPACIDADE_PADRAO);
        admin = new Administrador("Carla", "carla", "hash");
    }

    @Test
    @DisplayName("sem porta e capacidade, usa os valores padrão e avisa o coordenador")
    void cadastraComPadroes() throws Exception {
        bo.cadastrar(admin, "PC 01", "lab-pc01", null, null);

        Worker noCoordenador = bo.listar(admin).get(0);
        assertEquals(Worker.PORTA_PADRAO_OLLAMA, noCoordenador.getPorta());
        assertEquals(CAPACIDADE_PADRAO, noCoordenador.getCapacidadeMaxima());
    }

    @Test
    @DisplayName("editar e excluir chegam ao coordenador")
    void editaEExclui() throws Exception {
        Worker worker = bo.cadastrar(admin, "PC 01", "lab-pc01", null, null);

        bo.atualizar(admin, worker.getId(), "PC 01", "lab-pc99", 11500, 1, false);
        Worker editado = bo.listar(admin).get(0);
        assertEquals("http://lab-pc99:11500", editado.getUrlBase());
        assertFalse(editado.isAtivo());

        bo.remover(admin, worker.getId());
        assertTrue(bo.listar(admin).isEmpty());
    }

    @Test
    @DisplayName("endereço repetido ou inválido é recusado")
    void recusaInvalido() throws Exception {
        bo.cadastrar(admin, "PC 01", "lab-pc01", null, null);

        assertThrows(DadosInvalidosException.class, () -> bo.cadastrar(admin, "PC 02", "lab-pc01", null, null));
        assertThrows(DadosInvalidosException.class, () -> bo.cadastrar(admin, "PC 02", "a b", null, null));
        assertThrows(DadosInvalidosException.class, () -> bo.cadastrar(admin, "PC 02", "lab-pc02", 70000, null));
        assertThrows(DadosInvalidosException.class, () -> bo.cadastrar(admin, "PC 02", "lab-pc02", null, 0));
    }

    @Test
    @DisplayName("só o administrador cadastra computadores")
    void exigeAdministrador() throws Exception {
        Usuario professor = new Professor("Bruno", "bruno", "hash");

        assertThrows(AcessoNegadoException.class, () -> bo.cadastrar(professor, "PC 01", "lab-pc01", null, null));
        assertThrows(RegistroNaoEncontradoException.class, () -> bo.remover(admin, 999L));
    }
}
