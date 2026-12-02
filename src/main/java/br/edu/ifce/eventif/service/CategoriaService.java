package br.edu.ifce.eventif.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifce.eventif.dto.CategoriaForm;
import br.edu.ifce.eventif.exception.CategoriaDuplicadaException;
import br.edu.ifce.eventif.exception.RecursoNaoEncontradoException;
import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.model.Categoria;
import br.edu.ifce.eventif.repository.CategoriaRepository;
import br.edu.ifce.eventif.repository.EventoRepository;

@Service
public class CategoriaService {

	private final CategoriaRepository categoriaRepository;

	private final EventoRepository eventoRepository;

	public CategoriaService(CategoriaRepository categoriaRepository, EventoRepository eventoRepository) {
		this.categoriaRepository = categoriaRepository;
		this.eventoRepository = eventoRepository;
	}

	@Transactional(readOnly = true)
	public List<Categoria> listarTodas() {
		return categoriaRepository.findAllByOrderByNomeAsc();
	}

	@Transactional(readOnly = true)
	public Categoria buscarPorId(Long categoriaId) {
		return categoriaRepository.findById(categoriaId)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Categoria nao encontrada."));
	}

	@Transactional
	public Categoria criar(CategoriaForm form) {
		String nome = validarNome(form.getNome());
		if (categoriaRepository.existsByNome(nome)) {
			throw new CategoriaDuplicadaException();
		}

		Categoria categoria = new Categoria();
		categoria.setNome(nome);
		return categoriaRepository.save(categoria);
	}

	@Transactional
	public Categoria atualizar(Long categoriaId, CategoriaForm form) {
		Categoria categoria = buscarPorId(categoriaId);
		String nome = validarNome(form.getNome());
		categoriaRepository.findByNome(nome)
				.filter(outra -> !outra.getId().equals(categoriaId))
				.ifPresent(outra -> {
					throw new CategoriaDuplicadaException();
				});

		categoria.setNome(nome);
		return categoriaRepository.save(categoria);
	}

	@Transactional
	public void excluir(Long categoriaId) {
		Categoria categoria = buscarPorId(categoriaId);
		if (eventoRepository.existsByCategoriaId(categoriaId)) {
			throw new RegraNegocioException("Nao e possivel excluir uma categoria que possui eventos.");
		}
		categoriaRepository.delete(categoria);
	}

	/**
	 * O formulario tambem valida o campo, mas o servico protege a regra para
	 * qualquer chamada direta (ex.: testes ou futuras telas).
	 */
	private String validarNome(String nome) {
		if (nome == null || nome.isBlank()) {
			throw new RegraNegocioException("O nome da categoria e obrigatorio.");
		}
		return nome.trim();
	}

}
