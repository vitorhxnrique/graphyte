package view;

import com.sun.net.httpserver.HttpExchange;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class Sessoes {
    public static final String NOME_COOKIE = "graphyte_sessao";

    private final Map<String, Long> usuarioPorToken = new ConcurrentHashMap<>();
    private final SecureRandom aleatorio = new SecureRandom();

    public String criar(Long usuarioId) {
        byte[] bytes = new byte[24];
        aleatorio.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        usuarioPorToken.put(token, usuarioId);
        return token;
    }

    public Optional<Long> usuarioDaRequisicao(HttpExchange troca) {
        return tokenDaRequisicao(troca).map(usuarioPorToken::get);
    }

    public void encerrar(HttpExchange troca) {
        tokenDaRequisicao(troca).ifPresent(usuarioPorToken::remove);
    }

    private static Optional<String> tokenDaRequisicao(HttpExchange troca) {
        for (String cabecalho : troca.getRequestHeaders().getOrDefault("Cookie", List.of())) {
            for (String cookie : cabecalho.split(";")) {
                String limpo = cookie.strip();
                if (limpo.startsWith(NOME_COOKIE + "=")) {
                    return Optional.of(limpo.substring(NOME_COOKIE.length() + 1));
                }
            }
        }
        return Optional.empty();
    }
}
