package br.edu.ifce.eventif.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import br.edu.ifce.eventif.service.CategoriaService;
import br.edu.ifce.eventif.service.UsuarioService;

/**
 * Painel administrativo. Todas as rotas sob {@code /admin} sao protegidas por
 * ROLE_ADMIN em {@link br.edu.ifce.eventif.config.SecurityConfig}.
 */
@Controller
@RequestMapping("/admin")
public class AdminController {

	private final CategoriaService categoriaService;

	private final UsuarioService usuarioService;

	public AdminController(CategoriaService categoriaService, UsuarioService usuarioService) {
		this.categoriaService = categoriaService;
		this.usuarioService = usuarioService;
	}

	@GetMapping
	public String painel(Model model) {
		model.addAttribute("totalCategorias", categoriaService.listarTodas().size());
		model.addAttribute("totalUsuarios", usuarioService.listarTodos().size());
		return "admin/painel";
	}

}
