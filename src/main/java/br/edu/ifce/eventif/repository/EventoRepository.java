package br.edu.ifce.eventif.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.edu.ifce.eventif.enums.StatusEvento;
import br.edu.ifce.eventif.model.Evento;
import jakarta.persistence.LockModeType;

public interface EventoRepository extends JpaRepository<Evento, Long> {

	/**
	 * Busca o evento ja carregando categoria e organizador, evitando
	 * LazyInitializationException nas views (open-in-view esta desligado).
	 */
	@Override
	@EntityGraph(attributePaths = { "categoria", "organizador" })
	Optional<Evento> findById(Long id);

	/**
	 * Busca o evento com bloqueio de escrita. Usado no controle de vagas para
	 * serializar inscricoes concorrentes do mesmo evento.
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select e from Evento e where e.id = :id")
	Optional<Evento> findByIdForUpdate(@Param("id") Long id);

	/** Verifica se a categoria possui eventos antes de permitir sua exclusao. */
	boolean existsByCategoriaId(Long categoriaId);

	/** Busca um evento pelo titulo e organizador; usado pela carga inicial idempotente. */
	Optional<Evento> findByTituloAndOrganizadorId(String titulo, Long organizadorId);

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
