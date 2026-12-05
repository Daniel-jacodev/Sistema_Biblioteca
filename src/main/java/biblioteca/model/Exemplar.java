package biblioteca.model;

public class Exemplar {
    private final int id;
    private final int livroId;
    private final int numero;
    private final boolean disponivel;

    public Exemplar(int id, int livroId, int numero, boolean disponivel) {
        if (numero < 1) {
            throw new IllegalArgumentException("O número do exemplar deve ser positivo.");
        }
        this.id = id;
        this.livroId = livroId;
        this.numero = numero;
        this.disponivel = disponivel;
    }

    public int getId() {
        return id;
    }

    public int getLivroId() {
        return livroId;
    }

    public int getNumero() {
        return numero;
    }

    public boolean isDisponivel() {
        return disponivel;
    }

    public String getCodigo() {
        return "L" + livroId + "-E" + numero;
    }

    @Override
    public String toString() {
        return getCodigo();
    }
}
