package br.edu.ifce.eventif.config;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifce.eventif.enums.StatusEvento;
import br.edu.ifce.eventif.enums.TipoAtividade;
import br.edu.ifce.eventif.model.Atividade;
import br.edu.ifce.eventif.model.Categoria;
import br.edu.ifce.eventif.model.Evento;
import br.edu.ifce.eventif.model.Perfil;
import br.edu.ifce.eventif.model.Usuario;
import br.edu.ifce.eventif.repository.AtividadeRepository;
import br.edu.ifce.eventif.repository.CategoriaRepository;
import br.edu.ifce.eventif.repository.EventoRepository;
import br.edu.ifce.eventif.repository.PerfilRepository;
import br.edu.ifce.eventif.repository.UsuarioRepository;

/**
 * Carga inicial idempotente. Cada registro e procurado antes de ser inserido,
 * portanto reiniciar a aplicacao nao duplica os dados de demonstracao.
 *
 * <p>As credenciais dos usuarios de demonstracao podem ser sobrescritas pelas
 * variaveis de ambiente definidas em {@code application.properties}.</p>
 */
@Component
public class DataInitializer implements CommandLineRunner {

	private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

	private final PerfilRepository perfilRepository;

	private final UsuarioRepository usuarioRepository;

	private final CategoriaRepository categoriaRepository;

	private final EventoRepository eventoRepository;

	private final AtividadeRepository atividadeRepository;

	private final PasswordEncoder passwordEncoder;

	private final String adminEmail;

	private final String adminSenha;

	private final String organizadorEmail;

	private final String organizadorSenha;

	private final String participanteEmail;

	private final String participanteSenha;

	public DataInitializer(PerfilRepository perfilRepository, UsuarioRepository usuarioRepository,
			CategoriaRepository categoriaRepository, EventoRepository eventoRepository,
			AtividadeRepository atividadeRepository, PasswordEncoder passwordEncoder,
			@Value("${eventif.demo.admin.email:admin@eventif.local}") String adminEmail,
			@Value("${eventif.demo.admin.password:admin1234}") String adminSenha,
			@Value("${eventif.demo.organizador.email:organizador@eventif.local}") String organizadorEmail,
			@Value("${eventif.demo.organizador.password:organizador1234}") String organizadorSenha,
			@Value("${eventif.demo.participante.email:participante@eventif.local}") String participanteEmail,
			@Value("${eventif.demo.participante.password:participante1234}") String participanteSenha) {
		this.perfilRepository = perfilRepository;
		this.usuarioRepository = usuarioRepository;
		this.categoriaRepository = categoriaRepository;
		this.eventoRepository = eventoRepository;
		this.atividadeRepository = atividadeRepository;
		this.passwordEncoder = passwordEncoder;
		this.adminEmail = adminEmail;
		this.adminSenha = adminSenha;
		this.organizadorEmail = organizadorEmail;
		this.organizadorSenha = organizadorSenha;
		this.participanteEmail = participanteEmail;
		this.participanteSenha = participanteSenha;
	}

	@Override
	@Transactional
	public void run(String... args) {
		migrarPerfisLegados();

		LocalDateTime hoje = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0).withNano(0);

		Perfil perfilAdmin = obterOuCriarPerfil("ROLE_ADMIN");
		Perfil perfilOrganizador = obterOuCriarPerfil("ROLE_ORGANIZADOR");
		Perfil perfilParticipante = obterOuCriarPerfil("ROLE_PARTICIPANTE");

		obterOuCriarUsuario("Administrador", adminEmail, adminSenha, perfilAdmin);
		Usuario organizador = obterOuCriarUsuario("Organizador", organizadorEmail, organizadorSenha,
				perfilOrganizador);
		obterOuCriarUsuario("Participante", participanteEmail, participanteSenha, perfilParticipante);

		Categoria tecnologia = obterOuCriarCategoria("Tecnologia");
		Categoria gestao = obterOuCriarCategoria("Gestao");

		Evento semana = obterOuCriarEvento("Semana de Tecnologia",
				"Palestras e minicursos sobre desenvolvimento de software e carreira em tecnologia.",
				"Auditorio Central", hoje.plusDays(10).withHour(8).withMinute(0),
				hoje.plusDays(12).withHour(22).withMinute(0), 20, 100, tecnologia, organizador,
				StatusEvento.PUBLICADO);
		criarAtividadeSeAusente("Palestra de abertura: Java no mercado", TipoAtividade.PALESTRA, "Ana Lima",
				semana.getDataInicio().withHour(19).withMinute(0),
				semana.getDataInicio().withHour(20).withMinute(30), semana);
		criarAtividadeSeAusente("Minicurso de Spring Boot", TipoAtividade.MINICURSO, "Bruno Costa",
				semana.getDataInicio().plusDays(1).withHour(14).withMinute(0),
				semana.getDataInicio().plusDays(1).withHour(17).withMinute(0), semana);

		Evento encontro = obterOuCriarEvento("Encontro de Gestao e Inovacao",
				"Oficinas sobre gestao, inovacao e planejamento de carreira.",
				"Sala de Seminarios", hoje.plusDays(20).withHour(8).withMinute(0),
				hoje.plusDays(21).withHour(22).withMinute(0), 12, 60, gestao, organizador,
				StatusEvento.PUBLICADO);
		criarAtividadeSeAusente("Oficina de planejamento de carreira", TipoAtividade.OFICINA, "Maria Souza",
				encontro.getDataInicio().withHour(9).withMinute(0),
				encontro.getDataInicio().withHour(12).withMinute(0), encontro);

		log.info("Carga inicial do EventIF verificada com sucesso.");
	}

	/**
	 * Migra bancos criados antes da adequacao ao PDF, quando os perfis eram
	 * persistidos sem o prefixo {@code ROLE_}. Se o nome novo ainda nao existe,
	 * o registro antigo e renomeado, preservando id e vinculos. Se o nome novo
	 * ja existe, os usuarios do perfil antigo sao vinculados ao novo e o antigo
	 * e removido, sem criar perfis duplicados.
	 */
	private void migrarPerfisLegados() {
		migrarPerfil("PARTICIPANTE", "ROLE_PARTICIPANTE");
		migrarPerfil("ORGANIZADOR", "ROLE_ORGANIZADOR");
		migrarPerfil("ADMIN", "ROLE_ADMIN");
	}

	private void migrarPerfil(String nomeLegado, String nomeAtual) {
		Optional<Perfil> legado = perfilRepository.findByNome(nomeLegado);
		if (legado.isEmpty()) {
			return;
		}

		Optional<Perfil> atual = perfilRepository.findByNome(nomeAtual);
		Perfil perfilAntigo = legado.get();
		if (atual.isEmpty()) {
			perfilAntigo.setNome(nomeAtual);
			perfilRepository.save(perfilAntigo);
			log.info("Perfil '{}' renomeado para '{}'.", nomeLegado, nomeAtual);
			return;
		}

		Perfil perfilNovo = atual.get();
		List<Usuario> usuarios = usuarioRepository.findAll().stream()
				.filter(usuario -> usuario.getPerfis().contains(perfilAntigo))
				.toList();
		for (Usuario usuario : usuarios) {
			usuario.getPerfis().remove(perfilAntigo);
			usuario.getPerfis().add(perfilNovo);
			usuarioRepository.save(usuario);
		}
		usuarioRepository.flush();
		perfilRepository.delete(perfilAntigo);
		perfilRepository.flush();
		log.info("Perfil legado '{}' migrado para '{}' em {} usuario(s).", nomeLegado, nomeAtual,
				usuarios.size());
	}

	private Perfil obterOuCriarPerfil(String nome) {
		return perfilRepository.findByNome(nome).orElseGet(() -> {
			Perfil perfil = new Perfil();
			perfil.setNome(nome);
			return perfilRepository.save(perfil);
		});
	}

	private Usuario obterOuCriarUsuario(String nome, String emailInformado, String senha, Perfil perfil) {
		String email = normalizarEmail(emailInformado);
		return usuarioRepository.findByEmail(email).map(usuario -> {
			if (usuario.getPerfis().stream().noneMatch(p -> p.getNome().equals(perfil.getNome()))) {
				usuario.getPerfis().add(perfil);
				return usuarioRepository.save(usuario);
			}
			return usuario;
		}).orElseGet(() -> {
			Usuario usuario = new Usuario();
			usuario.setNome(nome);
			usuario.setEmail(email);
			usuario.setSenha(passwordEncoder.encode(senha));
			usuario.setAtivo(Boolean.TRUE);
			usuario.getPerfis().add(perfil);
			return usuarioRepository.save(usuario);
		});
	}

	private Categoria obterOuCriarCategoria(String nome) {
		return categoriaRepository.findByNome(nome).orElseGet(() -> {
			Categoria categoria = new Categoria();
			categoria.setNome(nome);
			return categoriaRepository.save(categoria);
		});
	}

	private Evento obterOuCriarEvento(String titulo, String descricao, String local, LocalDateTime dataInicio,
			LocalDateTime dataFim, int cargaHoraria, int vagas, Categoria categoria, Usuario organizador,
			StatusEvento status) {
		return eventoRepository.findByTituloAndOrganizadorId(titulo, organizador.getId()).orElseGet(() -> {
			Evento evento = new Evento();
			evento.setTitulo(titulo);
			evento.setDescricao(descricao);
			evento.setLocal(local);
			evento.setDataInicio(dataInicio);
			evento.setDataFim(dataFim);
			evento.setCargaHoraria(cargaHoraria);
			evento.setVagas(vagas);
			evento.setCategoria(categoria);
			evento.setOrganizador(organizador);
			evento.setStatus(status);
			return eventoRepository.save(evento);
		});
	}

	private void criarAtividadeSeAusente(String titulo, TipoAtividade tipo, String ministrante, LocalDateTime inicio,
			LocalDateTime fim, Evento evento) {
		if (atividadeRepository.existsByEventoIdAndTitulo(evento.getId(), titulo)) {
			return;
		}

		Atividade atividade = new Atividade();
		atividade.setTitulo(titulo);
		atividade.setTipo(tipo);
		atividade.setMinistrante(ministrante);
		atividade.setInicio(inicio);
		atividade.setFim(fim);
		atividade.setEvento(evento);
		atividadeRepository.save(atividade);
	}

	private String normalizarEmail(String email) {
		return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
	}

}
