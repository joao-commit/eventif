package br.edu.ifce.eventif.controller;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.edu.ifce.eventif.dto.AtividadeForm;
import br.edu.ifce.eventif.enums.TipoAtividade;
import br.edu.ifce.eventif.exception.AcessoNegadoException;
import br.edu.ifce.eventif.exception.PeriodoInvalidoException;
import br.edu.ifce.eventif.exception.RecursoNaoEncontradoException;
import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.model.Atividade;
import br.edu.ifce.eventif.model.Evento;
import br.edu.ifce.eventif.model.Usuario;
import br.edu.ifce.eventif.service.AtividadeService;
import br.edu.ifce.eventif.service.EventoService;
import br.edu.ifce.eventif.service.InscricaoService;
import br.edu.ifce.eventif.service.UsuarioService;
import jakarta.validation.Valid;

/**
 * Gerenciamento das atividades de um evento e controle de presenca dos
 * inscritos. Todas as rotas exigem ROLE_ORGANIZADOR e o organizador precisa ser
 * proprietario do evento; o proprietario vem da autenticacao, nunca do
 * formulario.
 */
@Controller
@RequestMapping("/organizador/eventos/{eventoId}/atividades")
public class OrganizadorAtividadeController {

	private final AtividadeService atividadeService;

	private final InscricaoService inscricaoService;

	private final EventoService eventoService;

	private final UsuarioService usuarioService;

	public OrganizadorAtividadeController(AtividadeService atividadeService,
			InscricaoService inscricaoService, EventoService eventoService, UsuarioService usuarioService) {
		this.atividadeService = atividadeService;
		this.inscricaoService = inscricaoService;
		this.eventoService = eventoService;
		this.usuarioService = usuarioService;
	}

	@GetMapping
	public String listar(@PathVariable Long eventoId, Authentication authentication, Model model) {
		Long organizadorId = organizadorId(authentication);
		Evento evento = eventoService.buscarDoOrganizador(eventoId, organizadorId);
		model.addAttribute("evento", evento);
		model.addAttribute("atividades", atividadeService.listarDoOrganizador(eventoId, organizadorId));
		return "organizador/atividades/lista";
	}

	@GetMapping("/nova")
	public String formularioNovo(@PathVariable Long eventoId, Authentication authentication, Model model) {
		Long organizadorId = organizadorId(authentication);
		AtividadeForm form = new AtividadeForm();
		form.setEventoId(eventoId);
		return formulario(eventoId, organizadorId, form, model, false, null);
	}

	@PostMapping
	public String criar(@PathVariable Long eventoId, @Valid @ModelAttribute("atividadeForm") AtividadeForm form,
			BindingResult resultado, Authentication authentication, Model model,
			RedirectAttributes redirectAttributes) {
		Long organizadorId = organizadorId(authentication);
		// O evento da URL e a fonte da verdade: um campo forjado no formulario
		// nao pode vincular a atividade ao evento de outro organizador.
		form.setEventoId(eventoId);

		if (resultado.hasErrors()) {
			// Mesmo com dados invalidos, um evento alheio nao pode ser exposto.
			eventoService.buscarDoOrganizador(eventoId, organizadorId);
			return formulario(eventoId, organizadorId, form, model, false, null);
		}

		try {
			Atividade atividade = atividadeService.criar(form, organizadorId);
			redirectAttributes.addFlashAttribute("mensagemSucesso",
					"Atividade '" + atividade.getTitulo() + "' criada com sucesso.");
			return "redirect:/organizador/eventos/{eventoId}/atividades";
		}
		catch (AcessoNegadoException ex) {
			throw ex;
		}
		catch (PeriodoInvalidoException ex) {
			resultado.rejectValue("fim", "periodo.invalido", ex.getMessage());
			return formulario(eventoId, organizadorId, form, model, false, null);
		}
		catch (RegraNegocioException ex) {
			resultado.reject("atividade.invalida", ex.getMessage());
			return formulario(eventoId, organizadorId, form, model, false, null);
		}
	}

	@GetMapping("/{atividadeId}/editar")
	public String formularioEdicao(@PathVariable Long eventoId, @PathVariable Long atividadeId,
			Authentication authentication, Model model) {
		Long organizadorId = organizadorId(authentication);
		Atividade atividade = atividadeService.buscarDoOrganizador(atividadeId, organizadorId);
		validarAtividadeDoEvento(atividade, eventoId);
		return formulario(eventoId, organizadorId, paraFormulario(atividade), model, true, atividadeId);
	}

	@PostMapping("/{atividadeId}")
	public String atualizar(@PathVariable Long eventoId, @PathVariable Long atividadeId,
			@Valid @ModelAttribute("atividadeForm") AtividadeForm form, BindingResult resultado,
			Authentication authentication, Model model, RedirectAttributes redirectAttributes) {
		Long organizadorId = organizadorId(authentication);
		form.setEventoId(eventoId);

		if (resultado.hasErrors()) {
			// A propriedade da atividade e verificada antes de reexibir o form.
			Atividade atividade = atividadeService.buscarDoOrganizador(atividadeId, organizadorId);
			validarAtividadeDoEvento(atividade, eventoId);
			return formulario(eventoId, organizadorId, form, model, true, atividadeId);
		}

		try {
			Atividade existente = atividadeService.buscarDoOrganizador(atividadeId, organizadorId);
			validarAtividadeDoEvento(existente, eventoId);

			Atividade atividade = atividadeService.atualizar(atividadeId, form, organizadorId);
			redirectAttributes.addFlashAttribute("mensagemSucesso",
					"Atividade '" + atividade.getTitulo() + "' atualizada com sucesso.");
			return "redirect:/organizador/eventos/{eventoId}/atividades";
		}
		catch (AcessoNegadoException ex) {
			throw ex;
		}
		catch (PeriodoInvalidoException ex) {
			resultado.rejectValue("fim", "periodo.invalido", ex.getMessage());
			return formulario(eventoId, organizadorId, form, model, true, atividadeId);
		}
		catch (RegraNegocioException ex) {
			resultado.reject("atividade.invalida", ex.getMessage());
			return formulario(eventoId, organizadorId, form, model, true, atividadeId);
		}
	}

	@PostMapping("/{atividadeId}/excluir")
	public String excluir(@PathVariable Long eventoId, @PathVariable Long atividadeId,
			Authentication authentication, RedirectAttributes redirectAttributes) {
		Long organizadorId = organizadorId(authentication);
		try {
			Atividade atividade = atividadeService.buscarDoOrganizador(atividadeId, organizadorId);
			validarAtividadeDoEvento(atividade, eventoId);
			atividadeService.excluir(atividadeId, organizadorId);
			redirectAttributes.addFlashAttribute("mensagemSucesso", "Atividade excluida com sucesso.");
		}
		catch (AcessoNegadoException ex) {
			throw ex;
		}
		catch (RegraNegocioException ex) {
			redirectAttributes.addFlashAttribute("mensagemErro", ex.getMessage());
		}
		return "redirect:/organizador/eventos/{eventoId}/atividades";
	}

	@GetMapping("/{atividadeId}/inscritos")
	public String listarInscritos(@PathVariable Long eventoId, @PathVariable Long atividadeId,
			Authentication authentication, Model model) {
		Long organizadorId = organizadorId(authentication);
		Atividade atividade = atividadeService.buscarDoOrganizador(atividadeId, organizadorId);
		validarAtividadeDoEvento(atividade, eventoId);

		model.addAttribute("evento", atividade.getEvento());
		model.addAttribute("atividade", atividade);
		model.addAttribute("inscricoes", inscricaoService.listarDaAtividade(atividadeId, organizadorId));
		return "organizador/atividades/inscritos";
	}

	@PostMapping("/{atividadeId}/presencas")
	public String salvarPresencas(@PathVariable Long eventoId, @PathVariable Long atividadeId,
			@RequestParam(name = "presentes", required = false) List<Long> presentes,
			Authentication authentication, RedirectAttributes redirectAttributes) {
		Long organizadorId = organizadorId(authentication);
		try {
			Atividade atividade = atividadeService.buscarDoOrganizador(atividadeId, organizadorId);
			validarAtividadeDoEvento(atividade, eventoId);
			int total = inscricaoService.registrarPresencas(atividadeId, organizadorId, presentes);
			redirectAttributes.addFlashAttribute("mensagemSucesso",
					"Presenca atualizada para " + total + " inscrito(s).");
		}
		catch (AcessoNegadoException ex) {
			throw ex;
		}
		catch (RegraNegocioException ex) {
			redirectAttributes.addFlashAttribute("mensagemErro", ex.getMessage());
		}
		return "redirect:/organizador/eventos/{eventoId}/atividades/{atividadeId}/inscritos";
	}

	private String formulario(Long eventoId, Long organizadorId, AtividadeForm form, Model model,
			boolean edicao, Long atividadeId) {
		Evento evento = eventoService.buscarDoOrganizador(eventoId, organizadorId);
		model.addAttribute("evento", evento);
		model.addAttribute("atividadeForm", form);
		model.addAttribute("edicao", edicao);
		model.addAttribute("atividadeId", atividadeId);
		model.addAttribute("tipos", TipoAtividade.values());
		return "organizador/atividades/formulario";
	}

	private AtividadeForm paraFormulario(Atividade atividade) {
		AtividadeForm form = new AtividadeForm();
		form.setTitulo(atividade.getTitulo());
		form.setTipo(atividade.getTipo());
		form.setMinistrante(atividade.getMinistrante());
		form.setInicio(atividade.getInicio());
		form.setFim(atividade.getFim());
		form.setEventoId(atividade.getEvento().getId());
		return form;
	}

	private void validarAtividadeDoEvento(Atividade atividade, Long eventoId) {
		if (!atividade.getEvento().getId().equals(eventoId)) {
			throw new RecursoNaoEncontradoException("Atividade nao encontrada neste evento.");
		}
	}

	private Long organizadorId(Authentication authentication) {
		Usuario usuario = usuarioService.buscarPorEmail(authentication.getName());
		return usuario.getId();
	}

}
