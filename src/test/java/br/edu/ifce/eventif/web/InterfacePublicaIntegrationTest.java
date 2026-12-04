package br.edu.ifce.eventif.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifce.eventif.dto.CategoriaForm;
import br.edu.ifce.eventif.dto.EventoForm;
import br.edu.ifce.eventif.enums.StatusEvento;
import br.edu.ifce.eventif.model.Categoria;
import br.edu.ifce.eventif.model.Evento;
import br.edu.ifce.eventif.model.Usuario;
import br.edu.ifce.eventif.repository.EventoRepository;
import br.edu.ifce.eventif.repository.UsuarioRepository;
import br.edu.ifce.eventif.service.AtividadeService;
import br.edu.ifce.eventif.service.CategoriaService;
import br.edu.ifce.eventif.service.EventoService;
import br.edu.ifce.eventif.service.InscricaoService;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class InterfacePublicaIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private CategoriaService categoriaService;

	@Autowired
	private EventoService eventoService;

	@Autowired
	private AtividadeService atividadeService;

	@Autowired
	private InscricaoService inscricaoService;

	@Autowired
	private EventoRepository eventoRepository;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Value("${eventif.demo.organizador.email:organizador@eventif.local}")
	private String organizadorEmail;

	@Value("${eventif.demo.participante.email:participante@eventif.local}")
	private String participanteEmail;

	@Test
	void paginaInicialListaEventosPublicados() throws Exception {
		mockMvc.perform(get("/"))
				.andExpect(status().isOk())
				.andExpect(view().name("index"))
				.andExpect(content().string(containsString("Eventos publicados")))
				.andExpect(content().string(containsString("Semana de Tecnologia")))
				.andExpect(content().string(containsString("Encontro de Gestao e Inovacao")))
				.andExpect(content().string(containsString("Criar conta")));

		mockMvc.perform(get("/eventos"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Semana de Tecnologia")));
	}

	@Test
	void filtraEventosPorCategoria() throws Exception {
		Categoria categoria = criarCategoria("Saude");
		criarEventoPublicado("Simposio de Saude", categoria,
				LocalDateTime.now().plusDays(40).withHour(8).withMinute(0));

		mockMvc.perform(get("/eventos").param("categoria", categoria.getId().toString()))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Simposio de Saude")))
				.andExpect(content().string(not(containsString("Semana de Tecnologia"))));
	}

	@Test
	void paginaOsResultadosDaListagem() throws Exception {
		Categoria categoria = categoriaService.listarTodas().get(0);
		for (int i = 0; i < 5; i++) {
			criarEventoPublicado("Evento extra " + i, categoria,
					LocalDateTime.now().plusDays(100 + i).withHour(8).withMinute(0));
		}

		mockMvc.perform(get("/eventos").param("page", "0"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Evento extra 3")))
				.andExpect(content().string(not(containsString("Evento extra 4"))))
				.andExpect(content().string(containsString("Próxima")));

		mockMvc.perform(get("/eventos").param("page", "1"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Evento extra 4")))
				.andExpect(content().string(not(containsString("Evento extra 0"))));
	}

	@Test
	void detalheDoEventoExibeAtividadesEVagasRestantes() throws Exception {
		Usuario organizador = usuarioRepository.findByEmail(organizadorEmail).orElseThrow();
		Evento evento = eventoRepository
				.findByTituloAndOrganizadorId("Semana de Tecnologia", organizador.getId())
				.orElseThrow();

		mockMvc.perform(get("/eventos/{id}", evento.getId()))
				.andExpect(status().isOk())
				.andExpect(view().name("eventos/detalhe"))
				.andExpect(content().string(containsString("Semana de Tecnologia")))
				.andExpect(content().string(containsString("Palestra de abertura: Java no mercado")))
				.andExpect(content().string(containsString("Minicurso de Spring Boot")))
				.andExpect(content().string(containsString("vagas restantes")))
				.andExpect(content().string(containsString("100 vagas restantes")));
	}

	@Test
	void detalheAtualizaVagasRestantesEInscritosPorAtividade() throws Exception {
		Usuario organizador = usuarioRepository.findByEmail(organizadorEmail).orElseThrow();
		Usuario participante = usuarioRepository.findByEmail(participanteEmail).orElseThrow();
		Evento evento = eventoRepository
				.findByTituloAndOrganizadorId("Semana de Tecnologia", organizador.getId())
				.orElseThrow();
		Long atividadeId = atividadeService.listarPorEvento(evento.getId()).get(0).getId();

		inscricaoService.inscrever(participante.getId(), atividadeId);

		mockMvc.perform(get("/eventos/{id}", evento.getId()))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("99 vagas restantes no evento")))
				.andExpect(content().string(containsString("1 inscrito(s)")));
	}

	@Test
	void detalheDeEventoNaoPublicadoRedirecionaComMensagem() throws Exception {
		Categoria categoria = categoriaService.listarTodas().get(0);
		Usuario organizador = usuarioRepository.findByEmail(organizadorEmail).orElseThrow();
		Evento rascunho = eventoService.criar(eventoForm("Evento em rascunho", categoria,
				LocalDateTime.now().plusDays(30).withHour(8).withMinute(0)), organizador.getId());

		mockMvc.perform(get("/eventos/{id}", rascunho.getId()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/eventos"))
				.andExpect(flash().attributeExists("mensagemErro"));
	}

	@Test
	void cadastroPublicoCriaContaComPerfilParticipanteEPermiteLogin() throws Exception {
		String email = "nova.conta@eventif.local";

		mockMvc.perform(post("/cadastro").with(csrf())
				.param("nome", "Nova Conta")
				.param("email", email)
				.param("senha", "senhaSegura1"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"))
				.andExpect(flash().attribute("mensagemSucesso",
						containsString("Conta criada com sucesso")));

		Usuario usuario = usuarioRepository.findByEmail(email).orElseThrow();
		assertThat(usuario.getAtivo()).isTrue();
		assertThat(usuario.getSenha()).startsWith("$2");
		assertThat(usuario.getPerfis()).extracting(perfil -> perfil.getNome())
				.contains("ROLE_PARTICIPANTE");

		mockMvc.perform(formLogin("/login").user(email).password("senhaSegura1"))
				.andExpect(authenticated().withUsername(email).withRoles("PARTICIPANTE"))
				.andExpect(redirectedUrl("/"));
	}

	@Test
	void cadastroComDadosInvalidosExibeErrosPorCampo() throws Exception {
		mockMvc.perform(post("/cadastro").with(csrf())
				.param("nome", "")
				.param("email", "email-invalido")
				.param("senha", "123"))
				.andExpect(status().isOk())
				.andExpect(view().name("cadastro"))
				.andExpect(model().attributeHasFieldErrors("usuarioForm", "nome", "email", "senha"))
				.andExpect(content().string(containsString("O nome e obrigatorio")))
				.andExpect(content().string(containsString("Email invalido")))
				.andExpect(content().string(containsString("entre 8 e 72 caracteres")));
	}

	@Test
	void cadastroComEmailDuplicadoExibeErroNoCampoEmail() throws Exception {
		mockMvc.perform(post("/cadastro").with(csrf())
				.param("nome", "Outra Pessoa")
				.param("email", "participante@eventif.local")
				.param("senha", "senhaSegura1"))
				.andExpect(status().isOk())
				.andExpect(view().name("cadastro"))
				.andExpect(model().attributeHasFieldErrors("usuarioForm", "email"))
				.andExpect(content().string(containsString("Ja existe um usuario cadastrado com este email.")));
	}

	private Categoria criarCategoria(String nome) {
		CategoriaForm form = new CategoriaForm();
		form.setNome(nome);
		return categoriaService.criar(form);
	}

	private Evento criarEventoPublicado(String titulo, Categoria categoria, LocalDateTime inicio) {
		Usuario organizador = usuarioRepository.findByEmail(organizadorEmail).orElseThrow();
		Evento evento = eventoService.criar(eventoForm(titulo, categoria, inicio), organizador.getId());
		return eventoService.alterarStatus(evento.getId(), StatusEvento.PUBLICADO);
	}

	private EventoForm eventoForm(String titulo, Categoria categoria, LocalDateTime inicio) {
		EventoForm form = new EventoForm();
		form.setTitulo(titulo);
		form.setDescricao("Descricao do evento de teste.");
		form.setLocal("Auditorio");
		form.setDataInicio(inicio);
		form.setDataFim(inicio.plusDays(1).withHour(22).withMinute(0));
		form.setCargaHoraria(10);
		form.setVagas(50);
		form.setCategoriaId(categoria.getId());
		return form;
	}

}
