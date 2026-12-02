package br.edu.ifce.eventif.exception;

/**
 * RN01: o email de usuario deve ser unico no sistema.
 */
public class EmailJaCadastradoException extends RegraNegocioException {

	private static final long serialVersionUID = 1L;

	public EmailJaCadastradoException() {
		super("Ja existe um usuario cadastrado com este email.");
	}

}
