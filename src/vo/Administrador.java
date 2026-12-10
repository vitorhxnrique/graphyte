package vo;

import exception.DadosInvalidosException;

public class Administrador extends Usuario {
    public Administrador(String nome, String login, String senhaHash) throws DadosInvalidosException {
        super(nome, login, senhaHash);
    }

    public static Administrador doPrograma() throws DadosInvalidosException {
        return new Administrador("Administrador", "programa", "sem-senha");
    }

    @Override
    public int getLimiteDiario() {
        return SEM_LIMITE;
    }

    @Override
    public boolean podeAcessarPainel() {
        return true;
    }

    @Override
    public TipoUsuario getTipo() {
        return TipoUsuario.ADMINISTRADOR;
    }
}
