package view.janela;

import exception.GraphyteException;
import view.Servicos;
import vo.SituacaoDosComputadores;
import vo.Worker;

import javax.swing.JCheckBox;
import javax.swing.JTextField;
import java.awt.Color;
import java.util.List;
import java.util.Map;

public class AbaComputadores extends AbaCadastro<Worker> {
    private static final int COLUNA_SITUACAO = 3;

    private final Servicos servicos;
    private Map<Long, String> motivosOffline = Map.of();

    public AbaComputadores(Servicos servicos) {
        super("Computadores", "Novo computador", "Nome", "Endereço", "Atendendo", "Situação");
        this.servicos = servicos;
        definirLarguras(140, 190, 90, 320);
    }

    @Override
    protected List<Worker> buscar() throws GraphyteException {
        SituacaoDosComputadores situacao = servicos.coordenador().obterSituacao(servicos.administrador());
        motivosOffline = situacao.motivosOffline();
        return situacao.workers();
    }

    @Override
    protected Object[] montarLinha(Worker worker) {
        return new Object[]{worker.getNome(), worker.getHost() + ":" + worker.getPorta(),
                worker.getPedidosAtivos() + " de " + worker.getCapacidadeMaxima(), descreverSituacao(worker)};
    }

    @Override
    protected Color getCor(Worker worker, int coluna) {
        if (coluna != COLUNA_SITUACAO) {
            return super.getCor(worker, coluna);
        }
        if (!worker.isAtivo()) {
            return Estilo.TINTA_SUAVE;
        }
        return worker.isOnline() ? Estilo.VERDE : Estilo.VERMELHO;
    }

    @Override
    protected void cadastrar() {
        Formulario formulario = new Formulario(this, "Novo computador");
        JTextField nome = formulario.texto("Nome (ex.: PC 04)", "");
        JTextField host = formulario.texto("IP (ex.: 192.168.0.13)", "");
        JTextField porta = formulario.texto("Porta", String.valueOf(Worker.PORTA_PADRAO_OLLAMA));
        JTextField capacidade = formulario.texto("Perguntas ao mesmo tempo",
                String.valueOf(Worker.CAPACIDADE_PADRAO));
        formulario.abrir(() -> servicos.computadores().cadastrar(servicos.administrador(), nome.getText(),
                host.getText(), Formulario.numero(porta, "porta"),
                Formulario.numero(capacidade, "perguntas ao mesmo tempo")));
        atualizar();
    }

    @Override
    protected void editar(Worker worker) {
        Formulario formulario = new Formulario(this, "Editar computador");
        JTextField nome = formulario.texto("Nome", worker.getNome());
        JTextField host = formulario.texto("IP", worker.getHost());
        JTextField porta = formulario.texto("Porta", String.valueOf(worker.getPorta()));
        JTextField capacidade = formulario.texto("Perguntas ao mesmo tempo",
                String.valueOf(worker.getCapacidadeMaxima()));
        JCheckBox ativo = formulario.marcacao("Ativo (pode receber perguntas)", worker.isAtivo());
        formulario.abrir(() -> servicos.computadores().atualizar(servicos.administrador(), worker.getId(),
                nome.getText(), host.getText(), Formulario.numero(porta, "porta"),
                Formulario.numero(capacidade, "perguntas ao mesmo tempo"), ativo.isSelected()));
        atualizar();
    }

    @Override
    protected void excluir(Worker worker) throws GraphyteException {
        servicos.computadores().remover(servicos.administrador(), worker.getId());
    }

    @Override
    protected String perguntaDeExclusao(Worker worker) {
        return "Excluir o computador \"" + worker.getNome() + "\"?";
    }

    private String descreverSituacao(Worker worker) {
        if (!worker.isAtivo()) {
            return "Desativado";
        }
        if (worker.isOnline()) {
            return "Online";
        }
        String motivo = motivosOffline.get(worker.getId());
        return motivo == null ? "Verificando…" : "Offline: " + motivo;
    }
}
