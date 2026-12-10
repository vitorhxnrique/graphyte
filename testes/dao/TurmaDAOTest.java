package dao;

import apoio.BancoDeTeste;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vo.Turma;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TurmaDAOTest {
    private TurmaDAO dao;

    @BeforeEach
    void preparar() throws Exception {
        dao = new TurmaDAO(BancoDeTeste.criar());
    }

    @Test
    @DisplayName("INSERT gera o id e SELECT devolve os mesmos dados")
    void insereEBusca() throws Exception {
        Turma salva = dao.inserir(new Turma("2º ano A", 2026));

        assertNotNull(salva.getId());
        Turma lida = dao.buscarPorId(salva.getId()).orElseThrow();
        assertEquals("2º ano A", lida.getNome());
        assertEquals(2026, lida.getAnoLetivo());
    }

    @Test
    @DisplayName("UPDATE altera nome e ano")
    void atualiza() throws Exception {
        Turma turma = dao.inserir(new Turma("2º ano A", 2026));
        turma.setNome("3º ano A");
        turma.setAnoLetivo(2027);

        dao.atualizar(turma);

        Turma lida = dao.buscarPorId(turma.getId()).orElseThrow();
        assertEquals("3º ano A", lida.getNome());
        assertEquals(2027, lida.getAnoLetivo());
    }

    @Test
    @DisplayName("DELETE remove e avisa quando o id não existe")
    void remove() throws Exception {
        Turma turma = dao.inserir(new Turma("2º ano A", 2026));

        assertTrue(dao.remover(turma.getId()));
        assertTrue(dao.buscarPorId(turma.getId()).isEmpty());
        assertFalse(dao.remover(turma.getId()));
    }

    @Test
    @DisplayName("lista do ano mais novo para o mais antigo")
    void listaOrdenado() throws Exception {
        dao.inserir(new Turma("B", 2025));
        dao.inserir(new Turma("A", 2026));

        List<String> nomes = dao.listarTodos().stream().map(Turma::getNome).toList();

        assertEquals(List.of("A", "B"), nomes);
    }

    @Test
    @DisplayName("reconhece turma repetida sem confundir com ela mesma")
    void verificaRepetida() throws Exception {
        Turma turma = dao.inserir(new Turma("2º ano A", 2026));

        assertTrue(dao.existe("2º ANO A", 2026, null));
        assertFalse(dao.existe("2º ano A", 2026, turma.getId()));
        assertFalse(dao.existe("2º ano A", 2027, null));
    }
}
