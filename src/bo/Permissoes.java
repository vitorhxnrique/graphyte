package bo;

import exception.AcessoNegadoException;
import vo.Usuario;

final class Permissoes {

    private Permissoes() {
    }

    static void exigirPainel(Usuario usuario) throws AcessoNegadoException {
        if (usuario == null || !usuario.podeAcessarPainel()) {
            throw new AcessoNegadoException("Só o administrador pode gerenciar o Graphyte.");
        }
    }
}
