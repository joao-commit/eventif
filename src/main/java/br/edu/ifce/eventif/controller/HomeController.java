package br.edu.ifce.eventif.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.edu.ifce.eventif.dto.LoginForm;
import br.edu.ifce.eventif.exception.RecursoNaoEncontradoException;
import br.edu.ifce.eventif.model.Evento;
import br.edu.ifce.eventif.service.AtividadeService;
import br.edu.ifce.eventif.service.CategoriaService;
import br.edu.ifce.eventif.service.EventoService;

/**
 * Paginas publicas do sistema: listagem, detalhes do evento e login.
 */
@Controller
public class HomeController {

	private static final int EVENTOS_POR_PAGINA = 6;

	private final EventoService eventoService;

	private final CategoriaService categoriaService;

	private final AtividadeService atividadeService;

	public HomeController(EventoService eventoService, CategoriaService categoriaService,
			AtividadeService atividadeService) {
		this.eventoService = eventoService;
		this.categoriaService = categoriaService;
		this.atividadeService = atividadeService;
	}

	/**
	 * Lista somente eventos publicados, com paginacao e filtro opcional por
	 * categoria. O filtro e enviado por formulario GET, sem JavaScript.
	 */
	@GetMapping({ "/", "/eventos" })
	public String listar(@RequestParam(name = "page", defaultValue = "0") int page,
			@RequestParam(name = "categoria", required = false) Long categoriaId, Model model) {
		int pagina = Math.max(page, 0);
		Pageable pageable = PageRequest.of(pagina, EVENTOS_POR_PAGINA, Sort.by("dataInicio").ascending());

		Page<Evento> eventos = eventoService.listarPublicados(categoriaId, pageable);

		model.addAttribute("paginaEventos", eventos);
		model.addAttribute("categorias", categoriaService.listarTodas());
		model.addAttribute("categoriaSelecionada", categoriaId);
		return "index";
	}

	@GetMapping("/eventos/{id}")
	public String detalhar(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
		Evento evento;
		try {
			evento = eventoService.buscarPublicadoPorId(id);
		}
		catch (RecursoNaoEncontradoException ex) {
			redirectAttributes.addFlashAttribute("mensagemErro", ex.getMessage());
			return "redirect:/eventos";
		}

		model.addAttribute("evento", evento);
		model.addAttribute("vagasRestantes", eventoService.vagasRestantes(evento));
		model.addAttribute("atividades", atividadeService.listarDetalhesPorEvento(id));
		return "eventos/detalhe";
	}

	@GetMapping("/login")
	public String login(Model model) {
		if (!model.containsAttribute("loginForm")) {
			model.addAttribute("loginForm", new LoginForm());
		}
		return "login";
	}

}
