package dao;

import config.ConexaoBanco;
import exception.DadosInvalidosException;
import exception.PersistenciaException;
import vo.Worker;

import java.sql.ResultSet;
import java.sql.SQLException;

public class WorkerDAO extends DaoJdbc<Worker> {

    public WorkerDAO(ConexaoBanco conexaoBanco) {
        super(conexaoBanco);
    }

    @Override
    protected String getTabela() {
        return "workers";
    }

    @Override
    protected String getConsultaBase() {
        return "SELECT id, nome, host, porta, ativo, capacidade FROM workers";
    }

    @Override
    protected String getOrdenacao() {
        return "ORDER BY nome";
    }

    @Override
    protected Worker mapear(ResultSet linha) throws SQLException, DadosInvalidosException {
        return montar(linha, "");
    }

    static Worker montar(ResultSet linha, String prefixo) throws SQLException, DadosInvalidosException {
        Worker worker = new Worker(linha.getString(prefixo + "nome"), linha.getString(prefixo + "host"),
                linha.getInt(prefixo + "porta"), linha.getInt(prefixo + "capacidade"));
        worker.setId(linha.getLong(prefixo + "id"));
        if (!linha.getBoolean(prefixo + "ativo")) {
            worker.desativar();
        }
        return worker;
    }

    @Override
    public Worker inserir(Worker worker) throws PersistenciaException {
        return inserirComId(worker, "INSERT INTO workers (nome, host, porta, ativo, capacidade) VALUES (?, ?, ?, ?, ?)",
                worker.getNome(), worker.getHost(), worker.getPorta(), worker.isAtivo(),
                worker.getCapacidadeMaxima());
    }

    @Override
    public void atualizar(Worker worker) throws PersistenciaException {
        executar("UPDATE workers SET nome = ?, host = ?, porta = ?, ativo = ?, capacidade = ? WHERE id = ?",
                worker.getNome(), worker.getHost(), worker.getPorta(), worker.isAtivo(),
                worker.getCapacidadeMaxima(), worker.getId());
    }

    public boolean existeEndereco(String host, int porta, Long ignorarId) throws PersistenciaException {
        return contar("SELECT COUNT(*) FROM workers WHERE LOWER(host) = LOWER(?) AND porta = ? AND id <> ?",
                host, porta, ignorarId == null ? 0L : ignorarId) > 0;
    }
}
