package vo;

import exception.DadosInvalidosException;

import java.time.LocalDateTime;

public class Conversa extends Entidade {
    public static final int TAMANHO_MAXIMO_TITULO = 60;
    private static final int TAMANHO_DO_RESUMO = 40;

    private final Usuario dono;
    private final String titulo;
    private LocalDateTime atualizadaEm;

    public Conversa(Usuario dono, String primeiraPergunta) throws DadosInvalidosException {
        this.dono = exigirNaoNulo(dono, "dono");
        this.titulo = resumir(exigirTexto(primeiraPergunta, "pergunta", Pedido.TAMANHO_MAXIMO_PERGUNTA));
        this.atualizadaEm = LocalDateTime.now();
    }

    public Conversa(Long id, Usuario dono, String titulo, LocalDateTime atualizadaEm)
            throws DadosInvalidosException {
        setId(id);
        this.dono = exigirNaoNulo(dono, "dono");
        this.titulo = exigirTexto(titulo, "título", TAMANHO_MAXIMO_TITULO);
        this.atualizadaEm = exigirNaoNulo(atualizadaEm, "atualizada em");
    }

    public boolean pertenceA(Usuario usuario) {
        return dono.equals(usuario);
    }

    public void registrarUso() {
        atualizadaEm = LocalDateTime.now();
    }

    public Usuario getDono() {
        return dono;
    }

    public String getTitulo() {
        return titulo;
    }

    public LocalDateTime getAtualizadaEm() {
        return atualizadaEm;
    }

    private static String resumir(String pergunta) {
        String linha = pergunta.replaceAll("\\s+", " ");
        if (linha.length() <= TAMANHO_DO_RESUMO) {
            return linha;
        }
        int corte = linha.lastIndexOf(' ', TAMANHO_DO_RESUMO);
        if (corte < TAMANHO_DO_RESUMO / 2) {
            corte = TAMANHO_DO_RESUMO;
        }
        if (Character.isHighSurrogate(linha.charAt(corte - 1))) {
            corte--;
        }
        return linha.substring(0, corte) + "…";
    }
}
