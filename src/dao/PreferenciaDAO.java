package dao;

import config.ConexaoBanco;
import exception.DadosInvalidosException;
import exception.PersistenciaException;
import vo.Preferencia;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class PreferenciaDAO extends DaoJdbc<Preferencia> {

    public PreferenciaDAO(ConexaoBanco conexaoBanco) {
        super(conexaoBanco);
    }

    @Override
    protected String getTabela() {
        return "preferencias";
    }

    @Override
    protected String getConsultaBase() {
        return "SELECT id, chave, valor FROM preferencias";
    }

    @Override
    protected String getOrdenacao() {
        return "ORDER BY chave";
    }

    @Override
    protected Preferencia mapear(ResultSet linha) throws SQLException, DadosInvalidosException {
        Preferencia preferencia = new Preferencia(linha.getString("chave"), linha.getString("valor"));
        preferencia.setId(linha.getLong("id"));
        return preferencia;
    }

    @Override
    public Preferencia inserir(Preferencia preferencia) throws PersistenciaException {
        return inserirComId(preferencia, "INSERT INTO preferencias (chave, valor) VALUES (?, ?)",
                preferencia.getChave(), preferencia.getValor());
    }

    @Override
    public void atualizar(Preferencia preferencia) throws PersistenciaException {
        executar("UPDATE preferencias SET valor = ? WHERE id = ?", preferencia.getValor(), preferencia.getId());
    }

    public Optional<Preferencia> buscarPorChave(String chave) throws PersistenciaException {
        return buscarUm(getConsultaBase() + " WHERE chave = ?", chave);
    }
}
