package br.edu.ifce.eventif.controller;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.edu.ifce.eventif.exception.AcessoNegadoException;
import br.edu.ifce.eventif.exception.CertificadoNaoDisponivelException;
import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.model.Usuario;
import br.edu.ifce.eventif.service.InscricaoService;
import br.edu.ifce.eventif.service.UsuarioService;

/**
 * Area do participante: inscricao em atividades, cancelamento e consulta das
 * proprias inscricoes. O participante e obtido exclusivamente da sessao
 * autenticada; nenhum identificador de usuario vindo do formulario e usado
 * para definir o proprietario da inscricao.
 */
@Controller
@RequestMapping("/minhas-inscricoes")
public class ParticipanteInscricaoController {

	private final InscricaoService inscricaoService;

	private final UsuarioService usuarioService;

	public ParticipanteInscricaoController(InscricaoService inscricaoService, UsuarioService usuarioService) {
		this.inscricaoService = inscricaoService;
		this.usuarioService = usuarioService;
	}

	@GetMapping
	public String listar(Authentication authentication, Model model) {
		Long usuarioId = usuarioId(authentication);
		model.addAttribute("inscricoes", inscricaoService.listarMinhasInscricoes(usuarioId));
		return "participante/minhas-inscricoes";
	}

	@GetMapping("/certificados/{eventoId}")
	public String certificado(@PathVariable Long eventoId, Authentication authentication, Model model,
			RedirectAttributes redirectAttributes) {
		Long usuarioId = usuarioId(authentication);
		try {
			model.addAttribute("certificado", inscricaoService.gerarCertificado(usuarioId, eventoId));
			return "participante/certificado";
		}
		catch (CertificadoNaoDisponivelException ex) {
			// Regras do certificado nao cumpridas: volta para a lista com a
			// explicacao, sem expor dados de outro participante.
			redirectAttributes.addFlashAttribute("mensagemErro", ex.getMessage());
			return "redirect:/minhas-inscricoes";
		}
	}

	@PostMapping("/atividades/{atividadeId}")
	public String inscrever(@PathVariable Long atividadeId, Authentication authentication,
			RedirectAttributes redirectAttributes) {
		Long usuarioId = usuarioId(authentication);
		try {
			inscricaoService.inscrever(usuarioId, atividadeId);
			redirectAttributes.addFlashAttribute("mensagemSucesso",
					"Inscricao realizada com sucesso.");
		}
		catch (AcessoNegadoException ex) {
			throw ex;
		}
		catch (RegraNegocioException ex) {
			redirectAttributes.addFlashAttribute("mensagemErro", ex.getMessage());
		}
		return "redirect:/minhas-inscricoes";
	}

	@PostMapping("/{inscricaoId}/cancelar")
	public String cancelar(@PathVariable Long inscricaoId, Authentication authentication,
			RedirectAttributes redirectAttributes) {
		Long usuarioId = usuarioId(authentication);
		try {
			inscricaoService.cancelar(usuarioId, inscricaoId);
			redirectAttributes.addFlashAttribute("mensagemSucesso",
					"Inscricao cancelada com sucesso.");
		}
		catch (AcessoNegadoException ex) {
			// Tentativa de cancelar inscricao de outro participante: HTTP 403.
			throw ex;
		}
		catch (RegraNegocioException ex) {
			redirectAttributes.addFlashAttribute("mensagemErro", ex.getMessage());
		}
		return "redirect:/minhas-inscricoes";
	}

	private Long usuarioId(Authentication authentication) {
		Usuario usuario = usuarioService.buscarPorEmail(authentication.getName());
		return usuario.getId();
	}

}
