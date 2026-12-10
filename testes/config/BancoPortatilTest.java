package config;

import dao.UsuarioDAO;
import exception.GraphyteJaAbertoException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import vo.UsuarioComum;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class BancoPortatilTest {
    private static final Path POSTGRES = Path.of(System.getProperty("graphyte.postgres", "/usr"));

    @TempDir
    Path pasta;
    private BancoPortatil banco;

    @BeforeEach
    void preparar() {
        assumeTrue(Files.exists(POSTGRES.resolve("bin/initdb")) || Files.exists(POSTGRES.resolve("bin/initdb.exe")),
                "sem PostgreSQL neste PC");
        banco = novoBanco();
    }

    @AfterEach
    void desligar() {
        if (banco != null) {
            banco.desligar();
        }
    }

    @Test
    void guardaOsDadosEntreUmaAberturaEOutra() throws Exception {
        banco.ligar();
        usuarios(banco).inserir(new UsuarioComum("Zoé Ávila", "zoe", "hash"));
        banco.desligar();

        banco = novoBanco();
        banco.ligar();

        assertEquals("Zoé Ávila", usuarios(banco).buscarPorLogin("zoe").orElseThrow().getNome());
    }

    @Test
    void naoAbreDuasVezesAoMesmoTempo() throws Exception {
        banco.ligar();
        BancoPortatil segundo = novoBanco();

        assertThrows(GraphyteJaAbertoException.class, segundo::ligar);
        segundo.desligar();

        assertTrue(usuarios(banco).listarTodos().isEmpty());
    }

    @Test
    void ordenaNomesComAcentoComoEmPortugues() throws Exception {
        banco.ligar();
        UsuarioDAO usuarios = usuarios(banco);
        usuarios.inserir(new UsuarioComum("Bruno", "bruno", "hash"));
        usuarios.inserir(new UsuarioComum("Ágata", "agata", "hash"));

        assertEquals("Ágata", usuarios.listarTodos().get(0).getNome());
    }

    @Test
    void descartaUmBancoQueFicouPelaMetade() throws Exception {
        Files.createDirectories(pasta.resolve("banco-novo"));
        Files.writeString(pasta.resolve("banco-novo/PG_VERSION"), "18");

        banco.ligar();

        assertTrue(usuarios(banco).listarTodos().isEmpty());
    }

    private BancoPortatil novoBanco() {
        return new BancoPortatil(POSTGRES, pasta, "graphyte", "graphyte");
    }

    private static UsuarioDAO usuarios(BancoPortatil banco) throws Exception {
        ConexaoBanco conexao = new ConexaoBanco(banco.getUrl(), "graphyte", "graphyte");
        new InicializadorBanco(conexao).criarTabelas();
        return new UsuarioDAO(conexao);
    }
}
