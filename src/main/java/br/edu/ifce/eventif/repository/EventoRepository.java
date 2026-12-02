package br.edu.ifce.eventif.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.ifce.eventif.enums.StatusEvento;
import br.edu.ifce.eventif.model.Evento;

public interface EventoRepository extends JpaRepository<Evento, Long> {

	/**
	 * Consulta paginada por status. O EntityGraph carrega categoria e organizador
	 * na mesma consulta, evitando N+1 e LazyInitializationException nas views.
	 */
	@EntityGraph(attributePaths = { "categoria", "organizador" })
	Page<Evento> findByStatus(StatusEvento status, Pageable pageable);

	/** Consulta paginada por categoria, para os filtros da listagem publica. */
	@EntityGraph(attributePaths = { "categoria", "organizador" })
	Page<Evento> findByCategoriaId(Long categoriaId, Pageable pageable);

	/** Consulta paginada combinando status e categoria. */
	@EntityGraph(attributePaths = { "categoria", "organizador" })
	Page<Evento> findByStatusAndCategoriaId(StatusEvento status, Long categoriaId, Pageable pageable);

	/** Lista os eventos de um organizador (painel do organizador). */
	@EntityGraph(attributePaths = { "categoria" })
	List<Evento> findByOrganizadorId(Long organizadorId);

}
