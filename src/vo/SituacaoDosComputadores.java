package vo;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

public record SituacaoDosComputadores(
        List<Worker> workers,
        Map<Long, String> motivosOffline,
        SortedMap<String, Integer> pcsPorModelo,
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
        pcsPorModelo = Collections.unmodifiableSortedMap(new TreeMap<>(pcsPorModelo));
    }

    public long workersOnline() {
        return workers.stream().filter(Worker::estaDisponivel).count();
    }

    public long workersAtivos() {
        return workers.stream().filter(Worker::isAtivo).count();
    }
}
