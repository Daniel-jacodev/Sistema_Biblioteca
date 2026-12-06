package biblioteca.model;

import biblioteca.model.repository.AcervoRepository;
import biblioteca.model.repository.EmprestimoRepository;
import biblioteca.model.repository.LeitorRepository;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class EmprestimoService {
    public static final int PRAZO_PADRAO_DIAS = 14;
    private static final int ANTECEDENCIA_AVISO_DIAS = 3;

    private final EmprestimoRepository emprestimoRepository;
    private final AcervoRepository acervoRepository;
    private final LeitorRepository leitorRepository;

    public EmprestimoService(EmprestimoRepository emprestimoRepository,
                             AcervoRepository acervoRepository,
                             LeitorRepository leitorRepository) {
        if (emprestimoRepository == null || acervoRepository == null || leitorRepository == null) {
            throw new IllegalArgumentException("Dependências do EmprestimoService não podem ser nulas.");
        }
        this.emprestimoRepository = emprestimoRepository;
        this.acervoRepository = acervoRepository;
        this.leitorRepository = leitorRepository;
    }

    public Emprestimo registrarEmprestimo(int leitorId, int livroId,
                                          LocalDate dataEmprestimo, LocalDate dataPrevistaDevolucao) {
        Leitor leitor = leitorRepository.buscarPorId(leitorId)
                .orElseThrow(() -> new IllegalArgumentException("Leitor não encontrado."));
        if (!leitor.isAtivo()) {
            throw new IllegalArgumentException("O leitor " + leitor.getNome() + " está inativo.");
        }

        Livro livro = acervoRepository.buscarPorId(livroId)
                .orElseThrow(() -> new IllegalArgumentException("Livro não encontrado."));

        Exemplar exemplar = acervoRepository.buscarExemplarDisponivel(livroId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "O livro \"" + livro.getTitulo() + "\" não tem exemplares disponíveis."));

        Emprestimo emprestimo = new Emprestimo(leitor, livro, exemplar, dataEmprestimo, dataPrevistaDevolucao);
        return emprestimoRepository.salvar(emprestimo);
    }

    public boolean registrarDevolucao(int emprestimoId, int leitorId, int exemplarId) {
        return emprestimoRepository.registrarDevolucao(emprestimoId, leitorId, exemplarId, LocalDate.now());
    }

    public List<Emprestimo> listarEmprestimos() {
        return emprestimoRepository.listarTodos();
    }

    public List<AvisoVencimento> listarAvisosVencimento(LocalDate hoje) {
        return emprestimoRepository.listarAvisosVencimento(hoje, hoje.plusDays(ANTECEDENCIA_AVISO_DIAS));
    }

    public RelatorioCirculacao gerarRelatorioCirculacao(LocalDate hoje) {
        int ativos = 0;
        int atrasados = 0;
        Map<YearMonth, Integer> porMes = new TreeMap<>(Comparator.reverseOrder());

        for (Emprestimo emprestimo : listarEmprestimos()) {
            if (emprestimo.isAtivo()) {
                ativos++;
            }
            if (emprestimo.isAtrasado(hoje)) {
                atrasados++;
            }
            porMes.merge(YearMonth.from(emprestimo.getDataEmprestimo()), 1, Integer::sum);
        }

        List<RelatorioCirculacao.TotalMensal> totaisMensais = porMes.entrySet().stream()
                .map(mes -> new RelatorioCirculacao.TotalMensal(mes.getKey(), mes.getValue()))
                .toList();
        return new RelatorioCirculacao(ativos, atrasados, totaisMensais);
    }

    public RelatorioCirculacao.Mensal gerarRelatorioMensal(YearMonth mes, LocalDate hoje) {
        YearMonth mesAtual = YearMonth.from(hoje);
        if (mes.isAfter(mesAtual)) {
            throw new IllegalArgumentException("Selecione o mês atual ou um mês anterior.");
        }
        LocalDate referencia = mes.equals(mesAtual) ? hoje : mes.atEndOfMonth();
        int ativos = 0;
        int atrasados = 0;
        int realizados = 0;

        for (Emprestimo emprestimo : listarEmprestimos()) {
            LocalDate inicio = emprestimo.getDataEmprestimo();
            if (inicio.isAfter(referencia)) {
                continue;
            }
            if (YearMonth.from(inicio).equals(mes)) {
                realizados++;
            }

            LocalDate devolucao = emprestimo.getDataDevolucao();
            if (devolucao == null || devolucao.isAfter(referencia)) {
                ativos++;
                if (referencia.isAfter(emprestimo.getDataPrevistaDevolucao())) {
                    atrasados++;
                }
            }
        }
        return new RelatorioCirculacao.Mensal(mes, referencia, ativos, atrasados, realizados);
    }
}
