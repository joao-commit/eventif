package br.edu.ifce.eventif.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifce.eventif.dto.CategoriaForm;
import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.model.Categoria;
import br.edu.ifce.eventif.model.Perfil;
import br.edu.ifce.eventif.model.Usuario;
import br.edu.ifce.eventif.repository.CategoriaRepository;
import br.edu.ifce.eventif.repository.PerfilRepository;
import br.edu.ifce.eventif.repository.UsuarioRepository;
import br.edu.ifce.eventif.service.CategoriaService;
import br.edu.ifce.eventif.service.UsuarioService;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AdminIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private CategoriaService categoriaService;

	@Autowired
	private UsuarioService usuarioService;

	@Autowired
	private CategoriaRepository categoriaRepository;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private PerfilRepository perfilRepository;

	@Value("${eventif.demo.admin.email:admin@eventif.local}")
	private String adminEmail;

	@Value("${eventif.demo.organizador.email:organizador@eventif.local}")
	private String organizadorEmail;

	@Value("${eventif.demo.participante.email:participante@eventif.local}")
	private String participanteEmail;

	@Test
	void areaAdministrativaExigePerfilAdmin() throws Exception {
		mockMvc.perform(get("/admin"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrlPattern("**/login"));

		mockMvc.perform(get("/admin").with(user("participante").roles("PARTICIPANTE")))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/admin").with(user("organizador").roles("ORGANIZADOR")))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/admin").with(administrador()))
				.andExpect(status().isOk())
				.andExpect(view().name("admin/painel"))
				.andExpect(content().string(containsString("Painel administrativo")))
				.andExpect(content().string(containsString("Gerenciar categorias")))
				.andExpect(content().string(containsString("Gerenciar usuários")));
	}

	@Test
	void participanteEOrganizadorNaoExecutamOperacoesAdministrativas() throws Exception {
		Usuario participante = usuarioRepository.findByEmail(participanteEmail).orElseThrow();

		mockMvc.perform(post("/admin/categorias").with(user("participante").roles("PARTICIPANTE"))
				.with(csrf())
				.param("nome", "Categoria indevida"))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/admin/usuarios/{id}/organizador", participante.getId())
				.with(user("organizador").roles("ORGANIZADOR"))
				.with(csrf()))
				.andExpect(status().isForbidden());

		assertThat(categoriaRepository.findByNome("Categoria indevida")).isEmpty();
	}

	@Test
	void administradorAbreFormularioDeNovaCategoria() throws Exception {
		mockMvc.perform(get("/admin/categorias/nova").with(administrador()))
				.andExpect(status().isOk())
				.andExpect(view().name("admin/categorias/formulario"))
				.andExpect(model().attribute("edicao", false))
				.andExpect(model().attributeExists("categoriaForm"))
				.andExpect(content().string(containsString("Nova categoria")))
				.andExpect(content().string(containsString("action=\"/admin/categorias\"")));
	}

	@Test
	void listaCategoriasParaAdministrador() throws Exception {
		mockMvc.perform(get("/admin/categorias").with(administrador()))
				.andExpect(status().isOk())
				.andExpect(view().name("admin/categorias/lista"))
				.andExpect(content().string(containsString("Tecnologia")))
				.andExpect(content().string(containsString("Nova categoria")));
	}

	@Test
	void administradorCriaCategoriaComNomeNormalizado() throws Exception {
		mockMvc.perform(post("/admin/categorias").with(administrador()).with(csrf())
				.param("nome", "  Pesquisa  "))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/categorias"))
				.andExpect(flash().attribute("mensagemSucesso", containsString("Pesquisa")));

		assertThat(categoriaRepository.findByNome("Pesquisa")).isPresent();
		assertThat(categoriaRepository.findByNome("  Pesquisa  ")).isEmpty();
	}

	@Test
	void administradorNaoCriaCategoriaDuplicada() throws Exception {
		mockMvc.perform(post("/admin/categorias").with(administrador()).with(csrf())
				.param("nome", "Tecnologia"))
				.andExpect(status().isOk())
				.andExpect(view().name("admin/categorias/formulario"))
				.andExpect(model().attributeHasFieldErrors("categoriaForm", "nome"))
				.andExpect(content().string(containsString(
						"Ja existe uma categoria cadastrada com este nome.")));
	}

	@Test
	void administradorNaoCriaCategoriaComNomeEmBranco() throws Exception {
		mockMvc.perform(post("/admin/categorias").with(administrador()).with(csrf())
				.param("nome", "   "))
				.andExpect(status().isOk())
				.andExpect(view().name("admin/categorias/formulario"))
				.andExpect(model().attributeHasFieldErrors("categoriaForm", "nome"))
				.andExpect(content().string(containsString(
						"O nome da categoria e obrigatorio")));
	}

	@Test
	void administradorEditaCategoria() throws Exception {
		Categoria gestao = categoriaRepository.findByNome("Gestao").orElseThrow();

		mockMvc.perform(get("/admin/categorias/{id}/editar", gestao.getId()).with(administrador()))
				.andExpect(status().isOk())
				.andExpect(view().name("admin/categorias/formulario"))
				.andExpect(model().attribute("edicao", true))
				.andExpect(model().attributeExists("categoriaForm"))
				.andExpect(content().string(containsString("Editar categoria")))
				.andExpect(content().string(containsString("value=\"Gestao\"")))
				.andExpect(content().string(containsString("action=\"/admin/categorias/" + gestao.getId() + "\"")));

		mockMvc.perform(post("/admin/categorias/{id}", gestao.getId()).with(administrador())
				.with(csrf())
				.param("nome", "Gestao e Negocios"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/categorias"))
				.andExpect(flash().attribute("mensagemSucesso", containsString("Gestao e Negocios")));

		assertThat(categoriaRepository.findByNome("Gestao e Negocios")).isPresent();
		assertThat(categoriaRepository.findByNome("Gestao")).isEmpty();
	}

	@Test
	void administradorNaoExcluiCategoriaComEventosVinculados() throws Exception {
		Categoria tecnologia = categoriaRepository.findByNome("Tecnologia").orElseThrow();

		mockMvc.perform(post("/admin/categorias/{id}/excluir", tecnologia.getId())
				.with(administrador()).with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/categorias"))
				.andExpect(flash().attribute("mensagemErro", containsString("possui eventos")));

		assertThat(categoriaRepository.findById(tecnologia.getId())).isPresent();
	}

	@Test
	void administradorExcluiCategoriaSemEventos() throws Exception {
		CategoriaForm form = new CategoriaForm();
		form.setNome("Temporaria");
		Categoria temporaria = categoriaService.criar(form);

		mockMvc.perform(post("/admin/categorias/{id}/excluir", temporaria.getId())
				.with(administrador()).with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/categorias"))
				.andExpect(flash().attribute("mensagemSucesso", containsString("Temporaria")));

		assertThat(categoriaRepository.findByNome("Temporaria")).isEmpty();
	}

	@Test
	void administradorRecebeMensagemAoEditarCategoriaInexistente() throws Exception {
		mockMvc.perform(get("/admin/categorias/{id}/editar", 999999L).with(administrador()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/categorias"))
				.andExpect(flash().attribute("mensagemErro", containsString("nao encontrada")));
	}

	@Test
	void listaUsuariosComSituacaoEPerfis() throws Exception {
		mockMvc.perform(get("/admin/usuarios").with(administrador()))
				.andExpect(status().isOk())
				.andExpect(view().name("admin/usuarios/lista"))
				.andExpect(content().string(containsString(adminEmail)))
				.andExpect(content().string(containsString(organizadorEmail)))
				.andExpect(content().string(containsString(participanteEmail)))
				.andExpect(content().string(containsString("Ativo")))
				.andExpect(content().string(containsString("ROLE_ADMIN")))
				.andExpect(content().string(containsString("ROLE_ORGANIZADOR")))
				.andExpect(content().string(containsString("ROLE_PARTICIPANTE")))
				.andExpect(content().string(containsString(
						"/admin/usuarios/" + usuarioRepository.findByEmail(participanteEmail).orElseThrow().getId()
								+ "/organizador")))
				.andExpect(content().string(containsString("Conceder organizador")));
	}

	@Test
	void administradorConcedeERetiraPerfilOrganizador() throws Exception {
		Usuario participante = usuarioRepository.findByEmail(participanteEmail).orElseThrow();

		mockMvc.perform(post("/admin/usuarios/{id}/organizador", participante.getId())
				.with(administrador()).with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/usuarios"))
				.andExpect(flash().attribute("mensagemSucesso", containsString("ORGANIZADOR")));

		Usuario comOrganizador = usuarioRepository.findByEmail(participanteEmail).orElseThrow();
		assertThat(nomesDosPerfis(comOrganizador)).contains("ROLE_PARTICIPANTE", "ROLE_ORGANIZADOR");

		// Repetir a concessao nao cria um segundo vinculo ManyToMany.
		mockMvc.perform(post("/admin/usuarios/{id}/organizador", participante.getId())
				.with(administrador()).with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/usuarios"))
				.andExpect(flash().attribute("mensagemErro", containsString("ja possui")));

		Usuario aposRepeticao = usuarioRepository.findByEmail(participanteEmail).orElseThrow();
		assertThat(nomesDosPerfis(aposRepeticao)).containsOnlyOnce("ROLE_ORGANIZADOR");

		mockMvc.perform(post("/admin/usuarios/{id}/organizador/remover", participante.getId())
				.with(administrador()).with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/usuarios"))
				.andExpect(flash().attribute("mensagemSucesso", containsString("ORGANIZADOR")));

		Usuario semOrganizador = usuarioRepository.findByEmail(participanteEmail).orElseThrow();
		assertThat(nomesDosPerfis(semOrganizador)).contains("ROLE_PARTICIPANTE")
				.doesNotContain("ROLE_ORGANIZADOR");
	}

	@Test
	void retirarOrganizadorMantemParticipanteQuandoEraOPerfilUnico() {
		Perfil organizador = perfilRepository.findByNome("ROLE_ORGANIZADOR").orElseThrow();
		Usuario usuario = new Usuario();
		usuario.setNome("Somente Organizador");
		usuario.setEmail("somente.organizador@eventif.local");
		usuario.setSenha("$2a$10$hashdepreenchimento");
		usuario.setAtivo(Boolean.TRUE);
		usuario.setPerfis(new HashSet<>(Set.of(organizador)));
		usuarioRepository.saveAndFlush(usuario);

		usuarioService.removerOrganizador(usuario.getId());

		Usuario atualizado = usuarioRepository.findById(usuario.getId()).orElseThrow();
		assertThat(nomesDosPerfis(atualizado)).containsExactly("ROLE_PARTICIPANTE");
	}

	@Test
	void administradorNaoPerdePerfilAdmin() {
		Usuario admin = usuarioRepository.findByEmail(adminEmail).orElseThrow();

		usuarioService.concederOrganizador(admin.getId());
		usuarioService.removerOrganizador(admin.getId());

		Usuario atualizado = usuarioRepository.findByEmail(adminEmail).orElseThrow();
		assertThat(nomesDosPerfis(atualizado)).contains("ROLE_ADMIN").doesNotContain("ROLE_ORGANIZADOR");
	}

	@Test
	void retirarOrganizadorDeQuemNaoPossuiOPerfilNaoAlteraNada() {
		Usuario participante = usuarioRepository.findByEmail(participanteEmail).orElseThrow();

		assertThatThrownBy(() -> usuarioService.removerOrganizador(participante.getId()))
				.isInstanceOf(RegraNegocioException.class)
				.hasMessageContaining("nao possui");

		Usuario atualizado = usuarioRepository.findByEmail(participanteEmail).orElseThrow();
		assertThat(nomesDosPerfis(atualizado)).contains("ROLE_PARTICIPANTE");
	}

	@Test
	void participanteEOrganizadorNaoAcessamTelasAdministrativas() throws Exception {
		String[] rotas = { "/admin/categorias", "/admin/categorias/nova", "/admin/usuarios" };

		for (String rota : rotas) {
			mockMvc.perform(get(rota).with(user("participante").roles("PARTICIPANTE")))
					.andExpect(status().isForbidden());

			mockMvc.perform(get(rota).with(user("organizador").roles("ORGANIZADOR")))
					.andExpect(status().isForbidden());

			mockMvc.perform(get(rota))
					.andExpect(status().is3xxRedirection())
					.andExpect(redirectedUrlPattern("**/login"));
		}
	}

	@Test
	void administradorNaoEditaCategoriaParaNomeDuplicado() throws Exception {
		Categoria gestao = categoriaRepository.findByNome("Gestao").orElseThrow();
		CategoriaForm form = new CategoriaForm();
		form.setNome("Pesquisa");
		categoriaService.criar(form);

		mockMvc.perform(post("/admin/categorias/{id}", gestao.getId()).with(administrador()).with(csrf())
				.param("nome", "Pesquisa"))
				.andExpect(status().isOk())
				.andExpect(view().name("admin/categorias/formulario"))
				.andExpect(model().attributeHasFieldErrors("categoriaForm", "nome"))
				.andExpect(content().string(containsString(
						"Ja existe uma categoria cadastrada com este nome.")));

		assertThat(categoriaRepository.findByNome("Gestao")).isPresent();
	}

	@Test
	void administradorNaoEditaCategoriaComNomeEmBranco() throws Exception {
		Categoria gestao = categoriaRepository.findByNome("Gestao").orElseThrow();

		mockMvc.perform(post("/admin/categorias/{id}", gestao.getId()).with(administrador()).with(csrf())
				.param("nome", "   "))
				.andExpect(status().isOk())
				.andExpect(view().name("admin/categorias/formulario"))
				.andExpect(model().attributeHasFieldErrors("categoriaForm", "nome"))
				.andExpect(content().string(containsString("O nome da categoria e obrigatorio")));

		assertThat(categoriaRepository.findByNome("Gestao")).isPresent();
	}

	@Test
	void administradorRecebeMensagemAoExcluirCategoriaInexistente() throws Exception {
		mockMvc.perform(post("/admin/categorias/{id}/excluir", 999999L)
				.with(administrador()).with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/categorias"))
				.andExpect(flash().attribute("mensagemErro", containsString("nao encontrada")));
	}

	@Test
	void administradorRecebeMensagemAoConcederOrganizadorParaUsuarioInexistente() throws Exception {
		mockMvc.perform(post("/admin/usuarios/{id}/organizador", 999999L)
				.with(administrador()).with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/usuarios"))
				.andExpect(flash().attribute("mensagemErro", containsString("nao encontrado")));
	}

	@Test
	void administradorRecebeMensagemAoRemoverOrganizadorDeUsuarioInexistente() throws Exception {
		mockMvc.perform(post("/admin/usuarios/{id}/organizador/remover", 999999L)
				.with(administrador()).with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/usuarios"))
				.andExpect(flash().attribute("mensagemErro", containsString("nao encontrado")));
	}

	@Test
	void administradorNaoRemoveOrganizadorRepetidamente() throws Exception {
		Usuario participante = usuarioRepository.findByEmail(participanteEmail).orElseThrow();

		mockMvc.perform(post("/admin/usuarios/{id}/organizador/remover", participante.getId())
				.with(administrador()).with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/usuarios"))
				.andExpect(flash().attribute("mensagemErro", containsString("nao possui")));
	}

	@Test
	void listaUsuariosExibeContaInativa() throws Exception {
		Usuario participante = usuarioRepository.findByEmail(participanteEmail).orElseThrow();
		participante.setAtivo(Boolean.FALSE);
		usuarioRepository.saveAndFlush(participante);

		mockMvc.perform(get("/admin/usuarios").with(administrador()))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Inativo")));
	}

	private RequestPostProcessor administrador() {
		return user(adminEmail).roles("ADMIN");
	}

	private Set<String> nomesDosPerfis(Usuario usuario) {
		return usuario.getPerfis().stream().map(Perfil::getNome).collect(Collectors.toSet());
	}

}
