package br.edu.ifce.eventif.exception;

/**
 * RN07: o certificado exige evento encerrado e presenca em ao menos uma
 * atividade.
 */
public class CertificadoNaoDisponivelException extends RegraNegocioException {

	private static final long serialVersionUID = 1L;

	public CertificadoNaoDisponivelException(String mensagem) {
		super(mensagem);
	}

}
