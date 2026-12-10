package vo;

import exception.DadosInvalidosException;

import java.time.LocalDateTime;

public class Pedido extends Entidade {
    public static final int TAMANHO_MAXIMO_PERGUNTA = 4000;

    private final String pergunta;
    private final Usuario autor;
    private final LocalDateTime criadoEm;
    private final boolean comPensamento;

    private StatusPedido status;
    private Worker worker;
    private String resposta;
    private String mensagemErro;
    private LocalDateTime iniciadoEm;
    private LocalDateTime concluidoEm;

    public Pedido(String pergunta, Usuario autor) throws DadosInvalidosException {
        this(pergunta, autor, false);
    }

    public Pedido(String pergunta, Usuario autor, boolean comPensamento) throws DadosInvalidosException {
        this.pergunta = exigirTexto(pergunta, "pergunta", TAMANHO_MAXIMO_PERGUNTA);
        this.autor = exigirNaoNulo(autor, "autor");
        this.comPensamento = comPensamento;
        this.criadoEm = LocalDateTime.now();
        this.status = StatusPedido.AGUARDANDO;
    }

    public Pedido(Long id, String pergunta, Usuario autor, LocalDateTime criadoEm, StatusPedido status,
                  Worker worker, String resposta, String mensagemErro,
                  LocalDateTime iniciadoEm, LocalDateTime concluidoEm) throws DadosInvalidosException {
        setId(id);
        this.comPensamento = false;
        this.pergunta = exigirTexto(pergunta, "pergunta", TAMANHO_MAXIMO_PERGUNTA);
        this.autor = exigirNaoNulo(autor, "autor");
        this.criadoEm = exigirNaoNulo(criadoEm, "criado em");
        this.status = exigirNaoNulo(status, "status");
        this.worker = worker;
        this.resposta = resposta;
        this.mensagemErro = mensagemErro;
        this.iniciadoEm = iniciadoEm;
        this.concluidoEm = concluidoEm;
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

    public Usuario getAutor() {
        return autor;
    }

    public boolean isComPensamento() {
        return comPensamento;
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
        return "Pedido{id=" + getId() + ", autor=" + autor.getLogin() + ", status=" + status
                + ", worker=" + (worker == null ? "-" : worker.getNome()) + "}";
    }
}
