package br.edu.ifce.eventif.exception;

/**
 * RN06: a inscricao so pode ser cancelada antes do inicio da atividade.
 */
public class CancelamentoNaoPermitidoException extends RegraNegocioException {

	private static final long serialVersionUID = 1L;

	public CancelamentoNaoPermitidoException() {
		super("A inscricao so pode ser cancelada antes do inicio da atividade.");
	}

}
