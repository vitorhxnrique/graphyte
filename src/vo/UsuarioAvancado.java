package vo;

import exception.DadosInvalidosException;

public class UsuarioAvancado extends Usuario {
    public static final int LIMITE_DIARIO = 100;

    public UsuarioAvancado(String nome, String login, String senhaHash) throws DadosInvalidosException {
        super(nome, login, senhaHash);
    }

    @Override
    public int getLimiteDiario() {
        return LIMITE_DIARIO;
    }

    @Override
    public boolean podeAcessarPainel() {
        return false;
    }

    @Override
    public TipoUsuario getTipo() {
        return TipoUsuario.AVANCADO;
    }
}
