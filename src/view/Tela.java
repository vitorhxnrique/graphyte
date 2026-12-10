package view;

import java.util.List;

public interface Tela {

    void mostrarNoAr(List<String> enderecos, Servicos servicos);

    void mostrarErro(String mensagem);
}
