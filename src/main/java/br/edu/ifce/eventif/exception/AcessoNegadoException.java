package br.edu.ifce.eventif.exception;

/**
 * Lancada quando o usuario autenticado tenta acessar ou alterar um recurso que
 * nao lhe pertence.
 */
public class AcessoNegadoException extends RegraNegocioException {

	private static final long serialVersionUID = 1L;

	public AcessoNegadoException(String mensagem) {
		super(mensagem);
	}

}
