package view.janela;

import exception.GraphyteException;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Font;

public abstract class Aba extends JPanel {
    private final String titulo;
    private final JLabel erro = Estilo.texto(" ", Font.PLAIN, 14, Estilo.VERMELHO);

    protected Aba(String titulo) {
        super(new BorderLayout(0, 14));
        this.titulo = titulo;
        setBackground(Estilo.FUNDO);
        setBorder(BorderFactory.createEmptyBorder(18, 22, 8, 22));
        add(erro, BorderLayout.SOUTH);
    }

    protected abstract void carregar() throws GraphyteException;

    public final void atualizar() {
        try {
            carregar();
            erro.setText(" ");
        } catch (GraphyteException e) {
            erro.setText(e.getMessage());
        }
    }

    public String getTitulo() {
        return titulo;
    }
}
