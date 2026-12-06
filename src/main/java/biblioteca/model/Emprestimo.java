package biblioteca.model;

import java.time.LocalDate;

public class Emprestimo {
    private int id;
    private final Leitor leitor;
    private final Livro livro;
    private final Exemplar exemplar;
    private final LocalDate dataEmprestimo;
    private final LocalDate dataPrevistaDevolucao;
    private LocalDate dataDevolucao;

    public Emprestimo(Leitor leitor, Livro livro, Exemplar exemplar,
                      LocalDate dataEmprestimo, LocalDate dataPrevistaDevolucao) {
        this(0, leitor, livro, exemplar, dataEmprestimo, dataPrevistaDevolucao, null);
    }

    public Emprestimo(int id, Leitor leitor, Livro livro, Exemplar exemplar,
                      LocalDate dataEmprestimo, LocalDate dataPrevistaDevolucao,
                      LocalDate dataDevolucao) {
        if (leitor == null || livro == null || exemplar == null) {
            throw new IllegalArgumentException("Leitor, livro e exemplar são obrigatórios.");
        }
        if (dataEmprestimo == null || dataPrevistaDevolucao == null) {
            throw new IllegalArgumentException("As datas do empréstimo são obrigatórias.");
        }
        if (dataPrevistaDevolucao.isBefore(dataEmprestimo)) {
            throw new IllegalArgumentException("O prazo de devolução não pode ser anterior à data do empréstimo.");
        }
        this.id = id;
        this.leitor = leitor;
        this.livro = livro;
        this.exemplar = exemplar;
        this.dataEmprestimo = dataEmprestimo;
        this.dataPrevistaDevolucao = dataPrevistaDevolucao;
        this.dataDevolucao = dataDevolucao;
    }
    
    public boolean isAtivo() {
        return dataDevolucao == null;
    }

    public boolean isAtrasado(LocalDate hoje) {
        return isAtivo() && hoje.isAfter(dataPrevistaDevolucao);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        if (this.id != 0) {
            throw new IllegalStateException("O ID do empréstimo já foi definido.");
        }
        this.id = id;
    }

    public Leitor getLeitor() {
        return leitor;
    }

    public Livro getLivro() {
        return livro;
    }

    public Exemplar getExemplar() {
        return exemplar;
    }

    public LocalDate getDataEmprestimo() {
        return dataEmprestimo;
    }

    public LocalDate getDataPrevistaDevolucao() {
        return dataPrevistaDevolucao;
    }

    public LocalDate getDataDevolucao() {
        return dataDevolucao;
    }
}
