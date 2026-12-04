package br.edu.ifce.eventif.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifce.eventif.dto.AtividadeForm;
import br.edu.ifce.eventif.dto.CategoriaForm;
import br.edu.ifce.eventif.dto.CertificadoDTO;
import br.edu.ifce.eventif.dto.EventoForm;
import br.edu.ifce.eventif.dto.UsuarioForm;
import br.edu.ifce.eventif.enums.StatusEvento;
import br.edu.ifce.eventif.enums.TipoAtividade;
import br.edu.ifce.eventif.exception.AcessoNegadoException;
import br.edu.ifce.eventif.exception.CancelamentoNaoPermitidoException;
import br.edu.ifce.eventif.exception.CertificadoNaoDisponivelException;
import br.edu.ifce.eventif.exception.EmailJaCadastradoException;
import br.edu.ifce.eventif.exception.EventoNaoPublicadoException;
import br.edu.ifce.eventif.exception.InscricaoDuplicadaException;
import br.edu.ifce.eventif.exception.PeriodoInvalidoException;
import br.edu.ifce.eventif.exception.VagasEsgotadasException;
import br.edu.ifce.eventif.model.Atividade;
import br.edu.ifce.eventif.model.Categoria;
import br.edu.ifce.eventif.model.Evento;
import br.edu.ifce.eventif.model.Inscricao;
import br.edu.ifce.eventif.model.Perfil;
import br.edu.ifce.eventif.model.Usuario;
import br.edu.ifce.eventif.repository.PerfilRepository;
import br.edu.ifce.eventif.repository.UsuarioRepository;

@SpringBootTest
@Transactional
class ServicesTest {

	private static final LocalDateTime HOJE = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0)
			.withNano(0);

	@Autowired
	private UsuarioService usuarioService;

	@Autowired
	private CategoriaService categoriaService;

	@Autowired
	private EventoService eventoService;

	@Autowired
	private AtividadeService atividadeService;

	@Autowired
	private InscricaoService inscricaoService;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private PerfilRepository perfilRepository;

	private Usuario organizador;

	private Usuario participante;

	private Categoria categoria;

	private Evento evento;

	@BeforeEach
	void prepararDados() {
		Perfil perfilParticipante = new Perfil();
		perfilParticipante.setNome("ROLE_PARTICIPANTE_TESTE");
		perfilRepository.save(perfilParticipante);

		organizador = criarUsuario("Organizador", "organizador@ifce.edu.br");
		participante = criarUsuario("Participante", "participante@ifce.edu.br");
		participante.setPerfis(new HashSet<>(Set.of(perfilParticipante)));
		usuarioRepository.save(participante);

		categoria = categoriaService.criar(categoriaForm("Tecnologia Teste"));

		evento = eventoService.criar(eventoForm("Semana de TI", HOJE.minusDays(2).withHour(8),
				HOJE.plusDays(2).withHour(22), 100), organizador.getId());
		eventoService.alterarStatus(evento.getId(), StatusEvento.PUBLICADO);
	}

	// ---------- RN01: email unico ----------

	@Test
	void rn01_impedeCadastroComEmailJaExistente() {
		UsuarioForm form = usuarioForm("Outro", "PARTICIPANTE@ifce.edu.br", "senhaSegura1");

		assertThatThrownBy(() -> usuarioService.cadastrar(form)).isInstanceOf(EmailJaCadastradoException.class)
				.hasMessageContaining("email");
	}

	@Test
	void rn01_normalizaEmailEGeraHashBcrypt() {
		Usuario salvo = usuarioService.cadastrar(usuarioForm("Novo", "  NOVO@ifce.edu.br ", "senhaSegura1"));

		assertThat(salvo.getEmail()).isEqualTo("novo@ifce.edu.br");
		assertThat(salvo.getSenha()).isNotEqualTo("senhaSegura1");
		assertThat(salvo.getSenha()).startsWith("$2");
		assertThat(salvo.getPerfis()).extracting(Perfil::getNome).contains("ROLE_PARTICIPANTE");
		assertThat(usuarioService.buscarPorEmail("NOVO@ifce.edu.br").getId()).isEqualTo(salvo.getId());
	}

	// ---------- RN02: periodos ----------

	@Test
	void rn02_impedeEventoComFimAntesDoInicio() {
		EventoForm form = eventoForm("Evento invalido", HOJE.withHour(8), HOJE.minusDays(1).withHour(10), 10);

		assertThatThrownBy(() -> eventoService.criar(form, organizador.getId()))
				.isInstanceOf(PeriodoInvalidoException.class);
	}

	@Test
	void rn02_impedeEventoComFimNoMesmoDiaEmHorarioAnterior() {
		LocalDateTime inicio = HOJE.plusDays(3).withHour(18).withMinute(0);
		EventoForm form = eventoForm("Evento invalido no mesmo dia", inicio, inicio.minusHours(1), 10);

		assertThatThrownBy(() -> eventoService.criar(form, organizador.getId()))
				.isInstanceOf(PeriodoInvalidoException.class);
	}

	@Test
	void rn02_impedeAtividadeComFimAntesDoInicio() {
		LocalDateTime inicio = HOJE.plusDays(1).withHour(10).withMinute(0);
		AtividadeForm form = atividadeForm("Invalida", inicio, inicio.minusHours(1), evento.getId());

		assertThatThrownBy(() -> atividadeService.criar(form)).isInstanceOf(PeriodoInvalidoException.class);
	}

	@Test
	void rn02_impedeAtividadeForaDoPeriodoDoEvento() {
		LocalDateTime inicio = HOJE.minusDays(5).withHour(10).withMinute(0);
		AtividadeForm form = atividadeForm("Fora do evento", inicio, inicio.plusHours(2), evento.getId());

		assertThatThrownBy(() -> atividadeService.criar(form)).isInstanceOf(PeriodoInvalidoException.class)
				.hasMessageContaining("periodo do evento");
	}

	@Test
	void rn02_impedeAtividadeAntesDoHorarioDeInicioDoEvento() {
		LocalDateTime inicioEvento = HOJE.plusDays(3).withHour(14).withMinute(0);
		Evento eventoComHorario = eventoService.criar(
				eventoForm("Evento com horario", inicioEvento, inicioEvento.plusHours(4), 10),
				organizador.getId());
		LocalDateTime inicioAtividade = inicioEvento.minusHours(1);

		AtividadeForm form = atividadeForm("Atividade cedo demais", inicioAtividade,
				inicioAtividade.plusHours(1), eventoComHorario.getId());

		assertThatThrownBy(() -> atividadeService.criar(form)).isInstanceOf(PeriodoInvalidoException.class)
				.hasMessageContaining("periodo do evento");
	}

	// ---------- RN03: evento publicado ----------

	@Test
	void rn03_impedeInscricaoEmEventoNaoPublicado() {
		Evento rascunho = eventoService.criar(eventoForm("Rascunho", HOJE.withHour(8),
				HOJE.plusDays(1).withHour(22), 10), organizador.getId());
		Atividade atividade = atividadeService.criar(atividadeForm("Atividade do rascunho",
				HOJE.plusDays(1).withHour(10).withMinute(0), HOJE.plusDays(1).withHour(12).withMinute(0), rascunho.getId()));

		assertThatThrownBy(() -> inscricaoService.inscrever(participante.getId(), atividade.getId()))
				.isInstanceOf(EventoNaoPublicadoException.class);
	}

	// ---------- RN04: inscricao duplicada ----------

	@Test
	void rn04_impedeInscricaoDuplicadaNaMesmaAtividade() {
		Atividade atividade = criarAtividadeNoEvento("Java", HOJE.plusDays(1).withHour(10).withMinute(0), 2);
		inscricaoService.inscrever(participante.getId(), atividade.getId());

		assertThatThrownBy(() -> inscricaoService.inscrever(participante.getId(), atividade.getId()))
				.isInstanceOf(InscricaoDuplicadaException.class);
	}

	// ---------- RN05: vagas esgotadas ----------

	@Test
	void rn05_impedeInscricaoQuandoVagasDoEventoAcabaram() {
		Evento eventoUmaVaga = eventoService.criar(eventoForm("Uma vaga", HOJE.withHour(8),
				HOJE.plusDays(1).withHour(22), 1), organizador.getId());
		eventoService.alterarStatus(eventoUmaVaga.getId(), StatusEvento.PUBLICADO);

		Atividade primeira = atividadeService.criar(atividadeForm("Primeira", HOJE.withHour(10).withMinute(0),
				HOJE.withHour(12).withMinute(0), eventoUmaVaga.getId()));
		Atividade segunda = atividadeService.criar(atividadeForm("Segunda", HOJE.withHour(14).withMinute(0),
				HOJE.withHour(16).withMinute(0), eventoUmaVaga.getId()));

		Usuario outro = criarUsuario("Outro", "outro@ifce.edu.br");
		inscricaoService.inscrever(participante.getId(), primeira.getId());

		assertThatThrownBy(() -> inscricaoService.inscrever(outro.getId(), segunda.getId()))
				.isInstanceOf(VagasEsgotadasException.class);
	}

	// ---------- RN06: cancelamento ----------

	@Test
	void rn06_permiteCancelamentoAntesDoInicio() {
		Atividade atividade = criarAtividadeNoEvento("Futura", LocalDateTime.now().plusDays(1), 2);
		Inscricao inscricao = inscricaoService.inscrever(participante.getId(), atividade.getId());

		inscricaoService.cancelar(participante.getId(), inscricao.getId());

		assertThat(inscricaoService.listarDoUsuario(participante.getId())).isEmpty();
	}

	@Test
	void rn06_impedeCancelamentoDepoisDoInicio() {
		Atividade atividade = criarAtividadeNoEvento("Ja iniciada", LocalDateTime.now().minusHours(2), 2);
		Inscricao inscricao = inscricaoService.inscrever(participante.getId(), atividade.getId());

		assertThatThrownBy(() -> inscricaoService.cancelar(participante.getId(), inscricao.getId()))
				.isInstanceOf(CancelamentoNaoPermitidoException.class);
	}

	@Test
	void rn06_impedeCancelamentoDeInscricaoDeOutroParticipante() {
		Atividade atividade = criarAtividadeNoEvento("Futura", LocalDateTime.now().plusDays(1), 2);
		Inscricao inscricao = inscricaoService.inscrever(participante.getId(), atividade.getId());
		Usuario outro = criarUsuario("Outro", "outro@ifce.edu.br");

		assertThatThrownBy(() -> inscricaoService.cancelar(outro.getId(), inscricao.getId()))
				.isInstanceOf(AcessoNegadoException.class);
	}

	// ---------- RN07: certificado ----------

	@Test
	void rn07_impedeCertificadoDeEventoNaoEncerrado() {
		Atividade atividade = criarAtividadeNoEvento("Java", HOJE.plusDays(1).withHour(10).withMinute(0), 2);
		Inscricao inscricao = inscricaoService.inscrever(participante.getId(), atividade.getId());
		inscricaoService.registrarPresenca(inscricao.getId(), true);

		assertThatThrownBy(() -> inscricaoService.gerarCertificado(participante.getId(), evento.getId()))
				.isInstanceOf(CertificadoNaoDisponivelException.class)
				.hasMessageContaining("encerrados");
	}

	@Test
	void rn07_impedeCertificadoSemPresenca() {
		Atividade atividade = criarAtividadeNoEvento("Java", HOJE.plusDays(1).withHour(10).withMinute(0), 2);
		inscricaoService.inscrever(participante.getId(), atividade.getId());
		eventoService.alterarStatus(evento.getId(), StatusEvento.ENCERRADO);

		assertThatThrownBy(() -> inscricaoService.gerarCertificado(participante.getId(), evento.getId()))
				.isInstanceOf(CertificadoNaoDisponivelException.class)
				.hasMessageContaining("presenca");
	}

	@Test
	void rn07_geraCertificadoComEventoEncerradoEPresenca() {
		Atividade atividade = criarAtividadeNoEvento("Java", HOJE.plusDays(1).withHour(10).withMinute(0), 2);
		Inscricao inscricao = inscricaoService.inscrever(participante.getId(), atividade.getId());
		inscricaoService.registrarPresenca(inscricao.getId(), true);
		eventoService.alterarStatus(evento.getId(), StatusEvento.ENCERRADO);

		CertificadoDTO certificado = inscricaoService.gerarCertificado(participante.getId(), evento.getId());

		assertThat(certificado.getNomeParticipante()).isEqualTo("Participante");
		assertThat(certificado.getTituloEvento()).isEqualTo("Semana de TI");
		assertThat(certificado.getAtividades())
				.extracting(CertificadoDTO.AtividadeCertificado::getTitulo)
				.containsExactly("Java");
		// O evento declara 20 horas, mas o certificado usa a duracao real da
		// atividade frequentada (10:00 as 12:00).
		assertThat(certificado.getCargaHorariaMinutos()).isEqualTo(120);
		assertThat(certificado.getCargaHorariaFormatada()).isEqualTo("2h");
	}

	@Test
	void rn07_somaCargaHorariaSomenteDasAtividadesComPresenca() {
		Atividade primeira = criarAtividadeNoEvento("Java", HOJE.plusDays(1).withHour(10).withMinute(0), 2);
		Atividade segunda = criarAtividadeNoEvento("Oficina", HOJE.plusDays(1).withHour(14).withMinute(0), 3);
		Atividade semPresenca = criarAtividadeNoEvento("Palestra", HOJE.plusDays(2).withHour(9).withMinute(0), 1);

		Inscricao presencaPrimeira = inscricaoService.inscrever(participante.getId(), primeira.getId());
		Inscricao presencaSegunda = inscricaoService.inscrever(participante.getId(), segunda.getId());
		inscricaoService.inscrever(participante.getId(), semPresenca.getId());
		inscricaoService.registrarPresenca(presencaPrimeira.getId(), true);
		inscricaoService.registrarPresenca(presencaSegunda.getId(), true);
		eventoService.alterarStatus(evento.getId(), StatusEvento.ENCERRADO);

		CertificadoDTO certificado = inscricaoService.gerarCertificado(participante.getId(), evento.getId());

		assertThat(certificado.getAtividades())
				.extracting(CertificadoDTO.AtividadeCertificado::getTitulo)
				.containsExactly("Java", "Oficina");
		assertThat(certificado.getAtividades())
				.extracting(CertificadoDTO.AtividadeCertificado::getDuracaoMinutos)
				.containsExactly(120L, 180L);
		assertThat(certificado.getCargaHorariaMinutos()).isEqualTo(300);
		assertThat(certificado.getCargaHorariaFormatada()).isEqualTo("5h");
	}

	private Usuario criarUsuario(String nome, String email) {
		Usuario usuario = new Usuario();
		usuario.setNome(nome);
		usuario.setEmail(email);
		usuario.setSenha("$2a$10$hashdepreenchimento");
		usuario.setAtivo(Boolean.TRUE);
		return usuarioRepository.save(usuario);
	}

	private Atividade criarAtividadeNoEvento(String titulo, LocalDateTime inicio, int duracaoHoras) {
		return atividadeService.criar(atividadeForm(titulo, inicio, inicio.plusHours(duracaoHoras), evento.getId()));
	}

	private EventoForm eventoForm(String titulo, LocalDateTime inicio, LocalDateTime fim, int vagas) {
		EventoForm form = new EventoForm();
		form.setTitulo(titulo);
		form.setDescricao("Descricao do evento");
		form.setLocal("Auditorio");
		form.setDataInicio(inicio);
		form.setDataFim(fim);
		form.setCargaHoraria(20);
		form.setVagas(vagas);
		form.setCategoriaId(categoria.getId());
		return form;
	}

	private AtividadeForm atividadeForm(String titulo, LocalDateTime inicio, LocalDateTime fim, Long eventoId) {
		AtividadeForm form = new AtividadeForm();
		form.setTitulo(titulo);
		form.setTipo(TipoAtividade.PALESTRA);
		form.setMinistrante("Professor");
		form.setInicio(inicio);
		form.setFim(fim);
		form.setEventoId(eventoId);
		return form;
	}

	private CategoriaForm categoriaForm(String nome) {
		CategoriaForm form = new CategoriaForm();
		form.setNome(nome);
		return form;
	}

	private UsuarioForm usuarioForm(String nome, String email, String senha) {
		UsuarioForm form = new UsuarioForm();
		form.setNome(nome);
		form.setEmail(email);
		form.setSenha(senha);
		return form;
	}

}
