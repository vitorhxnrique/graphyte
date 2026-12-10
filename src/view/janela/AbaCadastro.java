package view.janela;

import exception.GraphyteException;

import javax.swing.JOptionPane;

public abstract class AbaCadastro<T> extends AbaTabela<T> {

    protected AbaCadastro(String titulo, String textoNovo, String... colunas) {
        super(titulo, colunas);
        adicionarBotao(Estilo.botaoPrincipal(textoNovo), this::cadastrar);
        adicionarBotaoDoItem(Estilo.botao("editar"), this::editar);
        adicionarBotaoDoItem(Estilo.botao("excluir"), this::confirmarExclusao);
    }

    protected abstract void cadastrar();

    protected abstract void editar(T item);

    protected abstract void excluir(T item) throws GraphyteException;

    protected abstract String perguntaDeExclusao(T item);

    @Override
    protected void abrir(T item) {
        editar(item);
    }

    private void confirmarExclusao(T item) {
        Object[] opcoes = {"excluir", "cancelar"};
        int escolha = JOptionPane.showOptionDialog(this, perguntaDeExclusao(item), "Excluir",
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, opcoes, opcoes[1]);
        if (escolha != 0) {
            return;
        }
        try {
            excluir(item);
        } catch (GraphyteException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Não foi possível excluir",
                    JOptionPane.ERROR_MESSAGE);
        }
        atualizar();
    }
}
