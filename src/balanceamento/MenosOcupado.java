package balanceamento;

import vo.Worker;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public class MenosOcupado implements EstrategiaBalanceamento {

    @Override
    public Optional<Worker> escolher(List<Worker> workers) {
        return workers.stream()
                .filter(Worker::estaDisponivel)
                .min(Comparator.comparingInt(Worker::getPedidosAtivos));
    }

    @Override
    public String getNome() {
        return "Menos ocupado";
    }
}
