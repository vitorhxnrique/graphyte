package vo;

import exception.DadosInvalidosException;

public class UsuarioComum extends Usuario {
    public static final int LIMITE_DIARIO = 20;

    public UsuarioComum(String nome, String login, String senhaHash) throws DadosInvalidosException {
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
        return TipoUsuario.COMUM;
    }
}
