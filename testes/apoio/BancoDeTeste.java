package apoio;

import config.ConexaoBanco;
import config.InicializadorBanco;
import exception.PersistenciaException;

import java.util.UUID;

public final class BancoDeTeste {

    private BancoDeTeste() {
    }

    public static ConexaoBanco criar() throws PersistenciaException {
        String url = "jdbc:h2:mem:" + UUID.randomUUID()
                + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1";
        ConexaoBanco conexao = new ConexaoBanco(url, "sa", "");
        new InicializadorBanco(conexao).criarTabelas();
        return conexao;
    }
}
