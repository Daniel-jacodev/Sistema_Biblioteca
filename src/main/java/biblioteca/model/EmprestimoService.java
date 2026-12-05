package biblioteca.model;

import biblioteca.model.repository.AcervoRepository;
import biblioteca.model.repository.EmprestimoRepository;
import biblioteca.model.repository.LeitorRepository;

import java.time.LocalDate;
import java.util.List;

public class EmprestimoService {
    public static final int PRAZO_PADRAO_DIAS = 14;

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

    public List<Emprestimo> listarEmprestimos() {
        return emprestimoRepository.listarTodos();
    }
}
