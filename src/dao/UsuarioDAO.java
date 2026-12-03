package dao;

import config.ConexaoBanco;
import exception.DadosInvalidosException;
import exception.PersistenciaException;
import vo.Administrador;
import vo.Aluno;
import vo.Professor;
import vo.TipoUsuario;
import vo.Turma;
import vo.Usuario;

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
        return "SELECT u.id, u.nome, u.login, u.senha_hash, u.tipo, u.turma_id, "
                + "t.nome AS turma_nome, t.ano_letivo AS turma_ano "
                + "FROM usuarios u LEFT JOIN turmas t ON t.id = u.turma_id";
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
            case ALUNO -> new Aluno(nome, login, senhaHash, montarTurma(linha, prefixo));
            case PROFESSOR -> new Professor(nome, login, senhaHash);
            case ADMINISTRADOR -> new Administrador(nome, login, senhaHash);
        };
        usuario.setId(linha.getLong(prefixo + "id"));
        return usuario;
    }

    private static Turma montarTurma(ResultSet linha, String prefixo) throws SQLException, DadosInvalidosException {
        Long turmaId = linha.getObject(prefixo + "turma_id", Long.class);
        if (turmaId == null) {
            throw new DadosInvalidosException("Aluno sem turma no banco.");
        }
        Turma turma = new Turma(linha.getString(prefixo + "turma_nome"), linha.getInt(prefixo + "turma_ano"));
        turma.setId(turmaId);
        return turma;
    }

    @Override
    public Usuario inserir(Usuario usuario) throws PersistenciaException {
        return inserirComId(usuario,
                "INSERT INTO usuarios (nome, login, senha_hash, tipo, turma_id) VALUES (?, ?, ?, ?, ?)",
                usuario.getNome(), usuario.getLogin(), usuario.getSenhaHash(), usuario.getTipo().name(),
                turmaId(usuario));
    }

    @Override
    public void atualizar(Usuario usuario) throws PersistenciaException {
        executar("UPDATE usuarios SET nome = ?, login = ?, senha_hash = ?, turma_id = ? WHERE id = ?",
                usuario.getNome(), usuario.getLogin(), usuario.getSenhaHash(), turmaId(usuario), usuario.getId());
    }

    public Optional<Usuario> buscarPorLogin(String login) throws PersistenciaException {
        return buscarUm(getConsultaBase() + " WHERE u.login = ?", login);
    }

    public long contarTodos() throws PersistenciaException {
        return contar("SELECT COUNT(*) FROM usuarios");
    }

    public long contarAlunosDaTurma(Long turmaId) throws PersistenciaException {
        return contar("SELECT COUNT(*) FROM usuarios WHERE turma_id = ?", turmaId);
    }

    private static Long turmaId(Usuario usuario) {
        return usuario instanceof Aluno aluno ? aluno.getTurma().getId() : null;
    }
}
