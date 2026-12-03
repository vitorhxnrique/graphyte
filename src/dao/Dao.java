package dao;

import exception.PersistenciaException;

import java.util.List;
import java.util.Optional;

public interface Dao<T, ID> {

    T inserir(T entidade) throws PersistenciaException;

    Optional<T> buscarPorId(ID id) throws PersistenciaException;

    List<T> listarTodos() throws PersistenciaException;

    void atualizar(T entidade) throws PersistenciaException;

    boolean remover(ID id) throws PersistenciaException;
}
