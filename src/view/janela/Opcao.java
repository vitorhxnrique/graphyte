package view.janela;

record Opcao<T>(T valor, String texto) {

    @Override
    public String toString() {
        return texto;
    }
}
