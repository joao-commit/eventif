package br.edu.ifce.eventif.dto;

import java.time.LocalDateTime;

import br.edu.ifce.eventif.enums.TipoAtividade;

/**
 * Atividade exibida na pagina publica de detalhes do evento. As vagas sao
 * compartilhadas por todo o evento (RN05), portanto a atividade informa apenas
 * quantas inscricoes ja recebeu; o saldo de vagas e exibido no evento.
 */
public record AtividadeDetalheDTO(Long id, String titulo, TipoAtividade tipo, String ministrante,
		LocalDateTime inicio, LocalDateTime fim, long inscritos) {
}
