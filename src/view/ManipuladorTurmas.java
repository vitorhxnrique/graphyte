package view;

import bo.TurmaBO;
import bo.UsuarioBO;
import exception.GraphyteException;
import vo.Usuario;

public class ManipuladorTurmas extends ManipuladorCrud {
    private final TurmaBO turmaBO;

    public ManipuladorTurmas(Sessoes sessoes, UsuarioBO usuarioBO, TurmaBO turmaBO) {
        super("/api/turmas", sessoes, usuarioBO);
        this.turmaBO = turmaBO;
    }

    private record Formulario(String nome, Integer anoLetivo) {
    }

    @Override
    protected Object listar(Usuario usuario) throws GraphyteException {
        return turmaBO.listar(usuario).stream().map(ConversorJson::turma).toList();
    }

    @Override
    protected Object criar(Usuario usuario, String json) throws GraphyteException {
        Formulario dados = converter(json, Formulario.class);
        return ConversorJson.turma(turmaBO.cadastrar(usuario, dados.nome(), dados.anoLetivo()));
    }

    @Override
    protected Object atualizar(Usuario usuario, Long id, String json) throws GraphyteException {
        Formulario dados = converter(json, Formulario.class);
        return ConversorJson.turma(turmaBO.atualizar(usuario, id, dados.nome(), dados.anoLetivo()));
    }

    @Override
    protected void remover(Usuario usuario, Long id) throws GraphyteException {
        turmaBO.remover(usuario, id);
    }
}
