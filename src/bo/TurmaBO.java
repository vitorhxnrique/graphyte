package bo;

import dao.TurmaDAO;
import dao.UsuarioDAO;
import exception.AcessoNegadoException;
import exception.DadosInvalidosException;
import exception.PersistenciaException;
import exception.RegistroNaoEncontradoException;
import vo.Turma;
import vo.Usuario;

import java.util.List;

public class TurmaBO {
    private final TurmaDAO turmaDAO;
    private final UsuarioDAO usuarioDAO;

    public TurmaBO(TurmaDAO turmaDAO, UsuarioDAO usuarioDAO) {
        this.turmaDAO = turmaDAO;
        this.usuarioDAO = usuarioDAO;
    }

    public List<Turma> listar(Usuario solicitante) throws AcessoNegadoException, PersistenciaException {
        Permissoes.exigirPainel(solicitante);
        return turmaDAO.listarTodos();
    }

    public Turma cadastrar(Usuario solicitante, String nome, Integer anoLetivo)
            throws AcessoNegadoException, DadosInvalidosException, PersistenciaException {
        Permissoes.exigirGerenciamento(solicitante);
        Turma turma = new Turma(nome, exigirAno(anoLetivo));
        exigirNomeLivre(turma, null);
        return turmaDAO.inserir(turma);
    }

    public Turma atualizar(Usuario solicitante, Long id, String nome, Integer anoLetivo)
            throws AcessoNegadoException, DadosInvalidosException, RegistroNaoEncontradoException,
            PersistenciaException {
        Permissoes.exigirGerenciamento(solicitante);
        Turma turma = turmaDAO.buscarPorId(id).orElseThrow(() -> new RegistroNaoEncontradoException("Turma", id));
        turma.setNome(nome);
        turma.setAnoLetivo(exigirAno(anoLetivo));
        exigirNomeLivre(turma, id);
        turmaDAO.atualizar(turma);
        return turma;
    }

    public void remover(Usuario solicitante, Long id)
            throws AcessoNegadoException, DadosInvalidosException, RegistroNaoEncontradoException,
            PersistenciaException {
        Permissoes.exigirGerenciamento(solicitante);
        long alunos = usuarioDAO.contarAlunosDaTurma(id);
        if (alunos > 0) {
            throw new DadosInvalidosException("Não é possível excluir: a turma ainda tem " + alunos + " aluno(s).");
        }
        if (!turmaDAO.remover(id)) {
            throw new RegistroNaoEncontradoException("Turma", id);
        }
    }

    private void exigirNomeLivre(Turma turma, Long idAtual) throws DadosInvalidosException, PersistenciaException {
        if (turmaDAO.existe(turma.getNome(), turma.getAnoLetivo(), idAtual)) {
            throw new DadosInvalidosException(
                    "Já existe a turma '" + turma.getNome() + "' em " + turma.getAnoLetivo() + ".");
        }
    }

    private static int exigirAno(Integer anoLetivo) throws DadosInvalidosException {
        if (anoLetivo == null) {
            throw new DadosInvalidosException("Informe o ano letivo.");
        }
        return anoLetivo;
    }
}
