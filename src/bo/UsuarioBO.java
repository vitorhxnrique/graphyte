package bo;

import dao.TurmaDAO;
import dao.UsuarioDAO;
import exception.AcessoNegadoException;
import exception.CredenciaisInvalidasException;
import exception.DadosInvalidosException;
import exception.PersistenciaException;
import exception.RegistroNaoEncontradoException;
import exception.UsuarioNaoEncontradoException;
import org.mindrot.jbcrypt.BCrypt;
import vo.Administrador;
import vo.Aluno;
import vo.Professor;
import vo.TipoUsuario;
import vo.Turma;
import vo.Usuario;

import java.util.List;
import java.util.Optional;

public class UsuarioBO {
    public static final int TAMANHO_MINIMO_SENHA = 6;
    public static final String LOGIN_ADMIN_INICIAL = "admin";
    public static final String SENHA_ADMIN_INICIAL = "admin123";

    private final UsuarioDAO usuarioDAO;
    private final TurmaDAO turmaDAO;

    public UsuarioBO(UsuarioDAO usuarioDAO, TurmaDAO turmaDAO) {
        this.usuarioDAO = usuarioDAO;
        this.turmaDAO = turmaDAO;
    }

    public Usuario autenticar(String login, String senha) throws CredenciaisInvalidasException, PersistenciaException {
        if (login == null || login.isBlank() || senha == null || senha.isEmpty()) {
            throw new CredenciaisInvalidasException();
        }
        Optional<Usuario> usuario = usuarioDAO.buscarPorLogin(login.strip().toLowerCase());
        if (usuario.isEmpty() || !BCrypt.checkpw(senha, usuario.get().getSenhaHash())) {
            throw new CredenciaisInvalidasException();
        }
        return usuario.get();
    }

    public Usuario buscarPorId(Long id) throws UsuarioNaoEncontradoException, PersistenciaException {
        return usuarioDAO.buscarPorId(id).orElseThrow(() -> new UsuarioNaoEncontradoException(id));
    }

    public List<Usuario> listar(Usuario solicitante) throws AcessoNegadoException, PersistenciaException {
        Permissoes.exigirGerenciamento(solicitante);
        return usuarioDAO.listarTodos();
    }

    public Usuario cadastrar(Usuario solicitante, String tipo, String nome, String login, String senha, Long turmaId)
            throws AcessoNegadoException, DadosInvalidosException, RegistroNaoEncontradoException,
            PersistenciaException {
        Permissoes.exigirGerenciamento(solicitante);
        validarSenha(senha);
        Usuario usuario = criar(converterTipo(tipo), nome, login, BCrypt.hashpw(senha, BCrypt.gensalt()), turmaId);
        exigirLoginLivre(usuario.getLogin(), null);
        return usuarioDAO.inserir(usuario);
    }

    public Usuario atualizar(Usuario solicitante, Long id, String nome, String login, String senhaNova, Long turmaId)
            throws AcessoNegadoException, DadosInvalidosException, RegistroNaoEncontradoException,
            PersistenciaException {
        Permissoes.exigirGerenciamento(solicitante);
        Usuario usuario = buscarPorId(id);
        usuario.setNome(nome);
        usuario.setLogin(login);
        exigirLoginLivre(usuario.getLogin(), id);
        if (senhaNova != null && !senhaNova.isEmpty()) {
            validarSenha(senhaNova);
            usuario.setSenhaHash(BCrypt.hashpw(senhaNova, BCrypt.gensalt()));
        }
        if (usuario instanceof Aluno aluno) {
            aluno.setTurma(buscarTurma(turmaId));
        }
        usuarioDAO.atualizar(usuario);
        return usuario;
    }

    public void remover(Usuario solicitante, Long id)
            throws AcessoNegadoException, DadosInvalidosException, UsuarioNaoEncontradoException,
            PersistenciaException {
        Permissoes.exigirGerenciamento(solicitante);
        if (id.equals(solicitante.getId())) {
            throw new DadosInvalidosException("Você não pode excluir o próprio usuário.");
        }
        if (!usuarioDAO.remover(id)) {
            throw new UsuarioNaoEncontradoException(id);
        }
    }

    public Optional<Administrador> criarAdministradorInicialSeNecessario()
            throws DadosInvalidosException, PersistenciaException {
        if (usuarioDAO.contarTodos() > 0) {
            return Optional.empty();
        }
        Administrador administrador = new Administrador("Administrador", LOGIN_ADMIN_INICIAL,
                BCrypt.hashpw(SENHA_ADMIN_INICIAL, BCrypt.gensalt()));
        usuarioDAO.inserir(administrador);
        return Optional.of(administrador);
    }

    private Usuario criar(TipoUsuario tipo, String nome, String login, String senhaHash, Long turmaId)
            throws DadosInvalidosException, RegistroNaoEncontradoException, PersistenciaException {
        return switch (tipo) {
            case ALUNO -> new Aluno(nome, login, senhaHash, buscarTurma(turmaId));
            case PROFESSOR -> new Professor(nome, login, senhaHash);
            case ADMINISTRADOR -> new Administrador(nome, login, senhaHash);
        };
    }

    private Turma buscarTurma(Long turmaId)
            throws DadosInvalidosException, RegistroNaoEncontradoException, PersistenciaException {
        if (turmaId == null) {
            throw new DadosInvalidosException("Escolha a turma do aluno.");
        }
        return turmaDAO.buscarPorId(turmaId).orElseThrow(() -> new RegistroNaoEncontradoException("Turma", turmaId));
    }

    private void exigirLoginLivre(String login, Long idAtual) throws DadosInvalidosException, PersistenciaException {
        Optional<Usuario> existente = usuarioDAO.buscarPorLogin(login);
        if (existente.isPresent() && !existente.get().getId().equals(idAtual)) {
            throw new DadosInvalidosException("O login '" + login + "' já está em uso.");
        }
    }

    private static void validarSenha(String senha) throws DadosInvalidosException {
        if (senha == null || senha.length() < TAMANHO_MINIMO_SENHA) {
            throw new DadosInvalidosException("A senha deve ter pelo menos " + TAMANHO_MINIMO_SENHA + " caracteres.");
        }
        if (senha.length() > 72) {
            throw new DadosInvalidosException("A senha deve ter no máximo 72 caracteres.");
        }
    }

    private static TipoUsuario converterTipo(String tipo) throws DadosInvalidosException {
        if (tipo == null) {
            throw new DadosInvalidosException("Escolha o tipo do usuário.");
        }
        try {
            return TipoUsuario.valueOf(tipo.strip().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new DadosInvalidosException("Tipo de usuário inválido: " + tipo);
        }
    }
}
