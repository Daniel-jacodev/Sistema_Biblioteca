package biblioteca.model;

import java.util.function.Predicate;

public enum FiltroAcervo {
    TODOS("Todos", livro -> true),
    DISPONIVEIS("Disponíveis", Livro::isDisponivel),
    INDISPONIVEIS("Sem exemplares disponíveis", livro -> !livro.isDisponivel()),
    EMPRESTADOS("Emprestados", Livro::isEmprestado);

    private final String descricao;
    private final Predicate<Livro> regra;

    FiltroAcervo(String descricao, Predicate<Livro> regra) {
        this.descricao = descricao;
        this.regra = regra;
    }

    public String getDescricao() {
        return descricao;
    }

    public boolean aceita(Livro livro) {
        return regra.test(livro);
    }

    public static FiltroAcervo deTexto(String valor) {
        for (FiltroAcervo filtro : values()) {
            if (filtro.name().equalsIgnoreCase(valor)) {
                return filtro;
            }
        }
        return TODOS;
    }
}
