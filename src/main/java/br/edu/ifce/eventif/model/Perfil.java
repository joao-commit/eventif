package br.edu.ifce.eventif.model;

import java.util.HashSet;
import java.util.Set;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "perfis", uniqueConstraints = @UniqueConstraint(name = "uk_perfis_nome", columnNames = "nome"))
public class Perfil {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@NotBlank(message = "O nome do perfil e obrigatorio")
	@Size(max = 50, message = "O nome do perfil deve ter no maximo 50 caracteres")
	@Column(name = "nome", nullable = false, length = 50)
	private String nome;

	/**
	 * Lado inverso da relacao Usuario x Perfil; quem define a tabela de juncao
	 * e a entidade Usuario.
	 */
	@ManyToMany(mappedBy = "perfis")
	private Set<Usuario> usuarios = new HashSet<>();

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

	public Set<Usuario> getUsuarios() {
		return usuarios;
	}

	public void setUsuarios(Set<Usuario> usuarios) {
		this.usuarios = usuarios;
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj) {
			return true;
		}
		if (!(obj instanceof Perfil)) {
			return false;
		}
		Perfil outro = (Perfil) obj;
		return id != null && id.equals(outro.id);
	}

	@Override
	public int hashCode() {
		return Perfil.class.hashCode();
	}

	@Override
	public String toString() {
		return "Perfil{id=" + id + ", nome='" + nome + "'}";
	}

}
