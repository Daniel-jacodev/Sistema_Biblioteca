package biblioteca.model;

import java.util.Objects;

public class Usuario {
    private int id;
    private String nome;
    private String login;
    private String senhaHash;

    public Usuario(String nome, String login, String senhaHash) {
        this(0, nome, login, senhaHash);
    }

    public Usuario(int id, String nome, String login, String senhaHash) {
        setId(id);
        setNome(nome);
        setLogin(login);
        setSenhaHash(senhaHash);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        if (id < 0) {
            throw new IllegalArgumentException("ID do usuário não pode ser negativo.");
        }
        this.id = id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        if (nome == null || nome.trim().isEmpty()) {
            throw new IllegalArgumentException("O nome do responsável é obrigatório.");
        }
        this.nome = nome.trim();
    }

    public String getLogin() {
        return login;
    }

    public void setLogin(String login) {
        if (login == null || login.trim().isEmpty()) {
            throw new IllegalArgumentException("O login é obrigatório.");
        }
        String normalizado = login.trim().toLowerCase();
        if (normalizado.contains(" ")) {
            throw new IllegalArgumentException("O login não pode conter espaços.");
        }
        this.login = normalizado;
    }

    public String getSenhaHash() {
        return senhaHash;
    }

    public void setSenhaHash(String senhaHash) {
        if (senhaHash == null || !senhaHash.contains(":")) {
            throw new IllegalArgumentException("Hash de senha inválido.");
        }
        this.senhaHash = senhaHash;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Usuario usuario)) {
            return false;
        }
        return login.equalsIgnoreCase(usuario.login);
    }

    @Override
    public int hashCode() {
        return Objects.hash(login.toLowerCase());
    }

    @Override
    public String toString() {
        return String.format("Usuario{id=%d, nome='%s', login='%s'}", id, nome, login);
    }
}
