package dao;

import apoio.BancoDeTeste;
import config.ConexaoBanco;
import exception.PersistenciaException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vo.Worker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorkerDAOTest {
    private WorkerDAO dao;

    @BeforeEach
    void preparar() throws Exception {
        dao = new WorkerDAO(BancoDeTeste.criar());
    }

    @Test
    @DisplayName("INSERT e SELECT guardam endereço e capacidade, e o PC começa offline")
    void insereEBusca() throws Exception {
        Worker salvo = dao.inserir(new Worker("PC 01", "192.168.0.11", 11434, 3));

        Worker lido = dao.buscarPorId(salvo.getId()).orElseThrow();
        assertEquals("http://192.168.0.11:11434", lido.getUrlBase());
        assertEquals(3, lido.getCapacidadeMaxima());
        assertTrue(lido.isAtivo());
        assertFalse(lido.isOnline());
    }

    @Test
    @DisplayName("UPDATE altera os dados e guarda a desativação")
    void atualiza() throws Exception {
        Worker worker = dao.inserir(new Worker("PC 01", "192.168.0.11"));
        worker.setNome("PC da frente");
        worker.setCapacidadeMaxima(5);
        worker.desativar();

        dao.atualizar(worker);

        Worker lido = dao.buscarPorId(worker.getId()).orElseThrow();
        assertEquals("PC da frente", lido.getNome());
        assertEquals(5, lido.getCapacidadeMaxima());
        assertFalse(lido.isAtivo());
    }

    @Test
    @DisplayName("DELETE remove o PC")
    void remove() throws Exception {
        Worker worker = dao.inserir(new Worker("PC 01", "192.168.0.11"));

        assertTrue(dao.remover(worker.getId()));
        assertTrue(dao.listarTodos().isEmpty());
    }

    @Test
    @DisplayName("reconhece endereço já cadastrado")
    void enderecoRepetido() throws Exception {
        Worker worker = dao.inserir(new Worker("PC 01", "lab-pc01"));

        assertTrue(dao.existeEndereco("LAB-PC01", 11434, null));
        assertFalse(dao.existeEndereco("lab-pc01", 11434, worker.getId()));
        assertFalse(dao.existeEndereco("lab-pc01", 11435, null));
    }

    @Test
    @DisplayName("banco fora do ar vira PersistenciaException")
    void bancoForaDoAr() {
        WorkerDAO semBanco = new WorkerDAO(new ConexaoBanco("jdbc:inexistente:banco", "x", "x"));

        assertThrows(PersistenciaException.class, semBanco::listarTodos);
    }
}
