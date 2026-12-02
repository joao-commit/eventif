package br.edu.ifce.eventif.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotNull;

@Entity
@Table(name = "inscricoes",
		uniqueConstraints = @UniqueConstraint(name = "uk_inscricoes_usuario_atividade",
				columnNames = { "usuario_id", "atividade_id" }))
public class Inscricao {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@NotNull(message = "A data e hora da inscricao e obrigatoria")
	@Column(name = "data_hora", nullable = false)
	private LocalDateTime dataHora;

	@NotNull(message = "O campo presente e obrigatorio")
	@Column(name = "presente", nullable = false)
	private Boolean presente = Boolean.FALSE;

	/**
	 * Lado proprietario da relacao Inscricao x Usuario.
	 */
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "usuario_id", nullable = false)
	private Usuario usuario;

	/**
	 * Lado proprietario da relacao Inscricao x Atividade.
	 */
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "atividade_id", nullable = false)
	private Atividade atividade;

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public LocalDateTime getDataHora() {
		return dataHora;
	}

	public void setDataHora(LocalDateTime dataHora) {
		this.dataHora = dataHora;
	}

	public Boolean getPresente() {
		return presente;
	}

	public void setPresente(Boolean presente) {
		this.presente = presente;
	}

	public Usuario getUsuario() {
		return usuario;
	}

	public void setUsuario(Usuario usuario) {
		this.usuario = usuario;
	}

	public Atividade getAtividade() {
		return atividade;
	}

	public void setAtividade(Atividade atividade) {
		this.atividade = atividade;
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj) {
			return true;
		}
		if (!(obj instanceof Inscricao)) {
			return false;
		}
		Inscricao outro = (Inscricao) obj;
		return id != null && id.equals(outro.id);
	}

	@Override
	public int hashCode() {
		return Inscricao.class.hashCode();
	}

	@Override
	public String toString() {
		return "Inscricao{id=" + id + ", dataHora=" + dataHora + ", presente=" + presente + "}";
	}

}
