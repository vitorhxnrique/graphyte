package view.janela;

import exception.GraphyteException;
import view.Servicos;
import vo.Pedido;
import vo.StatusPedido;

import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.Color;
import java.time.Duration;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public class AbaPerguntas extends AbaTabela<Pedido> {
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM HH:mm");
    private static final Locale BRASIL = Locale.of("pt", "BR");
    private static final int COLUNA_SITUACAO = 4;

    private final Servicos servicos;

    public AbaPerguntas(Servicos servicos) {
        super("Perguntas", "Quando", "Quem", "Pergunta", "Respondida por", "Situação");
        this.servicos = servicos;
        adicionarBotaoDoItem(Estilo.botaoPrincipal("Ver resposta"), this::abrir);
        definirLarguras(100, 120, 360, 120, 120);
    }

    @Override
    protected List<Pedido> buscar() throws GraphyteException {
        return servicos.pedidos().recentes(servicos.administrador());
    }

    @Override
    protected Object[] montarLinha(Pedido pedido) {
        return new Object[]{pedido.getCriadoEm().format(DATA_HORA), pedido.getAutor().getNome(),
                pedido.getPergunta(), pedido.getWorker() == null ? "—" : pedido.getWorker().getNome(),
                descreverSituacao(pedido)};
    }

    @Override
    protected Color getCor(Pedido pedido, int coluna) {
        if (coluna != COLUNA_SITUACAO) {
            return super.getCor(pedido, coluna);
        }
        return switch (pedido.getStatus()) {
            case CONCLUIDO -> Estilo.VERDE;
            case ERRO -> Estilo.VERMELHO;
            default -> Estilo.TINTA_SUAVE;
        };
    }

    @Override
    protected void abrir(Pedido pedido) {
        String resposta = switch (pedido.getStatus()) {
            case CONCLUIDO -> pedido.getResposta();
            case ERRO -> "Erro: " + pedido.getMensagemErro();
            default -> "Ainda não foi respondida.";
        };
        JTextArea texto = new JTextArea("PERGUNTA\n" + pedido.getPergunta() + "\n\nRESPOSTA\n" + resposta, 18, 48);
        texto.setEditable(false);
        texto.setLineWrap(true);
        texto.setWrapStyleWord(true);
        texto.setCaretPosition(0);
        JOptionPane.showMessageDialog(this, new JScrollPane(texto),
                "Pergunta de " + pedido.getAutor().getNome(), JOptionPane.PLAIN_MESSAGE);
    }

    private static String descreverSituacao(Pedido pedido) {
        if (pedido.getStatus() == StatusPedido.CONCLUIDO) {
            double segundos = Duration.between(pedido.getCriadoEm(), pedido.getConcluidoEm()).toMillis() / 1000.0;
            return String.format(BRASIL, "Em %.1f s", segundos);
        }
        return pedido.getStatus() == StatusPedido.ERRO ? "Erro" : "Em andamento";
    }
}
