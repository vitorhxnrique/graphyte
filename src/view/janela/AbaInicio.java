package view.janela;

import exception.GraphyteException;
import view.Servicos;
import vo.SituacaoDosComputadores;

import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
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

    public AbaInicio(Servicos servicos, List<String> enderecos) {
        super("Início");
        this.servicos = servicos;

        JPanel numeros = new JPanel(new GridLayout(1, 4, 12, 0));
        numeros.setOpaque(false);
        numeros.add(cartao("PCs online", computadores));
        numeros.add(cartao("Na fila", fila));
        numeros.add(cartao("Respostas", respostas));
        numeros.add(cartao("Tempo médio", tempoMedio));

        JPanel topo = new JPanel(new BorderLayout(0, 14));
        topo.setOpaque(false);
        topo.add(criarEnderecos(enderecos), BorderLayout.NORTH);
        topo.add(numeros, BorderLayout.SOUTH);
        add(topo, BorderLayout.NORTH);

        eventos.setEditable(false);
        eventos.setLineWrap(true);
        eventos.setWrapStyleWord(true);
        JPanel acontecimentos = new JPanel(new BorderLayout(0, 8));
        acontecimentos.setOpaque(false);
        acontecimentos.add(Estilo.texto("O que está acontecendo", Font.BOLD, 16, Estilo.TINTA), BorderLayout.NORTH);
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

        String texto = String.join("\n", servicos.eventos().listar());
        if (!texto.equals(eventos.getText())) {
            eventos.setText(texto);
            eventos.setCaretPosition(0);
        }
    }

    private static JPanel criarEnderecos(List<String> enderecos) {
        JPanel cartao = new JPanel();
        cartao.setLayout(new BoxLayout(cartao, BoxLayout.Y_AXIS));
        cartao.setBackground(Color.WHITE);
        cartao.setBorder(Estilo.bordaDeCartao());
        if (enderecos.isEmpty()) {
            cartao.add(Estilo.texto("Este PC não está conectado em nenhuma rede.", Font.BOLD, 16, Estilo.VERMELHO));
            return cartao;
        }
        cartao.add(Estilo.texto("Para fazer perguntas, abra no navegador do celular, na mesma rede:",
                Font.PLAIN, 15, Estilo.TINTA_SUAVE));
        for (String endereco : enderecos) {
            cartao.add(Estilo.texto(endereco, Font.BOLD, 26, Estilo.AZUL));
        }
        return cartao;
    }

    private static JPanel cartao(String rotulo, JComponent valor) {
        JPanel cartao = new JPanel(new BorderLayout());
        cartao.setBackground(Color.WHITE);
        cartao.setBorder(Estilo.bordaDeCartao());
        cartao.add(Estilo.texto(rotulo, Font.PLAIN, 14, Estilo.TINTA_SUAVE), BorderLayout.NORTH);
        cartao.add(valor, BorderLayout.CENTER);
        return cartao;
    }

    private static JLabel valor() {
        return Estilo.texto("—", Font.BOLD, 24, Estilo.TINTA);
    }
}
