package biblioteca.model.repository;

import biblioteca.model.Leitor;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

public class LeitorRepository {
    private final ConexaoSQLite conexaoSQLite;

    public LeitorRepository() {
        this(new ConexaoSQLite());
    }

    public LeitorRepository(ConexaoSQLite conexaoSQLite) {
        if (conexaoSQLite == null) {
            throw new IllegalArgumentException("ConexaoSQLite não pode ser nula.");
        }
        this.conexaoSQLite = conexaoSQLite;
        inicializarTabela();
    }

    public Leitor salvar(Leitor leitor) {
        if (leitor == null) {
            throw new IllegalArgumentException("Leitor não pode ser nulo.");
        }

        Integer idIgnorado = leitor.getId() == 0 ? null : leitor.getId();
        if (existeCpf(leitor.getCpf(), idIgnorado)) {
            throw new IllegalArgumentException("Já existe um leitor cadastrado com este CPF.");
        }

        if (leitor.getId() == 0) {
            inserir(leitor);
        } else {
            atualizar(leitor);
        }

        return leitor;
    }

    public Optional<Leitor> buscarPorId(int id) {
        String sql = "SELECT id, nome, cpf, email, telefone, endereco, ativo FROM leitores WHERE id = ?";
        try (Connection conn = conexaoSQLite.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapearLeitor(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao buscar leitor por ID.", e);
        }
    }

    public Optional<Leitor> buscarPorCpf(String cpf) {
        String normalizado = Leitor.normalizarCpf(cpf);
        if (normalizado.isEmpty()) {
            return Optional.empty();
        }

        String sql = "SELECT id, nome, cpf, email, telefone, endereco, ativo FROM leitores WHERE cpf = ?";
        try (Connection conn = conexaoSQLite.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, normalizado);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapearLeitor(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao buscar leitor por CPF.", e);
        }
    }

    public List<Leitor> buscarPorNome(String trechoNome) {
        if (trechoNome == null || trechoNome.trim().isEmpty()) {
            return Collections.emptyList();
        }

        String sql = "SELECT id, nome, cpf, email, telefone, endereco, ativo FROM leitores "
                + "WHERE LOWER(nome) LIKE ? ORDER BY id";
        List<Leitor> encontrados = new ArrayList<>();

        try (Connection conn = conexaoSQLite.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, "%" + trechoNome.trim().toLowerCase() + "%");
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    encontrados.add(mapearLeitor(rs));
                }
            }
            return Collections.unmodifiableList(encontrados);
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao buscar leitores por nome.", e);
        }
    }

    public List<Leitor> listarTodos() {
        String sql = "SELECT id, nome, cpf, email, telefone, endereco, ativo FROM leitores ORDER BY id";
        List<Leitor> leitores = new ArrayList<>();

        try (Connection conn = conexaoSQLite.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                leitores.add(mapearLeitor(rs));
            }
            return Collections.unmodifiableList(leitores);
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao listar leitores.", e);
        }
    }

    public boolean existeCpf(String cpf, Integer ignorarId) {
        String normalizado = Leitor.normalizarCpf(cpf);
        if (normalizado.isEmpty()) {
            return false;
        }

        String sql = ignorarId == null
                ? "SELECT 1 FROM leitores WHERE cpf = ? LIMIT 1"
                : "SELECT 1 FROM leitores WHERE cpf = ? AND id <> ? LIMIT 1";

        try (Connection conn = conexaoSQLite.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, normalizado);
            if (ignorarId != null) {
                stmt.setInt(2, ignorarId);
            }
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao verificar CPF de leitor.", e);
        }
    }

    public boolean remover(int id) {
        String sql = "DELETE FROM leitores WHERE id = ?";
        try (Connection conn = conexaoSQLite.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            String mensagem = e.getMessage();
            if (mensagem != null && mensagem.toUpperCase().contains("FOREIGN KEY")) {
                throw new IllegalStateException(
                        "Não é possível remover o leitor pois há registros vinculados. Desative o cadastro em vez de remover.",
                        e);
            }
            throw new IllegalStateException("Erro ao remover leitor.", e);
        }
    }

    private void inicializarTabela() {
        String sql = """
                CREATE TABLE IF NOT EXISTS leitores (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    nome TEXT NOT NULL,
                    cpf TEXT NOT NULL UNIQUE,
                    email TEXT NOT NULL DEFAULT '',
                    telefone TEXT NOT NULL DEFAULT '',
                    endereco TEXT NOT NULL DEFAULT '',
                    ativo INTEGER NOT NULL DEFAULT 1
                )
                """;

        try (Connection conn = conexaoSQLite.abrirConexao();
             Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao inicializar tabela de leitores.", e);
        }
    }

    private void inserir(Leitor leitor) {
        String sql = "INSERT INTO leitores (nome, cpf, email, telefone, endereco, ativo) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = conexaoSQLite.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, leitor.getNome());
            stmt.setString(2, leitor.getCpf());
            stmt.setString(3, leitor.getEmail());
            stmt.setString(4, leitor.getTelefone());
            stmt.setString(5, leitor.getEndereco());
            stmt.setInt(6, leitor.isAtivo() ? 1 : 0);
            stmt.executeUpdate();

            try (ResultSet chaves = stmt.getGeneratedKeys()) {
                if (chaves.next()) {
                    leitor.setId(chaves.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao cadastrar leitor.", e);
        }
    }

    private void atualizar(Leitor leitor) {
        String sql = "UPDATE leitores SET nome = ?, cpf = ?, email = ?, telefone = ?, endereco = ?, ativo = ? "
                + "WHERE id = ?";
        try (Connection conn = conexaoSQLite.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, leitor.getNome());
            stmt.setString(2, leitor.getCpf());
            stmt.setString(3, leitor.getEmail());
            stmt.setString(4, leitor.getTelefone());
            stmt.setString(5, leitor.getEndereco());
            stmt.setInt(6, leitor.isAtivo() ? 1 : 0);
            stmt.setInt(7, leitor.getId());

            if (stmt.executeUpdate() == 0) {
                throw new IllegalArgumentException("Leitor não encontrado para atualização.");
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao atualizar leitor.", e);
        }
    }

    private Leitor mapearLeitor(ResultSet rs) throws SQLException {
        return new Leitor(
                rs.getInt("id"),
                rs.getString("nome"),
                rs.getString("cpf"),
                rs.getString("email"),
                rs.getString("telefone"),
                rs.getString("endereco"),
                rs.getInt("ativo") == 1);
    }
}
