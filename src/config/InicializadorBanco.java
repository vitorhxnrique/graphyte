package config;

import exception.PersistenciaException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

public class InicializadorBanco {
    private final ConexaoBanco conexaoBanco;

    public InicializadorBanco(ConexaoBanco conexaoBanco) {
        this.conexaoBanco = conexaoBanco;
    }

    public void criarTabelas() throws PersistenciaException {
        String script = lerScript();
        try (Connection conexao = conexaoBanco.abrir(); Statement comando = conexao.createStatement()) {
            for (String sql : script.split(";")) {
                if (!sql.isBlank()) {
                    comando.execute(sql);
                }
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Erro ao criar as tabelas: " + e.getMessage(), e);
        }
    }

    private String lerScript() throws PersistenciaException {
        try (InputStream entrada = getClass().getResourceAsStream("/schema.sql")) {
            if (entrada == null) {
                throw new PersistenciaException("Arquivo schema.sql não encontrado.", null);
            }
            return new String(entrada.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new PersistenciaException("Erro ao ler schema.sql.", e);
        }
    }
}
