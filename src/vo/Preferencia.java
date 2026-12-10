package vo;

import exception.DadosInvalidosException;

public class Preferencia extends Entidade {
    public static final int TAMANHO_MAXIMO_CHAVE = 50;
    public static final int TAMANHO_MAXIMO_VALOR = 255;

    private final String chave;
    private String valor;

    public Preferencia(String chave, String valor) throws DadosInvalidosException {
        this.chave = exigirTexto(chave, "chave", TAMANHO_MAXIMO_CHAVE);
        this.valor = exigirTexto(valor, "valor", TAMANHO_MAXIMO_VALOR);
    }

    public String getChave() {
        return chave;
    }

    public String getValor() {
        return valor;
    }

    public void setValor(String valor) throws DadosInvalidosException {
        this.valor = exigirTexto(valor, "valor", TAMANHO_MAXIMO_VALOR);
    }
}
