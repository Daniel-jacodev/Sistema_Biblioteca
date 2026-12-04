package biblioteca.model.repository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class ConexaoSQLite {
    public static final Path BANCO_PADRAO = Path.of("data", "biblioteca.db");

    private final Path caminhoBanco;

    public ConexaoSQLite() {
        this(BANCO_PADRAO);
    }

    public ConexaoSQLite(Path caminhoBanco) {
        if (caminhoBanco == null) {
            throw new IllegalArgumentException("O caminho do banco de dados não pode ser nulo.");
        }
        this.caminhoBanco = caminhoBanco;
    }

    public Connection abrirConexao() throws SQLException {
        garantirDiretorio();
        Connection conexao = DriverManager.getConnection("jdbc:sqlite:" + caminhoBanco.toAbsolutePath());
        try (Statement stmt = conexao.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON");
        }
        return conexao;
    }

    private void garantirDiretorio() {
        Path diretorioPai = caminhoBanco.toAbsolutePath().getParent();
        if (diretorioPai == null) {
            return;
        }
        try {
            Files.createDirectories(diretorioPai);
        } catch (IOException e) {
            throw new IllegalStateException("Erro ao criar diretório do banco de dados: " + diretorioPai, e);
        }
    }
}
