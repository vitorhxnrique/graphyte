package view.janela;

import bo.ObservadorDeWorker;
import view.Servicos;
import view.Tela;
import vo.Worker;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.util.List;

public class TelaJanela implements Tela, ObservadorDeWorker {
    private static final int INTERVALO_ATUALIZACAO = 3000;

    private final JFrame janela;
    private final JLabel situacao = Estilo.texto("Ligando…", Font.BOLD, 15, Estilo.AZUL_CLARO);
    private final JTextArea mensagem;
    private final JTabbedPane abas;
    private final JButton abrirSite;
    private final JButton desligar;
    private String enderecoLocal;

    public TelaJanela() {
        Estilo.aplicar();
        janela = new JFrame("Graphyte");
        mensagem = new JTextArea();
        abas = new JTabbedPane();
        abrirSite = Estilo.botaoPrincipal("Abrir o site");
        desligar = Estilo.botaoPerigo("Desligar");

        abrirSite.setEnabled(false);
        abrirSite.addActionListener(evento -> abrirNavegador());
        desligar.addActionListener(evento -> confirmarDesligamento());
        abas.addChangeListener(evento -> atualizarAbaAtual());
        mensagem.setEditable(false);
        mensagem.setLineWrap(true);
        mensagem.setWrapStyleWord(true);
        mensagem.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        mensagem.setText("Ligando o Graphyte…");

        janela.add(criarCabecalho(), BorderLayout.NORTH);
        janela.add(mensagem, BorderLayout.CENTER);
        janela.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        janela.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent evento) {
                confirmarDesligamento();
            }
        });
        janela.setSize(1000, 680);
        janela.setLocationRelativeTo(null);
        janela.setVisible(true);
    }

    @Override
    public void mostrarNoAr(List<String> enderecos, Servicos servicos) {
        SwingUtilities.invokeLater(() -> {
            enderecoLocal = enderecos.get(enderecos.size() - 1);
            List<Aba> todas = List.of(
                    new AbaInicio(servicos, enderecos.subList(0, enderecos.size() - 1)),
                    new AbaComputadores(servicos),
                    new AbaUsuarios(servicos),
                    new AbaPerguntas(servicos));
            for (Aba aba : todas) {
                abas.addTab(aba.getTitulo(), aba);
            }
            situacao.setText("● No ar");
            situacao.setForeground(Estilo.VERDE_CLARO);
            abrirSite.setEnabled(true);
            janela.remove(mensagem);
            janela.add(abas, BorderLayout.CENTER);
            janela.revalidate();
            janela.repaint();
            new Timer(INTERVALO_ATUALIZACAO, evento -> atualizarAbaAtual()).start();
        });
    }

    @Override
    public void mostrarErro(String texto) {
        System.err.println(texto);
        SwingUtilities.invokeLater(() -> {
            situacao.setText("● Não foi possível ligar");
            situacao.setForeground(Estilo.VERMELHO_CLARO);
            mensagem.setText(texto);
            desligar.setText("Fechar");
        });
    }

    @Override
    public void workerFicouOnline(Worker worker) {
        SwingUtilities.invokeLater(this::atualizarAbaAtual);
    }

    @Override
    public void workerFicouOffline(Worker worker, String motivo) {
        SwingUtilities.invokeLater(this::atualizarAbaAtual);
    }

    private void atualizarAbaAtual() {
        if (abas.getSelectedComponent() instanceof Aba aba) {
            aba.atualizar();
        }
    }

    private JPanel criarCabecalho() {
        JPanel esquerda = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        esquerda.setOpaque(false);
        esquerda.add(Estilo.texto("Graphyte", Font.BOLD, 22, Color.WHITE));
        esquerda.add(situacao);

        JPanel direita = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        direita.setOpaque(false);
        direita.add(abrirSite);
        direita.add(desligar);

        JPanel cabecalho = new JPanel(new BorderLayout());
        cabecalho.setBackground(Estilo.TINTA);
        cabecalho.setBorder(BorderFactory.createEmptyBorder(12, 8, 12, 12));
        cabecalho.add(esquerda, BorderLayout.WEST);
        cabecalho.add(direita, BorderLayout.EAST);
        return cabecalho;
    }

    private void confirmarDesligamento() {
        if (enderecoLocal == null) {
            System.exit(0);
        }
        Object[] opcoes = {"Desligar", "Cancelar"};
        int escolha = JOptionPane.showOptionDialog(janela, "Desligar o Graphyte? O site sai do ar para todos.",
                "Desligar", JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE, null, opcoes, opcoes[1]);
        if (escolha == 0) {
            System.exit(0);
        }
    }

    private void abrirNavegador() {
        try {
            new ProcessBuilder("xdg-open", enderecoLocal).start();
        } catch (IOException e) {
            JOptionPane.showMessageDialog(janela, "Abra no navegador deste PC: " + enderecoLocal);
        }
    }
}
