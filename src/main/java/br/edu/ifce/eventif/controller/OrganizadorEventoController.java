package br.edu.ifce.eventif.controller;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.edu.ifce.eventif.dto.EventoForm;
import br.edu.ifce.eventif.exception.AcessoNegadoException;
import br.edu.ifce.eventif.exception.PeriodoInvalidoException;
import br.edu.ifce.eventif.exception.RecursoNaoEncontradoException;
import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.model.Evento;
import br.edu.ifce.eventif.model.Usuario;
import br.edu.ifce.eventif.service.CategoriaService;
import br.edu.ifce.eventif.service.EventoService;
import br.edu.ifce.eventif.service.UsuarioService;
import jakarta.validation.Valid;

/**
 * Gerenciamento de eventos do organizador autenticado. Todas as rotas ficam
 * sob {@code /organizador/eventos} e exigem ROLE_ORGANIZADOR. O proprietario e
 * sempre obtido da autenticacao, nunca de um campo do formulario.
 */
@Controller
@RequestMapping("/organizador/eventos")
public class OrganizadorEventoController {

	private final EventoService eventoService;

	private final CategoriaService categoriaService;

	private final UsuarioService usuarioService;

	public OrganizadorEventoController(EventoService eventoService, CategoriaService categoriaService,
			UsuarioService usuarioService) {
		this.eventoService = eventoService;
		this.categoriaService = categoriaService;
		this.usuarioService = usuarioService;
	}

	@GetMapping
	public String listar(Authentication authentication, Model model) {
		Long organizadorId = organizadorId(authentication);
		model.addAttribute("eventos", eventoService.listarDoOrganizador(organizadorId));
		return "organizador/eventos/lista";
	}

	@GetMapping("/novo")
	public String formularioNovo(Model model) {
		if (!model.containsAttribute("eventoForm")) {
			model.addAttribute("eventoForm", new EventoForm());
		}
		return formulario(model, false, null);
	}

	@PostMapping
	public String criar(@Valid @ModelAttribute("eventoForm") EventoForm form, BindingResult resultado,
			Authentication authentication, Model model, RedirectAttributes redirectAttributes) {
		if (resultado.hasErrors()) {
			return formulario(model, false, null);
		}

		try {
			Evento evento = eventoService.criar(form, organizadorId(authentication));
			redirectAttributes.addFlashAttribute("mensagemSucesso",
					"Evento '" + evento.getTitulo() + "' criado como rascunho.");
			return "redirect:/organizador/eventos";
		}
		catch (PeriodoInvalidoException ex) {
			resultado.rejectValue("dataFim", "periodo.invalido", ex.getMessage());
			return formulario(model, false, null);
		}
		catch (RecursoNaoEncontradoException ex) {
			resultado.rejectValue("categoriaId", "categoria.invalida", ex.getMessage());
			return formulario(model, false, null);
		}
		catch (RegraNegocioException ex) {
			resultado.reject("evento.invalido", ex.getMessage());
			return formulario(model, false, null);
		}
	}

	@GetMapping("/{id}")
	public String detalhar(@PathVariable Long id, Authentication authentication, Model model) {
		Evento evento = eventoService.buscarDoOrganizador(id, organizadorId(authentication));
		model.addAttribute("evento", evento);
		return "organizador/eventos/detalhe";
	}

	@GetMapping("/{id}/editar")
	public String formularioEdicao(@PathVariable Long id, Authentication authentication, Model model,
			RedirectAttributes redirectAttributes) {
		Evento evento;
		try {
			evento = eventoService.buscarParaEdicao(id, organizadorId(authentication));
		}
		catch (AcessoNegadoException ex) {
			throw ex;
		}
		catch (RegraNegocioException ex) {
			redirectAttributes.addFlashAttribute("mensagemErro", ex.getMessage());
			return "redirect:/organizador/eventos";
		}

		model.addAttribute("eventoForm", paraFormulario(evento));
		return formulario(model, true, id);
	}

	@PostMapping("/{id}")
	public String atualizar(@PathVariable Long id, @Valid @ModelAttribute("eventoForm") EventoForm form,
			BindingResult resultado, Authentication authentication, Model model,
			RedirectAttributes redirectAttributes) {
		Long organizadorId = organizadorId(authentication);
		if (resultado.hasErrors()) {
			// Mesmo com dados invalidos, um evento de outro organizador nao pode
			// ser exposto: a verificacao de propriedade acontece antes do retorno.
			eventoService.buscarDoOrganizador(id, organizadorId);
			return formulario(model, true, id);
		}

		try {
			Evento evento = eventoService.atualizar(id, form, organizadorId);
			redirectAttributes.addFlashAttribute("mensagemSucesso",
					"Evento '" + evento.getTitulo() + "' atualizado com sucesso.");
			return "redirect:/organizador/eventos";
		}
		catch (AcessoNegadoException ex) {
			throw ex;
		}
		catch (PeriodoInvalidoException ex) {
			resultado.rejectValue("dataFim", "periodo.invalido", ex.getMessage());
			return formulario(model, true, id);
		}
		catch (RecursoNaoEncontradoException ex) {
			resultado.rejectValue("categoriaId", "categoria.invalida", ex.getMessage());
			return formulario(model, true, id);
		}
		catch (RegraNegocioException ex) {
			resultado.reject("evento.invalido", ex.getMessage());
			return formulario(model, true, id);
		}
	}

	@PostMapping("/{id}/excluir")
	public String excluir(@PathVariable Long id, Authentication authentication,
			RedirectAttributes redirectAttributes) {
		try {
			eventoService.excluir(id, organizadorId(authentication));
			redirectAttributes.addFlashAttribute("mensagemSucesso", "Evento excluido com sucesso.");
		}
		catch (AcessoNegadoException ex) {
			throw ex;
		}
		catch (RegraNegocioException ex) {
			redirectAttributes.addFlashAttribute("mensagemErro", ex.getMessage());
		}
		return "redirect:/organizador/eventos";
	}

	@PostMapping("/{id}/publicar")
	public String publicar(@PathVariable Long id, Authentication authentication,
			RedirectAttributes redirectAttributes) {
		try {
			Evento evento = eventoService.publicar(id, organizadorId(authentication));
			redirectAttributes.addFlashAttribute("mensagemSucesso",
					"Evento '" + evento.getTitulo() + "' publicado com sucesso.");
		}
		catch (AcessoNegadoException ex) {
			throw ex;
		}
		catch (RegraNegocioException ex) {
			redirectAttributes.addFlashAttribute("mensagemErro", ex.getMessage());
		}
		return "redirect:/organizador/eventos";
	}

	@PostMapping("/{id}/encerrar")
	public String encerrar(@PathVariable Long id, Authentication authentication,
			RedirectAttributes redirectAttributes) {
		try {
			Evento evento = eventoService.encerrar(id, organizadorId(authentication));
			redirectAttributes.addFlashAttribute("mensagemSucesso",
					"Evento '" + evento.getTitulo() + "' encerrado com sucesso.");
		}
		catch (AcessoNegadoException ex) {
			throw ex;
		}
		catch (RegraNegocioException ex) {
			redirectAttributes.addFlashAttribute("mensagemErro", ex.getMessage());
		}
		return "redirect:/organizador/eventos";
	}

	/**
	 * Preenche os atributos comuns do formulario. O mesmo template atende a
	 * criacao e a edicao.
	 */
	private String formulario(Model model, boolean edicao, Long eventoId) {
		model.addAttribute("categorias", categoriaService.listarTodas());
		model.addAttribute("edicao", edicao);
		model.addAttribute("eventoId", eventoId);
		return "organizador/eventos/formulario";
	}

	private EventoForm paraFormulario(Evento evento) {
		EventoForm form = new EventoForm();
		form.setTitulo(evento.getTitulo());
		form.setDescricao(evento.getDescricao());
		form.setLocal(evento.getLocal());
		form.setDataInicio(evento.getDataInicio());
		form.setDataFim(evento.getDataFim());
		form.setCargaHoraria(evento.getCargaHoraria());
		form.setVagas(evento.getVagas());
		form.setCategoriaId(evento.getCategoria().getId());
		return form;
	}

	private Long organizadorId(Authentication authentication) {
		Usuario usuario = usuarioService.buscarPorEmail(authentication.getName());
		return usuario.getId();
	}

}
