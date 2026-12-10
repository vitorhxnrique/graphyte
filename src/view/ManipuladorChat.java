package view;

import bo.PedidoBO;
import bo.UsuarioBO;
import com.sun.net.httpserver.HttpExchange;
import exception.DadosInvalidosException;
import exception.GraphyteException;
import exception.LimiteDePerguntasExcedidoException;
import exception.NenhumWorkerDisponivelException;
import exception.PersistenciaException;
import vo.Pedido;
import vo.Usuario;

import java.io.IOException;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class ManipuladorChat extends ManipuladorBase {
    private final PedidoBO pedidoBO;
    private final RegistroDeEventos eventos;

    public ManipuladorChat(Sessoes sessoes, UsuarioBO usuarioBO, PedidoBO pedidoBO, RegistroDeEventos eventos) {
        super(sessoes, usuarioBO);
        this.pedidoBO = pedidoBO;
        this.eventos = eventos;
    }

    private record Pergunta(String pergunta, boolean pensar) {
    }

    @Override
    protected void tratar(HttpExchange troca) throws IOException, GraphyteException {
        String rota = troca.getRequestMethod() + " " + troca.getRequestURI().getPath();
        switch (rota) {
            case "POST /api/perguntar" -> perguntar(troca);
            case "GET /api/historico" -> responderJson(troca, 200,
                    pedidoBO.historico(usuarioLogado(troca)).stream().map(ConversorJson::pedido).toList());
            default -> responderErro(troca, 404, "Rota não encontrada.");
        }
    }

    private void perguntar(HttpExchange troca) throws IOException, GraphyteException {
        Usuario usuario = usuarioLogado(troca);
        Pergunta dados = converter(lerCorpo(troca), Pergunta.class);

        troca.getResponseHeaders().set("Content-Type", "application/x-ndjson; charset=utf-8");
        troca.getResponseHeaders().set("Cache-Control", "no-store");
        troca.sendResponseHeaders(200, 0);
        try (OutputStream saida = troca.getResponseBody()) {
            EnvioDeEventos envio = new EnvioDeEventos(saida, GSON);
            try {
                Pedido pedido = pedidoBO.perguntar(usuario, dados.pergunta(), dados.pensar(), envio);
                double segundos = ConversorJson.segundos(pedido);
                Map<String, Object> fim = new HashMap<>();
                fim.put("tipo", "fim");
                fim.put("worker", pedido.getWorker().getNome());
                fim.put("segundos", segundos);
                fim.put("perguntasHoje", pedidoBO.perguntasFeitasHoje(usuario));
                envio.enviar(fim);
                eventos.registrar(usuario.getLogin() + " foi atendido(a) pelo " + pedido.getWorker().getNome()
                        + " em " + String.format(Locale.of("pt", "BR"), "%.1f", segundos) + " s.");
            } catch (DadosInvalidosException | LimiteDePerguntasExcedidoException
                     | NenhumWorkerDisponivelException e) {
                envio.enviar(Map.of("tipo", "erro", "mensagem", e.getMessage()));
            } catch (PersistenciaException e) {
                System.err.println("Erro de banco: " + e.getMessage());
                envio.enviar(Map.of("tipo", "erro", "mensagem", "Erro ao salvar a pergunta. Avise o administrador."));
            }
        }
    }
}
