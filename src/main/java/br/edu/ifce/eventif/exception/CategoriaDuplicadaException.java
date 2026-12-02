package br.edu.ifce.eventif.exception;

/**
 * Lancada quando ja existe uma categoria com o nome informado.
 */
public class CategoriaDuplicadaException extends RegraNegocioException {

	private static final long serialVersionUID = 1L;

	public CategoriaDuplicadaException() {
		super("Ja existe uma categoria cadastrada com este nome.");
	}

}
