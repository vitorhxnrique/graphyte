package view;

import bo.ConversaBO;
import bo.UsuarioBO;
import com.sun.net.httpserver.HttpExchange;
import exception.ConversaNaoEncontradaException;
import exception.GraphyteException;
import vo.Usuario;

import java.io.IOException;
import java.util.Map;

public class ManipuladorConversas extends ManipuladorBase {
    public static final String ROTA = "/api/conversas";

    private final ConversaBO conversaBO;

    public ManipuladorConversas(Sessoes sessoes, UsuarioBO usuarioBO, ConversaBO conversaBO) {
        super(sessoes, usuarioBO);
        this.conversaBO = conversaBO;
    }

    @Override
    protected void tratar(HttpExchange troca) throws IOException, GraphyteException {
        Usuario usuario = usuarioLogado(troca);
        String metodo = troca.getRequestMethod();
        String caminho = troca.getRequestURI().getPath();
        if (metodo.equals("GET") && caminho.equals(ROTA)) {
            responderJson(troca, 200, conversaBO.listar(usuario).stream().map(ConversorJson::conversa).toList());
        } else if (metodo.equals("GET")) {
            responderJson(troca, 200, conversaBO.listarPedidos(usuario, lerId(caminho)).stream()
                    .map(ConversorJson::pedido).toList());
        } else if (metodo.equals("DELETE")) {
            conversaBO.apagar(usuario, lerId(caminho));
            responderJson(troca, 200, Map.of("ok", true));
        } else {
            responderErro(troca, 404, "Rota não encontrada.");
        }
    }

    private static Long lerId(String caminho) throws ConversaNaoEncontradaException {
        try {
            return Long.valueOf(caminho.substring(ROTA.length()).replaceFirst("^/", ""));
        } catch (NumberFormatException e) {
            throw new ConversaNaoEncontradaException();
        }
    }
}
