package biblioteca.model.repository;

import biblioteca.model.Exemplar;
import biblioteca.model.Livro;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class AcervoRepository {
    private static final String SELECT_LIVROS_COM_QUANTIDADES =
            "SELECT l.id, l.titulo, l.autor, l.genero, "
            + "COUNT(e.id) AS total, COUNT(em.id) AS emprestados "
            + "FROM livros l "
            + "JOIN exemplares e ON e.livro_id = l.id "
            + "LEFT JOIN emprestimos em ON em.exemplar_id = e.id AND em.data_devolucao IS NULL ";

    private final ConexaoSQLite conexaoSQLite;

    public AcervoRepository(ConexaoSQLite conexaoSQLite) {
        if (conexaoSQLite == null) {
            throw new IllegalArgumentException("ConexaoSQLite não pode ser nula.");
        }
        this.conexaoSQLite = conexaoSQLite;
        inicializarTabelas();
    }

    public Livro salvar(Livro livro) {
        if (livro == null) {
            throw new IllegalArgumentException("Livro não pode ser nulo.");
        }
        if (livro.getId() != 0) {
            throw new IllegalArgumentException("Este livro já está cadastrado.");
        }

        String sqlLivro = "INSERT INTO livros (titulo, autor, genero) VALUES (?, ?, ?)";
        String sqlExemplar = "INSERT INTO exemplares (livro_id, numero) VALUES (?, ?)";

        try (Connection conn = conexaoSQLite.abrirConexao()) {
            conn.setAutoCommit(false);
            try (PreparedStatement stmtLivro = conn.prepareStatement(sqlLivro, Statement.RETURN_GENERATED_KEYS);
                 PreparedStatement stmtExemplar = conn.prepareStatement(sqlExemplar)) {
                stmtLivro.setString(1, livro.getTitulo());
                stmtLivro.setString(2, livro.getAutor());
                stmtLivro.setString(3, livro.getGenero());
                stmtLivro.executeUpdate();

                try (ResultSet chaves = stmtLivro.getGeneratedKeys()) {
                    if (!chaves.next()) {
                        throw new SQLException("O banco não retornou o ID do livro.");
                    }
                    livro.setId(chaves.getInt(1));
                }

                for (int numero = 1; numero <= livro.getQuantidadeExemplares(); numero++) {
                    stmtExemplar.setInt(1, livro.getId());
                    stmtExemplar.setInt(2, numero);
                    stmtExemplar.addBatch();
                }
                stmtExemplar.executeBatch();
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                livro.setId(0);
                throw e;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao salvar livro.", e);
        }
        return livro;
    }

    public List<Livro> listarTodos() {
        String sql = SELECT_LIVROS_COM_QUANTIDADES + "GROUP BY l.id";
        List<Livro> livros = new ArrayList<>();
        try (Connection conn = conexaoSQLite.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                livros.add(mapearLivro(rs));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao listar livros.", e);
        }
        return livros;
    }

    public Optional<Livro> buscarPorId(int id) {
        String sql = SELECT_LIVROS_COM_QUANTIDADES + "WHERE l.id = ? GROUP BY l.id";
        try (Connection conn = conexaoSQLite.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? Optional.of(mapearLivro(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao buscar livro.", e);
        }
    }

    public Optional<Exemplar> buscarExemplarDisponivel(int livroId) {
        String sql = "SELECT e.id, e.livro_id, e.numero FROM exemplares e "
                + "WHERE e.livro_id = ? AND NOT EXISTS ("
                + "  SELECT 1 FROM emprestimos em "
                + "  WHERE em.exemplar_id = e.id AND em.data_devolucao IS NULL) "
                + "ORDER BY e.numero LIMIT 1";
        try (Connection conn = conexaoSQLite.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, livroId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(new Exemplar(rs.getInt("id"), rs.getInt("livro_id"), rs.getInt("numero"), true));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao buscar exemplar disponível.", e);
        }
    }

    private void inicializarTabelas() {
        String sqlLivros = "CREATE TABLE IF NOT EXISTS livros ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "titulo TEXT NOT NULL, "
                + "autor TEXT NOT NULL, "
                + "genero TEXT NOT NULL)";
        String sqlExemplares = "CREATE TABLE IF NOT EXISTS exemplares ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "livro_id INTEGER NOT NULL REFERENCES livros(id), "
                + "numero INTEGER NOT NULL, "
                + "UNIQUE (livro_id, numero))";
        try (Connection conn = conexaoSQLite.abrirConexao();
             Statement stmt = conn.createStatement()) {
            stmt.execute(sqlLivros);
            stmt.execute(sqlExemplares);
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao criar tabelas do acervo.", e);
        }
    }

    private Livro mapearLivro(ResultSet rs) throws SQLException {
        return new Livro(
                rs.getInt("id"),
                rs.getString("titulo"),
                rs.getString("autor"),
                rs.getString("genero"),
                rs.getInt("total"),
                rs.getInt("emprestados"));
    }
}
