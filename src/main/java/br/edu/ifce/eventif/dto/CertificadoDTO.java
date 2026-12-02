package br.edu.ifce.eventif.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Dados exibidos no certificado de participacao em um evento.
 */
public class CertificadoDTO {

	private final String nomeParticipante;

	private final String tituloEvento;

	private final Integer cargaHoraria;

	private final LocalDate dataInicio;

	private final LocalDate dataFim;

	private final List<String> atividadesComPresenca;

	public CertificadoDTO(String nomeParticipante, String tituloEvento, Integer cargaHoraria, LocalDate dataInicio,
			LocalDate dataFim, List<String> atividadesComPresenca) {
		this.nomeParticipante = nomeParticipante;
		this.tituloEvento = tituloEvento;
		this.cargaHoraria = cargaHoraria;
		this.dataInicio = dataInicio;
		this.dataFim = dataFim;
		this.atividadesComPresenca = List.copyOf(atividadesComPresenca);
	}

	public String getNomeParticipante() {
		return nomeParticipante;
	}

	public String getTituloEvento() {
		return tituloEvento;
	}

	public Integer getCargaHoraria() {
		return cargaHoraria;
	}

	public LocalDate getDataInicio() {
		return dataInicio;
	}

	public LocalDate getDataFim() {
		return dataFim;
	}

	public List<String> getAtividadesComPresenca() {
		return atividadesComPresenca;
	}

}
