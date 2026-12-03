package balanceamento;

import vo.Worker;

import java.util.List;
import java.util.Optional;

public class RoundRobin implements EstrategiaBalanceamento {
    private int proximo = 0;

    @Override
    public synchronized Optional<Worker> escolher(List<Worker> workers) {
        List<Worker> disponiveis = workers.stream().filter(Worker::estaDisponivel).toList();
        if (disponiveis.isEmpty()) {
            return Optional.empty();
        }
        Worker escolhido = disponiveis.get(proximo % disponiveis.size());
        proximo = (proximo + 1) % disponiveis.size();
        return Optional.of(escolhido);
    }

    @Override
    public String getNome() {
        return "Round robin (revezamento)";
    }
}
