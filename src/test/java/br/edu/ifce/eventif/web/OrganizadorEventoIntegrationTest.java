package br.edu.ifce.eventif.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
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

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifce.eventif.dto.EventoForm;
import br.edu.ifce.eventif.enums.StatusEvento;
import br.edu.ifce.eventif.model.Categoria;
import br.edu.ifce.eventif.model.Evento;
import br.edu.ifce.eventif.model.Perfil;
import br.edu.ifce.eventif.model.Usuario;
import br.edu.ifce.eventif.repository.CategoriaRepository;
import br.edu.ifce.eventif.repository.EventoRepository;
import br.edu.ifce.eventif.repository.PerfilRepository;
import br.edu.ifce.eventif.repository.UsuarioRepository;
import br.edu.ifce.eventif.service.EventoService;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class OrganizadorEventoIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private EventoService eventoService;

	@Autowired
	private EventoRepository eventoRepository;

	@Autowired
	private CategoriaRepository categoriaRepository;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private PerfilRepository perfilRepository;

	@Value("${eventif.demo.organizador.email:organizador@eventif.local}")
	private String organizadorEmail;

	@Value("${eventif.demo.participante.email:participante@eventif.local}")
	private String participanteEmail;

	@Test
	void areaDoOrganizadorExigeLoginEPerfilOrganizador() throws Exception {
		mockMvc.perform(get("/organizador/eventos"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrlPattern("**/login"));

		mockMvc.perform(get("/organizador/eventos").with(user(participanteEmail).roles("PARTICIPANTE")))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/organizador/eventos").with(organizador()))
				.andExpect(status().isOk())
				.andExpect(view().name("organizador/eventos/lista"))
				.andExpect(content().string(containsString("Meus eventos")))
				.andExpect(content().string(containsString("Novo evento")));
	}

	@Test
	void listaSomenteOsEventosDoOrganizadorAutenticado() throws Exception {
		Usuario outro = criarOrganizador("Outro Organizador", "outro.lista@eventif.local");
		criarEvento("Evento exclusivo do outro organizador", outro);

		mockMvc.perform(get("/organizador/eventos").with(organizador()))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Semana de Tecnologia")))
				.andExpect(content().string(not(containsString("Evento exclusivo do outro organizador"))));
	}

	@Test
	void formularioDeNovoEventoExibeCategorias() throws Exception {
		mockMvc.perform(get("/organizador/eventos/novo").with(organizador()))
				.andExpect(status().isOk())
				.andExpect(view().name("organizador/eventos/formulario"))
				.andExpect(model().attribute("edicao", false))
				.andExpect(model().attributeExists("eventoForm", "categorias"))
				.andExpect(content().string(containsString("Novo evento")))
				.andExpect(content().string(containsString("Tecnologia")))
				.andExpect(content().string(containsString("type=\"datetime-local\"")));
	}

	@Test
	void organizadorCriaEventoComoRascunhoComProprioUsuario() throws Exception {
		Usuario outro = criarOrganizador("Outro Organizador", "outro.criacao@eventif.local");
		Categoria categoria = categoriaTecnologia();

		mockMvc.perform(post("/organizador/eventos").with(organizador()).with(csrf())
				.param("titulo", "Evento criado pelo formulario")
				.param("descricao", "Descricao do novo evento.")
				.param("local", "Auditorio Central")
				.param("dataInicio", LocalDateTime.now().plusDays(5).withHour(8).withMinute(0).toString())
				.param("dataFim", LocalDateTime.now().plusDays(7).withHour(22).withMinute(0).toString())
				.param("cargaHoraria", "20")
				.param("vagas", "80")
				.param("categoriaId", categoria.getId().toString())
				// Tentativa de forjar o proprietário: deve ser ignorada.
				.param("organizadorId", outro.getId().toString()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/organizador/eventos"))
				.andExpect(flash().attribute("mensagemSucesso", containsString("criado como rascunho")));

		Usuario organizador = organizadorDemo();
		Evento evento = eventoRepository.findByTituloAndOrganizadorId("Evento criado pelo formulario",
				organizador.getId()).orElseThrow();

		assertThat(evento.getStatus()).isEqualTo(StatusEvento.RASCUNHO);
		assertThat(evento.getOrganizador().getId()).isEqualTo(organizador.getId());
		assertThat(evento.getOrganizador().getId()).isNotEqualTo(outro.getId());
	}

	@Test
	void organizadorNaoCriaEventoComDadosInvalidos() throws Exception {
		Categoria categoria = categoriaTecnologia();

		mockMvc.perform(post("/organizador/eventos").with(organizador()).with(csrf())
				.param("titulo", "")
				.param("descricao", "")
				.param("local", "")
				.param("dataInicio", "")
				.param("dataFim", "")
				.param("cargaHoraria", "0")
				.param("vagas", "-1")
				.param("categoriaId", ""))
				.andExpect(status().isOk())
				.andExpect(view().name("organizador/eventos/formulario"))
				.andExpect(model().attributeHasFieldErrors("eventoForm", "titulo", "descricao", "local",
						"dataInicio", "dataFim", "cargaHoraria", "vagas", "categoriaId"));

		assertThat(eventoRepository.findByTituloAndOrganizadorId("", organizadorDemo().getId())).isEmpty();

		mockMvc.perform(post("/organizador/eventos").with(organizador()).with(csrf())
				.param("titulo", "Evento com periodo invalido")
				.param("descricao", "Descricao")
				.param("local", "Auditorio")
				.param("dataInicio", LocalDateTime.now().plusDays(10).withHour(10).withMinute(0).toString())
				.param("dataFim", LocalDateTime.now().plusDays(9).withHour(10).withMinute(0).toString())
				.param("cargaHoraria", "10")
				.param("vagas", "20")
				.param("categoriaId", categoria.getId().toString()))
				.andExpect(status().isOk())
				.andExpect(view().name("organizador/eventos/formulario"))
				.andExpect(model().attributeHasFieldErrors("eventoForm", "dataFim"))
				.andExpect(content().string(containsString("deve ser igual ou posterior")));

		assertThat(eventoRepository.findByTituloAndOrganizadorId("Evento com periodo invalido",
				organizadorDemo().getId())).isEmpty();
	}

	@Test
	void organizadorEditaProprioEventoMantendoStatusEProprietario() throws Exception {
		Evento evento = criarEvento("Evento para editar", organizadorDemo());

		mockMvc.perform(get("/organizador/eventos/{id}/editar", evento.getId()).with(organizador()))
				.andExpect(status().isOk())
				.andExpect(view().name("organizador/eventos/formulario"))
				.andExpect(model().attribute("edicao", true))
				.andExpect(content().string(containsString("Evento para editar")));

		mockMvc.perform(post("/organizador/eventos/{id}", evento.getId()).with(organizador()).with(csrf())
				.param("titulo", "Evento editado")
				.param("descricao", "Descricao atualizada")
				.param("local", "Novo local")
				.param("dataInicio", LocalDateTime.now().plusDays(8).withHour(8).withMinute(0).toString())
				.param("dataFim", LocalDateTime.now().plusDays(9).withHour(22).withMinute(0).toString())
				.param("cargaHoraria", "30")
				.param("vagas", "50")
				.param("categoriaId", categoriaTecnologia().getId().toString())
				.param("status", "PUBLICADO")
				.param("organizadorId", "999999"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/organizador/eventos"))
				.andExpect(flash().attribute("mensagemSucesso", containsString("atualizado")));

		Evento atualizado = eventoRepository.findById(evento.getId()).orElseThrow();
		assertThat(atualizado.getTitulo()).isEqualTo("Evento editado");
		assertThat(atualizado.getLocal()).isEqualTo("Novo local");
		assertThat(atualizado.getStatus()).isEqualTo(StatusEvento.RASCUNHO);
		assertThat(atualizado.getOrganizador().getId()).isEqualTo(organizadorDemo().getId());
	}

	@Test
	void organizadorConsultaDetalhesDoProprioEvento() throws Exception {
		Evento evento = criarEvento("Evento para consultar detalhes", organizadorDemo());

		mockMvc.perform(get("/organizador/eventos/{id}", evento.getId()).with(organizador()))
				.andExpect(status().isOk())
				.andExpect(view().name("organizador/eventos/detalhe"))
				.andExpect(model().attributeExists("evento"))
				.andExpect(content().string(containsString("Evento para consultar detalhes")))
				.andExpect(content().string(containsString("RASCUNHO")))
				.andExpect(content().string(containsString("Publicar")))
				.andExpect(content().string(containsString("Excluir")));
	}

	@Test
	void organizadorPublicaEncerraERespeitaTransicoesDeStatus() throws Exception {
		Evento evento = criarEvento("Evento para publicar", organizadorDemo());

		// Nao e possivel encerrar um rascunho.
		mockMvc.perform(post("/organizador/eventos/{id}/encerrar", evento.getId())
				.with(organizador()).with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/organizador/eventos"))
				.andExpect(flash().attribute("mensagemErro", containsString("publicados")));

		assertThat(eventoRepository.findById(evento.getId()).orElseThrow().getStatus())
				.isEqualTo(StatusEvento.RASCUNHO);

		mockMvc.perform(post("/organizador/eventos/{id}/publicar", evento.getId())
				.with(organizador()).with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/organizador/eventos"))
				.andExpect(flash().attribute("mensagemSucesso", containsString("publicado")));

		assertThat(eventoRepository.findById(evento.getId()).orElseThrow().getStatus())
				.isEqualTo(StatusEvento.PUBLICADO);

		// Publicar novamente nao altera o status.
		mockMvc.perform(post("/organizador/eventos/{id}/publicar", evento.getId())
				.with(organizador()).with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(flash().attribute("mensagemErro", containsString("rascunho")));

		assertThat(eventoRepository.findById(evento.getId()).orElseThrow().getStatus())
				.isEqualTo(StatusEvento.PUBLICADO);

		mockMvc.perform(post("/organizador/eventos/{id}/encerrar", evento.getId())
				.with(organizador()).with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/organizador/eventos"))
				.andExpect(flash().attribute("mensagemSucesso", containsString("encerrado")));

		assertThat(eventoRepository.findById(evento.getId()).orElseThrow().getStatus())
				.isEqualTo(StatusEvento.ENCERRADO);

		// Evento encerrado nao pode ser editado.
		mockMvc.perform(get("/organizador/eventos/{id}/editar", evento.getId()).with(organizador()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/organizador/eventos"))
				.andExpect(flash().attribute("mensagemErro", containsString("encerrados")));
	}

	@Test
	void organizadorExcluiSomenteRascunhos() throws Exception {
		Evento rascunho = criarEvento("Rascunho para excluir", organizadorDemo());

		mockMvc.perform(post("/organizador/eventos/{id}/excluir", rascunho.getId())
				.with(organizador()).with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/organizador/eventos"))
				.andExpect(flash().attribute("mensagemSucesso", containsString("excluido")));

		assertThat(eventoRepository.findById(rascunho.getId())).isEmpty();

		Evento publicado = criarEvento("Publicado que nao pode ser excluido", organizadorDemo());
		eventoService.publicar(publicado.getId(), organizadorDemo().getId());

		mockMvc.perform(post("/organizador/eventos/{id}/excluir", publicado.getId())
				.with(organizador()).with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/organizador/eventos"))
				.andExpect(flash().attribute("mensagemErro", containsString("rascunho")));

		assertThat(eventoRepository.findById(publicado.getId())).isPresent();
	}

	@Test
	void organizadorNaoAcessaNemAlteraEventoDeOutroOrganizador() throws Exception {
		Usuario outro = criarOrganizador("Outro Organizador", "outro.protecao@eventif.local");
		Evento alheio = criarEvento("Evento de outro organizador", outro);

		mockMvc.perform(get("/organizador/eventos/{id}", alheio.getId()).with(organizador()))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/organizador/eventos/{id}/editar", alheio.getId()).with(organizador()))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/organizador/eventos/{id}", alheio.getId()).with(organizador()).with(csrf())
				.param("titulo", "Tentativa de alteracao")
				.param("descricao", "Descricao")
				.param("local", "Local")
				.param("dataInicio", LocalDateTime.now().plusDays(1).withHour(8).withMinute(0).toString())
				.param("dataFim", LocalDateTime.now().plusDays(2).withHour(22).withMinute(0).toString())
				.param("cargaHoraria", "10")
				.param("vagas", "10")
				.param("categoriaId", categoriaTecnologia().getId().toString()))
				.andExpect(status().isForbidden());

		// A verificacao de propriedade tambem precede os erros de validacao.
		mockMvc.perform(post("/organizador/eventos/{id}", alheio.getId()).with(organizador()).with(csrf())
				.param("titulo", ""))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/organizador/eventos/{id}/publicar", alheio.getId())
				.with(organizador()).with(csrf()))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/organizador/eventos/{id}/encerrar", alheio.getId())
				.with(organizador()).with(csrf()))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/organizador/eventos/{id}/excluir", alheio.getId())
				.with(organizador()).with(csrf()))
				.andExpect(status().isForbidden());

		Evento preservado = eventoRepository.findById(alheio.getId()).orElseThrow();
		assertThat(preservado.getTitulo()).isEqualTo("Evento de outro organizador");
		assertThat(preservado.getStatus()).isEqualTo(StatusEvento.RASCUNHO);
		assertThat(preservado.getOrganizador().getId()).isEqualTo(outro.getId());
	}

	private RequestPostProcessor organizador() {
		return user(organizadorEmail).roles("ORGANIZADOR");
	}

	private Usuario organizadorDemo() {
		return usuarioRepository.findByEmail(organizadorEmail).orElseThrow();
	}

	private Categoria categoriaTecnologia() {
		return categoriaRepository.findByNome("Tecnologia").orElseThrow();
	}

	private Usuario criarOrganizador(String nome, String email) {
		Perfil perfil = perfilRepository.findByNome("ROLE_ORGANIZADOR").orElseThrow();
		Usuario usuario = new Usuario();
		usuario.setNome(nome);
		usuario.setEmail(email);
		usuario.setSenha("$2a$10$hashdepreenchimento");
		usuario.setAtivo(Boolean.TRUE);
		usuario.setPerfis(new HashSet<>(Set.of(perfil)));
		return usuarioRepository.save(usuario);
	}

	private Evento criarEvento(String titulo, Usuario organizador) {
		EventoForm form = new EventoForm();
		form.setTitulo(titulo);
		form.setDescricao("Descricao do evento de teste.");
		form.setLocal("Auditorio");
		form.setDataInicio(LocalDateTime.now().plusDays(5).withHour(8).withMinute(0));
		form.setDataFim(LocalDateTime.now().plusDays(6).withHour(22).withMinute(0));
		form.setCargaHoraria(10);
		form.setVagas(50);
		form.setCategoriaId(categoriaTecnologia().getId());
		return eventoService.criar(form, organizador.getId());
	}

}
