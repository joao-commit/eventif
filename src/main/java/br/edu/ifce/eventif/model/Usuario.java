package br.edu.ifce.eventif.model;

import java.util.HashSet;
import java.util.Set;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "usuarios", uniqueConstraints = @UniqueConstraint(name = "uk_usuarios_email", columnNames = "email"))
public class Usuario {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@NotBlank(message = "O nome e obrigatorio")
	@Size(max = 100, message = "O nome deve ter no maximo 100 caracteres")
	@Column(name = "nome", nullable = false, length = 100)
	private String nome;

	@NotBlank(message = "O email e obrigatorio")
	@Email(message = "Email invalido")
	@Size(max = 150, message = "O email deve ter no maximo 150 caracteres")
	@Column(name = "email", nullable = false, length = 150)
	private String email;

	/** Armazena somente o hash BCrypt da senha. */
	@NotBlank(message = "A senha e obrigatoria")
	@Size(max = 100, message = "A senha deve ter no maximo 100 caracteres")
	@Column(name = "senha", nullable = false, length = 100)
	private String senha;

	@NotNull(message = "O campo ativo e obrigatorio")
	@Column(name = "ativo", nullable = false)
	private Boolean ativo = Boolean.TRUE;

	/**
	 * Lado proprietario da relacao Usuario x Perfil: e esta entidade que define
	 * a tabela de juncao e as chaves estrangeiras. A chave primaria composta da
	 * tabela de juncao impede que o mesmo par usuario/perfil seja gravado duas
	 * vezes.
	 */
	@ManyToMany
	@JoinTable(name = "usuarios_perfis",
			joinColumns = @JoinColumn(name = "usuario_id"),
			inverseJoinColumns = @JoinColumn(name = "perfil_id"))
	private Set<Perfil> perfis = new HashSet<>();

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

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getSenha() {
		return senha;
	}

	public void setSenha(String senha) {
		this.senha = senha;
	}

	public Boolean getAtivo() {
		return ativo;
	}

	public void setAtivo(Boolean ativo) {
		this.ativo = ativo;
	}

	public Set<Perfil> getPerfis() {
		return perfis;
	}

	public void setPerfis(Set<Perfil> perfis) {
		this.perfis = perfis;
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj) {
			return true;
		}
		if (!(obj instanceof Usuario)) {
			return false;
		}
		Usuario outro = (Usuario) obj;
		return id != null && id.equals(outro.id);
	}

	@Override
	public int hashCode() {
		return Usuario.class.hashCode();
	}

	@Override
	public String toString() {
		return "Usuario{id=" + id + ", nome='" + nome + "', email='" + email + "', ativo=" + ativo + "}";
	}

}
