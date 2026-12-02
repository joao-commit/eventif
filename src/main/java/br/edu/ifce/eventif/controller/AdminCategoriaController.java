package br.edu.ifce.eventif.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.edu.ifce.eventif.dto.CategoriaForm;
import br.edu.ifce.eventif.exception.CategoriaDuplicadaException;
import br.edu.ifce.eventif.exception.RecursoNaoEncontradoException;
import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.model.Categoria;
import br.edu.ifce.eventif.service.CategoriaService;
import jakarta.validation.Valid;

/**
 * CRUD de categorias restrito ao administrador. As regras (nome unico e
 * proibicao de excluir categoria com eventos) ficam no {@link CategoriaService}.
 */
@Controller
@RequestMapping("/admin/categorias")
public class AdminCategoriaController {

	private final CategoriaService categoriaService;

	public AdminCategoriaController(CategoriaService categoriaService) {
		this.categoriaService = categoriaService;
	}

	@GetMapping
	public String listar(Model model) {
		model.addAttribute("categorias", categoriaService.listarTodas());
		return "admin/categorias/lista";
	}

	@GetMapping("/nova")
	public String formularioNovo(Model model) {
		model.addAttribute("categoriaForm", new CategoriaForm());
		model.addAttribute("edicao", false);
		return "admin/categorias/formulario";
	}

	@PostMapping
	public String criar(@Valid @ModelAttribute("categoriaForm") CategoriaForm form, BindingResult resultado,
			Model model, RedirectAttributes redirectAttributes) {
		if (resultado.hasErrors()) {
			return formularioComErros(model, false, null);
		}

		try {
			Categoria categoria = categoriaService.criar(form);
			redirectAttributes.addFlashAttribute("mensagemSucesso",
					"Categoria '" + categoria.getNome() + "' criada com sucesso.");
			return "redirect:/admin/categorias";
		}
		catch (CategoriaDuplicadaException ex) {
			resultado.rejectValue("nome", "categoria.duplicada", ex.getMessage());
			return formularioComErros(model, false, null);
		}
		catch (RegraNegocioException ex) {
			resultado.rejectValue("nome", "categoria.invalida", ex.getMessage());
			return formularioComErros(model, false, null);
		}
	}

	@GetMapping("/{id}/editar")
	public String formularioEdicao(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
		Categoria categoria;
		try {
			categoria = categoriaService.buscarPorId(id);
		}
		catch (RecursoNaoEncontradoException ex) {
			redirectAttributes.addFlashAttribute("mensagemErro", ex.getMessage());
			return "redirect:/admin/categorias";
		}

		CategoriaForm form = new CategoriaForm();
		form.setNome(categoria.getNome());
		model.addAttribute("categoriaForm", form);
		return formularioComErros(model, true, id);
	}

	@PostMapping("/{id}")
	public String atualizar(@PathVariable Long id, @Valid @ModelAttribute("categoriaForm") CategoriaForm form,
			BindingResult resultado, Model model, RedirectAttributes redirectAttributes) {
		if (resultado.hasErrors()) {
			return formularioComErros(model, true, id);
		}

		try {
			Categoria categoria = categoriaService.atualizar(id, form);
			redirectAttributes.addFlashAttribute("mensagemSucesso",
					"Categoria '" + categoria.getNome() + "' atualizada com sucesso.");
			return "redirect:/admin/categorias";
		}
		catch (CategoriaDuplicadaException ex) {
			resultado.rejectValue("nome", "categoria.duplicada", ex.getMessage());
			return formularioComErros(model, true, id);
		}
		catch (RegraNegocioException ex) {
			redirectAttributes.addFlashAttribute("mensagemErro", ex.getMessage());
			return "redirect:/admin/categorias";
		}
	}

	@PostMapping("/{id}/excluir")
	public String excluir(@PathVariable Long id, RedirectAttributes redirectAttributes) {
		try {
			Categoria categoria = categoriaService.buscarPorId(id);
			categoriaService.excluir(id);
			redirectAttributes.addFlashAttribute("mensagemSucesso",
					"Categoria '" + categoria.getNome() + "' excluida com sucesso.");
		}
		catch (RegraNegocioException ex) {
			redirectAttributes.addFlashAttribute("mensagemErro", ex.getMessage());
		}
		return "redirect:/admin/categorias";
	}

	/**
	 * Preenche os atributos usados pelo formulario. O mesmo template serve para
	 * criacao e edicao; o modo e indicado por {@code edicao} e {@code categoriaId}.
	 */
	private String formularioComErros(Model model, boolean edicao, Long categoriaId) {
		model.addAttribute("edicao", edicao);
		model.addAttribute("categoriaId", categoriaId);
		return "admin/categorias/formulario";
	}

}
