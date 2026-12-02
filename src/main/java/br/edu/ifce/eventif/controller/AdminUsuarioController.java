package br.edu.ifce.eventif.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.model.Usuario;
import br.edu.ifce.eventif.service.UsuarioService;

/**
 * Consulta de usuarios e concessao/remocao do perfil ORGANIZADOR. Dados de
 * autenticacao (email, senha e situacao) sao apenas exibidos: nao ha edicao
 * desses campos nesta area.
 */
@Controller
@RequestMapping("/admin/usuarios")
public class AdminUsuarioController {

	private final UsuarioService usuarioService;

	public AdminUsuarioController(UsuarioService usuarioService) {
		this.usuarioService = usuarioService;
	}

	@GetMapping
	public String listar(Model model) {
		model.addAttribute("usuarios", usuarioService.listarTodos());
		return "admin/usuarios/lista";
	}

	@PostMapping("/{id}/organizador")
	public String concederOrganizador(@PathVariable Long id, RedirectAttributes redirectAttributes) {
		try {
			Usuario usuario = usuarioService.concederOrganizador(id);
			redirectAttributes.addFlashAttribute("mensagemSucesso",
					"Perfil ORGANIZADOR concedido a " + usuario.getNome() + ".");
		}
		catch (RegraNegocioException ex) {
			redirectAttributes.addFlashAttribute("mensagemErro", ex.getMessage());
		}
		return "redirect:/admin/usuarios";
	}

	@PostMapping("/{id}/organizador/remover")
	public String removerOrganizador(@PathVariable Long id, RedirectAttributes redirectAttributes) {
		try {
			Usuario usuario = usuarioService.removerOrganizador(id);
			redirectAttributes.addFlashAttribute("mensagemSucesso",
					"Perfil ORGANIZADOR removido de " + usuario.getNome() + ".");
		}
		catch (RegraNegocioException ex) {
			redirectAttributes.addFlashAttribute("mensagemErro", ex.getMessage());
		}
		return "redirect:/admin/usuarios";
	}

}
