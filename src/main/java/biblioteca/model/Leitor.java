package biblioteca.model;

import java.util.Objects;

public class Leitor {
    private int id;
    private String nome;
    private String cpf;
    private String email;
    private String telefone;
    private String endereco;
    private boolean ativo;

    public Leitor(String nome, String cpf, String email, String telefone, String endereco) {
        this(0, nome, cpf, email, telefone, endereco, true);
    }

    public Leitor(int id, String nome, String cpf, String email, String telefone, String endereco, boolean ativo) {
        setId(id);
        setNome(nome);
        setCpf(cpf);
        setEmail(email);
        setTelefone(telefone);
        setEndereco(endereco);
        this.ativo = ativo;
    }

    public static String normalizarCpf(String cpf) {
        if (cpf == null) {
            return "";
        }
        return cpf.replaceAll("\\D", "");
    }

    public static String formatarCpf(String cpf) {
        String digitos = normalizarCpf(cpf);
        if (digitos.length() != 11) {
            return digitos;
        }
        return digitos.substring(0, 3) + "."
                + digitos.substring(3, 6) + "."
                + digitos.substring(6, 9) + "-"
                + digitos.substring(9);
    }

    public void atualizarDados(String nome, String cpf, String email, String telefone, String endereco) {
        setNome(nome);
        setCpf(cpf);
        setEmail(email);
        setTelefone(telefone);
        setEndereco(endereco);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        if (id < 0) {
            throw new IllegalArgumentException("ID do leitor não pode ser negativo.");
        }
        this.id = id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        if (nome == null || nome.trim().isEmpty()) {
            throw new IllegalArgumentException("O nome do leitor é obrigatório.");
        }
        this.nome = nome.trim();
    }

    public String getCpf() {
        return cpf;
    }

    public String getCpfFormatado() {
        return formatarCpf(cpf);
    }

    public void setCpf(String cpf) {
        String normalizado = normalizarCpf(cpf);
        if (normalizado.length() != 11) {
            throw new IllegalArgumentException("O CPF deve conter exatamente 11 dígitos numéricos.");
        }
        this.cpf = normalizado;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            this.email = "";
            return;
        }
        String limpo = email.trim();
        if (!limpo.contains("@") || !limpo.contains(".")) {
            throw new IllegalArgumentException("E-mail inválido.");
        }
        this.email = limpo;
    }

    public String getTelefone() {
        return telefone;
    }

    public void setTelefone(String telefone) {
        this.telefone = telefone == null ? "" : telefone.trim();
    }

    public String getEndereco() {
        return endereco;
    }

    public void setEndereco(String endereco) {
        this.endereco = endereco == null ? "" : endereco.trim();
    }

    public boolean isAtivo() {
        return ativo;
    }

    public void setAtivo(boolean ativo) {
        this.ativo = ativo;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Leitor leitor)) {
            return false;
        }
        return cpf.equals(leitor.cpf);
    }

    @Override
    public int hashCode() {
        return Objects.hash(cpf);
    }

    @Override
    public String toString() {
        return String.format(
                "ID: %d | Nome: %s | CPF: %s | E-mail: %s | Telefone: %s | Endereço: %s | Status: %s",
                id,
                nome,
                getCpfFormatado(),
                email.isEmpty() ? "-" : email,
                telefone.isEmpty() ? "-" : telefone,
                endereco.isEmpty() ? "-" : endereco,
                ativo ? "Ativo" : "Inativo");
    }
}
