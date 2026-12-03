package br.edu.ifce.eventif.dto;

import java.time.LocalDateTime;

import br.edu.ifce.eventif.enums.StatusEvento;
import br.edu.ifce.eventif.enums.TipoAtividade;

/**
 * Inscricao exibida na area do participante. Reune os dados do evento, da
 * atividade e da presenca, alem da indicacao de cancelamento permitido.
 */
public record MinhaInscricaoDTO(Long id, Long eventoId, String eventoTitulo, Long atividadeId,
		String atividadeTitulo, TipoAtividade atividadeTipo, LocalDateTime inicio, LocalDateTime fim,
		boolean presente, boolean podeCancelar, StatusEvento eventoStatus) {

	/** Texto exibido na tela para a situacao da presenca. */
	public String getSituacaoPresenca() {
		return presente ? "Presente" : "Ausente";
	}

	/** O certificado so fica disponivel em evento encerrado com presenca. */
	public boolean isCertificadoDisponivel() {
		return presente && eventoStatus == StatusEvento.ENCERRADO;
	}

}
