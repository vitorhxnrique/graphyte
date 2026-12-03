package dao;

import config.ConexaoBanco;
import exception.DadosInvalidosException;
import exception.PersistenciaException;
import vo.Turma;

import java.sql.ResultSet;
import java.sql.SQLException;

public class TurmaDAO extends DaoJdbc<Turma> {

    public TurmaDAO(ConexaoBanco conexaoBanco) {
        super(conexaoBanco);
    }

    @Override
    protected String getTabela() {
        return "turmas";
    }

    @Override
    protected String getConsultaBase() {
        return "SELECT id, nome, ano_letivo FROM turmas";
    }

    @Override
    protected String getOrdenacao() {
        return "ORDER BY ano_letivo DESC, nome";
    }

    @Override
    protected Turma mapear(ResultSet linha) throws SQLException, DadosInvalidosException {
        Turma turma = new Turma(linha.getString("nome"), linha.getInt("ano_letivo"));
        turma.setId(linha.getLong("id"));
        return turma;
    }

    @Override
    public Turma inserir(Turma turma) throws PersistenciaException {
        return inserirComId(turma, "INSERT INTO turmas (nome, ano_letivo) VALUES (?, ?)",
                turma.getNome(), turma.getAnoLetivo());
    }

    @Override
    public void atualizar(Turma turma) throws PersistenciaException {
        executar("UPDATE turmas SET nome = ?, ano_letivo = ? WHERE id = ?",
                turma.getNome(), turma.getAnoLetivo(), turma.getId());
    }

    public boolean existe(String nome, int anoLetivo, Long ignorarId) throws PersistenciaException {
        return contar("SELECT COUNT(*) FROM turmas WHERE LOWER(nome) = LOWER(?) AND ano_letivo = ? AND id <> ?",
                nome, anoLetivo, ignorarId == null ? 0L : ignorarId) > 0;
    }
}
