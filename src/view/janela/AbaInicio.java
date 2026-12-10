package view.janela;

import exception.GraphyteException;
import view.Servicos;
import vo.SituacaoDosComputadores;

import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.List;
import java.util.Locale;

public class AbaInicio extends Aba {
    private static final Locale BRASIL = Locale.of("pt", "BR");

    private final Servicos servicos;
    private final JLabel computadores = valor();
    private final JLabel fila = valor();
    private final JLabel respostas = valor();
    private final JLabel tempoMedio = valor();
    private final JTextArea eventos = new JTextArea();
    private final JComboBox<Opcao<String>> modelos = new JComboBox<>();
    private boolean montandoModelos;

    public AbaInicio(Servicos servicos, List<String> enderecos) {
        super("início");
        this.servicos = servicos;

        JPanel numeros = new JPanel(new GridLayout(1, 4, 12, 0));
        numeros.setOpaque(false);
        numeros.add(cartao("PCs online", computadores));
        numeros.add(cartao("na fila", fila));
        numeros.add(cartao("respostas", respostas));
        numeros.add(cartao("tempo médio", tempoMedio));

        JPanel topo = new JPanel(new BorderLayout(0, 14));
        topo.setOpaque(false);
        topo.add(criarEnderecos(enderecos), BorderLayout.NORTH);
        topo.add(criarEscolhaDeModelo(), BorderLayout.CENTER);
        topo.add(numeros, BorderLayout.SOUTH);
        add(topo, BorderLayout.NORTH);

        eventos.setEditable(false);
        eventos.setLineWrap(true);
        eventos.setWrapStyleWord(true);
        JPanel acontecimentos = new JPanel(new BorderLayout(0, 8));
        acontecimentos.setOpaque(false);
        acontecimentos.add(Estilo.texto("o que está acontecendo", true, 15, Estilo.TEXTO), BorderLayout.NORTH);
        acontecimentos.add(new JScrollPane(eventos), BorderLayout.CENTER);
        add(acontecimentos, BorderLayout.CENTER);
    }

    @Override
    protected void carregar() throws GraphyteException {
        SituacaoDosComputadores situacao = servicos.coordenador().obterSituacao(servicos.administrador());
        computadores.setText(situacao.workersOnline() + " de " + situacao.workers().size());
        fila.setText(String.valueOf(situacao.pedidosNaFila()));
        respostas.setText(String.valueOf(situacao.totalRespostas()));
        tempoMedio.setText(String.format(BRASIL, "%.1f s", situacao.tempoMedioSegundos()));

        montarModelos(situacao);

        String texto = String.join("\n", servicos.eventos().listar());
        if (!texto.equals(eventos.getText())) {
            eventos.setText(texto);
            eventos.setCaretPosition(0);
        }
    }

    private JPanel criarEscolhaDeModelo() {
        modelos.addActionListener(evento -> trocarModelo());
        JPanel cartao = Estilo.cartao(new BorderLayout(18, 0));
        cartao.add(Estilo.texto("modelo da IA", true, 15, Estilo.TEXTO), BorderLayout.WEST);
        cartao.add(modelos, BorderLayout.CENTER);
        return cartao;
    }

    private void montarModelos(SituacaoDosComputadores situacao) {
        if (modelos.isPopupVisible()) {
            return;
        }
        montandoModelos = true;
        modelos.removeAllItems();
        situacao.pcsPorModelo().forEach((modelo, computadores) -> {
            Opcao<String> opcao = new Opcao<>(modelo,
                    modelo + "  (" + computadores + " de " + situacao.workersAtivos() + " PCs)");
            modelos.addItem(opcao);
            if (modelo.equals(situacao.modelo())) {
                modelos.setSelectedItem(opcao);
            }
        });
        montandoModelos = false;
    }

    private void trocarModelo() {
        String modelo = Formulario.escolhido(modelos);
        if (montandoModelos || modelo == null) {
            return;
        }
        try {
            SituacaoDosComputadores situacao = servicos.coordenador().obterSituacao(servicos.administrador());
            if (!modelo.equals(situacao.modelo()) && confirmarTroca(modelo, situacao)) {
                servicos.modelos().escolher(servicos.administrador(), modelo);
                servicos.eventos().registrar("Modelo da IA trocado para " + modelo + ".");
            }
        } catch (GraphyteException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Não foi possível trocar o modelo",
                    JOptionPane.ERROR_MESSAGE);
        }
        atualizar();
    }

    private boolean confirmarTroca(String modelo, SituacaoDosComputadores situacao) {
        int comModelo = situacao.pcsPorModelo().getOrDefault(modelo, 0);
        if (comModelo == situacao.workersAtivos()) {
            return true;
        }
        Object[] opcoes = {"trocar", "cancelar"};
        return JOptionPane.showOptionDialog(this, "PCs com o modelo " + modelo + ": " + comModelo + " de "
                        + situacao.workersAtivos() + ".\nOs outros ficam parados até baixar esse modelo.",
                "Trocar o modelo", JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, opcoes,
                opcoes[1]) == 0;
    }

    private static JPanel criarEnderecos(List<String> enderecos) {
        JPanel cartao = Estilo.cartao(null);
        cartao.setLayout(new BoxLayout(cartao, BoxLayout.Y_AXIS));
        if (enderecos.isEmpty()) {
            cartao.add(Estilo.texto("Este PC não está conectado em nenhuma rede.", true, 15, Estilo.VERMELHO));
            return cartao;
        }
        cartao.add(Estilo.texto("para fazer perguntas, abra no navegador do celular, na mesma rede:",
                false, 13, Estilo.CINZA));
        for (String endereco : enderecos) {
            cartao.add(Estilo.texto(endereco, true, 26, Estilo.TEXTO));
        }
        return cartao;
    }

    private static JPanel cartao(String rotulo, JComponent valor) {
        JPanel cartao = Estilo.cartao(new BorderLayout(0, 4));
        cartao.add(Estilo.texto(rotulo, false, 13, Estilo.CINZA), BorderLayout.NORTH);
        cartao.add(valor, BorderLayout.CENTER);
        return cartao;
    }

    private static JLabel valor() {
        return Estilo.texto("—", true, 24, Estilo.TEXTO);
    }
}
