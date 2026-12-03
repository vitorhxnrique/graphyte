package view;

import bo.UsuarioBO;
import exception.GraphyteException;
import vo.Usuario;

public class ManipuladorUsuarios extends ManipuladorCrud {
    private final UsuarioBO usuarioBO;

    public ManipuladorUsuarios(Sessoes sessoes, UsuarioBO usuarioBO) {
        super("/api/usuarios", sessoes, usuarioBO);
        this.usuarioBO = usuarioBO;
    }

    private record Formulario(String tipo, String nome, String login, String senha, Long turmaId) {
    }

    @Override
    protected Object listar(Usuario usuario) throws GraphyteException {
        return usuarioBO.listar(usuario).stream().map(ConversorJson::usuario).toList();
    }

    @Override
    protected Object criar(Usuario usuario, String json) throws GraphyteException {
        Formulario dados = converter(json, Formulario.class);
        return ConversorJson.usuario(usuarioBO.cadastrar(usuario, dados.tipo(), dados.nome(), dados.login(),
                dados.senha(), dados.turmaId()));
    }

    @Override
    protected Object atualizar(Usuario usuario, Long id, String json) throws GraphyteException {
        Formulario dados = converter(json, Formulario.class);
        return ConversorJson.usuario(usuarioBO.atualizar(usuario, id, dados.nome(), dados.login(), dados.senha(),
                dados.turmaId()));
    }

    @Override
    protected void remover(Usuario usuario, Long id) throws GraphyteException {
        usuarioBO.remover(usuario, id);
    }
}
