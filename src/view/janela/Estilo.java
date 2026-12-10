package view.janela;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.ui.FlatLineBorder;
import com.formdev.flatlaf.util.FontUtils;

import javax.swing.AbstractButton;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;

final class Estilo {
    static final Color FUNDO = new Color(0x000000);
    static final Color LATERAL = new Color(0x131313);
    static final Color CARTAO = new Color(0x191919);
    static final Color BORDA = new Color(0x262626);
    static final Color TEXTO = new Color(0xE1E1E1);
    static final Color CINZA = new Color(0x8A8A8A);
    static final Color APAGADO = new Color(0x4A4A4A);
    static final Color VERDE = new Color(0x4FD13A);
    static final Color VERMELHO = new Color(0xFF5C6C);

    private static final Color BORDA_CAMPO = new Color(0x383838);
    private static final int RAIO = 22;
    private static final String NORMAL = carregarFonte("IBMPlexMono-Regular.ttf");
    private static final String FORTE = carregarFonte("IBMPlexMono-Medium.ttf");

    private Estilo() {
    }

    static void aplicar() {
        System.setProperty("flatlaf.useNativeLibrary", "false");
        FlatLaf.setGlobalExtraDefaults(Map.of(
                "@accentColor", "#e1e1e1",
                "@background", "#000000",
                "@foreground", "#e1e1e1",
                "@componentBackground", "#000000",
                "@buttonBackground", "#191919",
                "@selectionBackground", "#2a2a2a",
                "@selectionForeground", "#e1e1e1",
                "@selectionInactiveBackground", "#2a2a2a"));
        FlatDarkLaf.setup();
        UIManager.put("defaultFont", fonte(false, 14));
        UIManager.put("Component.arc", RAIO);
        UIManager.put("Button.arc", RAIO);
        UIManager.put("CheckBox.arc", 8);
        UIManager.put("TextComponent.arc", RAIO);
        UIManager.put("ScrollPane.arc", RAIO);
        UIManager.put("Component.focusWidth", 0);
        UIManager.put("Component.innerFocusWidth", 0);
        UIManager.put("Component.borderColor", BORDA_CAMPO);
        UIManager.put("Component.focusedBorderColor", TEXTO);
        UIManager.put("Component.minimumWidth", 60);
        UIManager.put("Button.borderColor", BORDA);
        UIManager.put("Button.hoverBorderColor", BORDA);
        UIManager.put("Button.hoverBackground", new Color(0x242424));
        UIManager.put("Button.pressedBackground", new Color(0x2A2A2A));
        UIManager.put("Button.disabledBackground", new Color(0x0F0F0F));
        UIManager.put("Button.disabledText", APAGADO);
        UIManager.put("Button.margin", new Insets(7, 16, 7, 16));
        UIManager.put("Button.default.background", TEXTO);
        UIManager.put("Button.default.foreground", FUNDO);
        UIManager.put("Button.default.borderColor", TEXTO);
        UIManager.put("Button.default.hoverBackground", Color.WHITE);
        UIManager.put("Button.default.hoverBorderColor", Color.WHITE);
        UIManager.put("Button.default.pressedBackground", Color.WHITE);
        UIManager.put("Button.font", fonte(true, 14));
        UIManager.put("TextField.margin", new Insets(7, 12, 7, 12));
        UIManager.put("PasswordField.margin", new Insets(7, 12, 7, 12));
        UIManager.put("ComboBox.padding", new Insets(7, 12, 7, 12));
        UIManager.put("ComboBox.popupBackground", CARTAO);
        UIManager.put("ComboBox.buttonStyle", "none");
        UIManager.put("ScrollBar.width", 8);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.track", FUNDO);
        UIManager.put("ScrollBar.thumb", BORDA);
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.gridColor", CARTAO);
        UIManager.put("Table.cellMargins", new Insets(2, 14, 2, 14));
        UIManager.put("Table.selectionBackground", new Color(0x242424));
        UIManager.put("Table.selectionInactiveBackground", new Color(0x242424));
        UIManager.put("Table.selectionForeground", TEXTO);
        UIManager.put("Table.selectionInactiveForeground", TEXTO);
        UIManager.put("TableHeader.font", fonte(false, 12));
        UIManager.put("TableHeader.foreground", CINZA);
        UIManager.put("TableHeader.background", FUNDO);
        UIManager.put("TableHeader.separatorColor", FUNDO);
        UIManager.put("TableHeader.bottomSeparatorColor", BORDA);
        UIManager.put("TableHeader.cellMargins", new Insets(6, 14, 6, 14));
        UIManager.put("TableHeader.height", 38);
        UIManager.put("TextArea.margin", new Insets(12, 14, 12, 14));
        UIManager.put("ToolTip.background", CARTAO);
        UIManager.put("OptionPane.maxCharactersPerLine", 60);
    }

    static Font fonte(boolean forte, int tamanho) {
        return FontUtils.getCompositeFont(forte ? FORTE : NORMAL, Font.PLAIN, tamanho);
    }

    static JLabel texto(String texto, boolean forte, int tamanho, Color cor) {
        JLabel rotulo = new JLabel(texto);
        rotulo.setFont(fonte(forte, tamanho));
        rotulo.setForeground(cor);
        return rotulo;
    }

    static JButton botao(String texto) {
        return new JButton(texto);
    }

    static JButton botaoPrincipal(String texto) {
        JButton botao = new JButton(texto);
        botao.putClientProperty("FlatLaf.style", "background: #e1e1e1; foreground: #000000; "
                + "borderColor: #e1e1e1; hoverBackground: #ffffff; hoverBorderColor: #ffffff; "
                + "pressedBackground: #ffffff; focusedBorderColor: #ffffff");
        return botao;
    }

    static JToggleButton itemDaBarra(String texto, Icone icone) {
        return vestirItem(new JToggleButton(texto, icone));
    }

    static JButton botaoDaBarra(String texto, Icone icone) {
        return vestirItem(new JButton(texto, icone));
    }

    static JPanel cartao(LayoutManager layout) {
        JPanel cartao = new JPanel(layout);
        cartao.setBackground(CARTAO);
        cartao.setBorder(new FlatLineBorder(new Insets(14, 18, 14, 18), BORDA, 1, RAIO));
        return cartao;
    }

    private static <B extends AbstractButton> B vestirItem(B botao) {
        botao.setVerticalTextPosition(SwingConstants.BOTTOM);
        botao.setHorizontalTextPosition(SwingConstants.CENTER);
        botao.setIconTextGap(6);
        botao.setFocusable(false);
        botao.setFont(fonte(false, 11));
        botao.setPreferredSize(new Dimension(92, 60));
        botao.setMaximumSize(new Dimension(92, 60));
        botao.setAlignmentX(0.5f);
        String estilo = "arc: " + RAIO + "; borderWidth: 0; margin: 2,2,2,2; background: #131313; "
                + "foreground: #e1e1e1; hoverBackground: #242424; pressedBackground: #2a2a2a; "
                + "disabledBackground: #131313; disabledText: #4a4a4a";
        if (botao instanceof JToggleButton) {
            estilo += "; selectedBackground: #e1e1e1";
        }
        botao.putClientProperty("FlatLaf.style", estilo);
        botao.setForeground(TEXTO);
        botao.addItemListener(evento -> botao.setForeground(botao.isSelected() ? FUNDO : TEXTO));
        return botao;
    }

    private static String carregarFonte(String arquivo) {
        try (InputStream entrada = Estilo.class.getResourceAsStream("/fontes/" + arquivo)) {
            if (entrada == null) {
                return Font.MONOSPACED;
            }
            Font fonte = Font.createFont(Font.TRUETYPE_FONT, entrada);
            GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(fonte);
            return fonte.getFamily();
        } catch (IOException | FontFormatException e) {
            return Font.MONOSPACED;
        }
    }
}
