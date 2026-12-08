package view;

import vo.Aluno;
import vo.Pedido;
import vo.Turma;
import vo.Usuario;
import vo.Worker;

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
        if (usuario instanceof Aluno aluno) {
            json.put("turmaId", aluno.getTurma().getId());
            json.put("turmaNome", aluno.getTurma().getNome() + " (" + aluno.getTurma().getAnoLetivo() + ")");
        }
        json.put("limiteDiario", usuario.getLimiteDiario() == Usuario.SEM_LIMITE ? null : usuario.getLimiteDiario());
        json.put("podeAcessarPainel", usuario.podeAcessarPainel());
        json.put("podeGerenciarCadastros", usuario.podeGerenciarCadastros());
        return json;
    }

    static Map<String, Object> turma(Turma turma) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("id", turma.getId());
        json.put("nome", turma.getNome());
        json.put("anoLetivo", turma.getAnoLetivo());
        return json;
    }

    static Map<String, Object> worker(Worker worker, String motivoOffline) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("id", worker.getId());
        json.put("nome", worker.getNome());
        json.put("host", worker.getHost());
        json.put("porta", worker.getPorta());
        json.put("capacidade", worker.getCapacidadeMaxima());
        json.put("url", worker.getUrlBase());
        json.put("ativo", worker.isAtivo());
        json.put("online", worker.isOnline());
        json.put("pedidosAtivos", worker.getPedidosAtivos());
        json.put("motivo", motivoOffline);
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
