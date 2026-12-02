package br.edu.ifce.eventif.dto;

/**
 * Dados do formulario de login. A autenticacao em si e realizada pelo Spring
 * Security; este objeto existe apenas para que a view use {@code th:object} e
 * {@code th:field}.
 */
public class LoginForm {

	private String username;

	private String password;

	public String getUsername() {
		return username;
	}

	public void setUsername(String username) {
		this.username = username;
	}

	public String getPassword() {
		return password;
	}

	public void setPassword(String password) {
		this.password = password;
	}

}
