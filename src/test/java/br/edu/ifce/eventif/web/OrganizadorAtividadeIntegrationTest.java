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
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifce.eventif.dto.AtividadeForm;
import br.edu.ifce.eventif.dto.EventoForm;
import br.edu.ifce.eventif.enums.StatusEvento;
import br.edu.ifce.eventif.enums.TipoAtividade;
import br.edu.ifce.eventif.model.Atividade;
import br.edu.ifce.eventif.model.Categoria;
import br.edu.ifce.eventif.model.Evento;
import br.edu.ifce.eventif.model.Inscricao;
import br.edu.ifce.eventif.model.Perfil;
import br.edu.ifce.eventif.model.Usuario;
import br.edu.ifce.eventif.repository.AtividadeRepository;
import br.edu.ifce.eventif.repository.CategoriaRepository;
import br.edu.ifce.eventif.repository.InscricaoRepository;
import br.edu.ifce.eventif.repository.PerfilRepository;
import br.edu.ifce.eventif.repository.UsuarioRepository;
import br.edu.ifce.eventif.service.AtividadeService;
import br.edu.ifce.eventif.service.EventoService;
import br.edu.ifce.eventif.service.InscricaoService;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class OrganizadorAtividadeIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private AtividadeService atividadeService;

	@Autowired
	private InscricaoService inscricaoService;

	@Autowired
	private EventoService eventoService;

	@Autowired
	private AtividadeRepository atividadeRepository;

	@Autowired
	private InscricaoRepository inscricaoRepository;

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
	void areaDeAtividadesExigeLoginEPerfilOrganizador() throws Exception {
		Evento evento = criarEvento("Evento com atividades", organizadorDemo());

		mockMvc.perform(get("/organizador/eventos/{id}/atividades", evento.getId()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrlPattern("**/login"));

		mockMvc.perform(get("/organizador/eventos/{id}/atividades", evento.getId())
				.with(user(participanteEmail).roles("PARTICIPANTE")))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/organizador/eventos/{id}/atividades", evento.getId()).with(organizador()))
				.andExpect(status().isOk())
				.andExpect(view().name("organizador/atividades/lista"))
				.andExpect(content().string(containsString("Atividades do evento")))
				.andExpect(content().string(containsString("Nova atividade")))
				.andExpect(content().string(containsString("Evento com atividades")));
	}

	@Test
	void listaSomenteAsAtividadesDoEventoDoOrganizador() throws Exception {
		Evento proprio = criarEvento("Evento proprio", organizadorDemo());
		criarAtividade(proprio, "Atividade visivel", inicioEvento(proprio), inicioEvento(proprio).plusHours(2));

		Usuario outro = criarOrganizador("Outro Organizador", "outro.atividades@eventif.local");
		Evento alheio = criarEvento("Evento de outro organizador", outro);
		criarAtividade(alheio, "Atividade alheia", inicioEvento(alheio), inicioEvento(alheio).plusHours(2));

		mockMvc.perform(get("/organizador/eventos/{id}/atividades", proprio.getId()).with(organizador()))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Atividade visivel")))
				.andExpect(content().string(not(containsString("Atividade alheia"))));

		mockMvc.perform(get("/organizador/eventos/{id}/atividades", alheio.getId()).with(organizador()))
				.andExpect(status().isForbidden());
	}

	@Test
	void organizadorCriaAtividadeNoProprioEventoIgnorandoEventoForjado() throws Exception {
		Evento evento = criarEvento("Evento para nova atividade", organizadorDemo());
		Usuario outro = criarOrganizador("Outro Organizador", "outro.criacao.atividade@eventif.local");
		Evento alheio = criarEvento("Evento alheio para forja", outro);

		mockMvc.perform(get("/organizador/eventos/{id}/atividades/nova", evento.getId()).with(organizador()))
				.andExpect(status().isOk())
				.andExpect(view().name("organizador/atividades/formulario"))
				.andExpect(model().attribute("edicao", false))
				.andExpect(model().attributeExists("evento", "atividadeForm", "tipos"))
				.andExpect(content().string(containsString("Nova atividade")))
				.andExpect(content().string(containsString("Palestra")));

		LocalDateTime inicio = inicioEvento(evento);
		LocalDateTime fim = inicio.plusHours(2);

		mockMvc.perform(post("/organizador/eventos/{id}/atividades", evento.getId())
				.with(organizador()).with(csrf())
				.param("titulo", "Oficina criada pelo formulario")
				.param("tipo", "OFICINA")
				.param("ministrante", "Maria Souza")
				.param("inicio", inicio.toString())
				.param("fim", fim.toString())
				// Tentativa de forjar o evento: deve ser ignorada.
				.param("eventoId", alheio.getId().toString()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/organizador/eventos/" + evento.getId() + "/atividades"))
				.andExpect(flash().attribute("mensagemSucesso", containsString("criada com sucesso")));

		List<Atividade> atividades = atividadeService.listarPorEvento(evento.getId());
		assertThat(atividades).extracting(Atividade::getTitulo).contains("Oficina criada pelo formulario");
		assertThat(atividades).allSatisfy(atividade -> assertThat(atividade.getEvento().getId())
				.isEqualTo(evento.getId()));
		assertThat(atividadeService.listarPorEvento(alheio.getId())).isEmpty();
	}

	@Test
	void organizadorNaoCriaAtividadeEmEventoDeTerceiro() throws Exception {
		Usuario outro = criarOrganizador("Outro Organizador", "outro.criacao.proibida@eventif.local");
		Evento alheio = criarEvento("Evento alheio inacessivel", outro);
		LocalDateTime inicio = inicioEvento(alheio);

		mockMvc.perform(post("/organizador/eventos/{id}/atividades", alheio.getId())
				.with(organizador()).with(csrf())
				.param("titulo", "Tentativa de invasao")
				.param("tipo", "PALESTRA")
				.param("ministrante", "Invasor")
				.param("inicio", inicio.toString())
				.param("fim", inicio.plusHours(2).toString())
				.param("eventoId", alheio.getId().toString()))
				.andExpect(status().isForbidden());

		assertThat(atividadeService.listarPorEvento(alheio.getId())).isEmpty();
	}

	@Test
	void impedeAtividadeComHorarioInvalidoOuForaDoPeriodoDoEvento() throws Exception {
		Evento evento = criarEvento("Evento com periodo controlado", organizadorDemo());
		LocalDateTime inicio = inicioEvento(evento);

		mockMvc.perform(post("/organizador/eventos/{id}/atividades", evento.getId())
				.with(organizador()).with(csrf())
				.param("titulo", "Atividade com fim antes do inicio")
				.param("tipo", "PALESTRA")
				.param("ministrante", "Ministrante")
				.param("inicio", inicio.toString())
				.param("fim", inicio.minusHours(1).toString())
				.param("eventoId", evento.getId().toString()))
				.andExpect(status().isOk())
				.andExpect(view().name("organizador/atividades/formulario"))
				.andExpect(model().attributeHasFieldErrors("atividadeForm", "fim"))
				.andExpect(content().string(containsString("posterior ao inicio")));

		LocalDateTime foraDoPeriodo = evento.getDataInicio().minusDays(1).withHour(10).withMinute(0);

		mockMvc.perform(post("/organizador/eventos/{id}/atividades", evento.getId())
				.with(organizador()).with(csrf())
				.param("titulo", "Atividade fora do evento")
				.param("tipo", "PALESTRA")
				.param("ministrante", "Ministrante")
				.param("inicio", foraDoPeriodo.toString())
				.param("fim", foraDoPeriodo.plusHours(2).toString())
				.param("eventoId", evento.getId().toString()))
				.andExpect(status().isOk())
				.andExpect(view().name("organizador/atividades/formulario"))
				.andExpect(model().attributeHasFieldErrors("atividadeForm", "fim"))
				.andExpect(content().string(containsString("dentro do periodo do evento")));

		assertThat(atividadeService.listarPorEvento(evento.getId())).isEmpty();
	}

	@Test
	void organizadorEditaAtividadeDoProprioEvento() throws Exception {
		Evento evento = criarEvento("Evento para editar atividade", organizadorDemo());
		Atividade atividade = criarAtividade(evento, "Atividade original", inicioEvento(evento),
				inicioEvento(evento).plusHours(2));

		mockMvc.perform(get("/organizador/eventos/{eventoId}/atividades/{atividadeId}/editar",
				evento.getId(), atividade.getId()).with(organizador()))
				.andExpect(status().isOk())
				.andExpect(view().name("organizador/atividades/formulario"))
				.andExpect(model().attribute("edicao", true))
				.andExpect(content().string(containsString("Atividade original")));

		LocalDateTime novoInicio = inicioEvento(evento).plusDays(1);

		mockMvc.perform(post("/organizador/eventos/{eventoId}/atividades/{atividadeId}",
				evento.getId(), atividade.getId()).with(organizador()).with(csrf())
				.param("titulo", "Atividade editada")
				.param("tipo", "MINICURSO")
				.param("ministrante", "Bruno Costa")
				.param("inicio", novoInicio.toString())
				.param("fim", novoInicio.plusHours(3).toString())
				.param("eventoId", evento.getId().toString()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/organizador/eventos/" + evento.getId() + "/atividades"))
				.andExpect(flash().attribute("mensagemSucesso", containsString("atualizada com sucesso")));

		Atividade atualizada = atividadeRepository.findById(atividade.getId()).orElseThrow();
		assertThat(atualizada.getTitulo()).isEqualTo("Atividade editada");
		assertThat(atualizada.getTipo()).isEqualTo(TipoAtividade.MINICURSO);
		assertThat(atualizada.getMinistrante()).isEqualTo("Bruno Costa");
		assertThat(atualizada.getInicio()).isEqualTo(novoInicio);
		assertThat(atualizada.getEvento().getId()).isEqualTo(evento.getId());
	}

	@Test
	void organizadorNaoAcessaNemAlteraAtividadeDeOutroOrganizador() throws Exception {
		Usuario outro = criarOrganizador("Outro Organizador", "outro.protecao.atividade@eventif.local");
		Evento alheio = criarEvento("Evento protegido", outro);
		Atividade atividadeAlheia = criarAtividade(alheio, "Atividade protegida", inicioEvento(alheio),
				inicioEvento(alheio).plusHours(2));
		LocalDateTime inicio = inicioEvento(alheio);

		mockMvc.perform(get("/organizador/eventos/{eventoId}/atividades/{atividadeId}/editar",
				alheio.getId(), atividadeAlheia.getId()).with(organizador()))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/organizador/eventos/{eventoId}/atividades/{atividadeId}",
				alheio.getId(), atividadeAlheia.getId()).with(organizador()).with(csrf())
				.param("titulo", "Tentativa de alteracao")
				.param("tipo", "PALESTRA")
				.param("ministrante", "Invasor")
				.param("inicio", inicio.toString())
				.param("fim", inicio.plusHours(2).toString())
				.param("eventoId", alheio.getId().toString()))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/organizador/eventos/{eventoId}/atividades/{atividadeId}/excluir",
				alheio.getId(), atividadeAlheia.getId()).with(organizador()).with(csrf()))
				.andExpect(status().isForbidden());

		Atividade preservada = atividadeRepository.findById(atividadeAlheia.getId()).orElseThrow();
		assertThat(preservada.getTitulo()).isEqualTo("Atividade protegida");
		assertThat(preservada.getEvento().getId()).isEqualTo(alheio.getId());
	}

	@Test
	void organizadorExcluiSomenteAtividadeSemInscricoes() throws Exception {
		Evento evento = criarEvento("Evento para excluir atividade", organizadorDemo());
		Atividade semInscricoes = criarAtividade(evento, "Atividade sem inscritos", inicioEvento(evento),
				inicioEvento(evento).plusHours(2));

		mockMvc.perform(post("/organizador/eventos/{eventoId}/atividades/{atividadeId}/excluir",
				evento.getId(), semInscricoes.getId()).with(organizador()).with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/organizador/eventos/" + evento.getId() + "/atividades"))
				.andExpect(flash().attribute("mensagemSucesso", containsString("excluida com sucesso")));

		assertThat(atividadeRepository.findById(semInscricoes.getId())).isEmpty();

		Evento publicado = criarEventoPublicado("Evento com inscricoes", organizadorDemo());
		Atividade comInscricoes = criarAtividade(publicado, "Atividade com inscritos",
				inicioEvento(publicado), inicioEvento(publicado).plusHours(2));
		inscricaoService.inscrever(participanteDemo().getId(), comInscricoes.getId());

		mockMvc.perform(post("/organizador/eventos/{eventoId}/atividades/{atividadeId}/excluir",
				publicado.getId(), comInscricoes.getId()).with(organizador()).with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(flash().attribute("mensagemErro", containsString("possui inscricoes")));

		assertThat(atividadeRepository.findById(comInscricoes.getId())).isPresent();
	}

	@Test
	void listaInscritosComNomeEmailEPresencaSomenteDoProprioEvento() throws Exception {
		Evento evento = criarEventoPublicado("Evento com inscritos", organizadorDemo());
		Atividade atividade = criarAtividade(evento, "Atividade com participantes", inicioEvento(evento),
				inicioEvento(evento).plusHours(2));
		inscricaoService.inscrever(participanteDemo().getId(), atividade.getId());

		mockMvc.perform(get("/organizador/eventos/{eventoId}/atividades/{atividadeId}/inscritos",
				evento.getId(), atividade.getId()).with(organizador()))
				.andExpect(status().isOk())
				.andExpect(view().name("organizador/atividades/inscritos"))
				.andExpect(model().attributeExists("evento", "atividade", "inscricoes"))
				.andExpect(content().string(containsString("Participante")))
				.andExpect(content().string(containsString(participanteEmail)))
				.andExpect(content().string(containsString("name=\"presentes\"")))
				.andExpect(content().string(containsString("Salvar presenças")));

		Usuario outro = criarOrganizador("Outro Organizador", "outro.inscritos@eventif.local");
		Evento alheio = criarEvento("Evento alheio de inscritos", outro);
		Atividade atividadeAlheia = criarAtividade(alheio, "Atividade alheia de inscritos",
				inicioEvento(alheio), inicioEvento(alheio).plusHours(2));

		mockMvc.perform(get("/organizador/eventos/{eventoId}/atividades/{atividadeId}/inscritos",
				alheio.getId(), atividadeAlheia.getId()).with(organizador()))
				.andExpect(status().isForbidden());
	}

	@Test
	void salvaPresencaAtualizandoAInscricaoCorrespondente() throws Exception {
		Evento evento = criarEventoPublicado("Evento para presenca", organizadorDemo());
		Atividade atividade = criarAtividade(evento, "Atividade para presenca", inicioEvento(evento),
				inicioEvento(evento).plusHours(2));

		Usuario participante = participanteDemo();
		Usuario outroParticipante = criarParticipante("Outro Participante", "outro.presenca@eventif.local");

		Inscricao primeira = inscricaoService.inscrever(participante.getId(), atividade.getId());
		Inscricao segunda = inscricaoService.inscrever(outroParticipante.getId(), atividade.getId());

		mockMvc.perform(post("/organizador/eventos/{eventoId}/atividades/{atividadeId}/presencas",
				evento.getId(), atividade.getId()).with(organizador()).with(csrf())
				.param("presentes", primeira.getId().toString()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/organizador/eventos/" + evento.getId()
						+ "/atividades/" + atividade.getId() + "/inscritos"))
				.andExpect(flash().attribute("mensagemSucesso", containsString("2 inscrito(s)")));

		assertThat(inscricaoRepository.findById(primeira.getId()).orElseThrow().getPresente()).isTrue();
		assertThat(inscricaoRepository.findById(segunda.getId()).orElseThrow().getPresente()).isFalse();

		// Uma nova submissao sem checkboxes desmarca as presencas anteriores.
		mockMvc.perform(post("/organizador/eventos/{eventoId}/atividades/{atividadeId}/presencas",
				evento.getId(), atividade.getId()).with(organizador()).with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(flash().attribute("mensagemSucesso", containsString("Presenca atualizada")));

		assertThat(inscricaoRepository.findById(primeira.getId()).orElseThrow().getPresente()).isFalse();
		assertThat(inscricaoRepository.findById(segunda.getId()).orElseThrow().getPresente()).isFalse();
	}

	@Test
	void naoAceitaPresencaDeInscricaoPertencenteAOutraAtividade() throws Exception {
		Evento evento = criarEventoPublicado("Evento da atividade alvo", organizadorDemo());
		Atividade alvo = criarAtividade(evento, "Atividade alvo", inicioEvento(evento),
				inicioEvento(evento).plusHours(2));
		Inscricao inscricaoAlvo = inscricaoService.inscrever(participanteDemo().getId(), alvo.getId());

		Usuario outro = criarOrganizador("Outro Organizador", "outro.presenca.alheia@eventif.local");
		Evento alheio = criarEventoPublicado("Evento alheio", outro);
		Atividade atividadeAlheia = criarAtividade(alheio, "Atividade alheia", inicioEvento(alheio),
				inicioEvento(alheio).plusHours(2));
		Usuario outroParticipante = criarParticipante("Participante Alheio", "alheio.presenca@eventif.local");
		Inscricao inscricaoAlheia = inscricaoService.inscrever(outroParticipante.getId(),
				atividadeAlheia.getId());

		mockMvc.perform(post("/organizador/eventos/{eventoId}/atividades/{atividadeId}/presencas",
				evento.getId(), alvo.getId()).with(organizador()).with(csrf())
				.param("presentes", inscricaoAlvo.getId().toString())
				.param("presentes", inscricaoAlheia.getId().toString()))
				.andExpect(status().isForbidden());

		assertThat(inscricaoRepository.findById(inscricaoAlvo.getId()).orElseThrow().getPresente()).isFalse();
		assertThat(inscricaoRepository.findById(inscricaoAlheia.getId()).orElseThrow().getPresente())
				.isFalse();

		// O organizador alheio tambem nao consegue alterar a atividade do outro.
		mockMvc.perform(post("/organizador/eventos/{eventoId}/atividades/{atividadeId}/presencas",
				alheio.getId(), alvo.getId())
				.with(user(outro.getEmail()).roles("ORGANIZADOR")).with(csrf())
				.param("presentes", inscricaoAlvo.getId().toString()))
				.andExpect(status().isForbidden());

		assertThat(inscricaoRepository.findById(inscricaoAlvo.getId()).orElseThrow().getPresente()).isFalse();
	}

	private RequestPostProcessor organizador() {
		return user(organizadorEmail).roles("ORGANIZADOR");
	}

	private Usuario organizadorDemo() {
		return usuarioRepository.findByEmail(organizadorEmail).orElseThrow();
	}

	private Usuario participanteDemo() {
		return usuarioRepository.findByEmail(participanteEmail).orElseThrow();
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

	private Usuario criarParticipante(String nome, String email) {
		Perfil perfil = perfilRepository.findByNome("ROLE_PARTICIPANTE").orElseThrow();
		Usuario usuario = new Usuario();
		usuario.setNome(nome);
		usuario.setEmail(email);
		usuario.setSenha("$2a$10$hashdepreenchimento");
		usuario.setAtivo(Boolean.TRUE);
		usuario.setPerfis(new HashSet<>(Set.of(perfil)));
		return usuarioRepository.save(usuario);
	}

	private Evento criarEvento(String titulo, Usuario organizador) {
		return eventoService.criar(eventoForm(titulo), organizador.getId());
	}

	private Evento criarEventoPublicado(String titulo, Usuario organizador) {
		Evento evento = criarEvento(titulo, organizador);
		return eventoService.alterarStatus(evento.getId(), StatusEvento.PUBLICADO);
	}

	private EventoForm eventoForm(String titulo) {
		EventoForm form = new EventoForm();
		form.setTitulo(titulo);
		form.setDescricao("Descricao do evento de teste.");
		form.setLocal("Auditorio");
		form.setDataInicio(LocalDateTime.now().plusDays(10).withHour(8).withMinute(0));
		form.setDataFim(LocalDateTime.now().plusDays(12).withHour(22).withMinute(0));
		form.setCargaHoraria(10);
		form.setVagas(50);
		form.setCategoriaId(categoriaTecnologia().getId());
		return form;
	}

	private Atividade criarAtividade(Evento evento, String titulo, LocalDateTime inicio, LocalDateTime fim) {
		AtividadeForm form = new AtividadeForm();
		form.setTitulo(titulo);
		form.setTipo(TipoAtividade.PALESTRA);
		form.setMinistrante("Ministrante de teste");
		form.setInicio(inicio);
		form.setFim(fim);
		form.setEventoId(evento.getId());
		return atividadeService.criar(form, evento.getOrganizador().getId());
	}

	private LocalDateTime inicioEvento(Evento evento) {
		return evento.getDataInicio().withHour(10).withMinute(0);
	}

}
