package provedor;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import exception.FalhaNoProvedorException;
import vo.Worker;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class ProvedorOllama extends ProvedorIABase {
    private static final Duration TEMPO_VERIFICACAO = Duration.ofSeconds(3);

    private final HttpClient cliente;
    private final Duration tempoMaximoResposta;
    private final String promptSistema;
    private final Gson gson = new Gson();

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
    protected String gerarResposta(Worker worker, String pergunta, Consumer<String> aoReceberTrecho)
            throws FalhaNoProvedorException {
        Map<String, Object> corpo = Map.of(
                "model", getModelo(),
                "stream", true,
                "keep_alive", "30m",
                "messages", List.of(
                        Map.of("role", "system", "content", promptSistema),
                        Map.of("role", "user", "content", pergunta)));
        HttpRequest requisicao = HttpRequest.newBuilder(URI.create(worker.getUrlBase() + "/api/chat"))
                .timeout(tempoMaximoResposta)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(corpo)))
                .build();
        try {
            HttpResponse<Stream<String>> resposta = cliente.send(requisicao, HttpResponse.BodyHandlers.ofLines());
            try (Stream<String> linhas = resposta.body()) {
                if (resposta.statusCode() != 200) {
                    throw new FalhaNoProvedorException(worker.getNome() + " devolveu erro "
                            + resposta.statusCode() + ": " + extrairErro(linhas.collect(Collectors.joining())));
                }
                return lerTrechos(worker, linhas.iterator(), aoReceberTrecho);
            }
        } catch (IOException e) {
            throw new FalhaNoProvedorException(worker.getNome() + " não respondeu: " + descrever(e), e);
        } catch (UncheckedIOException e) {
            throw new FalhaNoProvedorException(worker.getNome() + " parou de responder: " + descrever(e.getCause()), e);
        } catch (JsonParseException | IllegalStateException e) {
            throw new FalhaNoProvedorException(worker.getNome() + " enviou uma resposta inválida.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new FalhaNoProvedorException("Atendimento interrompido.", e);
        }
    }

    private String lerTrechos(Worker worker, Iterator<String> linhas, Consumer<String> aoReceberTrecho)
            throws FalhaNoProvedorException {
        StringBuilder texto = new StringBuilder();
        while (linhas.hasNext()) {
            String linha = linhas.next();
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
            if (parte.has("done") && parte.get("done").getAsBoolean()) {
                break;
            }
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
                    nomes.add(modelo.getAsJsonObject().get("name").getAsString());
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
    public String getNome() {
        return "Ollama";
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
