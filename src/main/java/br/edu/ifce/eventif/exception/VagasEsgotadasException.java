package br.edu.ifce.eventif.exception;

/**
 * RN05: nao e possivel se inscrever quando as vagas do evento acabaram.
 */
public class VagasEsgotadasException extends RegraNegocioException {

	private static final long serialVersionUID = 1L;

	public VagasEsgotadasException() {
		super("Nao ha vagas disponiveis para este evento.");
	}

}
