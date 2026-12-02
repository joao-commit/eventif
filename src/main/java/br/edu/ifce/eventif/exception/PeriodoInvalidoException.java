package br.edu.ifce.eventif.exception;

/**
 * RN02: datas do evento e horarios das atividades devem formar periodos
 * consistentes.
 */
public class PeriodoInvalidoException extends RegraNegocioException {

	private static final long serialVersionUID = 1L;

	public PeriodoInvalidoException(String mensagem) {
		super(mensagem);
	}

}
