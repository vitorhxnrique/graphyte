package view.janela;

import bo.ObservadorDeWorker;
import view.Servicos;
import view.Tela;
import vo.Worker;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.util.List;

public class TelaJanela implements Tela, ObservadorDeWorker {
    private static final int INTERVALO_ATUALIZACAO = 3000;
    private static final int TAMANHO_DO_LOGO = 120;

    private final JFrame janela;
    private final JLabel situacao;
    private final JTextArea mensagem;
    private final JPanel menu = new JPanel();
    private final CardLayout paginas = new CardLayout();
    private final JPanel palco;
    private final JButton abrirSite;
    private final JButton desligar;
    private Aba abaAtual;
    private String enderecoLocal;

    public TelaJanela() {
        Estilo.aplicar();
        janela = new JFrame("Graphyte");
        situacao = Estilo.texto("ligando…", true, 13, Estilo.CINZA);
        mensagem = new JTextArea("ligando o graphyte…", 10, 60);
        palco = new JPanel(paginas);
        abrirSite = Estilo.botaoDaBarra("abrir site", Icone.SITE);
        desligar = Estilo.botaoDaBarra("desligar", Icone.DESLIGAR);

        abrirSite.setEnabled(false);
        abrirSite.addActionListener(evento -> abrirNavegador());
        desligar.addActionListener(evento -> confirmarDesligamento());
        palco.add(criarEspera(), "espera");

        janela.add(criarBarraLateral(), BorderLayout.WEST);
        janela.add(criarConteudo(), BorderLayout.CENTER);
        janela.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        janela.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent evento) {
                confirmarDesligamento();
            }
        });
        janela.setIconImages(List.of(Icone.daJanela(16), Icone.daJanela(32), Icone.daJanela(48), Icone.daJanela(256)));
        janela.setSize(1060, 700);
        janela.setMinimumSize(new Dimension(820, 560));
        janela.setLocationRelativeTo(null);
        janela.setVisible(true);
    }

    @Override
    public void mostrarNoAr(List<String> enderecos, Servicos servicos) {
        SwingUtilities.invokeLater(() -> {
            enderecoLocal = enderecos.get(enderecos.size() - 1);
            ButtonGroup grupo = new ButtonGroup();
            adicionarAba(new AbaInicio(servicos, enderecos.subList(0, enderecos.size() - 1)), Icone.INICIO, grupo);
            adicionarAba(new AbaComputadores(servicos), Icone.COMPUTADORES, grupo);
            adicionarAba(new AbaUsuarios(servicos), Icone.USUARIOS, grupo);
            adicionarAba(new AbaPerguntas(servicos), Icone.PERGUNTAS, grupo);
            grupo.getElements().nextElement().doClick();
            mostrarSituacao("no ar", true);
            abrirSite.setEnabled(true);
            janela.revalidate();
            janela.repaint();
            new Timer(INTERVALO_ATUALIZACAO, evento -> atualizarAbaAtual()).start();
        });
    }

    @Override
    public void mostrarErro(String texto) {
        System.err.println(texto);
        SwingUtilities.invokeLater(() -> {
            mostrarSituacao("não foi possível ligar", false);
            mensagem.setText(texto);
            desligar.setText("fechar");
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
        if (abaAtual != null) {
            abaAtual.atualizar();
        }
    }

    private void mostrarSituacao(String texto, boolean noAr) {
        situacao.setIcon(Icone.ponto(noAr ? Estilo.VERDE : Estilo.VERMELHO));
        situacao.setIconTextGap(10);
        situacao.setForeground(Estilo.TEXTO);
        situacao.setText(texto);
    }

    private void adicionarAba(Aba aba, Icone icone, ButtonGroup grupo) {
        JToggleButton item = Estilo.itemDaBarra(aba.getTitulo(), icone);
        item.addActionListener(evento -> {
            abaAtual = aba;
            paginas.show(palco, aba.getTitulo());
            aba.atualizar();
        });
        grupo.add(item);
        palco.add(aba, aba.getTitulo());
        menu.add(item);
        menu.add(Box.createVerticalStrut(2));
    }

    private JPanel criarBarraLateral() {
        JLabel logo = new JLabel(Icone.LOGO);
        logo.setForeground(Estilo.TEXTO);
        logo.setAlignmentX(0.5f);
        logo.setBorder(BorderFactory.createEmptyBorder(12, 0, 16, 0));
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setOpaque(false);
        menu.add(logo);

        JPanel rodape = new JPanel();
        rodape.setLayout(new BoxLayout(rodape, BoxLayout.Y_AXIS));
        rodape.setOpaque(false);
        rodape.add(abrirSite);
        rodape.add(Box.createVerticalStrut(2));
        rodape.add(desligar);

        JPanel barra = new JPanel(new BorderLayout());
        barra.setBackground(Estilo.LATERAL);
        barra.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        barra.add(menu, BorderLayout.NORTH);
        barra.add(rodape, BorderLayout.SOUTH);
        return barra;
    }

    private JPanel criarConteudo() {
        situacao.setHorizontalAlignment(SwingConstants.CENTER);
        situacao.setBorder(BorderFactory.createEmptyBorder(16, 0, 4, 0));
        JPanel conteudo = new JPanel(new BorderLayout());
        conteudo.add(situacao, BorderLayout.NORTH);
        conteudo.add(palco, BorderLayout.CENTER);
        return conteudo;
    }

    private JPanel criarEspera() {
        mensagem.setEditable(false);
        mensagem.setFocusable(false);
        mensagem.setLineWrap(true);
        mensagem.setWrapStyleWord(true);
        JLabel logo = new JLabel(Icone.LOGO.comTamanho(TAMANHO_DO_LOGO));
        logo.setForeground(Estilo.TEXTO);
        JPanel meio = new JPanel(new BorderLayout(0, 18));
        meio.add(logo, BorderLayout.NORTH);
        meio.add(mensagem, BorderLayout.CENTER);
        JPanel espera = new JPanel(new GridBagLayout());
        espera.add(meio);
        return espera;
    }

    private void confirmarDesligamento() {
        if (enderecoLocal == null) {
            System.exit(0);
        }
        Object[] opcoes = {"desligar", "cancelar"};
        int escolha = JOptionPane.showOptionDialog(janela, "Desligar o Graphyte? O site sai do ar para todos.",
                "Desligar", JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, opcoes, opcoes[1]);
        if (escolha == 0) {
            System.exit(0);
        }
    }

    private void abrirNavegador() {
        try {
            if (File.separatorChar == '\\') {
                Desktop.getDesktop().browse(URI.create(enderecoLocal));
            } else {
                new ProcessBuilder("xdg-open", enderecoLocal).start();
            }
        } catch (IOException | UnsupportedOperationException e) {
            JOptionPane.showMessageDialog(janela, "Abra no navegador deste PC: " + enderecoLocal);
        }
    }
}
