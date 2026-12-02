package br.edu.ifce.eventif.exception;

/**
 * RN03: somente eventos publicados aceitam inscricoes.
 */
public class EventoNaoPublicadoException extends RegraNegocioException {

	private static final long serialVersionUID = 1L;

	public EventoNaoPublicadoException() {
		super("Nao e possivel se inscrever em atividades de um evento que nao esteja publicado.");
	}

}
