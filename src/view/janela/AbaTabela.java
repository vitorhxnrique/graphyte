package view.janela;

import exception.GraphyteException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public abstract class AbaTabela<T> extends Aba {
    private final List<T> itens = new ArrayList<>();
    private final String[] colunas;
    private final Modelo modelo = new Modelo();
    private final JTable tabela;
    private final JPanel botoes = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));

    protected AbaTabela(String titulo, String... colunas) {
        super(titulo);
        this.colunas = colunas;
        tabela = new JTable(modelo);
        tabela.setRowHeight(40);
        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabela.getTableHeader().setReorderingAllowed(false);
        if (tabela.getTableHeader().getDefaultRenderer() instanceof DefaultTableCellRenderer titulos) {
            titulos.setHorizontalAlignment(SwingConstants.LEADING);
        }
        tabela.setDefaultRenderer(Object.class, new Celula());
        tabela.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent evento) {
                if (evento.getClickCount() == 2) {
                    selecionado().ifPresent(AbaTabela.this::abrir);
                }
            }
        });
        botoes.setOpaque(false);
        botoes.setBorder(BorderFactory.createEmptyBorder(0, -8, 0, 0));
        add(botoes, BorderLayout.NORTH);
        add(new JScrollPane(tabela), BorderLayout.CENTER);
    }

    protected abstract List<T> buscar() throws GraphyteException;

    protected abstract Object[] montarLinha(T item);

    protected abstract void abrir(T item);

    protected Color getCor(T item, int coluna) {
        return Estilo.TEXTO;
    }

    @Override
    protected void carregar() throws GraphyteException {
        Optional<T> antes = selecionado();
        List<T> novos = buscar();
        itens.clear();
        itens.addAll(novos);
        modelo.fireTableDataChanged();
        int linha = antes.map(itens::indexOf).orElse(-1);
        if (linha >= 0) {
            tabela.setRowSelectionInterval(linha, linha);
        }
    }

    protected void adicionarBotao(JButton botao, Runnable acao) {
        botao.addActionListener(evento -> acao.run());
        botoes.add(botao);
    }

    protected void adicionarBotaoDoItem(JButton botao, Consumer<T> acao) {
        botao.setEnabled(false);
        tabela.getSelectionModel().addListSelectionListener(
                evento -> botao.setEnabled(selecionado().isPresent()));
        adicionarBotao(botao, () -> selecionado().ifPresent(acao));
    }

    protected void definirLarguras(int... larguras) {
        for (int i = 0; i < larguras.length; i++) {
            tabela.getColumnModel().getColumn(i).setPreferredWidth(larguras[i]);
        }
    }

    private Optional<T> selecionado() {
        int linha = tabela.getSelectedRow();
        return linha >= 0 && linha < itens.size() ? Optional.of(itens.get(linha)) : Optional.empty();
    }

    private class Modelo extends AbstractTableModel {

        @Override
        public int getRowCount() {
            return itens.size();
        }

        @Override
        public int getColumnCount() {
            return colunas.length;
        }

        @Override
        public String getColumnName(int coluna) {
            return colunas[coluna];
        }

        @Override
        public Object getValueAt(int linha, int coluna) {
            return montarLinha(itens.get(linha))[coluna];
        }
    }

    private class Celula extends DefaultTableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(JTable tabela, Object valor, boolean selecionada,
                                                       boolean comFoco, int linha, int coluna) {
            super.getTableCellRendererComponent(tabela, valor, selecionada, false, linha, coluna);
            if (!selecionada) {
                setForeground(getCor(itens.get(linha), coluna));
            }
            setToolTipText(valor == null ? null : valor.toString());
            return this;
        }
    }
}
