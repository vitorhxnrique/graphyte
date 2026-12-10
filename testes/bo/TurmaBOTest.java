package bo;

import apoio.BancoDeTeste;
import config.ConexaoBanco;
import dao.TurmaDAO;
import dao.UsuarioDAO;
import exception.AcessoNegadoException;
import exception.DadosInvalidosException;
import exception.RegistroNaoEncontradoException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vo.Administrador;
import vo.Aluno;
import vo.Professor;
import vo.Turma;
import vo.Usuario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TurmaBOTest {
    private TurmaBO bo;
    private UsuarioDAO usuarioDAO;
    private Usuario admin;
    private Usuario professor;

    @BeforeEach
    void preparar() throws Exception {
        ConexaoBanco conexao = BancoDeTeste.criar();
        usuarioDAO = new UsuarioDAO(conexao);
        bo = new TurmaBO(new TurmaDAO(conexao), usuarioDAO);
        admin = new Administrador("Carla", "carla", "hash");
        professor = new Professor("Bruno", "bruno", "hash");
    }

    @Test
    @DisplayName("administrador cadastra, edita e exclui")
    void crud() throws Exception {
        Turma turma = bo.cadastrar(admin, "2º ano A", 2026);
        bo.atualizar(admin, turma.getId(), "2º ano B", 2026);
        assertEquals("2º ano B", bo.listar(admin).get(0).getNome());

        bo.remover(admin, turma.getId());
        assertTrue(bo.listar(admin).isEmpty());
    }

    @Test
    @DisplayName("professor pode ver, mas não alterar")
    void professorSoConsulta() throws Exception {
        assertTrue(bo.listar(professor).isEmpty());
        assertThrows(AcessoNegadoException.class, () -> bo.cadastrar(professor, "2º ano A", 2026));
    }

    @Test
    @DisplayName("turma repetida, sem nome ou sem ano é recusada")
    void recusaInvalida() throws Exception {
        bo.cadastrar(admin, "2º ano A", 2026);

        assertThrows(DadosInvalidosException.class, () -> bo.cadastrar(admin, "2º ano A", 2026));
        assertThrows(DadosInvalidosException.class, () -> bo.cadastrar(admin, " ", 2026));
        assertThrows(DadosInvalidosException.class, () -> bo.cadastrar(admin, "3º ano", null));
    }

    @Test
    @DisplayName("turma com alunos não pode ser excluída")
    void naoExcluiComAlunos() throws Exception {
        Turma turma = bo.cadastrar(admin, "2º ano A", 2026);
        usuarioDAO.inserir(new Aluno("Ana", "ana", "hash", turma));

        assertThrows(DadosInvalidosException.class, () -> bo.remover(admin, turma.getId()));
    }

    @Test
    @DisplayName("turma inexistente gera exceção própria")
    void inexistente() {
        assertThrows(RegistroNaoEncontradoException.class, () -> bo.remover(admin, 999L));
        assertThrows(RegistroNaoEncontradoException.class, () -> bo.atualizar(admin, 999L, "X", 2026));
    }
}
