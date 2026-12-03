package br.edu.ifce.eventif.dto;

import java.time.LocalDateTime;

import org.springframework.format.annotation.DateTimeFormat;

import br.edu.ifce.eventif.enums.TipoAtividade;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Dados de entrada para cadastro e edicao de atividade.
 */
public class AtividadeForm {

	@NotBlank(message = "O titulo e obrigatorio")
	@Size(max = 150, message = "O titulo deve ter no maximo 150 caracteres")
	private String titulo;

	@NotNull(message = "O tipo da atividade e obrigatorio")
	private TipoAtividade tipo;

	@NotBlank(message = "O ministrante e obrigatorio")
	@Size(max = 150, message = "O nome do ministrante deve ter no maximo 150 caracteres")
	private String ministrante;

	@NotNull(message = "O inicio e obrigatorio")
	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
	private LocalDateTime inicio;

	@NotNull(message = "O fim e obrigatorio")
	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
	private LocalDateTime fim;

	@NotNull(message = "O evento e obrigatorio")
	private Long eventoId;

	public String getTitulo() {
		return titulo;
	}

	public void setTitulo(String titulo) {
		this.titulo = titulo;
	}

	public TipoAtividade getTipo() {
		return tipo;
	}

	public void setTipo(TipoAtividade tipo) {
		this.tipo = tipo;
	}

	public String getMinistrante() {
		return ministrante;
	}

	public void setMinistrante(String ministrante) {
		this.ministrante = ministrante;
	}

	public LocalDateTime getInicio() {
		return inicio;
	}

	public void setInicio(LocalDateTime inicio) {
		this.inicio = inicio;
	}

	public LocalDateTime getFim() {
		return fim;
	}

	public void setFim(LocalDateTime fim) {
		this.fim = fim;
	}

	public Long getEventoId() {
		return eventoId;
	}

	public void setEventoId(Long eventoId) {
		this.eventoId = eventoId;
	}

}
