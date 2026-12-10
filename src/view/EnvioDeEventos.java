package view;

import bo.OuvinteDeResposta;
import com.google.gson.Gson;
import vo.Conversa;
import vo.Worker;

import java.io.IOException;
import java.io.OutputStream;
import java.util.Map;

import static java.nio.charset.StandardCharsets.UTF_8;

class EnvioDeEventos implements OuvinteDeResposta {
    private final OutputStream saida;
    private final Gson gson;
    private boolean clienteDesconectou = false;

    EnvioDeEventos(OutputStream saida, Gson gson) {
        this.saida = saida;
        this.gson = gson;
    }

    @Override
    public void conversaDefinida(Conversa conversa) {
        enviar(Map.of("tipo", "conversa", "id", conversa.getId()));
    }

    @Override
    public void atendimentoIniciado(Worker worker) {
        enviar(Map.of("tipo", "worker", "nome", worker.getNome()));
    }

    @Override
    public void trechoRecebido(String trecho) {
        enviar(Map.of("tipo", "trecho", "texto", trecho));
    }

    synchronized void enviar(Map<String, Object> evento) {
        if (clienteDesconectou) {
            return;
        }
        try {
            saida.write((gson.toJson(evento) + "\n").getBytes(UTF_8));
            saida.flush();
        } catch (IOException e) {
            clienteDesconectou = true;
        }
    }
}
