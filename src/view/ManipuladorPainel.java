package view;

import bo.Coordenador;
import bo.PedidoBO;
import bo.UsuarioBO;
import com.sun.net.httpserver.HttpExchange;
import exception.GraphyteException;
import vo.SituacaoDoLaboratorio;
import vo.Usuario;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

public class ManipuladorPainel extends ManipuladorBase {
    private final Coordenador coordenador;
    private final PedidoBO pedidoBO;
    private final RegistroDeEventos eventos;

    public ManipuladorPainel(Sessoes sessoes, UsuarioBO usuarioBO, Coordenador coordenador, PedidoBO pedidoBO,
                             RegistroDeEventos eventos) {
        super(sessoes, usuarioBO);
        this.coordenador = coordenador;
        this.pedidoBO = pedidoBO;
        this.eventos = eventos;
    }

    @Override
    protected void tratar(HttpExchange troca) throws IOException, GraphyteException {
        if (!troca.getRequestMethod().equals("GET")) {
            responderErro(troca, 405, "Use GET.");
            return;
        }
        Usuario usuario = usuarioLogado(troca);
        SituacaoDoLaboratorio situacao = coordenador.obterSituacao(usuario);

        Map<String, Object> json = new LinkedHashMap<>();
        json.put("workers", situacao.workers().stream()
                .map(worker -> ConversorJson.worker(worker, situacao.motivosOffline().get(worker.getId())))
                .toList());
        json.put("workersOnline", situacao.workersOnline());
        json.put("pedidosNaFila", situacao.pedidosNaFila());
        json.put("capacidadePorWorker", situacao.capacidadePorWorker());
        json.put("modelo", situacao.modelo());
        json.put("provedor", situacao.provedor());
        json.put("estrategia", situacao.estrategia());
        json.put("totalRespostas", situacao.totalRespostas());
        json.put("totalFalhas", situacao.totalFalhas());
        json.put("tempoMedioSegundos", Math.round(situacao.tempoMedioSegundos() * 10) / 10.0);
        json.put("eventos", eventos.listar());
        json.put("pedidos", pedidoBO.recentes(usuario).stream().map(ConversorJson::pedido).toList());
        responderJson(troca, 200, json);
    }
}
