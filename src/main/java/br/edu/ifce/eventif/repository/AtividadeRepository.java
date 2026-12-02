package br.edu.ifce.eventif.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.ifce.eventif.model.Atividade;

public interface AtividadeRepository extends JpaRepository<Atividade, Long> {

	/**
	 * Lista as atividades de um evento na ordem de inicio. Quem chama ja possui o
	 * evento, por isso nao ha necessidade de carregar essa associacao aqui.
	 */
	List<Atividade> findByEventoIdOrderByInicioAsc(Long eventoId);

}
