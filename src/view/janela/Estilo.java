package view.janela;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.UIManager;
import javax.swing.border.Border;
import java.awt.Color;
import java.awt.Font;
import java.awt.Insets;
import java.util.Map;

final class Estilo {
    static final Color TINTA = new Color(0x1D2330);
    static final Color TINTA_SUAVE = new Color(0x5B6475);
    static final Color AZUL = new Color(0x2F6FED);
    static final Color AZUL_CLARO = new Color(0x8FB1FF);
    static final Color VERDE = new Color(0x1F8A4C);
    static final Color VERDE_CLARO = new Color(0x6FDB9C);
    static final Color VERMELHO = new Color(0xC62828);
    static final Color VERMELHO_CLARO = new Color(0xFF9C9C);
    static final Color FUNDO = new Color(0xF4F6FA);
    static final Color BORDA = new Color(0xDDE2EC);

    private Estilo() {
    }

    static void aplicar() {
        System.setProperty("flatlaf.useNativeLibrary", "false");
        FlatLaf.setGlobalExtraDefaults(Map.of("@accentColor", "#2f6fed", "@background", "#f4f6fa"));
        FlatLightLaf.setup();
        UIManager.put("defaultFont", new Font(Font.SANS_SERIF, Font.PLAIN, 15));
        UIManager.put("Component.arc", 10);
        UIManager.put("Button.arc", 10);
        UIManager.put("Table.background", Color.WHITE);
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.gridColor", BORDA);
        UIManager.put("Table.cellMargins", new Insets(2, 10, 2, 10));
        UIManager.put("TextArea.background", Color.WHITE);
    }

    static JLabel texto(String texto, int estilo, int tamanho, Color cor) {
        JLabel rotulo = new JLabel(texto);
        rotulo.setFont(new Font(Font.SANS_SERIF, estilo, tamanho));
        rotulo.setForeground(cor);
        return rotulo;
    }

    static JButton botao(String texto) {
        JButton botao = new JButton(texto);
        botao.putClientProperty("JComponent.minimumHeight", 36);
        return botao;
    }

    static JButton botaoPrincipal(String texto) {
        JButton botao = botao(texto);
        pintar(botao, AZUL);
        return botao;
    }

    static JButton botaoPerigo(String texto) {
        JButton botao = botao(texto);
        pintar(botao, VERMELHO);
        return botao;
    }

    static Border bordaDeCartao() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDA),
                BorderFactory.createEmptyBorder(12, 16, 12, 16));
    }

    private static void pintar(JButton botao, Color cor) {
        botao.putClientProperty("FlatLaf.style", String.format(
                "background: #%1$06x; foreground: #ffffff; borderColor: #%1$06x; font: bold; "
                        + "disabledBackground: #e3e7ef; hoverBorderColor: #%1$06x; focusedBorderColor: #%1$06x",
                cor.getRGB() & 0xFFFFFF));
    }
}
