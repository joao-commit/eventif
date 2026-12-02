package br.edu.ifce.eventif.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.ifce.eventif.model.Atividade;

public interface AtividadeRepository extends JpaRepository<Atividade, Long> {

	/** Busca a atividade ja carregando o evento ao qual pertence. */
	@Override
	@EntityGraph(attributePaths = { "evento" })
	Optional<Atividade> findById(Long id);

	/** Verifica se o evento possui atividades antes de permitir sua exclusao. */
	boolean existsByEventoId(Long eventoId);

	/** Verifica se a atividade ja foi criada na carga inicial idempotente. */
	boolean existsByEventoIdAndTitulo(Long eventoId, String titulo);

	/**
	 * Lista as atividades de um evento na ordem de inicio. Quem chama ja possui o
	 * evento, por isso nao ha necessidade de carregar essa associacao aqui.
	 */
	List<Atividade> findByEventoIdOrderByInicioAsc(Long eventoId);

}
