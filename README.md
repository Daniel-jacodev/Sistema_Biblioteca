# Biblioteca Comunitária

Sistema web em Java (MVC) com persistência em SQLite. A interface usa o
servidor HTTP embutido no JDK, então não é preciso nenhum framework.

## Como executar

Requer JDK 17 ou superior.

```bash
javac -encoding UTF-8 -d out -cp lib/sqlite-jdbc-3.54.1.0.jar $(find src -name '*.java')
java -cp "out:lib/sqlite-jdbc-3.54.1.0.jar" biblioteca.Main
```

Acesse http://localhost:8080. No primeiro acesso, crie a conta do responsável.
Rode a partir da raiz do projeto: as páginas ficam em `web/` e o banco em `data/biblioteca.db`.
Na primeira execução o banco é populado com dados de exemplo (login `admin`, senha `admin123`). No Windows, troque `:` por `;` no `-cp`.

## Estrutura

```text
src/main/java/biblioteca/
├── Main.java
├── controller/
│   └── BibliotecaController.java
├── model/
│   ├── Livro.java
│   ├── Exemplar.java
│   ├── Leitor.java
│   ├── Emprestimo.java
│   ├── RelatorioCirculacao.java
│   ├── Usuario.java
│   └── repository/
│       ├── AcervoRepository.java
│       ├── EmprestimoRepository.java
│       ├── LeitorRepository.java
│       └── UsuarioRepository.java
└── view/
    └── BibliotecaView.java
```
