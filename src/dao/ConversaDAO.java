package dao;

import config.ConexaoBanco;
import exception.DadosInvalidosException;
import exception.PersistenciaException;
import vo.Conversa;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public class ConversaDAO extends DaoJdbc<Conversa> {

    public ConversaDAO(ConexaoBanco conexaoBanco) {
        super(conexaoBanco);
    }

    @Override
    protected String getTabela() {
        return "conversas";
    }

    @Override
    protected String getConsultaBase() {
        return "SELECT c.id, c.titulo, c.atualizada_em, "
                + "d.id AS d_id, d.nome AS d_nome, d.login AS d_login, d.senha_hash AS d_senha_hash, "
                + "d.tipo AS d_tipo "
                + "FROM conversas c "
                + "JOIN usuarios d ON d.id = c.dono_id";
    }

    @Override
    protected String getOrdenacao() {
        return "ORDER BY c.atualizada_em DESC, c.id DESC";
    }

    @Override
    protected String getColunaId() {
        return "c.id";
    }

    @Override
    protected Conversa mapear(ResultSet linha) throws SQLException, DadosInvalidosException {
        return new Conversa(
                linha.getLong("id"),
                UsuarioDAO.montar(linha, "d_"),
                linha.getString("titulo"),
                dataHora(linha, "atualizada_em"));
    }

    @Override
    public Conversa inserir(Conversa conversa) throws PersistenciaException {
        return inserirComId(conversa,
                "INSERT INTO conversas (titulo, dono_id, atualizada_em) VALUES (?, ?, ?)",
                conversa.getTitulo(), conversa.getDono().getId(), conversa.getAtualizadaEm());
    }

    @Override
    public void atualizar(Conversa conversa) throws PersistenciaException {
        executar("UPDATE conversas SET titulo = ?, atualizada_em = ? WHERE id = ?",
                conversa.getTitulo(), conversa.getAtualizadaEm(), conversa.getId());
    }

    public List<Conversa> listarPorDono(Long donoId) throws PersistenciaException {
        return buscarLista(getConsultaBase() + " WHERE c.dono_id = ? " + getOrdenacao(), donoId);
    }
}
