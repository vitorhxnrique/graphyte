package bo;

import apoio.BancoDeTeste;
import config.ConexaoBanco;
import dao.TurmaDAO;
import dao.UsuarioDAO;
import exception.AcessoNegadoException;
import exception.CredenciaisInvalidasException;
import exception.DadosInvalidosException;
import exception.RegistroNaoEncontradoException;
import exception.UsuarioNaoEncontradoException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vo.Aluno;
import vo.Turma;
import vo.Usuario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UsuarioBOTest {
    private UsuarioBO bo;
    private Usuario admin;
    private Turma turma;

    @BeforeEach
    void preparar() throws Exception {
        ConexaoBanco conexao = BancoDeTeste.criar();
        TurmaDAO turmaDAO = new TurmaDAO(conexao);
        bo = new UsuarioBO(new UsuarioDAO(conexao), turmaDAO);
        admin = bo.criarAdministradorInicialSeNecessario().orElseThrow();
        turma = turmaDAO.inserir(new Turma("2º ano A", 2026));
    }

    private Usuario cadastrarAna() throws Exception {
        return bo.cadastrar(admin, "ALUNO", "Ana Souza", "ana", "123456", turma.getId());
    }

    @Test
    @DisplayName("login com a senha certa funciona, mesmo com o login em maiúsculas")
    void autentica() throws Exception {
        cadastrarAna();

        assertEquals("Ana Souza", bo.autenticar(" ANA ", "123456").getNome());
    }

    @Test
    @DisplayName("senha errada, login inexistente ou vazio são recusados")
    void recusaCredenciaisErradas() throws Exception {
        cadastrarAna();

        assertThrows(CredenciaisInvalidasException.class, () -> bo.autenticar("ana", "errada"));
        assertThrows(CredenciaisInvalidasException.class, () -> bo.autenticar("ninguem", "123456"));
        assertThrows(CredenciaisInvalidasException.class, () -> bo.autenticar("", ""));
        assertThrows(CredenciaisInvalidasException.class, () -> bo.autenticar(null, null));
    }

    @Test
    @DisplayName("a senha nunca é guardada em texto puro")
    void senhaCriptografada() throws Exception {
        Usuario ana = cadastrarAna();

        assertNotEquals("123456", ana.getSenhaHash());
        assertTrue(ana.getSenhaHash().startsWith("$2"));
    }

    @Test
    @DisplayName("só o administrador cadastra, lista e exclui usuários")
    void exigeAdministrador() throws Exception {
        Usuario ana = cadastrarAna();
        Usuario professor = bo.cadastrar(admin, "PROFESSOR", "Bruno", "bruno", "123456", null);

        assertThrows(AcessoNegadoException.class,
                () -> bo.cadastrar(ana, "ALUNO", "Caio", "caio", "123456", turma.getId()));
        assertThrows(AcessoNegadoException.class, () -> bo.listar(professor));
        assertThrows(AcessoNegadoException.class, () -> bo.remover(professor, ana.getId()));
    }

    @Test
    @DisplayName("cadastro inválido é recusado")
    void recusaCadastroInvalido() throws Exception {
        cadastrarAna();

        assertThrows(DadosInvalidosException.class,
                () -> bo.cadastrar(admin, "PROFESSOR", "Outra", "ana", "123456", null));
        assertThrows(DadosInvalidosException.class,
                () -> bo.cadastrar(admin, "PROFESSOR", "Bruno", "bruno", "123", null));
        assertThrows(DadosInvalidosException.class,
                () -> bo.cadastrar(admin, "DIRETOR", "Bruno", "bruno", "123456", null));
        assertThrows(DadosInvalidosException.class,
                () -> bo.cadastrar(admin, "ALUNO", "Caio", "caio", "123456", null));
        assertThrows(RegistroNaoEncontradoException.class,
                () -> bo.cadastrar(admin, "ALUNO", "Caio", "caio", "123456", 999L));
    }

    @Test
    @DisplayName("editar com a senha em branco mantém a senha antiga")
    void editaSemTrocarSenha() throws Exception {
        Usuario ana = cadastrarAna();

        Usuario editada = bo.atualizar(admin, ana.getId(), "Ana Lima", "ana.lima", "", turma.getId());

        assertInstanceOf(Aluno.class, editada);
        assertEquals("Ana Lima", bo.autenticar("ana.lima", "123456").getNome());
    }

    @Test
    @DisplayName("editar com senha nova troca a senha")
    void editaTrocandoSenha() throws Exception {
        Usuario ana = cadastrarAna();

        bo.atualizar(admin, ana.getId(), "Ana Souza", "ana", "novasenha", turma.getId());

        assertEquals("ana", bo.autenticar("ana", "novasenha").getLogin());
        assertThrows(CredenciaisInvalidasException.class, () -> bo.autenticar("ana", "123456"));
    }

    @Test
    @DisplayName("exclui outro usuário, mas nunca a si mesmo")
    void exclui() throws Exception {
        Usuario ana = cadastrarAna();

        bo.remover(admin, ana.getId());

        assertThrows(UsuarioNaoEncontradoException.class, () -> bo.buscarPorId(ana.getId()));
        assertThrows(DadosInvalidosException.class, () -> bo.remover(admin, admin.getId()));
        assertThrows(UsuarioNaoEncontradoException.class, () -> bo.remover(admin, 999L));
    }

    @Test
    @DisplayName("o administrador inicial só é criado uma vez")
    void administradorInicialUnico() throws Exception {
        assertTrue(bo.criarAdministradorInicialSeNecessario().isEmpty());
        assertEquals(1, bo.listar(admin).size());
    }
}
