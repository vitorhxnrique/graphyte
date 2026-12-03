package exception;

public class UsuarioNaoEncontradoException extends RegistroNaoEncontradoException {
    public UsuarioNaoEncontradoException(Long id) {
        super("Usuário com id " + id + " não encontrado.");
    }

    public UsuarioNaoEncontradoException(String login) {
        super("Usuário com login '" + login + "' não encontrado.");
    }
}
