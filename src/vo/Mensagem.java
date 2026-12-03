package vo;

import exception.DadosInvalidosException;

import java.time.LocalDateTime;

public class Mensagem extends Entidade {
    private final AutorMensagem autor;
    private final String texto;
    private final LocalDateTime enviadaEm;

    Mensagem(AutorMensagem autor, String texto) throws DadosInvalidosException {
        this.autor = exigirNaoNulo(autor, "autor");
        this.texto = exigirNaoNulo(texto, "texto");
        this.enviadaEm = LocalDateTime.now();
    }

    public AutorMensagem getAutor() {
        return autor;
    }

    public String getTexto() {
        return texto;
    }

    public LocalDateTime getEnviadaEm() {
        return enviadaEm;
    }

    @Override
    public String toString() {
        return "Mensagem{id=" + getId() + ", autor=" + autor + ", enviadaEm=" + enviadaEm + "}";
    }
}
