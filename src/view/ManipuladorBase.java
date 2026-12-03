package view;

import bo.UsuarioBO;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import exception.AcessoNegadoException;
import exception.CredenciaisInvalidasException;
import exception.DadosInvalidosException;
import exception.GraphyteException;
import exception.LimiteDePerguntasExcedidoException;
import exception.NenhumWorkerDisponivelException;
import exception.PersistenciaException;
import exception.RegistroNaoEncontradoException;
import exception.SessaoInvalidaException;
import exception.UsuarioNaoEncontradoException;
import vo.Usuario;

import java.io.IOException;
import java.io.OutputStream;
import java.util.Map;

import static java.nio.charset.StandardCharsets.UTF_8;

public abstract class ManipuladorBase implements HttpHandler {
    protected static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    private final Sessoes sessoes;
    private final UsuarioBO usuarioBO;

    protected ManipuladorBase(Sessoes sessoes, UsuarioBO usuarioBO) {
        this.sessoes = sessoes;
        this.usuarioBO = usuarioBO;
    }

    protected abstract void tratar(HttpExchange troca) throws IOException, GraphyteException;

    @Override
    public final void handle(HttpExchange troca) throws IOException {
        try {
            tratar(troca);
        } catch (DadosInvalidosException e) {
            responderErro(troca, 400, e.getMessage());
        } catch (CredenciaisInvalidasException | SessaoInvalidaException e) {
            responderErro(troca, 401, e.getMessage());
        } catch (AcessoNegadoException e) {
            responderErro(troca, 403, e.getMessage());
        } catch (RegistroNaoEncontradoException e) {
            responderErro(troca, 404, e.getMessage());
        } catch (LimiteDePerguntasExcedidoException e) {
            responderErro(troca, 429, e.getMessage());
        } catch (NenhumWorkerDisponivelException e) {
            responderErro(troca, 503, e.getMessage());
        } catch (PersistenciaException e) {
            System.err.println("Erro de banco: " + e.getMessage());
            responderErro(troca, 500, "Erro ao acessar o banco de dados. Avise o administrador.");
        } catch (GraphyteException e) {
            responderErro(troca, 500, e.getMessage());
        } finally {
            troca.close();
        }
    }

    protected Sessoes getSessoes() {
        return sessoes;
    }

    protected Usuario usuarioLogado(HttpExchange troca) throws SessaoInvalidaException, PersistenciaException {
        Long id = sessoes.usuarioDaRequisicao(troca).orElseThrow(SessaoInvalidaException::new);
        try {
            return usuarioBO.buscarPorId(id);
        } catch (UsuarioNaoEncontradoException e) {
            sessoes.encerrar(troca);
            throw new SessaoInvalidaException();
        }
    }

    protected static String lerCorpo(HttpExchange troca) throws IOException {
        return new String(troca.getRequestBody().readAllBytes(), UTF_8);
    }

    protected static <T> T converter(String json, Class<T> tipo) throws DadosInvalidosException {
        try {
            T objeto = GSON.fromJson(json, tipo);
            if (objeto == null) {
                throw new DadosInvalidosException("Nenhum dado foi enviado.");
            }
            return objeto;
        } catch (JsonParseException e) {
            throw new DadosInvalidosException("Os dados enviados estão em um formato inválido.");
        }
    }

    protected static void responderJson(HttpExchange troca, int status, Object conteudo) throws IOException {
        responder(troca, status, "application/json; charset=utf-8", GSON.toJson(conteudo).getBytes(UTF_8));
    }

    protected static void responderErro(HttpExchange troca, int status, String mensagem) throws IOException {
        responderJson(troca, status, Map.of("erro", mensagem));
    }

    protected static void responder(HttpExchange troca, int status, String tipo, byte[] corpo) throws IOException {
        troca.getResponseHeaders().set("Content-Type", tipo);
        troca.getResponseHeaders().set("Cache-Control", "no-store");
        troca.sendResponseHeaders(status, corpo.length == 0 ? -1 : corpo.length);
        try (OutputStream saida = troca.getResponseBody()) {
            saida.write(corpo);
        }
    }
}
