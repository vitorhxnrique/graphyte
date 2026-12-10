package bo;

import dao.PedidoDAO;
import exception.AcessoNegadoException;
import exception.DadosInvalidosException;
import exception.LimiteDePerguntasExcedidoException;
import exception.NenhumWorkerDisponivelException;
import exception.PersistenciaException;
import vo.Pedido;
import vo.Usuario;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PedidoBO {
    public static final int TAMANHO_HISTORICO = 30;

    private final PedidoDAO pedidoDAO;
    private final Coordenador coordenador;
    private final Map<Long, Integer> perguntasDoDia = new HashMap<>();
    private LocalDate diaDaContagem = LocalDate.now();

    public PedidoBO(PedidoDAO pedidoDAO, Coordenador coordenador) {
        this.pedidoDAO = pedidoDAO;
        this.coordenador = coordenador;
    }

    public Pedido perguntar(Usuario autor, String pergunta, boolean pensar, OuvinteDeResposta ouvinte)
            throws DadosInvalidosException, LimiteDePerguntasExcedidoException, NenhumWorkerDisponivelException,
            PersistenciaException {
        Pedido pedido = new Pedido(pergunta, autor, pensar);
        reservarPergunta(autor);
        boolean respondido = false;
        try {
            pedidoDAO.inserir(pedido);
            coordenador.atender(pedido, ouvinte);
            respondido = true;
            pedidoDAO.atualizar(pedido);
            return pedido;
        } catch (NenhumWorkerDisponivelException e) {
            pedido.registrarFalha(e.getMessage());
            pedidoDAO.atualizar(pedido);
            throw e;
        } finally {
            if (!respondido) {
                devolverPergunta(autor);
            }
        }
    }

    public synchronized int perguntasFeitasHoje(Usuario usuario) throws PersistenciaException {
        LocalDate hoje = LocalDate.now();
        if (!hoje.equals(diaDaContagem)) {
            perguntasDoDia.clear();
            diaDaContagem = hoje;
        }
        Integer feitas = perguntasDoDia.get(usuario.getId());
        if (feitas == null) {
            feitas = pedidoDAO.contarConcluidosNoDia(usuario.getId(), hoje);
            perguntasDoDia.put(usuario.getId(), feitas);
        }
        return feitas;
    }

    public String getModelo() {
        return coordenador.getModelo();
    }

    public boolean podePensar() {
        return coordenador.modeloSabePensar();
    }

    public List<Pedido> historico(Usuario usuario) throws PersistenciaException {
        return pedidoDAO.listarPorAutor(usuario.getId(), TAMANHO_HISTORICO);
    }

    public List<Pedido> recentes(Usuario solicitante) throws AcessoNegadoException, PersistenciaException {
        Permissoes.exigirPainel(solicitante);
        return pedidoDAO.listarRecentes(TAMANHO_HISTORICO);
    }

    private synchronized void reservarPergunta(Usuario autor)
            throws LimiteDePerguntasExcedidoException, PersistenciaException {
        int feitas = perguntasFeitasHoje(autor);
        if (!autor.podePerguntar(feitas)) {
            throw new LimiteDePerguntasExcedidoException(autor.getLimiteDiario());
        }
        perguntasDoDia.put(autor.getId(), feitas + 1);
    }

    private synchronized void devolverPergunta(Usuario autor) {
        perguntasDoDia.computeIfPresent(autor.getId(), (id, feitas) -> Math.max(0, feitas - 1));
    }
}
