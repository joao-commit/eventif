package br.edu.ifce.eventif.exception;

/**
 * Excecao base para violacoes de regras de negocio. A mensagem e escrita de
 * forma clara para ser exibida diretamente na interface.
 */
public class RegraNegocioException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public RegraNegocioException(String mensagem) {
		super(mensagem);
	}

}
