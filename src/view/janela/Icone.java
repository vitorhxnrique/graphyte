package view.janela;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.QuadCurve2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.List;

record Icone(int tamanho, float espessura, Color cor, List<Shape> tracos) implements Icon {
    private static final double GRADE = 24;

    static final Icone LOGO = new Icone(34, 1.2f, null, List.of(
            linha(12, 1.6, 21, 6.8, 21, 17.2, 12, 22.4, 3, 17.2, 3, 6.8, 12, 1.6),
            linha(7.2, 12.4, 9, 10.2, 10.8, 12.4),
            linha(13.2, 12.4, 15, 10.2, 16.8, 12.4),
            new QuadCurve2D.Double(10.4, 15.6, 12, 17, 13.6, 15.6)));
    static final Icone INICIO = daBarra(
            linha(3.5, 11.5, 12, 4, 20.5, 11.5),
            linha(6, 9.5, 6, 20, 18, 20, 18, 9.5));
    static final Icone COMPUTADORES = daBarra(
            new RoundRectangle2D.Double(3, 4, 18, 12, 5, 5),
            linha(12, 16, 12, 20),
            linha(8, 20, 16, 20));
    static final Icone USUARIOS = daBarra(
            new Ellipse2D.Double(8, 3.5, 8, 8),
            new Arc2D.Double(4, 14.5, 16, 13, 0, 180, Arc2D.OPEN));
    static final Icone PERGUNTAS = daBarra(
            new RoundRectangle2D.Double(3, 4, 18, 13, 6, 6),
            linha(8, 17, 8, 20.5, 12.5, 17),
            linha(8, 8.5, 16, 8.5),
            linha(8, 12.5, 13, 12.5));
    static final Icone SITE = daBarra(
            new Ellipse2D.Double(3, 3, 18, 18),
            new Ellipse2D.Double(8, 3, 8, 18),
            linha(3, 12, 21, 12));
    static final Icone DESLIGAR = daBarra(
            new Arc2D.Double(4, 5, 16, 16, 125, 290, Arc2D.OPEN),
            linha(12, 3, 12, 11.5));

    static Icone ponto(Color cor) {
        return new Icone(8, 22, cor, List.of(linha(12, 12, 12, 12)));
    }

    static Image daJanela(int lado) {
        BufferedImage imagem = new BufferedImage(lado, lado, BufferedImage.TYPE_INT_ARGB);
        Graphics2D pincel = imagem.createGraphics();
        pincel.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        pincel.setColor(Color.BLACK);
        pincel.fill(new RoundRectangle2D.Double(0, 0, lado, lado, lado * 0.46, lado * 0.46));
        int margem = lado / 8;
        new Icone(lado - 2 * margem, 1.6f, new Color(0xe1e1e1), LOGO.tracos).paintIcon(null, pincel, margem, margem);
        pincel.dispose();
        return imagem;
    }

    Icone comTamanho(int novoTamanho) {
        return new Icone(novoTamanho, espessura, cor, tracos);
    }

    @Override
    public int getIconWidth() {
        return tamanho;
    }

    @Override
    public int getIconHeight() {
        return tamanho;
    }

    @Override
    public void paintIcon(Component componente, Graphics original, int x, int y) {
        Graphics2D pincel = (Graphics2D) original.create();
        pincel.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        pincel.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        pincel.translate(x, y);
        pincel.scale(tamanho / GRADE, tamanho / GRADE);
        pincel.setStroke(new BasicStroke(espessura, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        pincel.setColor(escolherCor(componente));
        tracos.forEach(pincel::draw);
        pincel.dispose();
    }

    private Color escolherCor(Component componente) {
        if (cor != null) {
            return cor;
        }
        if (!componente.isEnabled()) {
            return Estilo.APAGADO;
        }
        return componente.getForeground();
    }

    private static Icone daBarra(Shape... tracos) {
        return new Icone(22, 1.5f, null, List.of(tracos));
    }

    private static Shape linha(double... pontos) {
        if (pontos.length == 4) {
            return new Line2D.Double(pontos[0], pontos[1], pontos[2], pontos[3]);
        }
        Path2D caminho = new Path2D.Double();
        caminho.moveTo(pontos[0], pontos[1]);
        for (int i = 2; i < pontos.length; i += 2) {
            caminho.lineTo(pontos[i], pontos[i + 1]);
        }
        return caminho;
    }
}
