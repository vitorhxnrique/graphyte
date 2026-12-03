package dao;

import config.ConexaoBanco;
import exception.DadosInvalidosException;
import exception.PersistenciaException;
import vo.Entidade;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public abstract class DaoJdbc<T extends Entidade> implements Dao<T, Long> {
    private final ConexaoBanco conexaoBanco;

    protected DaoJdbc(ConexaoBanco conexaoBanco) {
        this.conexaoBanco = conexaoBanco;
    }

    protected abstract String getTabela();

    protected abstract String getConsultaBase();

    protected abstract String getOrdenacao();

    protected abstract T mapear(ResultSet linha) throws SQLException, DadosInvalidosException;

    protected String getColunaId() {
        return "id";
    }

    @Override
    public Optional<T> buscarPorId(Long id) throws PersistenciaException {
        return buscarUm(getConsultaBase() + " WHERE " + getColunaId() + " = ?", id);
    }

    @Override
    public List<T> listarTodos() throws PersistenciaException {
        return buscarLista(getConsultaBase() + " " + getOrdenacao());
    }

    @Override
    public boolean remover(Long id) throws PersistenciaException {
        return executar("DELETE FROM " + getTabela() + " WHERE id = ?", id) > 0;
    }

    protected List<T> buscarLista(String sql, Object... parametros) throws PersistenciaException {
        try (Connection conexao = conexaoBanco.abrir();
             PreparedStatement comando = conexao.prepareStatement(sql)) {
            preencher(comando, parametros);
            try (ResultSet linhas = comando.executeQuery()) {
                List<T> resultado = new ArrayList<>();
                while (linhas.next()) {
                    resultado.add(mapear(linhas));
                }
                return resultado;
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao consultar " + getTabela() + ": " + e.getMessage(), e);
        } catch (DadosInvalidosException e) {
            throw new PersistenciaException("Dado inválido salvo em " + getTabela() + ": " + e.getMessage(), e);
        }
    }

    protected Optional<T> buscarUm(String sql, Object... parametros) throws PersistenciaException {
        return buscarLista(sql, parametros).stream().findFirst();
    }

    protected long contar(String sql, Object... parametros) throws PersistenciaException {
        try (Connection conexao = conexaoBanco.abrir();
             PreparedStatement comando = conexao.prepareStatement(sql)) {
            preencher(comando, parametros);
            try (ResultSet linha = comando.executeQuery()) {
                return linha.next() ? linha.getLong(1) : 0;
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao contar registros de " + getTabela() + ": " + e.getMessage(), e);
        }
    }

    protected int executar(String sql, Object... parametros) throws PersistenciaException {
        try (Connection conexao = conexaoBanco.abrir();
             PreparedStatement comando = conexao.prepareStatement(sql)) {
            preencher(comando, parametros);
            return comando.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao gravar em " + getTabela() + ": " + e.getMessage(), e);
        }
    }

    protected T inserirComId(T entidade, String sql, Object... parametros) throws PersistenciaException {
        try (Connection conexao = conexaoBanco.abrir();
             PreparedStatement comando = conexao.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            preencher(comando, parametros);
            comando.executeUpdate();
            try (ResultSet chaves = comando.getGeneratedKeys()) {
                if (!chaves.next()) {
                    throw new PersistenciaException("O banco não devolveu o id gerado em " + getTabela() + ".", null);
                }
                entidade.setId(chaves.getLong("id"));
                return entidade;
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao inserir em " + getTabela() + ": " + e.getMessage(), e);
        } catch (DadosInvalidosException e) {
            throw new PersistenciaException("Id inválido gerado em " + getTabela() + ".", e);
        }
    }

    protected static LocalDateTime dataHora(ResultSet linha, String coluna) throws SQLException {
        Timestamp valor = linha.getTimestamp(coluna);
        return valor == null ? null : valor.toLocalDateTime();
    }

    private static void preencher(PreparedStatement comando, Object[] parametros) throws SQLException {
        for (int i = 0; i < parametros.length; i++) {
            Object valor = parametros[i];
            if (valor == null) {
                comando.setNull(i + 1, Types.NULL);
            } else if (valor instanceof LocalDateTime data) {
                comando.setTimestamp(i + 1, Timestamp.valueOf(data));
            } else {
                comando.setObject(i + 1, valor);
            }
        }
    }
}
