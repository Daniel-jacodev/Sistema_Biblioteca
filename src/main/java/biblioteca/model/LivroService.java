package biblioteca.model;

import biblioteca.model.repository.AcervoRepository;

import java.util.List;
import java.util.Optional;

public class LivroService {
    private final AcervoRepository acervoRepository;

    public LivroService(AcervoRepository acervoRepository) {
        if (acervoRepository == null) {
            throw new IllegalArgumentException("AcervoRepository não pode ser nulo.");
        }
        this.acervoRepository = acervoRepository;
    }

    public Livro cadastrarLivro(String titulo, String autor, String genero, int quantidadeExemplares) {
        Livro livro = new Livro(titulo, autor, genero, quantidadeExemplares);
        return acervoRepository.salvar(livro);
    }

    public List<Livro> consultarAcervo(FiltroAcervo filtro, OrdenacaoLivro ordenacao) {
        return acervoRepository.listarTodos().stream()
                .filter(filtro::aceita)
                .sorted(ordenacao.getComparador())
                .toList();
    }

    public Optional<Livro> buscarPorId(int id) {
        return acervoRepository.buscarPorId(id);
    }
}
