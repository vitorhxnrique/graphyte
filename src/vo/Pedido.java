package vo;

import exception.DadosInvalidosException;

import java.time.LocalDateTime;

public class Pedido extends Entidade {
    public static final int TAMANHO_MAXIMO_PERGUNTA = 4000;

    private final String pergunta;
    private final Conversa conversa;
    private final LocalDateTime criadoEm;

    private StatusPedido status;
    private Worker worker;
    private String resposta;
    private String mensagemErro;
    private LocalDateTime iniciadoEm;
    private LocalDateTime concluidoEm;

    Pedido(String pergunta, Conversa conversa) throws DadosInvalidosException {
        this.pergunta = exigirTexto(pergunta, "pergunta", TAMANHO_MAXIMO_PERGUNTA);
        this.conversa = exigirNaoNulo(conversa, "conversa");
        this.criadoEm = LocalDateTime.now();
        this.status = StatusPedido.AGUARDANDO;
    }

    public void iniciar(Worker worker) throws DadosInvalidosException {
        exigirStatus(StatusPedido.AGUARDANDO, "iniciar");
        this.worker = exigirNaoNulo(worker, "worker");
        this.status = StatusPedido.EM_ANDAMENTO;
        this.iniciadoEm = LocalDateTime.now();
    }

    public void concluir(String resposta) throws DadosInvalidosException {
        exigirStatus(StatusPedido.EM_ANDAMENTO, "concluir");
        this.resposta = exigirNaoNulo(resposta, "resposta");
        conversa.registrarResposta(resposta);
        this.status = StatusPedido.CONCLUIDO;
        this.concluidoEm = LocalDateTime.now();
    }

    public void devolverParaFila() {
        exigirStatus(StatusPedido.EM_ANDAMENTO, "devolver para a fila");
        this.worker = null;
        this.iniciadoEm = null;
        this.status = StatusPedido.AGUARDANDO;
    }

    public void registrarFalha(String mensagemErro) throws DadosInvalidosException {
        if (estaFinalizado()) {
            throw new IllegalStateException("Não é possível registrar falha: o pedido já está " + status + ".");
        }
        this.mensagemErro = exigirTexto(mensagemErro, "mensagem de erro", 500);
        this.status = StatusPedido.ERRO;
        this.concluidoEm = LocalDateTime.now();
    }

    public boolean estaFinalizado() {
        return status == StatusPedido.CONCLUIDO || status == StatusPedido.ERRO;
    }

    private void exigirStatus(StatusPedido esperado, String acao) {
        if (status != esperado) {
            throw new IllegalStateException(
                    "Não é possível " + acao + " um pedido " + status + " (esperado: " + esperado + ").");
        }
    }

    public String getPergunta() {
        return pergunta;
    }

    public Conversa getConversa() {
        return conversa;
    }

    public Usuario getAutor() {
        return conversa.getDono();
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public StatusPedido getStatus() {
        return status;
    }

    public Worker getWorker() {
        return worker;
    }

    public String getResposta() {
        return resposta;
    }

    public String getMensagemErro() {
        return mensagemErro;
    }

    public LocalDateTime getIniciadoEm() {
        return iniciadoEm;
    }

    public LocalDateTime getConcluidoEm() {
        return concluidoEm;
    }

    @Override
    public String toString() {
        return "Pedido{id=" + getId() + ", autor=" + getAutor().getLogin() + ", status=" + status
                + ", worker=" + (worker == null ? "-" : worker.getNome()) + "}";
    }
}
