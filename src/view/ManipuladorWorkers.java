package view;

import bo.UsuarioBO;
import bo.WorkerBO;
import exception.GraphyteException;
import vo.Usuario;

public class ManipuladorWorkers extends ManipuladorCrud {
    private final WorkerBO workerBO;

    public ManipuladorWorkers(Sessoes sessoes, UsuarioBO usuarioBO, WorkerBO workerBO) {
        super("/api/workers", sessoes, usuarioBO);
        this.workerBO = workerBO;
    }

    private record Formulario(String nome, String host, Integer porta, Integer capacidade, Boolean ativo) {
    }

    @Override
    protected Object listar(Usuario usuario) throws GraphyteException {
        return workerBO.listar(usuario).stream().map(worker -> ConversorJson.worker(worker, null)).toList();
    }

    @Override
    protected Object criar(Usuario usuario, String json) throws GraphyteException {
        Formulario dados = converter(json, Formulario.class);
        return ConversorJson.worker(workerBO.cadastrar(usuario, dados.nome(), dados.host(), dados.porta(),
                dados.capacidade()), null);
    }

    @Override
    protected Object atualizar(Usuario usuario, Long id, String json) throws GraphyteException {
        Formulario dados = converter(json, Formulario.class);
        return ConversorJson.worker(
                workerBO.atualizar(usuario, id, dados.nome(), dados.host(), dados.porta(),
                        dados.capacidade(), dados.ativo()), null);
    }

    @Override
    protected void remover(Usuario usuario, Long id) throws GraphyteException {
        workerBO.remover(usuario, id);
    }
}
