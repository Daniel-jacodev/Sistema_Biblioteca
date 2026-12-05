package biblioteca.model.repository;

import biblioteca.model.Emprestimo;
import biblioteca.model.Exemplar;
import biblioteca.model.Leitor;
import biblioteca.model.Livro;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class EmprestimoRepository {
    private final ConexaoSQLite conexaoSQLite;
    private final LeitorRepository leitorRepository;
    private final AcervoRepository acervoRepository;

    public EmprestimoRepository(ConexaoSQLite conexaoSQLite,
                                LeitorRepository leitorRepository,
                                AcervoRepository acervoRepository) {
        if (conexaoSQLite == null || leitorRepository == null || acervoRepository == null) {
            throw new IllegalArgumentException("Dependências do EmprestimoRepository não podem ser nulas.");
        }
        this.conexaoSQLite = conexaoSQLite;
        this.leitorRepository = leitorRepository;
        this.acervoRepository = acervoRepository;
        inicializarTabela();
    }

    public Emprestimo salvar(Emprestimo emprestimo) {
        if (emprestimo == null) {
            throw new IllegalArgumentException("Empréstimo não pode ser nulo.");
        }
        String sql = "INSERT INTO emprestimos "
                + "(leitor_id, exemplar_id, data_emprestimo, data_prevista_devolucao, data_devolucao) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = conexaoSQLite.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, emprestimo.getLeitor().getId());
            stmt.setInt(2, emprestimo.getExemplar().getId());
            stmt.setString(3, emprestimo.getDataEmprestimo().toString());
            stmt.setString(4, emprestimo.getDataPrevistaDevolucao().toString());
            stmt.setString(5, emprestimo.getDataDevolucao() == null ? null : emprestimo.getDataDevolucao().toString());
            stmt.executeUpdate();

            try (ResultSet chaves = stmt.getGeneratedKeys()) {
                if (chaves.next()) {
                    emprestimo.setId(chaves.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao salvar empréstimo.", e);
        }
        return emprestimo;
    }

    public List<Emprestimo> listarTodos() {
        Map<Integer, Leitor> leitores = new HashMap<>();
        for (Leitor leitor : leitorRepository.listarTodos()) {
            leitores.put(leitor.getId(), leitor);
        }
        Map<Integer, Livro> livros = new HashMap<>();
        for (Livro livro : acervoRepository.listarTodos()) {
            livros.put(livro.getId(), livro);
        }

        String sql = "SELECT em.id, em.leitor_id, em.data_emprestimo, em.data_prevista_devolucao, "
                + "em.data_devolucao, e.id AS exemplar_id, e.livro_id, e.numero "
                + "FROM emprestimos em JOIN exemplares e ON e.id = em.exemplar_id "
                + "ORDER BY em.data_emprestimo DESC, em.id DESC";

        List<Emprestimo> emprestimos = new ArrayList<>();
        try (Connection conn = conexaoSQLite.abrirConexao();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                LocalDate devolucao = lerData(rs, "data_devolucao");
                Exemplar exemplar = new Exemplar(rs.getInt("exemplar_id"), rs.getInt("livro_id"),
                        rs.getInt("numero"), devolucao != null);
                emprestimos.add(new Emprestimo(
                        rs.getInt("id"),
                        leitores.get(rs.getInt("leitor_id")),
                        livros.get(rs.getInt("livro_id")),
                        exemplar,
                        lerData(rs, "data_emprestimo"),
                        lerData(rs, "data_prevista_devolucao"),
                        devolucao));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao listar empréstimos.", e);
        }
        return emprestimos;
    }

    private void inicializarTabela() {
        String sql = "CREATE TABLE IF NOT EXISTS emprestimos ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "leitor_id INTEGER NOT NULL REFERENCES leitores(id), "
                + "exemplar_id INTEGER NOT NULL REFERENCES exemplares(id), "
                + "data_emprestimo TEXT NOT NULL, "
                + "data_prevista_devolucao TEXT NOT NULL, "
                + "data_devolucao TEXT)";
        try (Connection conn = conexaoSQLite.abrirConexao();
             Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao criar tabela de empréstimos.", e);
        }
    }

    private static LocalDate lerData(ResultSet rs, String coluna) throws SQLException {
        String valor = rs.getString(coluna);
        return valor == null ? null : LocalDate.parse(valor);
    }
}
