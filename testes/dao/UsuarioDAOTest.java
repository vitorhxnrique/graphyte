package dao;

import apoio.BancoDeTeste;
import config.ConexaoBanco;
import exception.PersistenciaException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vo.Administrador;
import vo.Aluno;
import vo.Professor;
import vo.Turma;
import vo.Usuario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UsuarioDAOTest {
    private UsuarioDAO dao;
    private TurmaDAO turmaDAO;
    private Turma turma;

    @BeforeEach
    void preparar() throws Exception {
        ConexaoBanco conexao = BancoDeTeste.criar();
        dao = new UsuarioDAO(conexao);
        turmaDAO = new TurmaDAO(conexao);
        turma = turmaDAO.inserir(new Turma("2º ano A", 2026));
    }

    @Test
    @DisplayName("cada tipo salvo volta como a classe certa")
    void devolveASubclasseCerta() throws Exception {
        Usuario aluno = dao.inserir(new Aluno("Ana", "ana", "hash", turma));
        Usuario professor = dao.inserir(new Professor("Bruno", "bruno", "hash"));
        Usuario admin = dao.inserir(new Administrador("Carla", "carla", "hash"));

        Aluno lido = assertInstanceOf(Aluno.class, dao.buscarPorId(aluno.getId()).orElseThrow());
        assertEquals("2º ano A", lido.getTurma().getNome());
        assertInstanceOf(Professor.class, dao.buscarPorId(professor.getId()).orElseThrow());
        assertInstanceOf(Administrador.class, dao.buscarPorId(admin.getId()).orElseThrow());
    }

    @Test
    @DisplayName("UPDATE altera nome, login e turma")
    void atualiza() throws Exception {
        Aluno aluno = new Aluno("Ana", "ana", "hash", turma);
        dao.inserir(aluno);
        Turma outra = turmaDAO.inserir(new Turma("3º ano B", 2026));
        aluno.setNome("Ana Souza");
        aluno.setLogin("ana.souza");
        aluno.setTurma(outra);

        dao.atualizar(aluno);

        Aluno lido = (Aluno) dao.buscarPorId(aluno.getId()).orElseThrow();
        assertEquals("Ana Souza", lido.getNome());
        assertEquals("ana.souza", lido.getLogin());
        assertEquals(outra.getId(), lido.getTurma().getId());
    }

    @Test
    @DisplayName("busca pelo login")
    void buscaPorLogin() throws Exception {
        dao.inserir(new Professor("Bruno", "bruno", "hash"));

        assertEquals("Bruno", dao.buscarPorLogin("bruno").orElseThrow().getNome());
        assertTrue(dao.buscarPorLogin("ninguem").isEmpty());
    }

    @Test
    @DisplayName("DELETE remove o usuário")
    void remove() throws Exception {
        Usuario usuario = dao.inserir(new Professor("Bruno", "bruno", "hash"));

        assertTrue(dao.remover(usuario.getId()));
        assertEquals(0, dao.contarTodos());
    }

    @Test
    @DisplayName("conta só os alunos da turma")
    void contaAlunosDaTurma() throws Exception {
        dao.inserir(new Aluno("Ana", "ana", "hash", turma));
        dao.inserir(new Professor("Bruno", "bruno", "hash"));

        assertEquals(1, dao.contarAlunosDaTurma(turma.getId()));
    }

    @Test
    @DisplayName("login repetido vira PersistenciaException")
    void loginRepetido() throws Exception {
        dao.inserir(new Professor("Bruno", "bruno", "hash"));

        assertThrows(PersistenciaException.class, () -> dao.inserir(new Professor("Outro", "bruno", "hash")));
    }
}
