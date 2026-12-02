package br.edu.ifce.eventif.exception;

/**
 * Lancada quando um registro solicitado nao existe no banco.
 */
public class RecursoNaoEncontradoException extends RegraNegocioException {

	private static final long serialVersionUID = 1L;

	public RecursoNaoEncontradoException(String mensagem) {
		super(mensagem);
	}

}
