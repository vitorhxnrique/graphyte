package dao;

import config.ConexaoBanco;
import exception.DadosInvalidosException;
import exception.PersistenciaException;
import vo.Administrador;
import vo.TipoUsuario;
import vo.Usuario;
import vo.UsuarioAvancado;
import vo.UsuarioComum;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class UsuarioDAO extends DaoJdbc<Usuario> {

    public UsuarioDAO(ConexaoBanco conexaoBanco) {
        super(conexaoBanco);
    }

    @Override
    protected String getTabela() {
        return "usuarios";
    }

    @Override
    protected String getConsultaBase() {
        return "SELECT u.id, u.nome, u.login, u.senha_hash, u.tipo FROM usuarios u";
    }

    @Override
    protected String getOrdenacao() {
        return "ORDER BY u.tipo, u.nome";
    }

    @Override
    protected String getColunaId() {
        return "u.id";
    }

    @Override
    protected Usuario mapear(ResultSet linha) throws SQLException, DadosInvalidosException {
        return montar(linha, "");
    }

    static Usuario montar(ResultSet linha, String prefixo) throws SQLException, DadosInvalidosException {
        String nome = linha.getString(prefixo + "nome");
        String login = linha.getString(prefixo + "login");
        String senhaHash = linha.getString(prefixo + "senha_hash");
        Usuario usuario = switch (TipoUsuario.valueOf(linha.getString(prefixo + "tipo"))) {
            case COMUM -> new UsuarioComum(nome, login, senhaHash);
            case AVANCADO -> new UsuarioAvancado(nome, login, senhaHash);
            case ADMINISTRADOR -> new Administrador(nome, login, senhaHash);
        };
        usuario.setId(linha.getLong(prefixo + "id"));
        return usuario;
    }

    @Override
    public Usuario inserir(Usuario usuario) throws PersistenciaException {
        return inserirComId(usuario,
                "INSERT INTO usuarios (nome, login, senha_hash, tipo) VALUES (?, ?, ?, ?)",
                usuario.getNome(), usuario.getLogin(), usuario.getSenhaHash(), usuario.getTipo().name());
    }

    @Override
    public void atualizar(Usuario usuario) throws PersistenciaException {
        executar("UPDATE usuarios SET nome = ?, login = ?, senha_hash = ? WHERE id = ?",
                usuario.getNome(), usuario.getLogin(), usuario.getSenhaHash(), usuario.getId());
    }

    public Optional<Usuario> buscarPorLogin(String login) throws PersistenciaException {
        return buscarUm(getConsultaBase() + " WHERE u.login = ?", login);
    }

    public long contarTodos() throws PersistenciaException {
        return contar("SELECT COUNT(*) FROM usuarios");
    }
}
