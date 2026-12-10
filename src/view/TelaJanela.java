package view;

import bo.ObservadorDeWorker;
import vo.Worker;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class TelaJanela implements Tela, ObservadorDeWorker {
    private static final Color TINTA = new Color(0x1D2330);
    private static final Color AZUL = new Color(0x2F6FED);
    private static final Color VERDE = new Color(0x1F9D55);
    private static final Color VERMELHO = new Color(0xC62828);
    private static final String FONTE = Font.SANS_SERIF;

    private final JFrame janela = new JFrame("Graphyte");
    private final JLabel situacao = criarTexto("Ligando o Graphyte…", Font.BOLD, 18, TINTA);
    private final JTextArea detalhes = new JTextArea();
    private final JTextArea computadores = new JTextArea();
    private final JButton abrir = criarBotao("Abrir no navegador", AZUL);
    private final JButton desligar = criarBotao("Desligar", VERMELHO);
    private final Map<String, String> situacaoDosPcs = new TreeMap<>();
    private String enderecoLocal;

    public TelaJanela() {
        JPanel conteudo = new JPanel();
        conteudo.setLayout(new BoxLayout(conteudo, BoxLayout.Y_AXIS));
        conteudo.setBackground(Color.WHITE);
        conteudo.setBorder(BorderFactory.createEmptyBorder(24, 28, 12, 28));
        adicionar(conteudo, criarTexto("Graphyte", Font.BOLD, 30, TINTA), 12);
        adicionar(conteudo, situacao, 12);
        adicionar(conteudo, prepararArea(detalhes), 18);
        adicionar(conteudo, prepararArea(computadores), 0);
        JPanel topo = new JPanel(new BorderLayout());
        topo.setBackground(Color.WHITE);
        topo.add(conteudo, BorderLayout.NORTH);

        JPanel botoes = new JPanel();
        botoes.setBackground(Color.WHITE);
        botoes.setBorder(BorderFactory.createEmptyBorder(8, 12, 18, 12));
        botoes.add(abrir);
        botoes.add(desligar);

        abrir.setEnabled(false);
        abrir.addActionListener(evento -> abrirNavegador());
        desligar.addActionListener(evento -> System.exit(0));
        janela.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        janela.add(topo, BorderLayout.CENTER);
        janela.add(botoes, BorderLayout.SOUTH);
        janela.setResizable(false);
        janela.setSize(new Dimension(600, 520));
        janela.setLocationRelativeTo(null);
        janela.setVisible(true);
    }

    @Override
    public void mostrarNoAr(List<String> enderecos) {
        SwingUtilities.invokeLater(() -> {
            enderecoLocal = enderecos.get(enderecos.size() - 1);
            situacao.setText("● No ar");
            situacao.setForeground(VERDE);
            detalhes.setText("No celular, na mesma rede, abra:\n\n  "
                    + String.join("\n  ", enderecos.subList(0, enderecos.size() - 1)));
            abrir.setEnabled(true);
            abrirNavegador();
        });
    }

    @Override
    public void mostrarErro(String mensagem) {
        System.err.println(mensagem);
        SwingUtilities.invokeLater(() -> {
            situacao.setText("● Não foi possível ligar");
            situacao.setForeground(VERMELHO);
            detalhes.setText(mensagem);
            desligar.setText("Fechar");
        });
    }

    @Override
    public void workerFicouOnline(Worker worker) {
        atualizarComputador(worker.getNome(), "online");
    }

    @Override
    public void workerFicouOffline(Worker worker, String motivo) {
        atualizarComputador(worker.getNome(), "offline: " + motivo);
    }

    private void atualizarComputador(String nome, String novaSituacao) {
        SwingUtilities.invokeLater(() -> {
            situacaoDosPcs.put(nome, novaSituacao);
            StringBuilder texto = new StringBuilder("Computadores respondendo:\n");
            situacaoDosPcs.forEach((pc, estado) -> texto.append("\n  ").append(pc).append(" — ").append(estado));
            computadores.setText(texto.toString());
        });
    }

    private void abrirNavegador() {
        try {
            new ProcessBuilder("xdg-open", enderecoLocal).start();
        } catch (IOException e) {
            detalhes.setText("Abra no navegador deste PC: " + enderecoLocal + "\n\n" + detalhes.getText());
        }
    }

    private static void adicionar(JPanel painel, JComponent componente, int espaco) {
        componente.setAlignmentX(JComponent.LEFT_ALIGNMENT);
        painel.add(componente);
        painel.add(Box.createVerticalStrut(espaco));
    }

    private static JLabel criarTexto(String texto, int estilo, int tamanho, Color cor) {
        JLabel rotulo = new JLabel(texto);
        rotulo.setFont(new Font(FONTE, estilo, tamanho));
        rotulo.setForeground(cor);
        return rotulo;
    }

    private static JTextArea prepararArea(JTextArea area) {
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(new Font(FONTE, Font.PLAIN, 16));
        area.setForeground(TINTA);
        return area;
    }

    private static JButton criarBotao(String texto, Color cor) {
        JButton botao = new JButton(texto);
        botao.setFont(new Font(FONTE, Font.BOLD, 15));
        botao.setBackground(cor);
        botao.setForeground(Color.WHITE);
        botao.setFocusPainted(false);
        botao.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        return botao;
    }
}
