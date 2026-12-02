package br.edu.ifce.eventif.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.ifce.eventif.model.Categoria;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {

	/** Busca a categoria pelo nome. */
	Optional<Categoria> findByNome(String nome);

	/** Verifica se a categoria ja existe antes de cadastra-la. */
	boolean existsByNome(String nome);

	/** Lista as categorias em ordem alfabetica para exibicao. */
	List<Categoria> findAllByOrderByNomeAsc();

}
