package view;

import vo.Conversa;
import vo.Pedido;
import vo.Usuario;

import java.time.Duration;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

final class ConversorJson {
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private ConversorJson() {
    }

    static Map<String, Object> usuario(Usuario usuario) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("id", usuario.getId());
        json.put("nome", usuario.getNome());
        json.put("login", usuario.getLogin());
        json.put("tipo", usuario.getTipo().name());
        json.put("limiteDiario", usuario.getLimiteDiario() == Usuario.SEM_LIMITE ? null : usuario.getLimiteDiario());
        return json;
    }

    static Map<String, Object> conversa(Conversa conversa) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("id", conversa.getId());
        json.put("titulo", conversa.getTitulo());
        return json;
    }

    static Map<String, Object> pedido(Pedido pedido) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("id", pedido.getId());
        json.put("pergunta", pedido.getPergunta());
        json.put("resposta", pedido.getResposta());
        json.put("erro", pedido.getMensagemErro());
        json.put("status", pedido.getStatus().name());
        json.put("autor", pedido.getAutor().getNome());
        json.put("autorLogin", pedido.getAutor().getLogin());
        json.put("worker", pedido.getWorker() == null ? null : pedido.getWorker().getNome());
        json.put("criadoEm", pedido.getCriadoEm().format(DATA_HORA));
        if (pedido.getConcluidoEm() != null) {
            json.put("segundos", segundos(pedido));
        }
        return json;
    }

    static double segundos(Pedido pedido) {
        long milissegundos = Duration.between(pedido.getCriadoEm(), pedido.getConcluidoEm()).toMillis();
        return Math.round(milissegundos / 100.0) / 10.0;
    }
}
