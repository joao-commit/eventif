package br.edu.ifce.eventif.exception;

/**
 * RN04: um participante nao pode se inscrever duas vezes na mesma atividade.
 */
public class InscricaoDuplicadaException extends RegraNegocioException {

	private static final long serialVersionUID = 1L;

	public InscricaoDuplicadaException() {
		super("Este participante ja esta inscrito nesta atividade.");
	}

}
