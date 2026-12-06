package biblioteca.model;

import java.time.LocalDate;

public record AvisoVencimento(int emprestimoId, String livro, String leitor, LocalDate prazo, long diasRestantes) {}
