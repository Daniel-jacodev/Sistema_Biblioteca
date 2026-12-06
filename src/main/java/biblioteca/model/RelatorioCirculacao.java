package biblioteca.model;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

public record RelatorioCirculacao(int ativos, int atrasados, List<TotalMensal> porMes) {
    public record TotalMensal(YearMonth mes, int quantidade) {}

    public record Mensal(YearMonth mes, LocalDate dataReferencia, int ativos, int atrasados, int realizados) {}
}
