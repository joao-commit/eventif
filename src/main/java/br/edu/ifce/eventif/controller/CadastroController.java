package br.edu.ifce.eventif.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.edu.ifce.eventif.dto.UsuarioForm;
import br.edu.ifce.eventif.exception.EmailJaCadastradoException;
import br.edu.ifce.eventif.service.UsuarioService;
import jakarta.validation.Valid;

/**
 * Cadastro publico de contas. Toda conta criada recebe o perfil PARTICIPANTE
 * pela camada de servico.
 */
@Controller
@RequestMapping("/cadastro")
public class CadastroController {

	private final UsuarioService usuarioService;

	public CadastroController(UsuarioService usuarioService) {
		this.usuarioService = usuarioService;
	}

	@GetMapping
	public String formulario(Model model) {
		if (!model.containsAttribute("usuarioForm")) {
			model.addAttribute("usuarioForm", new UsuarioForm());
		}
		return "cadastro";
	}

	@PostMapping
	public String cadastrar(@Valid @ModelAttribute("usuarioForm") UsuarioForm form, BindingResult resultado,
			RedirectAttributes redirectAttributes) {
		if (resultado.hasErrors()) {
			return formularioComErros(form);
		}

		try {
			usuarioService.cadastrar(form);
		}
		catch (EmailJaCadastradoException ex) {
			// A duplicidade de email e um erro do campo, nao uma mensagem global.
			resultado.rejectValue("email", "email.duplicado", ex.getMessage());
			return formularioComErros(form);
		}

		redirectAttributes.addFlashAttribute("mensagemSucesso",
				"Conta criada com sucesso! Entre com seu email e senha para continuar.");
		return "redirect:/login";
	}

	/**
	 * Nao devolve a senha digitada para a view quando o formulario precisa ser
	 * corrigido; os demais campos permanecem preenchidos.
	 */
	private String formularioComErros(UsuarioForm form) {
		form.setSenha(null);
		return "cadastro";
	}

}
