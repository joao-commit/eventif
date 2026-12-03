package br.edu.ifce.eventif.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import br.edu.ifce.eventif.enums.StatusEvento;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "eventos")
public class Evento {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@NotBlank(message = "O titulo e obrigatorio")
	@Size(max = 150, message = "O titulo deve ter no maximo 150 caracteres")
	@Column(name = "titulo", nullable = false, length = 150)
	private String titulo;

	@NotBlank(message = "A descricao e obrigatoria")
	@Size(max = 2000, message = "A descricao deve ter no maximo 2000 caracteres")
	@Column(name = "descricao", nullable = false, length = 2000)
	private String descricao;

	@NotBlank(message = "O local e obrigatorio")
	@Size(max = 200, message = "O local deve ter no maximo 200 caracteres")
	@Column(name = "local", nullable = false, length = 200)
	private String local;

	@NotNull(message = "A data e hora de inicio sao obrigatorias")
	@Column(name = "data_inicio", nullable = false)
	private LocalDateTime dataInicio;

	@NotNull(message = "A data e hora de fim sao obrigatorias")
	@Column(name = "data_fim", nullable = false)
	private LocalDateTime dataFim;

	@NotNull(message = "A carga horaria e obrigatoria")
	@Positive(message = "A carga horaria deve ser maior que zero")
	@Column(name = "carga_horaria", nullable = false)
	private Integer cargaHoraria;

	@NotNull(message = "O numero de vagas e obrigatorio")
	@PositiveOrZero(message = "O numero de vagas nao pode ser negativo")
	@Column(name = "vagas", nullable = false)
	private Integer vagas;

	@NotNull(message = "O status e obrigatorio")
	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 20)
	private StatusEvento status = StatusEvento.RASCUNHO;

	/**
	 * Lado proprietario da relacao Evento x Categoria.
	 */
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "categoria_id", nullable = false)
	private Categoria categoria;

	/**
	 * Lado proprietario da relacao Evento x Usuario (organizador).
	 */
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "organizador_id", nullable = false)
	private Usuario organizador;

	/**
	 * Lado inverso da relacao Evento x Atividade; a chave estrangeira fica em Atividade.
	 */
	@OneToMany(mappedBy = "evento")
	private List<Atividade> atividades = new ArrayList<>();

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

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

	public LocalDateTime getDataInicio() {
		return dataInicio;
	}

	public void setDataInicio(LocalDateTime dataInicio) {
		this.dataInicio = dataInicio;
	}

	public LocalDateTime getDataFim() {
		return dataFim;
	}

	public void setDataFim(LocalDateTime dataFim) {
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

	public StatusEvento getStatus() {
		return status;
	}

	public void setStatus(StatusEvento status) {
		this.status = status;
	}

	public Categoria getCategoria() {
		return categoria;
	}

	public void setCategoria(Categoria categoria) {
		this.categoria = categoria;
	}

	public Usuario getOrganizador() {
		return organizador;
	}

	public void setOrganizador(Usuario organizador) {
		this.organizador = organizador;
	}

	public List<Atividade> getAtividades() {
		return atividades;
	}

	public void setAtividades(List<Atividade> atividades) {
		this.atividades = atividades;
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj) {
			return true;
		}
		if (!(obj instanceof Evento)) {
			return false;
		}
		Evento outro = (Evento) obj;
		return id != null && id.equals(outro.id);
	}

	@Override
	public int hashCode() {
		return Evento.class.hashCode();
	}

	@Override
	public String toString() {
		return "Evento{id=" + id + ", titulo='" + titulo + "', local='" + local + "', dataInicio=" + dataInicio
				+ ", dataFim=" + dataFim + ", status=" + status + "}";
	}

}
