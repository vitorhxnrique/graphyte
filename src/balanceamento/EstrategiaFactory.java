package balanceamento;

import exception.DadosInvalidosException;

public final class EstrategiaFactory {

    private EstrategiaFactory() {
    }

    public static EstrategiaBalanceamento criar(String nome) throws DadosInvalidosException {
        return switch (nome) {
            case "menos-ocupado" -> new MenosOcupado();
            case "round-robin" -> new RoundRobin();
            default -> throw new DadosInvalidosException(
                    "Estratégia de balanceamento desconhecida: '" + nome + "'. Use menos-ocupado ou round-robin.");
        };
    }
}
