package biblioteca.model;

import biblioteca.model.repository.UsuarioRepository;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

public class AuthService {
    private static final String ALGORITMO_HASH = "PBKDF2WithHmacSHA256";
    private static final int ITERACOES = 65536;
    private static final int TAMANHO_CHAVE_BITS = 256;
    private static final int TAMANHO_SALT_BYTES = 16;
    private static final int TAMANHO_MINIMO_SENHA = 4;

    private final UsuarioRepository usuarioRepository;
    private Usuario usuarioLogado;

    public AuthService(UsuarioRepository usuarioRepository) {
        if (usuarioRepository == null) {
            throw new IllegalArgumentException("UsuarioRepository não pode ser nulo.");
        }
        this.usuarioRepository = usuarioRepository;
    }

    public boolean existeUsuarioCadastrado() {
        return !usuarioRepository.estaVazio();
    }

    public Usuario cadastrarUsuario(String nome, String login, String senhaPura) {
        if (existeUsuarioCadastrado() && !estaAutenticado()) {
            throw new IllegalStateException("É necessário estar autenticado para cadastrar novos responsáveis.");
        }
        String senhaHash = gerarHashSenha(senhaPura);
        Usuario usuario = new Usuario(nome, login, senhaHash);
        return usuarioRepository.salvar(usuario);
    }

    public boolean autenticar(String login, String senhaInformada) {
        if (login == null || senhaInformada == null) {
            return false;
        }
        Optional<Usuario> encontrado = usuarioRepository.buscarPorLogin(login);
        if (encontrado.isEmpty()) {
            return false;
        }
        Usuario usuario = encontrado.get();
        if (!verificarSenha(senhaInformada, usuario.getSenhaHash())) {
            return false;
        }
        this.usuarioLogado = usuario;
        return true;
    }

    public boolean estaAutenticado() {
        return usuarioLogado != null;
    }

    public Usuario getUsuarioLogado() {
        return usuarioLogado;
    }

    public void logout() {
        this.usuarioLogado = null;
    }

    public void alterarSenhaUsuarioLogado(String senhaAtual, String novaSenha) {
        exigirAutenticacao();
        if (!verificarSenha(senhaAtual, usuarioLogado.getSenhaHash())) {
            throw new IllegalArgumentException("Senha atual incorreta.");
        }
        Usuario atualizado = new Usuario(
                usuarioLogado.getId(),
                usuarioLogado.getNome(),
                usuarioLogado.getLogin(),
                gerarHashSenha(novaSenha));
        usuarioRepository.salvar(atualizado);
        this.usuarioLogado = atualizado;
    }

    public List<Usuario> listarUsuarios() {
        exigirAutenticacao();
        return usuarioRepository.listarTodos();
    }

    public void exigirAutenticacao() {
        if (!estaAutenticado()) {
            throw new IllegalStateException("Acesso negado. Efetue login para continuar.");
        }
    }

    public static String gerarHashSenha(String senhaPura) {
        validarSenha(senhaPura);
        byte[] salt = new byte[TAMANHO_SALT_BYTES];
        new SecureRandom().nextBytes(salt);
        byte[] hash = derivarHash(senhaPura, salt);
        return Base64.getEncoder().encodeToString(salt) + ":" + Base64.getEncoder().encodeToString(hash);
    }

    public static boolean verificarSenha(String senhaInformada, String senhaHash) {
        if (senhaInformada == null || senhaInformada.isEmpty() || senhaHash == null) {
            return false;
        }
        String[] partes = senhaHash.split(":", 2);
        if (partes.length != 2) {
            return false;
        }
        try {
            byte[] salt = Base64.getDecoder().decode(partes[0]);
            byte[] hashArmazenado = Base64.getDecoder().decode(partes[1]);
            byte[] hashCalculado = derivarHash(senhaInformada, salt);
            return MessageDigest.isEqual(hashArmazenado, hashCalculado);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static byte[] derivarHash(String senha, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(senha.toCharArray(), salt, ITERACOES, TAMANHO_CHAVE_BITS);
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance(ALGORITMO_HASH);
            return factory.generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("Erro ao gerar hash da senha.", e);
        } finally {
            spec.clearPassword();
        }
    }

    private static void validarSenha(String senha) {
        if (senha == null || senha.length() < TAMANHO_MINIMO_SENHA) {
            throw new IllegalArgumentException(
                    "A senha deve conter pelo menos " + TAMANHO_MINIMO_SENHA + " caracteres.");
        }
    }
}
