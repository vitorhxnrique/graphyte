package dao;

import apoio.BancoDeTeste;
import exception.PersistenciaException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vo.Preferencia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PreferenciaDAOTest {
    private PreferenciaDAO dao;

    @BeforeEach
    void preparar() throws Exception {
        dao = new PreferenciaDAO(BancoDeTeste.criar());
    }

    @Test
    @DisplayName("INSERT, SELECT, UPDATE e DELETE")
    void crud() throws Exception {
        Preferencia preferencia = dao.inserir(new Preferencia("modelo", "a"));
        preferencia.setValor("b");
        dao.atualizar(preferencia);
        assertEquals("b", dao.buscarPorChave("modelo").orElseThrow().getValor());

        assertTrue(dao.remover(preferencia.getId()));
        assertTrue(dao.buscarPorChave("modelo").isEmpty());
    }

    @Test
    @DisplayName("a mesma preferência não pode ser salva duas vezes")
    void chaveRepetida() throws Exception {
        dao.inserir(new Preferencia("modelo", "a"));

        assertThrows(PersistenciaException.class, () -> dao.inserir(new Preferencia("modelo", "b")));
    }
}
