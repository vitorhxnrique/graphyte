package provedor;

import exception.FalhaNoProvedorException;
import vo.Worker;

import java.util.Set;
import java.util.function.Consumer;

public interface ProvedorIA {

    String responder(Worker worker, String pergunta, boolean pensar, Consumer<String> aoReceberTrecho) throws FalhaNoProvedorException;

    Set<String> listarModelos(Worker worker) throws FalhaNoProvedorException;

    String getModelo();

    void setModelo(String modelo);

    boolean sabePensar();

    String getNome();

    int getTotalRespostas();

    int getTotalFalhas();

    double getTempoMedioSegundos();
}
