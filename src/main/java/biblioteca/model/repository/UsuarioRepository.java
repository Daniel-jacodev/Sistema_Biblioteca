package biblioteca.model.repository;

import biblioteca.model.Usuario;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

public class UsuarioRepository {
    private final ConexaoSQLite conexaoSQLite;

    public UsuarioRepository() {
        this(new ConexaoSQLite());
    }

    public UsuarioRepository(ConexaoSQLite conexaoSQLite) {
        if (conexaoSQLite == null) {
            throw new IllegalArgumentException("ConexaoSQLite não pode ser nula.");
        }
        this.conexaoSQLite = conexaoSQLite;
        inicializarTabela();
    }

    public Usuario salvar(Usuario usuario) {
        if (usuario == null) {
            throw new IllegalArgumentException("Usuário não pode ser nulo.");
        }

        Integer idIgnorado = usuario.getId() == 0 ? null : usuario.getId();
        if (existeLogin(usuario.getLogin(), idIgnorado)) {
            throw new IllegalArgumentException("Já existe um responsável cadastrado com o login informado.");
        }

        if (usuario.getId() == 0) {
            inserir(usuario);
        } else {
            atualizar(usuario);
        }

        return usuario;
    }

    public Optional<Usuario> buscarPorLogin(String login) {
        if (login == null || login.trim().isEmpty()) {
            return Optional.empty();
        }

        String sql = "SELECT id, nome, login, senha_hash FROM usuarios WHERE LOWER(login) = LOWER(?)";
        try (Connection conn = conexaoSQLite.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, login.trim());
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapearUsuario(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao buscar usuário por login.", e);
        }
    }

    public List<Usuario> listarTodos() {
        String sql = "SELECT id, nome, login, senha_hash FROM usuarios ORDER BY id";
        List<Usuario> usuarios = new ArrayList<>();

        try (Connection conn = conexaoSQLite.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                usuarios.add(mapearUsuario(rs));
            }
            return Collections.unmodifiableList(usuarios);
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao listar usuários.", e);
        }
    }

    public boolean existeLogin(String login, Integer ignorarId) {
        if (login == null || login.trim().isEmpty()) {
            return false;
        }

        String sql = ignorarId == null
                ? "SELECT 1 FROM usuarios WHERE LOWER(login) = LOWER(?) LIMIT 1"
                : "SELECT 1 FROM usuarios WHERE LOWER(login) = LOWER(?) AND id <> ? LIMIT 1";

        try (Connection conn = conexaoSQLite.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, login.trim());
            if (ignorarId != null) {
                stmt.setInt(2, ignorarId);
            }
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao verificar login de usuário.", e);
        }
    }

    public boolean estaVazio() {
        String sql = "SELECT 1 FROM usuarios LIMIT 1";
        try (Connection conn = conexaoSQLite.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            return !rs.next();
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao verificar tabela de usuários.", e);
        }
    }

    private void inicializarTabela() {
        String sql = """
                CREATE TABLE IF NOT EXISTS usuarios (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    nome TEXT NOT NULL,
                    login TEXT NOT NULL UNIQUE COLLATE NOCASE,
                    senha_hash TEXT NOT NULL
                )
                """;

        try (Connection conn = conexaoSQLite.abrirConexao();
             Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao inicializar tabela de usuários.", e);
        }
    }

    private void inserir(Usuario usuario) {
        String sql = "INSERT INTO usuarios (nome, login, senha_hash) VALUES (?, ?, ?)";
        try (Connection conn = conexaoSQLite.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, usuario.getNome());
            stmt.setString(2, usuario.getLogin());
            stmt.setString(3, usuario.getSenhaHash());
            stmt.executeUpdate();

            try (ResultSet chaves = stmt.getGeneratedKeys()) {
                if (chaves.next()) {
                    usuario.setId(chaves.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao cadastrar usuário.", e);
        }
    }

    private void atualizar(Usuario usuario) {
        String sql = "UPDATE usuarios SET nome = ?, login = ?, senha_hash = ? WHERE id = ?";
        try (Connection conn = conexaoSQLite.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, usuario.getNome());
            stmt.setString(2, usuario.getLogin());
            stmt.setString(3, usuario.getSenhaHash());
            stmt.setInt(4, usuario.getId());

            if (stmt.executeUpdate() == 0) {
                throw new IllegalArgumentException("Usuário não encontrado para atualização.");
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao atualizar usuário.", e);
        }
    }

    private Usuario mapearUsuario(ResultSet rs) throws SQLException {
        return new Usuario(
                rs.getInt("id"),
                rs.getString("nome"),
                rs.getString("login"),
                rs.getString("senha_hash"));
    }
}
