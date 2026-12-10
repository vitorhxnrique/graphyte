package view;

import bo.PedidoBO;
import bo.UsuarioBO;
import com.sun.net.httpserver.HttpExchange;
import exception.GraphyteException;
import vo.Usuario;

import java.io.IOException;
import java.util.Map;

public class ManipuladorSessao extends ManipuladorBase {
    private final UsuarioBO usuarioBO;
    private final PedidoBO pedidoBO;

    public ManipuladorSessao(Sessoes sessoes, UsuarioBO usuarioBO, PedidoBO pedidoBO) {
        super(sessoes, usuarioBO);
        this.usuarioBO = usuarioBO;
        this.pedidoBO = pedidoBO;
    }

    private record Login(String login, String senha) {
    }

    @Override
    protected void tratar(HttpExchange troca) throws IOException, GraphyteException {
        String rota = troca.getRequestMethod() + " " + troca.getRequestURI().getPath();
        switch (rota) {
            case "POST /api/login" -> entrar(troca);
            case "POST /api/logout" -> sair(troca);
            case "GET /api/eu" -> responderJson(troca, 200, dadosDoUsuario(usuarioLogado(troca)));
            default -> responderErro(troca, 404, "Rota não encontrada.");
        }
    }

    private void entrar(HttpExchange troca) throws IOException, GraphyteException {
        Login dados = converter(lerCorpo(troca), Login.class);
        Usuario usuario = usuarioBO.autenticar(dados.login(), dados.senha());
        String token = getSessoes().criar(usuario.getId());
        troca.getResponseHeaders().add("Set-Cookie",
                Sessoes.NOME_COOKIE + "=" + token + "; Path=/; HttpOnly; SameSite=Strict");
        responderJson(troca, 200, dadosDoUsuario(usuario));
    }

    private void sair(HttpExchange troca) throws IOException {
        getSessoes().encerrar(troca);
        troca.getResponseHeaders().add("Set-Cookie",
                Sessoes.NOME_COOKIE + "=; Path=/; HttpOnly; SameSite=Strict; Max-Age=0");
        responderJson(troca, 200, Map.of("ok", true));
    }

    private Map<String, Object> dadosDoUsuario(Usuario usuario) throws GraphyteException {
        Map<String, Object> json = ConversorJson.usuario(usuario);
        json.put("perguntasHoje", pedidoBO.perguntasFeitasHoje(usuario));
        json.put("modelo", pedidoBO.getModelo());
        json.put("podePensar", pedidoBO.podePensar());
        return json;
    }
}
