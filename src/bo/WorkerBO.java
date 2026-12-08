package bo;

import dao.WorkerDAO;
import exception.AcessoNegadoException;
import exception.DadosInvalidosException;
import exception.PersistenciaException;
import exception.RegistroNaoEncontradoException;
import vo.Usuario;
import vo.Worker;

import java.util.List;

public class WorkerBO {
    private final WorkerDAO workerDAO;
    private final Coordenador coordenador;

    private final int capacidadePadrao;

    public WorkerBO(WorkerDAO workerDAO, Coordenador coordenador, int capacidadePadrao) {
        this.workerDAO = workerDAO;
        this.coordenador = coordenador;
        this.capacidadePadrao = capacidadePadrao;
    }

    public void carregarNoCoordenador() throws DadosInvalidosException, PersistenciaException {
        coordenador.sincronizar(workerDAO.listarTodos());
    }

    public List<Worker> listar(Usuario solicitante) throws AcessoNegadoException {
        Permissoes.exigirPainel(solicitante);
        return coordenador.listarWorkers();
    }

    public Worker cadastrar(Usuario solicitante, String nome, String host, Integer porta, Integer capacidade)
            throws AcessoNegadoException, DadosInvalidosException, PersistenciaException {
        Permissoes.exigirGerenciamento(solicitante);
        Worker worker = new Worker(nome, host, porta == null ? Worker.PORTA_PADRAO_OLLAMA : porta,
                capacidade == null ? capacidadePadrao : capacidade);
        exigirEnderecoLivre(worker, null);
        workerDAO.inserir(worker);
        carregarNoCoordenador();
        return worker;
    }

    public Worker atualizar(Usuario solicitante, Long id, String nome, String host, Integer porta,
                            Integer capacidade, Boolean ativo)
            throws AcessoNegadoException, DadosInvalidosException, RegistroNaoEncontradoException,
            PersistenciaException {
        Permissoes.exigirGerenciamento(solicitante);
        Worker worker = workerDAO.buscarPorId(id).orElseThrow(() -> new RegistroNaoEncontradoException("Computador", id));
        worker.setNome(nome);
        worker.setHost(host);
        worker.setPorta(porta == null ? Worker.PORTA_PADRAO_OLLAMA : porta);
        if (capacidade != null) {
            worker.setCapacidadeMaxima(capacidade);
        }
        if (ativo == null || ativo) {
            worker.ativar();
        } else {
            worker.desativar();
        }
        exigirEnderecoLivre(worker, id);
        workerDAO.atualizar(worker);
        carregarNoCoordenador();
        return worker;
    }

    public void remover(Usuario solicitante, Long id)
            throws AcessoNegadoException, DadosInvalidosException, RegistroNaoEncontradoException,
            PersistenciaException {
        Permissoes.exigirGerenciamento(solicitante);
        if (!workerDAO.remover(id)) {
            throw new RegistroNaoEncontradoException("Computador", id);
        }
        carregarNoCoordenador();
    }

    private void exigirEnderecoLivre(Worker worker, Long idAtual) throws DadosInvalidosException, PersistenciaException {
        if (workerDAO.existeEndereco(worker.getHost(), worker.getPorta(), idAtual)) {
            throw new DadosInvalidosException("Já existe um computador cadastrado em " + worker.getUrlBase() + ".");
        }
    }
}
