package biblioteca.model;

import java.util.Comparator;

public enum OrdenacaoLivro {
    TITULO("Título", Comparator.comparing(Livro::getTitulo, String.CASE_INSENSITIVE_ORDER)),
    AUTOR("Autor", Comparator.comparing(Livro::getAutor, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(Livro::getTitulo, String.CASE_INSENSITIVE_ORDER)),
    DISPONIVEIS("Quantidade disponível",
            Comparator.comparingInt(Livro::getQuantidadeDisponivel).reversed()
                    .thenComparing(Livro::getTitulo, String.CASE_INSENSITIVE_ORDER));

    private final String descricao;
    private final Comparator<Livro> comparador;

    OrdenacaoLivro(String descricao, Comparator<Livro> comparador) {
        this.descricao = descricao;
        this.comparador = comparador;
    }

    public String getDescricao() {
        return descricao;
    }

    public Comparator<Livro> getComparador() {
        return comparador;
    }

    public static OrdenacaoLivro deTexto(String valor) {
        for (OrdenacaoLivro opcao : values()) {
            if (opcao.name().equalsIgnoreCase(valor)) {
                return opcao;
            }
        }
        return TITULO;
    }
}
