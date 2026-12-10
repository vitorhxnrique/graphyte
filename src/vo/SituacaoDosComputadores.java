package vo;

import java.util.List;
import java.util.Map;

public record SituacaoDosComputadores(
        List<Worker> workers,
        Map<Long, String> motivosOffline,
        int pedidosNaFila,
        String modelo,
        String provedor,
        String estrategia,
        int totalRespostas,
        int totalFalhas,
        double tempoMedioSegundos) {

    public SituacaoDosComputadores {
        workers = List.copyOf(workers);
        motivosOffline = Map.copyOf(motivosOffline);
    }

    public long workersOnline() {
        return workers.stream().filter(Worker::estaDisponivel).count();
    }
}
