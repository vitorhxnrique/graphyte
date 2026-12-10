package config;

import exception.GraphyteJaAbertoException;
import exception.PersistenciaException;

import java.io.File;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.channels.FileChannel;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

/** PostgreSQL que vem junto com o Graphyte no Windows: o programa liga ao abrir e desliga ao fechar. */
public class BancoPortatil {
    private static final String NOME_DO_BANCO = "graphyte";
    private static final int LIMITE_SEGUNDOS = 120;
    private static final int TENTATIVAS_DE_MOVER = 10;

    private final Path programas;
    private final Path pasta;
    private final Path dados;
    private final Path registro;
    private final String usuario;
    private final String senha;
    private FileChannel trava;
    private int porta;

    public BancoPortatil(Path pastaDoPostgres, Path pasta, String usuario, String senha) {
        this.programas = pastaDoPostgres.resolve("bin").toAbsolutePath();
        this.pasta = pasta.toAbsolutePath();
        this.dados = this.pasta.resolve("banco");
        this.registro = this.pasta.resolve("banco.log");
        this.usuario = usuario;
        this.senha = senha;
    }

    public String getUrl() {
        return urlDe(NOME_DO_BANCO);
    }

    public synchronized void ligar() throws PersistenciaException, GraphyteJaAbertoException {
        try {
            Files.createDirectories(pasta);
            travar();
            if (Files.exists(dados.resolve("PG_VERSION"))) {
                // Se o programa foi encerrado à força, o banco da última vez pode ter ficado ligado.
                rodar("pg_ctl", "stop", "-D", dados.toString(), "-m", "fast", "-w");
            } else {
                criar();
            }
            porta = escolherPortaLivre();
            exigir(rodar("pg_ctl", "start", "-D", dados.toString(), "-w", "-t", "60",
                    "-l", pasta.resolve("servidor.log").toString(),
                    "-o", "-p " + porta + " -c listen_addresses=127.0.0.1 -c unix_socket_directories="),
                    "ligar o banco");
            criarBancoDoGraphyte();
        } catch (IOException e) {
            desligar();
            throw new PersistenciaException("Não foi possível ligar o banco em " + pasta + ": " + e.getMessage(), e);
        } catch (PersistenciaException e) {
            desligar();
            throw e;
        }
    }

    public synchronized void desligar() {
        if (trava == null) {
            return;
        }
        try {
            if (Files.exists(dados.resolve("PG_VERSION"))) {
                rodar("pg_ctl", "stop", "-D", dados.toString(), "-m", "fast", "-w");
            }
            trava.close();
        } catch (IOException | PersistenciaException e) {
            System.err.println("Não foi possível desligar o banco: " + e.getMessage());
        } finally {
            trava = null;
        }
    }

    private void travar() throws IOException, GraphyteJaAbertoException {
        FileChannel canal = FileChannel.open(pasta.resolve("em-uso"), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
        try {
            if (canal.tryLock() != null) {
                trava = canal;
                return;
            }
        } catch (OverlappingFileLockException e) {
            // Já travado por este mesmo processo: cai na mesma resposta de baixo.
        }
        canal.close();
        throw new GraphyteJaAbertoException();
    }

    private void criar() throws IOException, PersistenciaException {
        // Cria numa pasta provisória: se for interrompido no meio, o banco pela metade nunca é usado.
        Path provisoria = pasta.resolve("banco-novo");
        apagar(provisoria);
        Path arquivoDaSenha = pasta.resolve("senha-inicial");
        Files.writeString(arquivoDaSenha, senha);
        try {
            exigir(rodar("initdb", "-D", provisoria.toString(), "-U", usuario, "--pwfile=" + arquivoDaSenha,
                    "-A", "scram-sha-256", "-E", "UTF8", "--locale=C",
                    "--locale-provider=icu", "--icu-locale=pt-BR"), "criar o banco");
        } finally {
            Files.deleteIfExists(arquivoDaSenha);
        }
        mover(provisoria, dados);
    }

    private void criarBancoDoGraphyte() throws PersistenciaException {
        try (Connection conexao = new ConexaoBanco(urlDe("postgres"), usuario, senha).abrir();
             Statement comando = conexao.createStatement()) {
            if (!comando.executeQuery("SELECT 1 FROM pg_database WHERE datname = '" + NOME_DO_BANCO + "'").next()) {
                comando.executeUpdate("CREATE DATABASE " + NOME_DO_BANCO);
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao criar o banco do Graphyte: " + e.getMessage(), e);
        }
    }

    private String urlDe(String banco) {
        return "jdbc:postgresql://127.0.0.1:" + porta + "/" + banco;
    }

    private int rodar(String programa, String... argumentos) throws IOException, PersistenciaException {
        boolean windows = File.separatorChar == '\\';
        List<String> comando = new ArrayList<>();
        comando.add(programas.resolve(windows ? programa + ".exe" : programa).toString());
        comando.addAll(List.of(argumentos));
        // A saída vai para um arquivo: o servidor herda a saída do pg_ctl e, por um pipe, a espera não acabaria.
        Process processo = new ProcessBuilder(comando)
                .redirectErrorStream(true)
                .redirectOutput(ProcessBuilder.Redirect.appendTo(registro.toFile()))
                .start();
        try {
            if (!processo.waitFor(LIMITE_SEGUNDOS, TimeUnit.SECONDS)) {
                processo.destroyForcibly();
                throw new PersistenciaException("O banco demorou demais para responder (" + programa + ").", null);
            }
            return processo.exitValue();
        } catch (InterruptedException e) {
            processo.destroyForcibly();
            Thread.currentThread().interrupt();
            throw new PersistenciaException("A preparação do banco foi interrompida.", e);
        }
    }

    private void exigir(int resultado, String tarefa) throws PersistenciaException {
        if (resultado != 0) {
            throw new PersistenciaException("Não foi possível " + tarefa + ". Veja o motivo em " + registro + ".", null);
        }
    }

    private static int escolherPortaLivre() throws IOException {
        try (ServerSocket reserva = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            return reserva.getLocalPort();
        }
    }

    private static void mover(Path origem, Path destino) throws IOException {
        for (int tentativa = 1; ; tentativa++) {
            try {
                Files.move(origem, destino);
                return;
            } catch (FileSystemException e) {
                // No Windows, o antivírus pode segurar os arquivos recém-criados por alguns instantes.
                if (tentativa == TENTATIVAS_DE_MOVER) {
                    throw e;
                }
                try {
                    Thread.sleep(500);
                } catch (InterruptedException interrupcao) {
                    Thread.currentThread().interrupt();
                    throw e;
                }
            }
        }
    }

    private static void apagar(Path raiz) throws IOException {
        if (!Files.exists(raiz)) {
            return;
        }
        try (Stream<Path> caminhos = Files.walk(raiz)) {
            for (Path caminho : caminhos.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(caminho);
            }
        }
    }
}
