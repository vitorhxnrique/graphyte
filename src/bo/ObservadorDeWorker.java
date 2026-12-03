package bo;

import vo.Worker;

public interface ObservadorDeWorker {

    void workerFicouOnline(Worker worker);

    void workerFicouOffline(Worker worker, String motivo);
}
