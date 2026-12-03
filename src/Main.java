import balanceamento.EstrategiaBalanceamento;
import balanceamento.MenosOcupado;
import exception.DadosInvalidosException;
import vo.Administrador;
import vo.Aluno;
import vo.Conversa;
import vo.Mensagem;
import vo.Pedido;
import vo.Professor;
import vo.Turma;
import vo.Usuario;
import vo.Worker;

import java.util.List;

public class Main {

    public static void main(String[] args) {
        try {
            Turma turma = new Turma("2º ano A", 2026);

            List<Usuario> usuarios = List.of(
                    new Aluno("Ana Souza", "ana.souza", "hash", turma),
                    new Professor("Bruno Lima", "bruno.lima", "hash"),
                    new Administrador("Carla Dias", "carla.dias", "hash"));

            System.out.println("Usuários:");
            for (Usuario usuario : usuarios) {
                String limite = usuario.getLimiteDiario() == Usuario.SEM_LIMITE
                        ? "sem limite"
                        : usuario.getLimiteDiario() + " perguntas/dia";
                System.out.println("  " + usuario.getNome() + " (" + usuario.getTipo() + ") - " + limite
                        + ", painel: " + (usuario.podeAcessarPainel() ? "sim" : "não"));
            }

            Worker pc1 = new Worker("PC 01", "192.168.0.11", Worker.PORTA_PADRAO_OLLAMA, 2);
            Worker pc2 = new Worker("PC 02", "192.168.0.12", Worker.PORTA_PADRAO_OLLAMA, 4);
            pc1.marcarOnline();
            pc2.marcarOnline();
            pc1.iniciarAtendimento();
            pc2.iniciarAtendimento();

            EstrategiaBalanceamento estrategia = new MenosOcupado();
            Worker escolhido = estrategia.escolher(List.of(pc1, pc2)).orElseThrow();

            Conversa conversa = new Conversa(usuarios.get(0), "Biologia");
            Pedido pedido = conversa.novoPedido("O que é fotossíntese?");
            System.out.println("\nPedido: \"" + pedido.getPergunta() + "\" - " + pedido.getStatus());

            pedido.iniciar(escolhido);
            System.out.println("Enviado para " + escolhido.getNome() + " (" + escolhido.getUrlBase() + ") - "
                    + pedido.getStatus());

            pedido.concluir("É o processo em que as plantas produzem alimento usando a luz do sol.");
            System.out.println("Resposta: " + pedido.getResposta() + " - " + pedido.getStatus());

            System.out.println("\nHistórico da conversa \"" + conversa.getTitulo() + "\":");
            for (Mensagem mensagem : conversa.getMensagens()) {
                System.out.println("  " + mensagem.getAutor() + ": " + mensagem.getTexto());
            }
        } catch (DadosInvalidosException e) {
            System.out.println("Dado inválido: " + e.getMessage());
        }
    }
}
