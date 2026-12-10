package view;

import java.util.List;

public class TelaTerminal implements Tela {

    @Override
    public void mostrarNoAr(List<String> enderecos, Servicos servicos) {
        System.out.println("Graphyte no ar! Abra no navegador:");
        for (String endereco : enderecos) {
            System.out.println("  " + endereco);
        }
    }

    @Override
    public void mostrarErro(String mensagem) {
        System.err.println(mensagem);
        System.exit(1);
    }
}
