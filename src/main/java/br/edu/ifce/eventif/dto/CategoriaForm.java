package br.edu.ifce.eventif.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Dados de entrada para cadastro e edicao de categoria.
 */
public class CategoriaForm {

	@NotBlank(message = "O nome da categoria e obrigatorio")
	@Size(max = 80, message = "O nome da categoria deve ter no maximo 80 caracteres")
	private String nome;

	public String getNome() {
		return nome;
	}

	public void setNome(String nome) {
		this.nome = nome;
	}

}
