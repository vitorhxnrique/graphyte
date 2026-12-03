package vo;

import exception.DadosInvalidosException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Conversa extends Entidade {
    public static final int TAMANHO_MAXIMO_TITULO = 100;

    private final Usuario dono;
    private final LocalDateTime criadaEm;
    private final List<Mensagem> mensagens = new ArrayList<>();
    private final List<Pedido> pedidos = new ArrayList<>();

    private String titulo;

    public Conversa(Usuario dono, String titulo) throws DadosInvalidosException {
        this.dono = exigirNaoNulo(dono, "dono");
        this.titulo = validarTitulo(titulo);
        this.criadaEm = LocalDateTime.now();
    }

    public synchronized Pedido novoPedido(String pergunta) throws DadosInvalidosException {
        Pedido pedido = new Pedido(pergunta, this);
        mensagens.add(new Mensagem(AutorMensagem.USUARIO, pedido.getPergunta()));
        pedidos.add(pedido);
        return pedido;
    }

    synchronized void registrarResposta(String resposta) throws DadosInvalidosException {
        mensagens.add(new Mensagem(AutorMensagem.ASSISTENTE, resposta));
    }

    public synchronized List<Mensagem> getMensagens() {
        return List.copyOf(mensagens);
    }

    public synchronized List<Pedido> getPedidos() {
        return List.copyOf(pedidos);
    }

    public Usuario getDono() {
        return dono;
    }

    public LocalDateTime getCriadaEm() {
        return criadaEm;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) throws DadosInvalidosException {
        this.titulo = validarTitulo(titulo);
    }

    private static String validarTitulo(String titulo) throws DadosInvalidosException {
        return exigirTexto(titulo, "título da conversa", TAMANHO_MAXIMO_TITULO);
    }

    @Override
    public synchronized String toString() {
        return "Conversa{id=" + getId() + ", dono=" + dono.getLogin() + ", titulo='" + titulo
                + "', mensagens=" + mensagens.size() + "}";
    }
}
