package br.edu.ifce.eventif.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Dados de entrada para cadastro de usuario. A senha chega em texto puro e e
 * convertida em hash BCrypt pela camada de servico.
 */
public class UsuarioForm {

	@NotBlank(message = "O nome e obrigatorio")
	@Size(max = 100, message = "O nome deve ter no maximo 100 caracteres")
	private String nome;

	@NotBlank(message = "O email e obrigatorio")
	@Email(message = "Email invalido")
	@Size(max = 150, message = "O email deve ter no maximo 150 caracteres")
	private String email;

	@NotBlank(message = "A senha e obrigatoria")
	@Size(min = 8, max = 72, message = "A senha deve ter entre 8 e 72 caracteres")
	private String senha;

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

}
