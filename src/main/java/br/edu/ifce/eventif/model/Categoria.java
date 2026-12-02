package br.edu.ifce.eventif.model;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "categorias", uniqueConstraints = @UniqueConstraint(name = "uk_categorias_nome", columnNames = "nome"))
public class Categoria {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@NotBlank(message = "O nome da categoria e obrigatorio")
	@Size(max = 80, message = "O nome da categoria deve ter no maximo 80 caracteres")
	@Column(name = "nome", nullable = false, length = 80)
	private String nome;

	/**
	 * Lado inverso da relacao Categoria x Evento; a chave estrangeira fica em Evento.
	 */
	@OneToMany(mappedBy = "categoria")
	private List<Evento> eventos = new ArrayList<>();

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getNome() {
		return nome;
	}

	public void setNome(String nome) {
		this.nome = nome;
	}

	public List<Evento> getEventos() {
		return eventos;
	}

	public void setEventos(List<Evento> eventos) {
		this.eventos = eventos;
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj) {
			return true;
		}
		if (!(obj instanceof Categoria)) {
			return false;
		}
		Categoria outro = (Categoria) obj;
		return id != null && id.equals(outro.id);
	}

	@Override
	public int hashCode() {
		return Categoria.class.hashCode();
	}

	@Override
	public String toString() {
		return "Categoria{id=" + id + ", nome='" + nome + "'}";
	}

}
