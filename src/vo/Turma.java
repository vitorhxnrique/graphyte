package vo;

import exception.DadosInvalidosException;

public class Turma extends Entidade {
    public static final int TAMANHO_MAXIMO_NOME = 60;
    public static final int ANO_MINIMO = 2000;
    public static final int ANO_MAXIMO = 2100;

    private String nome;
    private int anoLetivo;

    public Turma(String nome, int anoLetivo) throws DadosInvalidosException {
        this.nome = validarNome(nome);
        this.anoLetivo = validarAno(anoLetivo);
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) throws DadosInvalidosException {
        this.nome = validarNome(nome);
    }

    public int getAnoLetivo() {
        return anoLetivo;
    }

    public void setAnoLetivo(int anoLetivo) throws DadosInvalidosException {
        this.anoLetivo = validarAno(anoLetivo);
    }

    private static String validarNome(String nome) throws DadosInvalidosException {
        return exigirTexto(nome, "nome da turma", TAMANHO_MAXIMO_NOME);
    }

    private static int validarAno(int ano) throws DadosInvalidosException {
        if (ano < ANO_MINIMO || ano > ANO_MAXIMO) {
            throw new DadosInvalidosException(
                    "O ano letivo deve estar entre " + ANO_MINIMO + " e " + ANO_MAXIMO + ".");
        }
        return ano;
    }

    @Override
    public String toString() {
        return "Turma{id=" + getId() + ", nome='" + nome + "', anoLetivo=" + anoLetivo + "}";
    }
}
