package biblioteca;

import biblioteca.controller.BibliotecaController;
import biblioteca.model.AuthService;
import biblioteca.model.DadosIniciais;
import biblioteca.model.EmprestimoService;
import biblioteca.model.LivroService;
import biblioteca.model.repository.AcervoRepository;
import biblioteca.model.repository.ConexaoSQLite;
import biblioteca.model.repository.EmprestimoRepository;
import biblioteca.model.repository.LeitorRepository;
import biblioteca.model.repository.UsuarioRepository;
import biblioteca.view.BibliotecaView;

public class Main {
    private static final int PORTA_PADRAO = 8080;

    public static void main(String[] args) throws Exception {
        int porta = args.length == 0 ? PORTA_PADRAO : Integer.parseInt(args[0]);
        if (porta < 1 || porta > 65535) {
            throw new IllegalArgumentException("A porta deve estar entre 1 e 65535.");
        }
        ConexaoSQLite conexao = new ConexaoSQLite();

        UsuarioRepository usuarioRepository = new UsuarioRepository(conexao);
        LeitorRepository leitorRepository = new LeitorRepository(conexao);
        AcervoRepository acervoRepository = new AcervoRepository(conexao);
        EmprestimoRepository emprestimoRepository =
                new EmprestimoRepository(conexao, leitorRepository, acervoRepository);

        AuthService authService = new AuthService(usuarioRepository);
        LivroService livroService = new LivroService(acervoRepository);
        EmprestimoService emprestimoService =
                new EmprestimoService(emprestimoRepository, acervoRepository, leitorRepository);

        new DadosIniciais(authService, livroService, emprestimoService,
                leitorRepository, acervoRepository, emprestimoRepository).popularSeVazio();

        BibliotecaController controller =
                new BibliotecaController(authService, leitorRepository, livroService, emprestimoService);

        new BibliotecaView(controller, porta).iniciar();
    }
}
