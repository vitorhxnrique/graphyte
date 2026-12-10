package bo;

import vo.Conversa;
import vo.Worker;

public interface OuvinteDeResposta {

    void conversaDefinida(Conversa conversa);

    void atendimentoIniciado(Worker worker);

    void trechoRecebido(String trecho);
}
