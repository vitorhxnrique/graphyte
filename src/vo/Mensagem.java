package vo;

public record Mensagem(Autor autor, String texto) {

    public enum Autor {
        PESSOA, IA
    }
}
