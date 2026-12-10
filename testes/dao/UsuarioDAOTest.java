package dao;

import apoio.BancoDeTeste;
import config.ConexaoBanco;
import exception.PersistenciaException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vo.Administrador;
import vo.Usuario;
import vo.UsuarioAvancado;
import vo.UsuarioComum;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UsuarioDAOTest {
    private UsuarioDAO dao;

    @BeforeEach
    void preparar() throws Exception {
        ConexaoBanco conexao = BancoDeTeste.criar();
        dao = new UsuarioDAO(conexao);
    }

    @Test
    @DisplayName("cada tipo salvo volta como a classe certa")
    void devolveASubclasseCerta() throws Exception {
        Usuario comum = dao.inserir(new UsuarioComum("Ana", "ana", "hash"));
        Usuario avancado = dao.inserir(new UsuarioAvancado("Bruno", "bruno", "hash"));
        Usuario admin = dao.inserir(new Administrador("Carla", "carla", "hash"));

        assertInstanceOf(UsuarioComum.class, dao.buscarPorId(comum.getId()).orElseThrow());
        assertInstanceOf(UsuarioAvancado.class, dao.buscarPorId(avancado.getId()).orElseThrow());
        assertInstanceOf(Administrador.class, dao.buscarPorId(admin.getId()).orElseThrow());
    }

    @Test
    @DisplayName("UPDATE altera nome, login e senha")
    void atualiza() throws Exception {
        Usuario usuario = dao.inserir(new UsuarioComum("Ana", "ana", "hash"));
        usuario.setNome("Ana Souza");
        usuario.setLogin("ana.souza");
        usuario.setSenhaHash("outro hash");

        dao.atualizar(usuario);

        Usuario lido = dao.buscarPorId(usuario.getId()).orElseThrow();
        assertEquals("Ana Souza", lido.getNome());
        assertEquals("ana.souza", lido.getLogin());
        assertEquals("outro hash", lido.getSenhaHash());
    }

    @Test
    @DisplayName("busca pelo login")
    void buscaPorLogin() throws Exception {
        dao.inserir(new UsuarioAvancado("Bruno", "bruno", "hash"));

        assertEquals("Bruno", dao.buscarPorLogin("bruno").orElseThrow().getNome());
        assertTrue(dao.buscarPorLogin("ninguem").isEmpty());
    }

    @Test
    @DisplayName("DELETE remove o usuário")
    void remove() throws Exception {
        Usuario usuario = dao.inserir(new UsuarioAvancado("Bruno", "bruno", "hash"));

        assertTrue(dao.remover(usuario.getId()));
        assertEquals(0, dao.contarTodos());
    }

    @Test
    @DisplayName("login repetido vira PersistenciaException")
    void loginRepetido() throws Exception {
        dao.inserir(new UsuarioAvancado("Bruno", "bruno", "hash"));

        assertThrows(PersistenciaException.class, () -> dao.inserir(new UsuarioAvancado("Outro", "bruno", "hash")));
    }
}
