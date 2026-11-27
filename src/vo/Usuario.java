package vo;

import exception.DadosInvalidosException;

import java.util.regex.Pattern;

public abstract class Usuario extends Entidade {
    public static final int SEM_LIMITE = Integer.MAX_VALUE;
    public static final int TAMANHO_MAXIMO_NOME = 100;

    private static final Pattern FORMATO_LOGIN = Pattern.compile("[a-z0-9._]{3,30}");

    private String nome;
    private String login;
    private String senhaHash;

    protected Usuario(String nome, String login, String senhaHash) throws DadosInvalidosException {
        this.nome = validarNome(nome);
        this.login = validarLogin(login);
        this.senhaHash = validarSenhaHash(senhaHash);
    }

    public abstract int getLimiteDiario();

    public abstract boolean podeAcessarPainel();

    public abstract TipoUsuario getTipo();

    public boolean podeGerenciarCadastros() {
        return false;
    }

    public boolean podePerguntar(int perguntasFeitasHoje) {
        return perguntasFeitasHoje < getLimiteDiario();
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) throws DadosInvalidosException {
        this.nome = validarNome(nome);
    }

    public String getLogin() {
        return login;
    }

    public void setLogin(String login) throws DadosInvalidosException {
        this.login = validarLogin(login);
    }

    public String getSenhaHash() {
        return senhaHash;
    }

    public void setSenhaHash(String senhaHash) throws DadosInvalidosException {
        this.senhaHash = validarSenhaHash(senhaHash);
    }

    private static String validarNome(String nome) throws DadosInvalidosException {
        return exigirTexto(nome, "nome", TAMANHO_MAXIMO_NOME);
    }

    private static String validarLogin(String login) throws DadosInvalidosException {
        String normalizado = exigirTexto(login, "login", 30).toLowerCase();
        if (!FORMATO_LOGIN.matcher(normalizado).matches()) {
            throw new DadosInvalidosException(
                    "O login deve ter de 3 a 30 caracteres: letras, números, ponto ou sublinhado.");
        }
        return normalizado;
    }

    private static String validarSenhaHash(String senhaHash) throws DadosInvalidosException {
        return exigirTexto(senhaHash, "senha", 100);
    }

    @Override
    public String toString() {
        return getTipo() + "{id=" + getId() + ", login='" + login + "', nome='" + nome + "'}";
    }
}
