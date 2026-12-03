package br.edu.ifce.eventif.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Lancada quando o usuario autenticado tenta acessar ou alterar um recurso que
 * nao lhe pertence. Na camada web a resposta e HTTP 403.
 */
@ResponseStatus(HttpStatus.FORBIDDEN)
public class AcessoNegadoException extends RegraNegocioException {

	private static final long serialVersionUID = 1L;

	public AcessoNegadoException(String mensagem) {
		super(mensagem);
	}

}
