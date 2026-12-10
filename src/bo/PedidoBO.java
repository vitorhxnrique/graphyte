package bo;

import dao.PedidoDAO;
import exception.AcessoNegadoException;
import exception.ConversaNaoEncontradaException;
import exception.DadosInvalidosException;
import exception.LimiteDePerguntasExcedidoException;
import exception.NenhumWorkerDisponivelException;
import exception.PersistenciaException;
import vo.Conversa;
import vo.Pedido;
import vo.Usuario;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PedidoBO {
    public static final int QUANTIDADE_DE_RECENTES = 30;

    private final PedidoDAO pedidoDAO;
    private final ConversaBO conversaBO;
    private final Coordenador coordenador;
    private final Map<Long, Integer> perguntasDoDia = new HashMap<>();
    private LocalDate diaDaContagem = LocalDate.now();

    public PedidoBO(PedidoDAO pedidoDAO, ConversaBO conversaBO, Coordenador coordenador) {
        this.pedidoDAO = pedidoDAO;
        this.conversaBO = conversaBO;
        this.coordenador = coordenador;
    }

    public Pedido perguntar(Usuario autor, Long conversaId, String pergunta, boolean pensar,
                            OuvinteDeResposta ouvinte)
            throws ConversaNaoEncontradaException, DadosInvalidosException, LimiteDePerguntasExcedidoException,
            NenhumWorkerDisponivelException, PersistenciaException {
        Conversa conversa = conversaBO.abrirOuCriar(autor, conversaId, pergunta);
        Pedido pedido = new Pedido(pergunta, conversa, pensar, conversaBO.lembrar(conversa));
        reservarPergunta(autor);
        boolean respondido = false;
        try {
            conversaBO.registrarUso(conversa);
            pedidoDAO.inserir(pedido);
            ouvinte.conversaDefinida(conversa);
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
            feitas = pedidoDAO.contarRespondidosNoDia(usuario.getId(), hoje);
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

    public List<Pedido> recentes(Usuario solicitante) throws AcessoNegadoException, PersistenciaException {
        Permissoes.exigirPainel(solicitante);
        return pedidoDAO.listarRecentes(QUANTIDADE_DE_RECENTES);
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
