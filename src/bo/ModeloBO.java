package bo;

import dao.PreferenciaDAO;
import exception.AcessoNegadoException;
import exception.DadosInvalidosException;
import exception.PersistenciaException;
import vo.Preferencia;
import vo.Usuario;

import java.util.Optional;

public class ModeloBO {
    private static final String CHAVE = "modelo";

    private final PreferenciaDAO preferenciaDAO;
    private final Coordenador coordenador;

    public ModeloBO(PreferenciaDAO preferenciaDAO, Coordenador coordenador) {
        this.preferenciaDAO = preferenciaDAO;
        this.coordenador = coordenador;
    }

    public void carregarSalvo() throws PersistenciaException {
        Optional<Preferencia> salva = preferenciaDAO.buscarPorChave(CHAVE);
        if (salva.isPresent()) {
            coordenador.trocarModelo(salva.get().getValor());
        }
    }

    public void escolher(Usuario solicitante, String modelo)
            throws AcessoNegadoException, DadosInvalidosException, PersistenciaException {
        int computadores = coordenador.obterSituacao(solicitante).pcsPorModelo().getOrDefault(modelo, 0);
        if (computadores == 0) {
            throw new DadosInvalidosException("Nenhum computador tem o modelo " + modelo + " baixado.");
        }
        salvar(modelo);
        coordenador.trocarModelo(modelo);
    }

    private void salvar(String modelo) throws DadosInvalidosException, PersistenciaException {
        Optional<Preferencia> salva = preferenciaDAO.buscarPorChave(CHAVE);
        if (salva.isEmpty()) {
            preferenciaDAO.inserir(new Preferencia(CHAVE, modelo));
            return;
        }
        salva.get().setValor(modelo);
        preferenciaDAO.atualizar(salva.get());
    }
}
