package br.edu.ifce.eventif.controller;

import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.edu.ifce.eventif.dto.LoginForm;
import br.edu.ifce.eventif.exception.RecursoNaoEncontradoException;
import br.edu.ifce.eventif.model.Evento;
import br.edu.ifce.eventif.model.Usuario;
import br.edu.ifce.eventif.service.AtividadeService;
import br.edu.ifce.eventif.service.CategoriaService;
import br.edu.ifce.eventif.service.EventoService;
import br.edu.ifce.eventif.service.InscricaoService;
import br.edu.ifce.eventif.service.UsuarioService;

/**
 * Paginas publicas do sistema: listagem, detalhes do evento e login.
 */
@Controller
public class HomeController {

	private static final int EVENTOS_POR_PAGINA = 6;

	private final EventoService eventoService;

	private final CategoriaService categoriaService;

	private final AtividadeService atividadeService;

	private final InscricaoService inscricaoService;

	private final UsuarioService usuarioService;

	public HomeController(EventoService eventoService, CategoriaService categoriaService,
			AtividadeService atividadeService, InscricaoService inscricaoService,
			UsuarioService usuarioService) {
		this.eventoService = eventoService;
		this.categoriaService = categoriaService;
		this.atividadeService = atividadeService;
		this.inscricaoService = inscricaoService;
		this.usuarioService = usuarioService;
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
	public String detalhar(@PathVariable Long id, Authentication authentication, Model model,
			RedirectAttributes redirectAttributes) {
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
		model.addAttribute("atividadesInscritas", atividadesInscritas(authentication));
		return "eventos/detalhe";
	}

	@GetMapping("/login")
	public String login(Model model) {
		if (!model.containsAttribute("loginForm")) {
			model.addAttribute("loginForm", new LoginForm());
		}
		return "login";
	}

	/**
	 * Atividades em que o participante autenticado ja esta inscrito. Visitantes e
	 * demais perfis recebem um conjunto vazio; a inscricao so e oferecida a
	 * quem possui ROLE_PARTICIPANTE.
	 */
	private Set<Long> atividadesInscritas(Authentication authentication) {
		boolean participante = authentication != null && authentication.getAuthorities().stream()
				.anyMatch(autoridade -> "ROLE_PARTICIPANTE".equals(autoridade.getAuthority()));
		if (!participante) {
			return Set.of();
		}

		Usuario usuario = usuarioService.buscarPorEmail(authentication.getName());
		return inscricaoService.listarAtividadeIdsDoUsuario(usuario.getId());
	}

}
