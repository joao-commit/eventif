package br.edu.ifce.eventif.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import br.edu.ifce.eventif.enums.TipoAtividade;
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
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "atividades")
public class Atividade {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@NotBlank(message = "O titulo e obrigatorio")
	@Size(max = 150, message = "O titulo deve ter no maximo 150 caracteres")
	@Column(name = "titulo", nullable = false, length = 150)
	private String titulo;

	@NotNull(message = "O tipo da atividade e obrigatorio")
	@Enumerated(EnumType.STRING)
	@Column(name = "tipo", nullable = false, length = 20)
	private TipoAtividade tipo;

	@NotBlank(message = "O ministrante e obrigatorio")
	@Size(max = 150, message = "O nome do ministrante deve ter no maximo 150 caracteres")
	@Column(name = "ministrante", nullable = false, length = 150)
	private String ministrante;

	@NotNull(message = "O inicio e obrigatorio")
	@Column(name = "inicio", nullable = false)
	private LocalDateTime inicio;

	@NotNull(message = "O fim e obrigatorio")
	@Column(name = "fim", nullable = false)
	private LocalDateTime fim;

	/**
	 * Lado proprietario da relacao Atividade x Evento.
	 */
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "evento_id", nullable = false)
	private Evento evento;

	/**
	 * Lado inverso da relacao Atividade x Inscricao; a chave estrangeira fica em Inscricao.
	 */
	@OneToMany(mappedBy = "atividade")
	private List<Inscricao> inscricoes = new ArrayList<>();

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

	public Evento getEvento() {
		return evento;
	}

	public void setEvento(Evento evento) {
		this.evento = evento;
	}

	public List<Inscricao> getInscricoes() {
		return inscricoes;
	}

	public void setInscricoes(List<Inscricao> inscricoes) {
		this.inscricoes = inscricoes;
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj) {
			return true;
		}
		if (!(obj instanceof Atividade)) {
			return false;
		}
		Atividade outro = (Atividade) obj;
		return id != null && id.equals(outro.id);
	}

	@Override
	public int hashCode() {
		return Atividade.class.hashCode();
	}

	@Override
	public String toString() {
		return "Atividade{id=" + id + ", titulo='" + titulo + "', tipo=" + tipo + ", ministrante='" + ministrante
				+ "', inicio=" + inicio + ", fim=" + fim + "}";
	}

}
