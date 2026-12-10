package bo;

import apoio.BancoDeTeste;
import config.ConexaoBanco;
import dao.UsuarioDAO;
import exception.AcessoNegadoException;
import exception.CredenciaisInvalidasException;
import exception.DadosInvalidosException;
import exception.UsuarioNaoEncontradoException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mindrot.jbcrypt.BCrypt;
import vo.Administrador;
import vo.Usuario;
import vo.UsuarioComum;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UsuarioBOTest {
    private UsuarioBO bo;
    private UsuarioDAO usuarioDAO;
    private Usuario admin;

    @BeforeEach
    void preparar() throws Exception {
        ConexaoBanco conexao = BancoDeTeste.criar();
        usuarioDAO = new UsuarioDAO(conexao);
        bo = new UsuarioBO(usuarioDAO);
        admin = Administrador.doPrograma();
    }

    private Usuario cadastrarAna() throws Exception {
        return bo.cadastrar(admin, "COMUM", "Ana Souza", "ana", "123456");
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
        Usuario avancado = bo.cadastrar(admin, "AVANCADO", "Bruno", "bruno", "123456");

        assertThrows(AcessoNegadoException.class,
                () -> bo.cadastrar(ana, "COMUM", "Caio", "caio", "123456"));
        assertThrows(AcessoNegadoException.class, () -> bo.listar(avancado));
        assertThrows(AcessoNegadoException.class, () -> bo.remover(avancado, ana.getId()));
    }

    @Test
    @DisplayName("cadastro inválido é recusado")
    void recusaCadastroInvalido() throws Exception {
        cadastrarAna();

        assertThrows(DadosInvalidosException.class,
                () -> bo.cadastrar(admin, "AVANCADO", "Outra", "ana", "123456"));
        assertThrows(DadosInvalidosException.class,
                () -> bo.cadastrar(admin, "AVANCADO", "Bruno", "bruno", "123"));
        assertThrows(DadosInvalidosException.class,
                () -> bo.cadastrar(admin, "DIRETOR", "Bruno", "bruno", "123456"));
        assertThrows(DadosInvalidosException.class,
                () -> bo.cadastrar(admin, null, "Caio", "caio", "123456"));
        assertThrows(DadosInvalidosException.class,
                () -> bo.cadastrar(admin, "COMUM", " ", "caio", "123456"));
    }

    @Test
    @DisplayName("editar com a senha em branco mantém a senha antiga")
    void editaSemTrocarSenha() throws Exception {
        Usuario ana = cadastrarAna();

        Usuario editada = bo.atualizar(admin, ana.getId(), "Ana Lima", "ana.lima", "");

        assertInstanceOf(UsuarioComum.class, editada);
        assertEquals("Ana Lima", bo.autenticar("ana.lima", "123456").getNome());
    }

    @Test
    @DisplayName("editar com senha nova troca a senha")
    void editaTrocandoSenha() throws Exception {
        Usuario ana = cadastrarAna();

        bo.atualizar(admin, ana.getId(), "Ana Souza", "ana", "novasenha");

        assertEquals("ana", bo.autenticar("ana", "novasenha").getLogin());
        assertThrows(CredenciaisInvalidasException.class, () -> bo.autenticar("ana", "123456"));
    }

    @Test
    @DisplayName("excluir apaga o usuário")
    void exclui() throws Exception {
        Usuario ana = cadastrarAna();

        bo.remover(admin, ana.getId());

        assertThrows(UsuarioNaoEncontradoException.class, () -> bo.buscarPorId(ana.getId()));
        assertThrows(UsuarioNaoEncontradoException.class, () -> bo.remover(admin, 999L));
    }

    @Test
    @DisplayName("administrador não entra pelo site, nem com a senha certa")
    void administradorNaoEntraNoSite() throws Exception {
        usuarioDAO.inserir(new Administrador("Carla", "carla", BCrypt.hashpw("123456", BCrypt.gensalt())));

        assertThrows(AcessoNegadoException.class, () -> bo.autenticar("carla", "123456"));
        assertThrows(CredenciaisInvalidasException.class, () -> bo.autenticar("carla", "errada"));
    }

    @Test
    @DisplayName("não dá para criar conta de administrador")
    void naoCriaAdministrador() throws Exception {
        assertThrows(DadosInvalidosException.class,
                () -> bo.cadastrar(admin, "ADMINISTRADOR", "Carla", "carla", "123456"));
        assertTrue(bo.listar(admin).isEmpty());
    }
}
