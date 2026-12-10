package provedor;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import exception.FalhaNoProvedorException;
import vo.Mensagem;
import vo.Worker;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import static java.nio.charset.StandardCharsets.UTF_8;

public class ProvedorOllama extends ProvedorIABase {
    private static final Duration TEMPO_VERIFICACAO = Duration.ofSeconds(3);

    private static final double TEMPERATURA = 0.2;
    private static final Duration SILENCIO_TOLERADO = Duration.ofSeconds(5);

    private final HttpClient cliente;
    private final ScheduledExecutorService vigias =
            Executors.newSingleThreadScheduledExecutor(Thread.ofVirtual().factory());
    private final Duration tempoMaximoResposta;
    private final String promptSistema;
    private final Gson gson = new Gson();
    private final Set<String> modelosQuePensam = ConcurrentHashMap.newKeySet();

    public ProvedorOllama(String modelo, String promptSistema, int tempoMaximoSegundos) {
        super(modelo);
        this.promptSistema = promptSistema;
        this.tempoMaximoResposta = Duration.ofSeconds(tempoMaximoSegundos);
        this.cliente = HttpClient.newBuilder()
                .connectTimeout(TEMPO_VERIFICACAO)
                .version(HttpClient.Version.HTTP_1_1)
                .build();
    }

    @Override
    protected String gerarResposta(Worker worker, List<Mensagem> mensagens, boolean pensar,
                                   Consumer<String> aoReceberTrecho) throws FalhaNoProvedorException {
        Map<String, Object> corpo = Map.of(
                "model", getModelo(),
                "stream", true,
                "think", pensar && sabePensar(),
                "keep_alive", "30m",
                "options", Map.of("temperature", TEMPERATURA),
                "messages", montarMensagens(mensagens));
        HttpRequest requisicao = HttpRequest.newBuilder(URI.create(worker.getUrlBase() + "/api/chat"))
                .timeout(tempoMaximoResposta)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(corpo)))
                .build();
        AtomicLong ultimoSinal = new AtomicLong(System.currentTimeMillis());
        CompletableFuture<HttpResponse<InputStream>> envio =
                cliente.sendAsync(requisicao, HttpResponse.BodyHandlers.ofInputStream());
        ScheduledFuture<?> vigia = vigias.scheduleWithFixedDelay(() -> interromperSeCaiu(worker, envio, ultimoSinal),
                1, 1, TimeUnit.SECONDS);
        try {
            HttpResponse<InputStream> resposta = envio.get();
            try (BufferedReader linhas = new BufferedReader(new InputStreamReader(resposta.body(), UTF_8))) {
                if (resposta.statusCode() != 200) {
                    throw new FalhaNoProvedorException(worker.getNome() + " devolveu erro "
                            + resposta.statusCode() + ": " + extrairErro(linhas.lines().collect(Collectors.joining())));
                }
                return lerTrechos(worker, linhas, ultimoSinal, aoReceberTrecho);
            }
        } catch (ExecutionException e) {
            throw new FalhaNoProvedorException(worker.getNome() + " não respondeu: " + descrever(e.getCause()), e);
        } catch (CancellationException e) {
            throw new FalhaNoProvedorException(worker.getNome() + " caiu antes de responder.", e);
        } catch (IOException | UncheckedIOException e) {
            throw new FalhaNoProvedorException(worker.getNome() + " parou de responder: " + descrever(e), e);
        } catch (JsonParseException | IllegalStateException e) {
            throw new FalhaNoProvedorException(worker.getNome() + " enviou uma resposta inválida.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new FalhaNoProvedorException("Atendimento interrompido.", e);
        } finally {
            vigia.cancel(false);
        }
    }

    private List<Map<String, String>> montarMensagens(List<Mensagem> mensagens) {
        List<Map<String, String>> montadas = new ArrayList<>();
        montadas.add(Map.of("role", "system", "content", promptSistema));
        for (Mensagem mensagem : mensagens) {
            String papel = mensagem.autor() == Mensagem.Autor.PESSOA ? "user" : "assistant";
            montadas.add(Map.of("role", papel, "content", mensagem.texto()));
        }
        return montadas;
    }

    private static void interromperSeCaiu(Worker worker, CompletableFuture<HttpResponse<InputStream>> envio,
                                          AtomicLong ultimoSinal) {
        long silencio = System.currentTimeMillis() - ultimoSinal.get();
        if (worker.isOnline() || silencio < SILENCIO_TOLERADO.toMillis()) {
            return;
        }
        if (envio.cancel(true) || envio.isCompletedExceptionally()) {
            return;
        }
        try {
            envio.resultNow().body().close();
        } catch (IOException e) {
            System.err.println("Erro ao fechar a conexão com " + worker.getNome() + ": " + e.getMessage());
        }
    }

    private String lerTrechos(Worker worker, BufferedReader linhas, AtomicLong ultimoSinal,
                              Consumer<String> aoReceberTrecho) throws FalhaNoProvedorException, IOException {
        StringBuilder texto = new StringBuilder();
        boolean terminou = false;
        String linha;
        while (!terminou && (linha = linhas.readLine()) != null) {
            ultimoSinal.set(System.currentTimeMillis());
            if (linha.isBlank()) {
                continue;
            }
            JsonObject parte = JsonParser.parseString(linha).getAsJsonObject();
            if (parte.has("error")) {
                throw new FalhaNoProvedorException(worker.getNome() + ": " + parte.get("error").getAsString());
            }
            JsonObject mensagem = parte.getAsJsonObject("message");
            if (mensagem != null && mensagem.has("content")) {
                String trecho = mensagem.get("content").getAsString();
                if (!trecho.isEmpty()) {
                    texto.append(trecho);
                    aoReceberTrecho.accept(trecho);
                }
            }
            terminou = parte.has("done") && parte.get("done").getAsBoolean();
        }
        if (!terminou) {
            throw new FalhaNoProvedorException(worker.getNome() + " interrompeu a resposta no meio.");
        }
        if (texto.isEmpty()) {
            throw new FalhaNoProvedorException(worker.getNome() + " devolveu uma resposta vazia.");
        }
        return texto.toString();
    }

    @Override
    public Set<String> listarModelos(Worker worker) throws FalhaNoProvedorException {
        HttpRequest requisicao = HttpRequest.newBuilder(URI.create(worker.getUrlBase() + "/api/tags"))
                .timeout(TEMPO_VERIFICACAO)
                .GET()
                .build();
        try {
            HttpResponse<String> resposta = cliente.send(requisicao, HttpResponse.BodyHandlers.ofString());
            if (resposta.statusCode() != 200) {
                throw new FalhaNoProvedorException("Ollama devolveu erro " + resposta.statusCode() + ".");
            }
            JsonArray modelos = JsonParser.parseString(resposta.body()).getAsJsonObject().getAsJsonArray("models");
            Set<String> nomes = new HashSet<>();
            if (modelos != null) {
                for (JsonElement modelo : modelos) {
                    JsonObject dados = modelo.getAsJsonObject();
                    String nome = dados.get("name").getAsString();
                    if (!dados.has("capabilities") || temCapacidade(dados, "completion")) {
                        nomes.add(nome);
                    }
                    if (temCapacidade(dados, "thinking")) {
                        modelosQuePensam.add(nome);
                    }
                }
            }
            return nomes;
        } catch (IOException e) {
            throw new FalhaNoProvedorException("sem conexão (" + descrever(e) + ")", e);
        } catch (JsonParseException | IllegalStateException e) {
            throw new FalhaNoProvedorException("a porta não parece ser do Ollama.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new FalhaNoProvedorException("verificação interrompida.", e);
        }
    }

    @Override
    public boolean sabePensar() {
        return modelosQuePensam.contains(getModelo()) || modelosQuePensam.contains(getModelo() + ":latest");
    }

    @Override
    public String getNome() {
        return "Ollama";
    }

    private static boolean temCapacidade(JsonObject modelo, String capacidade) {
        JsonElement capacidades = modelo.get("capabilities");
        return capacidades != null && capacidades.isJsonArray()
                && capacidades.getAsJsonArray().contains(new JsonPrimitive(capacidade));
    }

    private static String extrairErro(String corpo) {
        try {
            JsonObject json = JsonParser.parseString(corpo).getAsJsonObject();
            return json.has("error") ? json.get("error").getAsString() : corpo;
        } catch (JsonParseException | IllegalStateException e) {
            return corpo;
        }
    }

    private static String descrever(Throwable erro) {
        return erro.getMessage() == null ? erro.getClass().getSimpleName() : erro.getMessage();
    }
}
