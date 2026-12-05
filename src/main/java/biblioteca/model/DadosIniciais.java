package biblioteca.model;

import biblioteca.model.repository.AcervoRepository;
import biblioteca.model.repository.EmprestimoRepository;
import biblioteca.model.repository.LeitorRepository;

import java.time.LocalDate;

public class DadosIniciais {
    public static final String LOGIN_PADRAO = "admin";
    public static final String SENHA_PADRAO = "admin123";

    private final AuthService authService;
    private final LivroService livroService;
    private final EmprestimoService emprestimoService;
    private final LeitorRepository leitorRepository;
    private final AcervoRepository acervoRepository;
    private final EmprestimoRepository emprestimoRepository;

    public DadosIniciais(AuthService authService, LivroService livroService, EmprestimoService emprestimoService,
                         LeitorRepository leitorRepository, AcervoRepository acervoRepository,
                         EmprestimoRepository emprestimoRepository) {
        this.authService = authService;
        this.livroService = livroService;
        this.emprestimoService = emprestimoService;
        this.leitorRepository = leitorRepository;
        this.acervoRepository = acervoRepository;
        this.emprestimoRepository = emprestimoRepository;
    }

    public void popularSeVazio() {
        if (!acervoRepository.listarTodos().isEmpty()) {
            return;
        }

        try {
            authService.cadastrarUsuario("Administrador", LOGIN_PADRAO, SENHA_PADRAO);
        } catch (IllegalArgumentException loginJaExiste) {
        }

        Livro domCasmurro = livroService.cadastrarLivro("Dom Casmurro", "Machado de Assis", "Romance", 3);
        Livro capitaes = livroService.cadastrarLivro("Capitães da Areia", "Jorge Amado", "Romance", 2);
        Livro vidasSecas = livroService.cadastrarLivro("Vidas Secas", "Graciliano Ramos", "Romance", 2);
        Livro horaEstrela = livroService.cadastrarLivro("A Hora da Estrela", "Clarice Lispector", "Romance", 1);
        Livro quinze = livroService.cadastrarLivro("O Quinze", "Rachel de Queiroz", "Romance", 2);
        Livro iracema = livroService.cadastrarLivro("Iracema", "José de Alencar", "Romance", 2);
        Livro pequenoPrincipe = livroService.cadastrarLivro("O Pequeno Príncipe", "Antoine de Saint-Exupéry", "Infantil", 4);
        Livro sitio = livroService.cadastrarLivro("Reinações de Narizinho", "Monteiro Lobato", "Infantil", 2);
        Livro antologia = livroService.cadastrarLivro("Antologia Poética", "Carlos Drummond de Andrade", "Poesia", 1);
        livroService.cadastrarLivro("Sapiens", "Yuval Noah Harari", "História", 2);
        livroService.cadastrarLivro("O Alienista", "Machado de Assis", "Conto", 1);
        livroService.cadastrarLivro("Morte e Vida Severina", "João Cabral de Melo Neto", "Poesia", 2);

        Leitor ana = leitorRepository.salvar(new Leitor("Ana Beatriz Rocha", "111.222.333-44",
                "ana.rocha@email.com", "(88) 99911-2233", "Rua das Flores, 120"));
        Leitor bruno = leitorRepository.salvar(new Leitor("Bruno Carvalho", "222.333.444-55",
                "bruno.c@email.com", "(88) 99922-3344", "Av. Central, 45"));
        Leitor carla = leitorRepository.salvar(new Leitor("Carla Menezes", "333.444.555-66",
                "", "(88) 99933-4455", "Rua do Sol, 8"));
        Leitor diego = leitorRepository.salvar(new Leitor("Diego Fernandes", "444.555.666-77",
                "diego.f@email.com", "", "Travessa Lima, 300"));
        Leitor elisa = leitorRepository.salvar(new Leitor("Elisa Martins", "555.666.777-88",
                "elisa.m@email.com", "(88) 99955-6677", "Rua Nova, 77"));

        LocalDate hoje = LocalDate.now();

        devolvido(ana, domCasmurro, hoje.minusDays(95), 14, hoje.minusDays(84));
        devolvido(bruno, iracema, hoje.minusDays(80), 14, hoje.minusDays(70));
        devolvido(carla, pequenoPrincipe, hoje.minusDays(62), 14, hoje.minusDays(50));
        devolvido(diego, vidasSecas, hoje.minusDays(55), 14, hoje.minusDays(40));
        devolvido(elisa, antologia, hoje.minusDays(33), 14, hoje.minusDays(25));

        emprestimoService.registrarEmprestimo(bruno.getId(), horaEstrela.getId(), hoje.minusDays(30), hoje.minusDays(16));
        emprestimoService.registrarEmprestimo(diego.getId(), quinze.getId(), hoje.minusDays(25), hoje.minusDays(11));
        emprestimoService.registrarEmprestimo(ana.getId(), sitio.getId(), hoje.minusDays(20), hoje.minusDays(6));

        emprestimoService.registrarEmprestimo(carla.getId(), capitaes.getId(), hoje.minusDays(10), hoje.plusDays(4));
        emprestimoService.registrarEmprestimo(elisa.getId(), capitaes.getId(), hoje.minusDays(5), hoje.plusDays(9));
        emprestimoService.registrarEmprestimo(ana.getId(), domCasmurro.getId(), hoje.minusDays(3), hoje.plusDays(11));
        emprestimoService.registrarEmprestimo(bruno.getId(), pequenoPrincipe.getId(), hoje.minusDays(1), hoje.plusDays(13));
        emprestimoService.registrarEmprestimo(carla.getId(), antologia.getId(), hoje, hoje.plusDays(14));
    }

    private void devolvido(Leitor leitor, Livro livro, LocalDate data, int prazoDias, LocalDate devolucao) {
        Exemplar exemplar = acervoRepository.buscarExemplarDisponivel(livro.getId())
                .orElseThrow(() -> new IllegalStateException("Sem exemplar para os dados iniciais."));
        emprestimoRepository.salvar(new Emprestimo(0, leitor, livro, exemplar,
                data, data.plusDays(prazoDias), devolucao));
    }
}
