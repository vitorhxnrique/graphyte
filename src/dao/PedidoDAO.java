package dao;

import config.ConexaoBanco;
import exception.DadosInvalidosException;
import exception.PersistenciaException;
import vo.Conversa;
import vo.Pedido;
import vo.StatusPedido;
import vo.Usuario;
import vo.Worker;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class PedidoDAO extends DaoJdbc<Pedido> {

    public PedidoDAO(ConexaoBanco conexaoBanco) {
        super(conexaoBanco);
    }

    @Override
    protected String getTabela() {
        return "pedidos";
    }

    @Override
    protected String getConsultaBase() {
        return "SELECT p.id, p.pergunta, p.resposta, p.mensagem_erro, p.status, "
                + "p.criado_em, p.iniciado_em, p.concluido_em, "
                + "a.id AS a_id, a.nome AS a_nome, a.login AS a_login, a.senha_hash AS a_senha_hash, "
                + "a.tipo AS a_tipo, "
                + "c.id AS c_id, c.titulo AS c_titulo, c.atualizada_em AS c_atualizada_em, "
                + "w.id AS w_id, w.nome AS w_nome, w.host AS w_host, w.porta AS w_porta, w.ativo AS w_ativo, "
                + "w.capacidade AS w_capacidade "
                + "FROM pedidos p "
                + "JOIN usuarios a ON a.id = p.autor_id "
                + "LEFT JOIN conversas c ON c.id = p.conversa_id "
                + "LEFT JOIN workers w ON w.id = p.worker_id";
    }

    @Override
    protected String getOrdenacao() {
        return "ORDER BY p.criado_em DESC, p.id DESC";
    }

    @Override
    protected String getColunaId() {
        return "p.id";
    }

    @Override
    protected Pedido mapear(ResultSet linha) throws SQLException, DadosInvalidosException {
        Worker worker = linha.getObject("w_id") == null ? null : WorkerDAO.montar(linha, "w_");
        Usuario autor = UsuarioDAO.montar(linha, "a_");
        Conversa conversa = linha.getObject("c_id") == null ? null : new Conversa(linha.getLong("c_id"), autor,
                linha.getString("c_titulo"), dataHora(linha, "c_atualizada_em"));
        return new Pedido(
                linha.getLong("id"),
                linha.getString("pergunta"),
                autor,
                conversa,
                dataHora(linha, "criado_em"),
                StatusPedido.valueOf(linha.getString("status")),
                worker,
                linha.getString("resposta"),
                linha.getString("mensagem_erro"),
                dataHora(linha, "iniciado_em"),
                dataHora(linha, "concluido_em"));
    }

    @Override
    public Pedido inserir(Pedido pedido) throws PersistenciaException {
        return inserirComId(pedido,
                "INSERT INTO pedidos (pergunta, resposta, mensagem_erro, status, autor_id, conversa_id, worker_id, "
                        + "criado_em, iniciado_em, concluido_em) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                pedido.getPergunta(), pedido.getResposta(), pedido.getMensagemErro(), pedido.getStatus().name(),
                pedido.getAutor().getId(), pedido.getConversa().getId(), workerId(pedido), pedido.getCriadoEm(),
                pedido.getIniciadoEm(), pedido.getConcluidoEm());
    }

    @Override
    public void atualizar(Pedido pedido) throws PersistenciaException {
        executar("UPDATE pedidos SET resposta = ?, mensagem_erro = ?, status = ?, worker_id = ?, "
                        + "iniciado_em = ?, concluido_em = ? WHERE id = ?",
                pedido.getResposta(), pedido.getMensagemErro(), pedido.getStatus().name(), workerId(pedido),
                pedido.getIniciadoEm(), pedido.getConcluidoEm(), pedido.getId());
    }

    public List<Pedido> listarPorConversa(Long conversaId) throws PersistenciaException {
        return buscarLista(getConsultaBase() + " WHERE p.conversa_id = ? ORDER BY p.criado_em, p.id", conversaId);
    }

    public List<Pedido> listarUltimosRespondidos(Long conversaId, int limite) throws PersistenciaException {
        return buscarLista(getConsultaBase() + " WHERE p.conversa_id = ? AND p.status = ? "
                + getOrdenacao() + " LIMIT ?", conversaId, StatusPedido.CONCLUIDO.name(), limite);
    }

    public void apagarDaConversa(Long conversaId) throws PersistenciaException {
        executar("DELETE FROM pedidos WHERE conversa_id = ? AND status <> ?",
                conversaId, StatusPedido.CONCLUIDO.name());
        executar("UPDATE pedidos SET pergunta = '(apagada)', resposta = NULL, status = ?, conversa_id = NULL "
                + "WHERE conversa_id = ?", StatusPedido.APAGADO.name(), conversaId);
    }

    public List<Pedido> listarRecentes(int limite) throws PersistenciaException {
        return buscarLista(getConsultaBase() + " WHERE p.status <> ? " + getOrdenacao() + " LIMIT ?",
                StatusPedido.APAGADO.name(), limite);
    }

    public int contarRespondidosNoDia(Long autorId, LocalDate dia) throws PersistenciaException {
        return (int) contar("SELECT COUNT(*) FROM pedidos WHERE autor_id = ? AND status IN (?, ?) "
                        + "AND criado_em >= ? AND criado_em < ?",
                autorId, StatusPedido.CONCLUIDO.name(), StatusPedido.APAGADO.name(),
                dia.atStartOfDay(), dia.plusDays(1).atStartOfDay());
    }

    private static Long workerId(Pedido pedido) {
        return pedido.getWorker() == null ? null : pedido.getWorker().getId();
    }
}
