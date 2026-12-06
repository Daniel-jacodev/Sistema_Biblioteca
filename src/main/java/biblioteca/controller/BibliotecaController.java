package biblioteca.controller;

import biblioteca.model.AuthService;
import biblioteca.model.AvisoVencimento;
import biblioteca.model.Emprestimo;
import biblioteca.model.EmprestimoService;
import biblioteca.model.FiltroAcervo;
import biblioteca.model.Leitor;
import biblioteca.model.Livro;
import biblioteca.model.LivroService;
import biblioteca.model.OrdenacaoLivro;
import biblioteca.model.RelatorioCirculacao;
import biblioteca.model.Usuario;
import biblioteca.model.repository.LeitorRepository;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

public class BibliotecaController {
    private final AuthService authService;
    private final LeitorRepository leitorRepository;
    private final LivroService livroService;
    private final EmprestimoService emprestimoService;

    public BibliotecaController(AuthService authService, LeitorRepository leitorRepository,
                                LivroService livroService, EmprestimoService emprestimoService) {
        if (authService == null || leitorRepository == null
                || livroService == null || emprestimoService == null) {
            throw new IllegalArgumentException("As dependências do BibliotecaController não podem ser nulas.");
        }
        this.authService = authService;
        this.leitorRepository = leitorRepository;
        this.livroService = livroService;
        this.emprestimoService = emprestimoService;
    }

    public boolean existeUsuarioCadastrado() {
        return authService.existeUsuarioCadastrado();
    }

    public Usuario cadastrarUsuario(String nome, String login, String senha) {
        return authService.cadastrarUsuario(nome, login, senha);
    }

    public boolean autenticar(String login, String senha) {
        return authService.autenticar(login, senha);
    }

    public boolean estaAutenticado() {
        return authService.estaAutenticado();
    }

    public Usuario getUsuarioLogado() {
        return authService.getUsuarioLogado();
    }

    public void logout() {
        authService.logout();
    }

    public void alterarSenhaUsuarioLogado(String senhaAtual, String novaSenha) {
        authService.alterarSenhaUsuarioLogado(senhaAtual, novaSenha);
    }

    public List<Usuario> listarUsuarios() {
        return authService.listarUsuarios();
    }

    public Leitor cadastrarLeitor(String nome, String cpf, String email, String telefone, String endereco) {
        authService.exigirAutenticacao();
        Leitor leitor = new Leitor(nome, cpf, email, telefone, endereco);
        return leitorRepository.salvar(leitor);
    }

    public List<Leitor> listarLeitores() {
        authService.exigirAutenticacao();
        return leitorRepository.listarTodos();
    }

    public Optional<Leitor> buscarLeitorPorId(int id) {
        authService.exigirAutenticacao();
        return leitorRepository.buscarPorId(id);
    }

    public Optional<Leitor> buscarLeitorPorCpf(String cpf) {
        authService.exigirAutenticacao();
        return leitorRepository.buscarPorCpf(cpf);
    }

    public List<Leitor> buscarLeitoresPorNome(String trechoNome) {
        authService.exigirAutenticacao();
        return leitorRepository.buscarPorNome(trechoNome);
    }

    public Leitor atualizarLeitor(int id, String nome, String cpf, String email, String telefone, String endereco) {
        authService.exigirAutenticacao();
        Leitor leitor = leitorRepository.buscarPorId(id)
                .orElseThrow(() -> new IllegalArgumentException("Leitor não encontrado com o ID informado."));

        leitor.atualizarDados(nome, cpf, email, telefone, endereco);
        return leitorRepository.salvar(leitor);
    }

    public Leitor alterarStatusLeitor(int id, boolean ativo) {
        authService.exigirAutenticacao();
        Leitor leitor = leitorRepository.buscarPorId(id)
                .orElseThrow(() -> new IllegalArgumentException("Leitor não encontrado com o ID informado."));

        leitor.setAtivo(ativo);
        return leitorRepository.salvar(leitor);
    }

    public void removerLeitor(int id) {
        authService.exigirAutenticacao();
        if (!leitorRepository.remover(id)) {
            throw new IllegalArgumentException("Leitor não encontrado com o ID informado.");
        }
    }

    public Livro cadastrarLivro(String titulo, String autor, String genero, int quantidadeExemplares) {
        authService.exigirAutenticacao();
        return livroService.cadastrarLivro(titulo, autor, genero, quantidadeExemplares);
    }

    public List<Livro> consultarAcervo(FiltroAcervo filtro, OrdenacaoLivro ordenacao) {
        authService.exigirAutenticacao();
        return livroService.consultarAcervo(filtro, ordenacao);
    }

    public Emprestimo registrarEmprestimo(int leitorId, int livroId,
                                          LocalDate dataEmprestimo, LocalDate dataPrevistaDevolucao) {
        authService.exigirAutenticacao();
        return emprestimoService.registrarEmprestimo(leitorId, livroId, dataEmprestimo, dataPrevistaDevolucao);
    }

    public List<Emprestimo> listarEmprestimos() {
        authService.exigirAutenticacao();
        return emprestimoService.listarEmprestimos();
    }

    public List<AvisoVencimento> listarAvisosVencimento() {
        authService.exigirAutenticacao();
        return emprestimoService.listarAvisosVencimento(LocalDate.now());
    }

    public boolean registrarDevolucao(int emprestimoId, int leitorId, int exemplarId) {
        authService.exigirAutenticacao();
        return emprestimoService.registrarDevolucao(emprestimoId, leitorId, exemplarId);
    }

    public RelatorioCirculacao gerarRelatorioCirculacao() {
        authService.exigirAutenticacao();
        return emprestimoService.gerarRelatorioCirculacao(LocalDate.now());
    }

    public RelatorioCirculacao.Mensal gerarRelatorioMensal(YearMonth mes) {
        authService.exigirAutenticacao();
        return emprestimoService.gerarRelatorioMensal(mes, LocalDate.now());
    }
}
