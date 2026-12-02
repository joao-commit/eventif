package br.edu.ifce.eventif.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.ifce.eventif.model.Inscricao;

public interface InscricaoRepository extends JpaRepository<Inscricao, Long> {

	/** Lista as inscricoes de uma atividade, ja trazendo o participante. */
	@EntityGraph(attributePaths = { "usuario" })
	List<Inscricao> findByAtividadeId(Long atividadeId);

	/** Lista as inscricoes de um participante com a atividade e o evento carregados. */
	@EntityGraph(attributePaths = { "atividade", "atividade.evento" })
	List<Inscricao> findByUsuarioId(Long usuarioId);

	/** Busca a inscricao de um participante em uma atividade. */
	Optional<Inscricao> findByUsuarioIdAndAtividadeId(Long usuarioId, Long atividadeId);

	/** Verifica se o participante ja esta inscrito na atividade (evita duplicidade). */
	boolean existsByUsuarioIdAndAtividadeId(Long usuarioId, Long atividadeId);

	/** Conta as inscricoes de uma atividade (demanda por vaga). */
	long countByAtividadeId(Long atividadeId);

	/** Conta as inscricoes de um evento inteiro, somando todas as suas atividades. */
	long countByAtividadeEventoId(Long eventoId);

}
