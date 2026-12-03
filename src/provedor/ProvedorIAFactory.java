package provedor;

import config.Configuracao;
import exception.DadosInvalidosException;

public final class ProvedorIAFactory {

    private ProvedorIAFactory() {
    }

    public static ProvedorIA criar(Configuracao configuracao) throws DadosInvalidosException {
        return switch (configuracao.getProvedor()) {
            case "ollama" -> new ProvedorOllama(configuracao.getModelo(), configuracao.getPromptSistema(),
                    configuracao.getTimeoutOllamaSegundos());
            case "simulado" -> new ProvedorSimulado(configuracao.getModelo(), configuracao.getHostsComFalhaSimulada());
            default -> throw new DadosInvalidosException(
                    "Provedor desconhecido: '" + configuracao.getProvedor() + "'. Use ollama ou simulado.");
        };
    }
}
