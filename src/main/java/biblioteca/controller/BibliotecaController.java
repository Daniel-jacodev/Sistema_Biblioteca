package biblioteca.controller;

import biblioteca.model.AuthService;
import biblioteca.model.Leitor;
import biblioteca.model.Usuario;
import biblioteca.model.repository.LeitorRepository;

import java.util.List;
import java.util.Optional;

public class BibliotecaController {
    private final AuthService authService;
    private final LeitorRepository leitorRepository;

    public BibliotecaController(AuthService authService, LeitorRepository leitorRepository) {
        if (authService == null || leitorRepository == null) {
            throw new IllegalArgumentException("AuthService e LeitorRepository não podem ser nulos.");
        }
        this.authService = authService;
        this.leitorRepository = leitorRepository;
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
}
