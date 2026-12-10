package bo;

import dao.ConversaDAO;
import dao.PedidoDAO;
import exception.ConversaNaoEncontradaException;
import exception.DadosInvalidosException;
import exception.PersistenciaException;
import vo.Conversa;
import vo.Mensagem;
import vo.Pedido;
import vo.Usuario;

import java.util.LinkedList;
import java.util.List;

public class ConversaBO {
    public static final int PERGUNTAS_LEMBRADAS = 10;
    public static final int LETRAS_LEMBRADAS = 6000;
    public static final int LETRAS_POR_MENSAGEM = 2000;

    private final ConversaDAO conversaDAO;
    private final PedidoDAO pedidoDAO;

    public ConversaBO(ConversaDAO conversaDAO, PedidoDAO pedidoDAO) {
        this.conversaDAO = conversaDAO;
        this.pedidoDAO = pedidoDAO;
    }

    public List<Conversa> listar(Usuario dono) throws PersistenciaException {
        return conversaDAO.listarPorDono(dono.getId());
    }

    public List<Pedido> listarPedidos(Usuario dono, Long id)
            throws ConversaNaoEncontradaException, PersistenciaException {
        return pedidoDAO.listarPorConversa(abrir(dono, id).getId());
    }

    public void apagar(Usuario dono, Long id) throws ConversaNaoEncontradaException, PersistenciaException {
        Conversa conversa = abrir(dono, id);
        pedidoDAO.apagarDaConversa(conversa.getId());
        conversaDAO.remover(conversa.getId());
    }

    public Conversa abrirOuCriar(Usuario dono, Long id, String pergunta)
            throws ConversaNaoEncontradaException, DadosInvalidosException, PersistenciaException {
        return id == null ? new Conversa(dono, pergunta) : abrir(dono, id);
    }

    public void registrarUso(Conversa conversa) throws PersistenciaException {
        conversa.registrarUso();
        if (conversa.getId() == null) {
            conversaDAO.inserir(conversa);
        } else {
            conversaDAO.atualizar(conversa);
        }
    }

    public List<Mensagem> lembrar(Conversa conversa) throws PersistenciaException {
        LinkedList<Mensagem> memoria = new LinkedList<>();
        if (conversa.getId() == null) {
            return memoria;
        }
        int letras = 0;
        for (Pedido pedido : pedidoDAO.listarUltimosRespondidos(conversa.getId(), PERGUNTAS_LEMBRADAS)) {
            String pergunta = encurtar(pedido.getPergunta());
            String resposta = encurtar(pedido.getResposta());
            letras += pergunta.length() + resposta.length();
            if (letras > LETRAS_LEMBRADAS) {
                break;
            }
            memoria.addFirst(new Mensagem(Mensagem.Autor.IA, resposta));
            memoria.addFirst(new Mensagem(Mensagem.Autor.PESSOA, pergunta));
        }
        return memoria;
    }

    private Conversa abrir(Usuario dono, Long id) throws ConversaNaoEncontradaException, PersistenciaException {
        return conversaDAO.buscarPorId(id)
                .filter(conversa -> conversa.pertenceA(dono))
                .orElseThrow(ConversaNaoEncontradaException::new);
    }

    private static String encurtar(String texto) {
        return texto.length() <= LETRAS_POR_MENSAGEM ? texto : texto.substring(0, LETRAS_POR_MENSAGEM - 1) + "…";
    }
}
