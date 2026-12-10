package bo;

import dao.UsuarioDAO;
import exception.AcessoNegadoException;
import exception.CredenciaisInvalidasException;
import exception.DadosInvalidosException;
import exception.PersistenciaException;
import exception.UsuarioNaoEncontradoException;
import org.mindrot.jbcrypt.BCrypt;
import vo.TipoUsuario;
import vo.Usuario;
import vo.UsuarioAvancado;
import vo.UsuarioComum;

import java.util.List;
import java.util.Optional;

public class UsuarioBO {
    public static final int TAMANHO_MINIMO_SENHA = 5;

    private final UsuarioDAO usuarioDAO;

    public UsuarioBO(UsuarioDAO usuarioDAO) {
        this.usuarioDAO = usuarioDAO;
    }

    public Usuario autenticar(String login, String senha)
            throws CredenciaisInvalidasException, AcessoNegadoException, PersistenciaException {
        if (login == null || login.isBlank() || senha == null || senha.isEmpty()) {
            throw new CredenciaisInvalidasException();
        }
        Optional<Usuario> usuario = usuarioDAO.buscarPorLogin(login.strip().toLowerCase());
        if (usuario.isEmpty() || !BCrypt.checkpw(senha, usuario.get().getSenhaHash())) {
            throw new CredenciaisInvalidasException();
        }
        if (usuario.get().getTipo() == TipoUsuario.ADMINISTRADOR) {
            throw new AcessoNegadoException("O site é só para perguntas. Para gerenciar, use o programa Graphyte no computador principal.");
        }
        return usuario.get();
    }

    public Usuario buscarPorId(Long id) throws UsuarioNaoEncontradoException, PersistenciaException {
        return usuarioDAO.buscarPorId(id).orElseThrow(() -> new UsuarioNaoEncontradoException(id));
    }

    public List<Usuario> listar(Usuario solicitante) throws AcessoNegadoException, PersistenciaException {
        Permissoes.exigirPainel(solicitante);
        return usuarioDAO.listarTodos();
    }

    public Usuario cadastrar(Usuario solicitante, String tipo, String nome, String login, String senha)
            throws AcessoNegadoException, DadosInvalidosException, PersistenciaException {
        Permissoes.exigirPainel(solicitante);
        validarSenha(senha);
        Usuario usuario = criar(converterTipo(tipo), nome, login, BCrypt.hashpw(senha, BCrypt.gensalt()));
        exigirLoginLivre(usuario.getLogin(), null);
        return usuarioDAO.inserir(usuario);
    }

    public Usuario atualizar(Usuario solicitante, Long id, String nome, String login, String senhaNova)
            throws AcessoNegadoException, DadosInvalidosException, UsuarioNaoEncontradoException,
            PersistenciaException {
        Permissoes.exigirPainel(solicitante);
        Usuario usuario = buscarPorId(id);
        usuario.setNome(nome);
        usuario.setLogin(login);
        exigirLoginLivre(usuario.getLogin(), id);
        if (senhaNova != null && !senhaNova.isEmpty()) {
            validarSenha(senhaNova);
            usuario.setSenhaHash(BCrypt.hashpw(senhaNova, BCrypt.gensalt()));
        }
        usuarioDAO.atualizar(usuario);
        return usuario;
    }

    public void remover(Usuario solicitante, Long id)
            throws AcessoNegadoException, UsuarioNaoEncontradoException, PersistenciaException {
        Permissoes.exigirPainel(solicitante);
        if (!usuarioDAO.remover(id)) {
            throw new UsuarioNaoEncontradoException(id);
        }
    }

    private Usuario criar(TipoUsuario tipo, String nome, String login, String senhaHash)
            throws DadosInvalidosException {
        return switch (tipo) {
            case COMUM -> new UsuarioComum(nome, login, senhaHash);
            case AVANCADO -> new UsuarioAvancado(nome, login, senhaHash);
            case ADMINISTRADOR -> throw new DadosInvalidosException("Não é possível criar conta de administrador.");
        };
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
