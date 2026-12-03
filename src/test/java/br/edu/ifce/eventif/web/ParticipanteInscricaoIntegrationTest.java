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
import java.time.format.DateTimeFormatter;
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
import br.edu.ifce.eventif.repository.CategoriaRepository;
import br.edu.ifce.eventif.repository.PerfilRepository;
import br.edu.ifce.eventif.repository.UsuarioRepository;
import br.edu.ifce.eventif.service.AtividadeService;
import br.edu.ifce.eventif.service.EventoService;
import br.edu.ifce.eventif.service.InscricaoService;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ParticipanteInscricaoIntegrationTest {

	private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private EventoService eventoService;

	@Autowired
	private AtividadeService atividadeService;

	@Autowired
	private InscricaoService inscricaoService;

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
	void rotasDeInscricaoExigemLoginEPerfilParticipante() throws Exception {
		Evento evento = criarEventoPublicado("Evento de acesso", 5);
		Atividade atividade = criarAtividade(evento, "Atividade de acesso", inicioEvento(evento),
				inicioEvento(evento).plusHours(2));
		Inscricao inscricao = inscricaoService.inscrever(participanteDemo().getId(), atividade.getId());

		mockMvc.perform(get("/minhas-inscricoes"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrlPattern("**/login"));

		mockMvc.perform(get("/minhas-inscricoes").with(organizador()))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/minhas-inscricoes/atividades/{id}", atividade.getId())
				.with(organizador()).with(csrf()))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/minhas-inscricoes/{id}/cancelar", inscricao.getId())
				.with(organizador()).with(csrf()))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/minhas-inscricoes").with(participante()))
				.andExpect(status().isOk())
				.andExpect(view().name("participante/minhas-inscricoes"))
				.andExpect(model().attributeExists("inscricoes"));
	}

	@Test
	void participanteSeInscreveComDadosDaSessaoEIgnoraUsuarioForjado() throws Exception {
		Evento evento = criarEventoPublicado("Evento da sessao", 2);
		Atividade atividade = criarAtividade(evento, "Atividade da sessao", inicioEvento(evento),
				inicioEvento(evento).plusHours(2));
		Usuario outro = criarParticipante("Outro Participante", "outro.sessao@eventif.local");

		mockMvc.perform(post("/minhas-inscricoes/atividades/{id}", atividade.getId())
				.with(participante()).with(csrf())
				// Tentativa de forjar o proprietario da inscricao.
				.param("usuarioId", outro.getId().toString()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/minhas-inscricoes"))
				.andExpect(flash().attribute("mensagemSucesso", containsString("sucesso")));

		assertThat(inscricaoService.listarDoUsuario(participanteDemo().getId()))
				.extracting(inscricao -> inscricao.getAtividade().getId())
				.containsExactly(atividade.getId());
		assertThat(inscricaoService.listarDoUsuario(outro.getId())).isEmpty();
		assertThat(eventoService.vagasRestantes(evento)).isEqualTo(1);

		mockMvc.perform(get("/minhas-inscricoes").with(participante()))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Evento da sessao")))
				.andExpect(content().string(containsString("Atividade da sessao")))
				.andExpect(content().string(containsString("Ausente")))
				.andExpect(content().string(containsString("Cancelar inscrição")));

		mockMvc.perform(get("/eventos/{id}", evento.getId()).with(participante()))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Já inscrito")));
	}

	@Test
	void impedeInscricaoDuplicadaNaMesmaAtividade() throws Exception {
		Evento evento = criarEventoPublicado("Evento sem duplicidade", 5);
		Atividade atividade = criarAtividade(evento, "Atividade unica", inicioEvento(evento),
				inicioEvento(evento).plusHours(2));

		mockMvc.perform(post("/minhas-inscricoes/atividades/{id}", atividade.getId())
				.with(participante()).with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(flash().attribute("mensagemSucesso", containsString("sucesso")));

		mockMvc.perform(post("/minhas-inscricoes/atividades/{id}", atividade.getId())
				.with(participante()).with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/minhas-inscricoes"))
				.andExpect(flash().attribute("mensagemErro", containsString("ja esta inscrito")));

		assertThat(inscricaoService.listarDoUsuario(participanteDemo().getId())).hasSize(1);
		assertThat(eventoService.vagasRestantes(evento)).isEqualTo(4);
	}

	@Test
	void impedeInscricaoEmEventoNaoPublicado() throws Exception {
		Evento rascunho = criarEvento("Evento em rascunho", 5, StatusEvento.RASCUNHO);
		Atividade atividade = criarAtividade(rascunho, "Atividade do rascunho", inicioEvento(rascunho),
				inicioEvento(rascunho).plusHours(2));

		mockMvc.perform(post("/minhas-inscricoes/atividades/{id}", atividade.getId())
				.with(participante()).with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/minhas-inscricoes"))
				.andExpect(flash().attribute("mensagemErro", containsString("publicado")));

		assertThat(inscricaoService.listarDoUsuario(participanteDemo().getId())).isEmpty();
		assertThat(eventoService.vagasRestantes(rascunho)).isEqualTo(5);
	}

	@Test
	void impedeInscricaoQuandoVagasDoEventoAcabaram() throws Exception {
		Evento evento = criarEventoPublicado("Evento com uma vaga", 1);
		Atividade atividade = criarAtividade(evento, "Atividade com uma vaga", inicioEvento(evento),
				inicioEvento(evento).plusHours(2));
		Usuario outro = criarParticipante("Outro Participante", "outro.vagas@eventif.local");

		mockMvc.perform(post("/minhas-inscricoes/atividades/{id}", atividade.getId())
				.with(participante()).with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(flash().attribute("mensagemSucesso", containsString("sucesso")));

		mockMvc.perform(post("/minhas-inscricoes/atividades/{id}", atividade.getId())
				.with(user(outro.getEmail()).roles("PARTICIPANTE")).with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(flash().attribute("mensagemErro", containsString("vagas")));

		assertThat(inscricaoService.listarDoUsuario(outro.getId())).isEmpty();
		assertThat(inscricaoService.listarDoUsuario(participanteDemo().getId())).hasSize(1);
		assertThat(eventoService.vagasRestantes(evento)).isZero();

		mockMvc.perform(get("/eventos/{id}", evento.getId())
				.with(user(outro.getEmail()).roles("PARTICIPANTE")))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Vagas esgotadas")))
				.andExpect(content().string(not(containsString("Inscrever-se"))));
	}

	@Test
	void cancelaInscricaoAntesDoInicioEAtualizaVagasRestantes() throws Exception {
		Evento evento = criarEventoPublicado("Evento para cancelar", 3);
		Atividade atividade = criarAtividade(evento, "Atividade futura", inicioEvento(evento),
				inicioEvento(evento).plusHours(2));
		Inscricao inscricao = inscricaoService.inscrever(participanteDemo().getId(), atividade.getId());

		assertThat(eventoService.vagasRestantes(evento)).isEqualTo(2);

		mockMvc.perform(post("/minhas-inscricoes/{id}/cancelar", inscricao.getId())
				.with(participante()).with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/minhas-inscricoes"))
				.andExpect(flash().attribute("mensagemSucesso", containsString("cancelada com sucesso")));

		assertThat(inscricaoService.listarDoUsuario(participanteDemo().getId())).isEmpty();
		assertThat(eventoService.vagasRestantes(evento)).isEqualTo(3);
	}

	@Test
	void impedeCancelamentoDepoisDoInicioDaAtividade() throws Exception {
		Evento evento = criarEventoNoPeriodoAtual("Evento em andamento", 3);
		LocalDateTime inicio = LocalDateTime.now().minusHours(1);
		Atividade atividade = criarAtividade(evento, "Atividade ja iniciada", inicio, inicio.plusHours(2));
		Inscricao inscricao = inscricaoService.inscrever(participanteDemo().getId(), atividade.getId());

		mockMvc.perform(post("/minhas-inscricoes/{id}/cancelar", inscricao.getId())
				.with(participante()).with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/minhas-inscricoes"))
				.andExpect(flash().attribute("mensagemErro", containsString("antes do inicio")));

		assertThat(inscricaoService.listarDoUsuario(participanteDemo().getId())).hasSize(1);

		mockMvc.perform(get("/minhas-inscricoes").with(participante()))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Cancelamento indisponível")));
	}

	@Test
	void naoConsultaNemCancelaInscricaoDeOutroParticipante() throws Exception {
		Evento evento = criarEventoPublicado("Evento privado", 5);
		Atividade atividade = criarAtividade(evento, "Atividade de outro participante",
				inicioEvento(evento), inicioEvento(evento).plusHours(2));
		Inscricao inscricaoDoParticipante = inscricaoService.inscrever(participanteDemo().getId(),
				atividade.getId());
		Usuario outro = criarParticipante("Outro Participante", "outro.acesso@eventif.local");

		mockMvc.perform(get("/minhas-inscricoes")
				.with(user(outro.getEmail()).roles("PARTICIPANTE"))
				.param("usuarioId", participanteDemo().getId().toString()))
				.andExpect(status().isOk())
				.andExpect(content().string(not(containsString("Atividade de outro participante"))))
				.andExpect(content().string(containsString("Você ainda não possui inscrições")));

		mockMvc.perform(post("/minhas-inscricoes/{id}/cancelar", inscricaoDoParticipante.getId())
				.with(user(outro.getEmail()).roles("PARTICIPANTE")).with(csrf()))
				.andExpect(status().isForbidden());

		assertThat(inscricaoService.listarDoUsuario(participanteDemo().getId())).hasSize(1);
	}

	@Test
	void exibeEventoAtividadeDataHorarioESituacaoDaPresenca() throws Exception {
		Evento evento = criarEventoPublicado("Evento de presenca", 5);
		Atividade primeira = criarAtividade(evento, "Palestra da manha", inicioEvento(evento),
				inicioEvento(evento).plusHours(2));
		Atividade segunda = criarAtividade(evento, "Oficina da tarde", inicioEvento(evento).plusHours(4),
				inicioEvento(evento).plusHours(6));

		Inscricao inscricaoPresente = inscricaoService.inscrever(participanteDemo().getId(),
				primeira.getId());
		inscricaoService.inscrever(participanteDemo().getId(), segunda.getId());
		inscricaoService.registrarPresenca(inscricaoPresente.getId(), true);

		mockMvc.perform(get("/minhas-inscricoes").with(participante()))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Evento de presenca")))
				.andExpect(content().string(containsString("Palestra da manha")))
				.andExpect(content().string(containsString("Oficina da tarde")))
				.andExpect(content().string(containsString(FORMATO_DATA.format(evento.getDataInicio()))))
				.andExpect(content().string(containsString("10:00 - 12:00")))
				.andExpect(content().string(containsString("14:00 - 16:00")))
				.andExpect(content().string(containsString("Presente")))
				.andExpect(content().string(containsString("Ausente")));
	}

	@Test
	void paginaDoEventoOfereceInscricaoSomenteAoParticipanteAutenticado() throws Exception {
		Evento evento = criarEventoPublicado("Evento com botao", 2);
		Atividade atividade = criarAtividade(evento, "Atividade com botao", inicioEvento(evento),
				inicioEvento(evento).plusHours(2));

		mockMvc.perform(get("/eventos/{id}", evento.getId()))
				.andExpect(status().isOk())
				.andExpect(content().string(not(containsString("Inscrever-se"))));

		mockMvc.perform(get("/eventos/{id}", evento.getId()).with(participante()))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Inscrever-se")));

		inscricaoService.inscrever(participanteDemo().getId(), atividade.getId());

		mockMvc.perform(get("/eventos/{id}", evento.getId()).with(participante()))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Já inscrito")))
				.andExpect(content().string(not(containsString("Inscrever-se"))));
	}

	private RequestPostProcessor participante() {
		return user(participanteEmail).roles("PARTICIPANTE");
	}

	private RequestPostProcessor organizador() {
		return user(organizadorEmail).roles("ORGANIZADOR");
	}

	private Usuario participanteDemo() {
		return usuarioRepository.findByEmail(participanteEmail).orElseThrow();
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

	private Categoria categoriaTecnologia() {
		return categoriaRepository.findByNome("Tecnologia").orElseThrow();
	}

	private Evento criarEventoPublicado(String titulo, int vagas) {
		return criarEvento(titulo, vagas, StatusEvento.PUBLICADO);
	}

	private Evento criarEventoNoPeriodoAtual(String titulo, int vagas) {
		EventoForm form = eventoForm(titulo, vagas);
		form.setDataInicio(LocalDateTime.now().minusDays(1).withHour(8).withMinute(0));
		form.setDataFim(LocalDateTime.now().plusDays(1).withHour(22).withMinute(0));
		Evento evento = eventoService.criar(form, organizadorDemo().getId());
		return eventoService.alterarStatus(evento.getId(), StatusEvento.PUBLICADO);
	}

	private Evento criarEvento(String titulo, int vagas, StatusEvento status) {
		Evento evento = eventoService.criar(eventoForm(titulo, vagas), organizadorDemo().getId());
		if (status == StatusEvento.PUBLICADO) {
			return eventoService.alterarStatus(evento.getId(), StatusEvento.PUBLICADO);
		}
		return evento;
	}

	private Usuario organizadorDemo() {
		return usuarioRepository.findByEmail(organizadorEmail).orElseThrow();
	}

	private EventoForm eventoForm(String titulo, int vagas) {
		EventoForm form = new EventoForm();
		form.setTitulo(titulo);
		form.setDescricao("Descricao do evento de teste.");
		form.setLocal("Auditorio");
		form.setDataInicio(LocalDateTime.now().plusDays(10).withHour(8).withMinute(0));
		form.setDataFim(LocalDateTime.now().plusDays(12).withHour(22).withMinute(0));
		form.setCargaHoraria(10);
		form.setVagas(vagas);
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
