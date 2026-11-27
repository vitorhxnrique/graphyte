package vo;

import exception.DadosInvalidosException;

public class Aluno extends Usuario {
    public static final int LIMITE_DIARIO = 20;

    private Turma turma;

    public Aluno(String nome, String login, String senhaHash, Turma turma) throws DadosInvalidosException {
        super(nome, login, senhaHash);
        this.turma = exigirNaoNulo(turma, "turma");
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
        return TipoUsuario.ALUNO;
    }

    public Turma getTurma() {
        return turma;
    }

    public void setTurma(Turma turma) throws DadosInvalidosException {
        this.turma = exigirNaoNulo(turma, "turma");
    }
}
