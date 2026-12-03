package br.edu.ifce.eventif.dto;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Dados de entrada para cadastro e edicao de evento. O organizador e o status
 * nao vem do formulario: o organizador e obtido do usuario autenticado e o
 * status e controlado pelo servico.
 */
public class EventoForm {

	@NotBlank(message = "O titulo e obrigatorio")
	@Size(max = 150, message = "O titulo deve ter no maximo 150 caracteres")
	private String titulo;

	@NotBlank(message = "A descricao e obrigatoria")
	@Size(max = 2000, message = "A descricao deve ter no maximo 2000 caracteres")
	private String descricao;

	@NotBlank(message = "O local e obrigatorio")
	@Size(max = 200, message = "O local deve ter no maximo 200 caracteres")
	private String local;

	@NotNull(message = "A data de inicio e obrigatoria")
	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
	private LocalDate dataInicio;

	@NotNull(message = "A data de fim e obrigatoria")
	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
	private LocalDate dataFim;

	@NotNull(message = "A carga horaria e obrigatoria")
	@Positive(message = "A carga horaria deve ser maior que zero")
	private Integer cargaHoraria;

	@NotNull(message = "O numero de vagas e obrigatorio")
	@PositiveOrZero(message = "O numero de vagas nao pode ser negativo")
	private Integer vagas;

	@NotNull(message = "A categoria e obrigatoria")
	private Long categoriaId;

	public String getTitulo() {
		return titulo;
	}

	public void setTitulo(String titulo) {
		this.titulo = titulo;
	}

	public String getDescricao() {
		return descricao;
	}

	public void setDescricao(String descricao) {
		this.descricao = descricao;
	}

	public String getLocal() {
		return local;
	}

	public void setLocal(String local) {
		this.local = local;
	}

	public LocalDate getDataInicio() {
		return dataInicio;
	}

	public void setDataInicio(LocalDate dataInicio) {
		this.dataInicio = dataInicio;
	}

	public LocalDate getDataFim() {
		return dataFim;
	}

	public void setDataFim(LocalDate dataFim) {
		this.dataFim = dataFim;
	}

	public Integer getCargaHoraria() {
		return cargaHoraria;
	}

	public void setCargaHoraria(Integer cargaHoraria) {
		this.cargaHoraria = cargaHoraria;
	}

	public Integer getVagas() {
		return vagas;
	}

	public void setVagas(Integer vagas) {
		this.vagas = vagas;
	}

	public Long getCategoriaId() {
		return categoriaId;
	}

	public void setCategoriaId(Long categoriaId) {
		this.categoriaId = categoriaId;
	}

}
