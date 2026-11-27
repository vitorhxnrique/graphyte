package vo;

import exception.DadosInvalidosException;

public abstract class Entidade {
    private Long id;

    protected Entidade() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) throws DadosInvalidosException {
        if (id == null || id <= 0) {
            throw new DadosInvalidosException("O id deve ser um número positivo.");
        }
        if (this.id != null && !this.id.equals(id)) {
            throw new IllegalStateException("O id já foi definido e não pode ser alterado.");
        }
        this.id = id;
    }

    protected static String exigirTexto(String valor, String campo, int tamanhoMaximo)
            throws DadosInvalidosException {
        if (valor == null || valor.isBlank()) {
            throw new DadosInvalidosException("O campo '" + campo + "' é obrigatório.");
        }
        String limpo = valor.strip();
        if (limpo.length() > tamanhoMaximo) {
            throw new DadosInvalidosException(
                    "O campo '" + campo + "' deve ter no máximo " + tamanhoMaximo + " caracteres.");
        }
        return limpo;
    }

    protected static <T> T exigirNaoNulo(T valor, String campo) throws DadosInvalidosException {
        if (valor == null) {
            throw new DadosInvalidosException("O campo '" + campo + "' é obrigatório.");
        }
        return valor;
    }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (outro == null || getClass() != outro.getClass()) {
            return false;
        }
        Entidade entidade = (Entidade) outro;

        return id != null && id.equals(entidade.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
