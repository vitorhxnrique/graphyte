package view.janela;

import exception.DadosInvalidosException;
import exception.GraphyteException;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;

public class Formulario {
    private static final int TAMANHO_DOS_CAMPOS = 26;

    private final Component pai;
    private final JDialog dialogo;
    private final JPanel campos = new JPanel();
    private final JLabel erro = Estilo.texto(" ", Font.PLAIN, 14, Estilo.VERMELHO);

    @FunctionalInterface
    public interface AoSalvar {
        void salvar() throws GraphyteException;
    }

    public Formulario(Component pai, String titulo) {
        this.pai = pai;
        this.dialogo = new JDialog(SwingUtilities.getWindowAncestor(pai), titulo, Dialog.ModalityType.APPLICATION_MODAL);
        campos.setLayout(new BoxLayout(campos, BoxLayout.Y_AXIS));
        campos.setBorder(BorderFactory.createEmptyBorder(16, 20, 4, 20));
    }

    public JTextField texto(String rotulo, String valor) {
        return adicionar(rotulo, new JTextField(valor, TAMANHO_DOS_CAMPOS));
    }

    public JPasswordField senha(String rotulo) {
        return adicionar(rotulo, new JPasswordField(TAMANHO_DOS_CAMPOS));
    }

    public <T> JComboBox<Opcao<T>> escolha(String rotulo, List<Opcao<T>> opcoes) {
        JComboBox<Opcao<T>> caixa = new JComboBox<>();
        opcoes.forEach(caixa::addItem);
        return adicionar(rotulo, caixa);
    }

    public JCheckBox marcacao(String rotulo, boolean marcada) {
        return adicionar(" ", new JCheckBox(rotulo, marcada));
    }

    public void abrir(AoSalvar acao) {
        JButton cancelar = Estilo.botao("Cancelar");
        cancelar.addActionListener(evento -> dialogo.dispose());
        JButton salvar = Estilo.botaoPrincipal("Salvar");
        salvar.addActionListener(evento -> salvar(acao));

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botoes.add(cancelar);
        botoes.add(salvar);
        JPanel rodape = new JPanel(new BorderLayout(0, 10));
        rodape.setBorder(BorderFactory.createEmptyBorder(0, 20, 16, 12));
        rodape.add(erro, BorderLayout.NORTH);
        rodape.add(botoes, BorderLayout.SOUTH);

        dialogo.add(campos, BorderLayout.CENTER);
        dialogo.add(rodape, BorderLayout.SOUTH);
        dialogo.getRootPane().setDefaultButton(salvar);
        dialogo.setResizable(false);
        dialogo.pack();
        dialogo.setLocationRelativeTo(pai);
        dialogo.setVisible(true);
    }

    public static <T> T escolhido(JComboBox<Opcao<T>> caixa) {
        int indice = caixa.getSelectedIndex();
        return indice < 0 ? null : caixa.getItemAt(indice).valor();
    }

    public static Integer numero(JTextField campo, String nome) throws DadosInvalidosException {
        String texto = campo.getText().strip();
        if (texto.isEmpty()) {
            return null;
        }
        try {
            return Integer.valueOf(texto);
        } catch (NumberFormatException e) {
            throw new DadosInvalidosException("O campo '" + nome + "' deve ser um número.");
        }
    }

    private void salvar(AoSalvar acao) {
        try {
            acao.salvar();
            dialogo.dispose();
        } catch (GraphyteException e) {
            erro.setText("<html><body style='width: 260px'>"
                    + e.getMessage().replace("&", "&amp;").replace("<", "&lt;") + "</body></html>");
            dialogo.pack();
        }
    }

    private <C extends JComponent> C adicionar(String rotulo, C campo) {
        JPanel bloco = new JPanel(new BorderLayout(0, 4));
        bloco.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
        bloco.add(new JLabel(rotulo), BorderLayout.NORTH);
        bloco.add(campo, BorderLayout.CENTER);
        campos.add(bloco);
        return campo;
    }
}
