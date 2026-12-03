package br.edu.ifce.eventif.dto;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Dados exibidos no certificado de participacao em um evento.
 *
 * <p>A carga horaria nao vem do campo {@code Evento.cargaHoraria}: ela e a
 * soma das duracoes das atividades em que o participante esteve presente,
 * calculada pela diferenca entre inicio e fim de cada atividade.</p>
 */
public class CertificadoDTO {

	private final String nomeParticipante;

	private final String tituloEvento;

	private final LocalDate dataInicio;

	private final LocalDate dataFim;

	private final List<AtividadeCertificado> atividades;

	private final long cargaHorariaMinutos;

	public CertificadoDTO(String nomeParticipante, String tituloEvento, LocalDate dataInicio, LocalDate dataFim,
			List<AtividadeCertificado> atividades) {
		this.nomeParticipante = nomeParticipante;
		this.tituloEvento = tituloEvento;
		this.dataInicio = dataInicio;
		this.dataFim = dataFim;
		this.atividades = List.copyOf(atividades);
		this.cargaHorariaMinutos = this.atividades.stream()
				.mapToLong(AtividadeCertificado::getDuracaoMinutos)
				.sum();
	}

	public String getNomeParticipante() {
		return nomeParticipante;
	}

	public String getTituloEvento() {
		return tituloEvento;
	}

	public LocalDate getDataInicio() {
		return dataInicio;
	}

	public LocalDate getDataFim() {
		return dataFim;
	}

	public List<AtividadeCertificado> getAtividades() {
		return atividades;
	}

	public long getCargaHorariaMinutos() {
		return cargaHorariaMinutos;
	}

	/** Carga horaria total no formato "2h", "1h 30min" ou "45 min". */
	public String getCargaHorariaFormatada() {
		return formatarDuracao(cargaHorariaMinutos);
	}

	private static String formatarDuracao(long minutos) {
		long horas = minutos / 60;
		long minutosRestantes = minutos % 60;
		if (horas > 0 && minutosRestantes > 0) {
			return horas + "h " + minutosRestantes + "min";
		}
		if (horas > 0) {
			return horas + "h";
		}
		return minutos + " min";
	}

	/**
	 * Atividade frequentada pelo participante. A duracao e obtida dos horarios
	 * da propria atividade, pois Atividade nao possui carga horaria no modelo.
	 */
	public static class AtividadeCertificado {

		private final String titulo;

		private final LocalDateTime inicio;

		private final LocalDateTime fim;

		public AtividadeCertificado(String titulo, LocalDateTime inicio, LocalDateTime fim) {
			this.titulo = titulo;
			this.inicio = inicio;
			this.fim = fim;
		}

		public String getTitulo() {
			return titulo;
		}

		public LocalDateTime getInicio() {
			return inicio;
		}

		public LocalDateTime getFim() {
			return fim;
		}

		public long getDuracaoMinutos() {
			return Duration.between(inicio, fim).toMinutes();
		}

		public String getDuracaoFormatada() {
			return formatarDuracao(getDuracaoMinutos());
		}

	}

}
