package config;

import exception.DadosInvalidosException;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Collectors;

public class Configuracao {
    private final Properties propriedades;

    private Configuracao(Properties propriedades) {
        this.propriedades = propriedades;
    }

    public static Configuracao carregar(Path arquivo) throws DadosInvalidosException {
        Properties propriedades = new Properties();
        if (Files.exists(arquivo)) {
            try (Reader leitor = Files.newBufferedReader(arquivo, StandardCharsets.UTF_8)) {
                propriedades.load(leitor);
            } catch (IOException e) {
                throw new DadosInvalidosException("Não foi possível ler " + arquivo + ": " + e.getMessage());
            }
        }
        return new Configuracao(propriedades);
    }

    public int getPortaServidor() throws DadosInvalidosException {
        return inteiro("servidor.porta", 8080);
    }

    public String getBancoUrl() {
        return texto("banco.url", "jdbc:postgresql://localhost:5432/graphyte");
    }

    public String getBancoUsuario() {
        return texto("banco.usuario", "graphyte");
    }

    public String getBancoSenha() {
        return texto("banco.senha", "graphyte");
    }

    /** Pasta do PostgreSQL que vem com o programa. Só o instalador do Windows define. */
    public Optional<Path> getPastaDoPostgres() {
        return Optional.ofNullable(System.getProperty("graphyte.postgres")).map(Path::of);
    }

    public Path getPastaDosDados() {
        String programData = System.getenv("ProgramData");
        return programData == null
                ? Path.of(System.getProperty("user.home"), ".local", "share", "graphyte")
                : Path.of(programData, "Graphyte");
    }

    public String getProvedor() {
        return texto("provedor", "simulado").toLowerCase();
    }

    public String getModelo() {
        return texto("ollama.modelo", "qwen2.5:1.5b");
    }

    public int getTimeoutOllamaSegundos() throws DadosInvalidosException {
        return inteiro("ollama.timeoutSegundos", 180);
    }

    public String getPromptSistema() {
        return texto("ollama.promptSistema",
                "Você é um assistente prestativo. Responda sempre em português do Brasil, de forma clara e curta.");
    }

    public String getBalanceamento() {
        return texto("balanceamento", "menos-ocupado").toLowerCase();
    }

    public int getCapacidadePorWorker() throws DadosInvalidosException {
        return inteiro("worker.capacidade", 2);
    }

    public int getIntervaloMonitorSegundos() throws DadosInvalidosException {
        return inteiro("monitor.intervaloSegundos", 10);
    }

    public Set<String> getHostsComFalhaSimulada() {
        return Arrays.stream(texto("simulado.hostsComFalha", "").split(","))
                .map(String::strip)
                .filter(host -> !host.isEmpty())
                .collect(Collectors.toSet());
    }

    public boolean isDadosDemonstracao() {
        return Boolean.parseBoolean(texto("dados.demonstracao", "true"));
    }

    private String texto(String chave, String padrao) {
        String valor = propriedades.getProperty(chave);
        return valor == null || valor.isBlank() ? padrao : valor.strip();
    }

    private int inteiro(String chave, int padrao) throws DadosInvalidosException {
        String valor = texto(chave, String.valueOf(padrao));
        try {
            int numero = Integer.parseInt(valor);
            if (numero <= 0) {
                throw new DadosInvalidosException("A configuração '" + chave + "' deve ser maior que zero.");
            }
            return numero;
        } catch (NumberFormatException e) {
            throw new DadosInvalidosException("A configuração '" + chave + "' deve ser um número: " + valor);
        }
    }
}
