package bo;

import exception.AcessoNegadoException;
import vo.Usuario;

final class Permissoes {

    private Permissoes() {
    }

    static void exigirPainel(Usuario usuario) throws AcessoNegadoException {
        if (usuario == null || !usuario.podeAcessarPainel()) {
            throw new AcessoNegadoException("Apenas professores e administradores podem ver o painel.");
        }
    }

    static void exigirGerenciamento(Usuario usuario) throws AcessoNegadoException {
        if (usuario == null || !usuario.podeGerenciarCadastros()) {
            throw new AcessoNegadoException("Apenas administradores podem alterar cadastros.");
        }
    }
}
