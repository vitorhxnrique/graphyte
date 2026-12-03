package balanceamento;

import vo.Worker;

import java.util.List;
import java.util.Optional;

public interface EstrategiaBalanceamento {

    Optional<Worker> escolher(List<Worker> workers);

    String getNome();
}
