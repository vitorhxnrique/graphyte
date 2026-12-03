package view;

import bo.ObservadorDeWorker;
import vo.Worker;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

public class RegistroDeEventos implements ObservadorDeWorker {
    private static final int MAXIMO_DE_EVENTOS = 50;
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final Deque<String> eventos = new ArrayDeque<>();

    @Override
    public void workerFicouOnline(Worker worker) {
        registrar(worker.getNome() + " ficou online.");
    }

    @Override
    public void workerFicouOffline(Worker worker, String motivo) {
        registrar(worker.getNome() + " ficou offline: " + motivo);
    }

    public synchronized void registrar(String mensagem) {
        String linha = LocalTime.now().format(HORA) + "  " + mensagem;
        eventos.addFirst(linha);
        if (eventos.size() > MAXIMO_DE_EVENTOS) {
            eventos.removeLast();
        }
        System.out.println(linha);
    }

    public synchronized List<String> listar() {
        return List.copyOf(eventos);
    }
}
