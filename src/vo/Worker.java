package vo;

import exception.DadosInvalidosException;

import java.util.regex.Pattern;

public class Worker extends Entidade {
    public static final int PORTA_PADRAO_OLLAMA = 11434;
    public static final int TAMANHO_MAXIMO_NOME = 60;

    private static final Pattern FORMATO_HOST = Pattern.compile("[A-Za-z0-9.-]{1,255}");

    private String nome;
    private String host;
    private int porta;
    private boolean ativo;
    private boolean online;
    private int pedidosAtivos;

    public Worker(String nome, String host, int porta) throws DadosInvalidosException {
        this.nome = validarNome(nome);
        this.host = validarHost(host);
        this.porta = validarPorta(porta);
        this.ativo = true;
        this.online = false;
        this.pedidosAtivos = 0;
    }

    public Worker(String nome, String host) throws DadosInvalidosException {
        this(nome, host, PORTA_PADRAO_OLLAMA);
    }

    public synchronized boolean estaDisponivel() {
        return ativo && online;
    }

    public synchronized void iniciarAtendimento() {
        if (!estaDisponivel()) {
            throw new IllegalStateException("O worker '" + nome + "' não está disponível para atender.");
        }
        pedidosAtivos++;
    }

    public synchronized void finalizarAtendimento() {
        if (pedidosAtivos == 0) {
            throw new IllegalStateException("O worker '" + nome + "' não tem pedidos em atendimento.");
        }
        pedidosAtivos--;
    }

    public synchronized void marcarOffline() {
        online = false;
    }

    public synchronized void marcarOnline() {
        online = true;
    }

    public synchronized void ativar() {
        ativo = true;
    }

    public synchronized void desativar() {
        ativo = false;
    }

    public String getUrlBase() {
        return "http://" + host + ":" + porta;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) throws DadosInvalidosException {
        this.nome = validarNome(nome);
    }

    public String getHost() {
        return host;
    }

    public void setHost(String host) throws DadosInvalidosException {
        this.host = validarHost(host);
    }

    public int getPorta() {
        return porta;
    }

    public void setPorta(int porta) throws DadosInvalidosException {
        this.porta = validarPorta(porta);
    }

    public synchronized boolean isAtivo() {
        return ativo;
    }

    public synchronized boolean isOnline() {
        return online;
    }

    public synchronized int getPedidosAtivos() {
        return pedidosAtivos;
    }

    private static String validarNome(String nome) throws DadosInvalidosException {
        return exigirTexto(nome, "nome do worker", TAMANHO_MAXIMO_NOME);
    }

    private static String validarHost(String host) throws DadosInvalidosException {
        String limpo = exigirTexto(host, "host", 255);
        if (!FORMATO_HOST.matcher(limpo).matches()) {
            throw new DadosInvalidosException(
                    "Host inválido: use o nome do computador ou o IP (ex.: 192.168.0.13).");
        }
        return limpo;
    }

    private static int validarPorta(int porta) throws DadosInvalidosException {
        if (porta < 1 || porta > 65535) {
            throw new DadosInvalidosException("A porta deve estar entre 1 e 65535.");
        }
        return porta;
    }

    @Override
    public synchronized String toString() {
        return "Worker{id=" + getId() + ", nome='" + nome + "', url=" + getUrlBase()
                + ", ativo=" + ativo + ", online=" + online + ", pedidosAtivos=" + pedidosAtivos + "}";
    }
}
