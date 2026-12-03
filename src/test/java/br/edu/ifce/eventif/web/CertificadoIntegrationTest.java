package br.edu.ifce.eventif.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
class CertificadoIntegrationTest {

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
	void rotaDoCertificadoExigeLoginEPerfilParticipante() throws Exception {
		Evento evento = criarEventoPublicado("Evento de acesso ao certificado", 5);

		mockMvc.perform(get("/minhas-inscricoes/certificados/{id}", evento.getId()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrlPattern("**/login"));

		mockMvc.perform(get("/minhas-inscricoes/certificados/{id}", evento.getId()).with(organizador()))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/minhas-inscricoes/certificados/{id}", evento.getId()).with(participante()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/minhas-inscricoes"))
				.andExpect(flash().attribute("mensagemErro", containsString("encerrados")));
	}

	@Test
	void emiteCertificadoImprimivelParaParticipanteComPresencaEmEventoEncerrado() throws Exception {
		Evento evento = criarEventoPublicado("Semana de Tecnologia", 10);
		Atividade primeira = criarAtividade(evento, "Palestra de abertura", 10, 2);
		Atividade segunda = criarAtividade(evento, "Oficina de Spring", 14, 3);
		inscricaoComPresenca(primeira);
		inscricaoComPresenca(segunda);
		eventoService.alterarStatus(evento.getId(), StatusEvento.ENCERRADO);

		mockMvc.perform(get("/minhas-inscricoes/certificados/{id}", evento.getId()).with(participante()))
				.andExpect(status().isOk())
				.andExpect(view().name("participante/certificado"))
				.andExpect(model().attributeExists("certificado"))
				.andExpect(content().string(containsString("Certificado de Participação")))
				.andExpect(content().string(containsString("Participante")))
				.andExpect(content().string(containsString("Semana de Tecnologia")))
				.andExpect(content().string(containsString("Palestra de abertura")))
				.andExpect(content().string(containsString("Oficina de Spring")))
				.andExpect(content().string(containsString("Carga horária total:")))
				.andExpect(content().string(containsString("5h")))
				.andExpect(content().string(containsString("Imprimir certificado")))
				.andExpect(content().string(containsString("Atividades com presença")));
	}

	@Test
	void naoEmiteCertificadoDeEventoAberto() throws Exception {
		Evento evento = criarEventoPublicado("Evento ainda aberto", 5);
		Atividade atividade = criarAtividade(evento, "Atividade do evento aberto", 10, 2);
		inscricaoComPresenca(atividade);

		mockMvc.perform(get("/minhas-inscricoes/certificados/{id}", evento.getId()).with(participante()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/minhas-inscricoes"))
				.andExpect(flash().attribute("mensagemErro", containsString("encerrados")));
	}

	@Test
	void naoEmiteCertificadoSemPresencaEmAtividade() throws Exception {
		Evento evento = criarEventoPublicado("Evento sem presenca", 5);
		Atividade atividade = criarAtividade(evento, "Atividade sem presenca", 10, 2);
		inscricaoService.inscrever(participanteDemo().getId(), atividade.getId());
		eventoService.alterarStatus(evento.getId(), StatusEvento.ENCERRADO);

		mockMvc.perform(get("/minhas-inscricoes/certificados/{id}", evento.getId()).with(participante()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/minhas-inscricoes"))
				.andExpect(flash().attribute("mensagemErro", containsString("presenca")));

		mockMvc.perform(get("/minhas-inscricoes").with(participante()))
				.andExpect(status().isOk())
				.andExpect(content().string(not(containsString("Emitir certificado"))));
	}

	@Test
	void emiteSomenteOCertificadoDoParticipanteAutenticado() throws Exception {
		Evento evento = criarEventoPublicado("Evento do certificado proprio", 10);
		Atividade atividade = criarAtividade(evento, "Atividade compartilhada", 10, 2);
		inscricaoComPresenca(atividade);
		Usuario outro = criarParticipante("Outra Pessoa", "outra.pessoa@eventif.local");
		Inscricao inscricaoDoOutro = inscricaoService.inscrever(outro.getId(), atividade.getId());
		inscricaoService.registrarPresenca(inscricaoDoOutro.getId(), true);
		eventoService.alterarStatus(evento.getId(), StatusEvento.ENCERRADO);

		mockMvc.perform(get("/minhas-inscricoes/certificados/{id}", evento.getId())
				.with(participante())
				// Tentativa de escolher o certificado de outra pessoa.
				.param("usuarioId", outro.getId().toString()))
				.andExpect(status().isOk())
				.andExpect(model().attribute("certificado",
						hasProperty("nomeParticipante", is("Participante"))))
				.andExpect(content().string(containsString("Participante")))
				.andExpect(content().string(not(containsString("Outra Pessoa"))));
	}

	@Test
	void listagemMostraBotaoDeCertificadoApenasQuandoDisponivel() throws Exception {
		Evento evento = criarEventoPublicado("Evento com certificado liberado", 5);
		Atividade atividade = criarAtividade(evento, "Atividade com presenca", 10, 2);
		inscricaoComPresenca(atividade);

		mockMvc.perform(get("/minhas-inscricoes").with(participante()))
				.andExpect(status().isOk())
				.andExpect(content().string(not(containsString("Emitir certificado"))));

		eventoService.alterarStatus(evento.getId(), StatusEvento.ENCERRADO);

		mockMvc.perform(get("/minhas-inscricoes").with(participante()))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Emitir certificado")))
				.andExpect(content().string(containsString(
						"/minhas-inscricoes/certificados/" + evento.getId())));
	}

	@Test
	void cssDeImpressaoOcultaMenusEAcoes() throws Exception {
		mockMvc.perform(get("/css/eventif.css"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("@media print")))
				.andExpect(content().string(containsString(".certificado-acoes")))
				.andExpect(content().string(containsString(".eventif-navbar")))
				.andExpect(content().string(containsString("display: none !important")));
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

	private Usuario organizadorDemo() {
		return usuarioRepository.findByEmail(organizadorEmail).orElseThrow();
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
		Evento evento = eventoService.criar(eventoForm(titulo, vagas), organizadorDemo().getId());
		return eventoService.alterarStatus(evento.getId(), StatusEvento.PUBLICADO);
	}

	private EventoForm eventoForm(String titulo, int vagas) {
		EventoForm form = new EventoForm();
		form.setTitulo(titulo);
		form.setDescricao("Descricao do evento de teste.");
		form.setLocal("Auditorio");
		form.setDataInicio(LocalDateTime.now().plusDays(10).withHour(8).withMinute(0));
		form.setDataFim(LocalDateTime.now().plusDays(12).withHour(22).withMinute(0));
		form.setCargaHoraria(20);
		form.setVagas(vagas);
		form.setCategoriaId(categoriaTecnologia().getId());
		return form;
	}

	private Atividade criarAtividade(Evento evento, String titulo, int horaInicio, int duracaoHoras) {
		LocalDateTime inicio = evento.getDataInicio().withHour(horaInicio).withMinute(0);
		AtividadeForm form = new AtividadeForm();
		form.setTitulo(titulo);
		form.setTipo(TipoAtividade.PALESTRA);
		form.setMinistrante("Ministrante de teste");
		form.setInicio(inicio);
		form.setFim(inicio.plusHours(duracaoHoras));
		form.setEventoId(evento.getId());
		return atividadeService.criar(form, evento.getOrganizador().getId());
	}

	private Inscricao inscricaoComPresenca(Atividade atividade) {
		Inscricao inscricao = inscricaoService.inscrever(participanteDemo().getId(), atividade.getId());
		return inscricaoService.registrarPresenca(inscricao.getId(), true);
	}

}
