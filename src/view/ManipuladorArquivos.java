package view;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.regex.Pattern;

import static java.nio.charset.StandardCharsets.UTF_8;

public class ManipuladorArquivos implements HttpHandler {
    private static final Pattern NOME_PERMITIDO = Pattern.compile("[a-z0-9-]+\\.(html|css|js|svg|woff2)");
    private static final Map<String, String> TIPOS = Map.of(
            "html", "text/html; charset=utf-8",
            "css", "text/css; charset=utf-8",
            "js", "text/javascript; charset=utf-8",
            "svg", "image/svg+xml",
            "woff2", "font/woff2");

    @Override
    public void handle(HttpExchange troca) throws IOException {
        try {
            String caminho = troca.getRequestURI().getPath();
            String nome = caminho.equals("/") ? "index.html" : caminho.substring(1);
            if (!troca.getRequestMethod().equals("GET") || !NOME_PERMITIDO.matcher(nome).matches()) {
                ManipuladorBase.responder(troca, 404, "text/plain; charset=utf-8", "Página não encontrada.".getBytes(UTF_8));
                return;
            }
            try (InputStream arquivo = getClass().getResourceAsStream("/web/" + nome)) {
                if (arquivo == null) {
                    ManipuladorBase.responder(troca, 404, "text/plain; charset=utf-8",
                            "Página não encontrada.".getBytes(UTF_8));
                    return;
                }
                String extensao = nome.substring(nome.lastIndexOf('.') + 1);
                ManipuladorBase.responder(troca, 200, TIPOS.get(extensao), arquivo.readAllBytes());
            }
        } finally {
            troca.close();
        }
    }
}
