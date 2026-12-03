package view;

import bo.UsuarioBO;
import com.sun.net.httpserver.HttpExchange;
import exception.DadosInvalidosException;
import exception.GraphyteException;
import vo.Usuario;

import java.io.IOException;
import java.util.Map;

public abstract class ManipuladorCrud extends ManipuladorBase {
    private final String caminhoBase;

    protected ManipuladorCrud(String caminhoBase, Sessoes sessoes, UsuarioBO usuarioBO) {
        super(sessoes, usuarioBO);
        this.caminhoBase = caminhoBase;
    }

    protected abstract Object listar(Usuario usuario) throws GraphyteException;

    protected abstract Object criar(Usuario usuario, String json) throws GraphyteException;

    protected abstract Object atualizar(Usuario usuario, Long id, String json) throws GraphyteException;

    protected abstract void remover(Usuario usuario, Long id) throws GraphyteException;

    @Override
    protected final void tratar(HttpExchange troca) throws IOException, GraphyteException {
        Usuario usuario = usuarioLogado(troca);
        Long id = idNoCaminho(troca);
        String metodo = troca.getRequestMethod();
        if (id == null && metodo.equals("GET")) {
            responderJson(troca, 200, listar(usuario));
        } else if (id == null && metodo.equals("POST")) {
            responderJson(troca, 201, criar(usuario, lerCorpo(troca)));
        } else if (id != null && metodo.equals("PUT")) {
            responderJson(troca, 200, atualizar(usuario, id, lerCorpo(troca)));
        } else if (id != null && metodo.equals("DELETE")) {
            remover(usuario, id);
            responderJson(troca, 200, Map.of("ok", true));
        } else {
            responderErro(troca, 405, "Operação não permitida.");
        }
    }

    private Long idNoCaminho(HttpExchange troca) throws DadosInvalidosException {
        String caminho = troca.getRequestURI().getPath();
        String resto = caminho.substring(Math.min(caminho.length(), caminhoBase.length())).replace("/", "");
        if (resto.isEmpty()) {
            return null;
        }
        try {
            return Long.parseLong(resto);
        } catch (NumberFormatException e) {
            throw new DadosInvalidosException("Id inválido: " + resto);
        }
    }
}
