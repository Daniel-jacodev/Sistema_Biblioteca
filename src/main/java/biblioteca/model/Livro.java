package biblioteca.model;

public class Livro {
    private int id;
    private String titulo;
    private String autor;
    private String genero;
    private int quantidadeExemplares;
    private int quantidadeEmprestada;

    public Livro(String titulo, String autor, String genero, int quantidadeExemplares) {
        this(0, titulo, autor, genero, quantidadeExemplares, 0);
    }

    public Livro(int id, String titulo, String autor, String genero,
                 int quantidadeExemplares, int quantidadeEmprestada) {
        setId(id);
        setTitulo(titulo);
        setAutor(autor);
        setGenero(genero);
        setQuantidadeExemplares(quantidadeExemplares);
        setQuantidadeEmprestada(quantidadeEmprestada);
    }

    public int getQuantidadeDisponivel() {
        return quantidadeExemplares - quantidadeEmprestada;
    }

    public boolean isDisponivel() {
        return getQuantidadeDisponivel() > 0;
    }

    public boolean isEmprestado() {
        return quantidadeEmprestada > 0;
    }

    public String getSituacao() {
        if (isDisponivel()) {
            return "Disponível";
        }
        return "Sem exemplares disponíveis";
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        if (id < 0) {
            throw new IllegalArgumentException("ID do livro não pode ser negativo.");
        }
        this.id = id;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = textoObrigatorio(titulo, "O título do livro é obrigatório.");
    }

    public String getAutor() {
        return autor;
    }

    public void setAutor(String autor) {
        this.autor = textoObrigatorio(autor, "O autor do livro é obrigatório.");
    }

    public String getGenero() {
        return genero;
    }

    public void setGenero(String genero) {
        this.genero = textoObrigatorio(genero, "O gênero literário é obrigatório.");
    }

    public int getQuantidadeExemplares() {
        return quantidadeExemplares;
    }

    public void setQuantidadeExemplares(int quantidadeExemplares) {
        if (quantidadeExemplares < 1) {
            throw new IllegalArgumentException("O livro deve ter pelo menos 1 exemplar.");
        }
        this.quantidadeExemplares = quantidadeExemplares;
    }

    public int getQuantidadeEmprestada() {
        return quantidadeEmprestada;
    }

    public void setQuantidadeEmprestada(int quantidadeEmprestada) {
        if (quantidadeEmprestada < 0 || quantidadeEmprestada > quantidadeExemplares) {
            throw new IllegalArgumentException("Quantidade emprestada inválida.");
        }
        this.quantidadeEmprestada = quantidadeEmprestada;
    }

    private static String textoObrigatorio(String valor, String mensagemErro) {
        if (valor == null || valor.trim().isEmpty()) {
            throw new IllegalArgumentException(mensagemErro);
        }
        return valor.trim();
    }

    @Override
    public String toString() {
        return titulo + " - " + autor;
    }
}
