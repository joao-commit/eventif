package br.edu.ifce.eventif.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import br.edu.ifce.eventif.config.DataInitializer;
import br.edu.ifce.eventif.model.Perfil;
import br.edu.ifce.eventif.model.Usuario;
import br.edu.ifce.eventif.repository.AtividadeRepository;
import br.edu.ifce.eventif.repository.CategoriaRepository;
import br.edu.ifce.eventif.repository.EventoRepository;
import br.edu.ifce.eventif.repository.PerfilRepository;
import br.edu.ifce.eventif.repository.UsuarioRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Import(SecurityIntegrationTest.EndpointsConfig.class)
class SecurityIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private DataInitializer dataInitializer;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private PerfilRepository perfilRepository;

	@Autowired
	private CategoriaRepository categoriaRepository;

	@Autowired
	private EventoRepository eventoRepository;

	@Autowired
	private AtividadeRepository atividadeRepository;

	@Value("${eventif.demo.admin.email:admin@eventif.local}")
	private String adminEmail;

	@Value("${eventif.demo.admin.password:admin1234}")
	private String adminSenha;

	@Value("${eventif.demo.organizador.email:organizador@eventif.local}")
	private String organizadorEmail;

	@Value("${eventif.demo.organizador.password:organizador1234}")
	private String organizadorSenha;

	@Value("${eventif.demo.participante.email:participante@eventif.local}")
	private String participanteEmail;

	@Value("${eventif.demo.participante.password:participante1234}")
	private String participanteSenha;

	@Test
	void loginFuncionaParaOsTresPerfis() throws Exception {
		mockMvc.perform(formLogin("/login").user(adminEmail).password(adminSenha))
				.andExpect(authenticated().withUsername(adminEmail).withRoles("ADMIN"))
				.andExpect(redirectedUrl("/"));

		mockMvc.perform(formLogin("/login").user(organizadorEmail).password(organizadorSenha))
				.andExpect(authenticated().withUsername(organizadorEmail).withRoles("ORGANIZADOR"))
				.andExpect(redirectedUrl("/"));

		mockMvc.perform(formLogin("/login").user(participanteEmail).password(participanteSenha))
				.andExpect(authenticated().withUsername(participanteEmail).withRoles("PARTICIPANTE"))
				.andExpect(redirectedUrl("/"));
	}

	@Test
	void loginComSenhaErradaFalhaComMensagem() throws Exception {
		mockMvc.perform(formLogin("/login").user(adminEmail).password("senha-incorreta"))
				.andExpect(unauthenticated())
				.andExpect(redirectedUrl("/login?error"));
	}

	@Test
	void usuarioInativoNaoConsegueAutenticar() throws Exception {
		Usuario participante = usuarioRepository.findByEmail(participanteEmail).orElseThrow();
		participante.setAtivo(Boolean.FALSE);
		usuarioRepository.saveAndFlush(participante);

		mockMvc.perform(formLogin("/login").user(participanteEmail).password(participanteSenha))
				.andExpect(unauthenticated())
				.andExpect(redirectedUrl("/login?error"));
	}

	@Test
	void rotasPublicasSaoAcessiveisSemAutenticacao() throws Exception {
		mockMvc.perform(get("/")).andExpect(status().isOk());
		mockMvc.perform(get("/login")).andExpect(status().isOk());
	}

	@Test
	void rotaDeOrganizadorExigeLoginEPerfilOrganizador() throws Exception {
		mockMvc.perform(get("/organizador/teste"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrlPattern("**/login"));

		mockMvc.perform(get("/organizador/teste").with(user("participante").roles("PARTICIPANTE")))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/organizador/teste").with(user("organizador").roles("ORGANIZADOR")))
				.andExpect(status().isOk())
				.andExpect(content().string("ok-organizador"));
	}

	@Test
	void rotaDeAdminExigeLoginEPerfilAdmin() throws Exception {
		mockMvc.perform(get("/admin/teste"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrlPattern("**/login"));

		mockMvc.perform(get("/admin/teste").with(user("organizador").roles("ORGANIZADOR")))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/admin/teste").with(user("admin").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(content().string("ok-admin"));
	}

	@Test
	void demaisRotasExigemAutenticacao() throws Exception {
		mockMvc.perform(get("/minhas-inscricoes"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrlPattern("**/login"));
	}

	@Test
	void menuExibeItensConformePerfil() throws Exception {
		mockMvc.perform(get("/"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Entrar")))
				.andExpect(content().string(not(containsString("Administração"))));

		mockMvc.perform(get("/").with(user("organizador").roles("ORGANIZADOR")))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Painel do organizador")))
				.andExpect(content().string(not(containsString("Administração"))));

		mockMvc.perform(get("/").with(user("admin").roles("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Administração")))
				.andExpect(content().string(not(containsString("Painel do organizador"))));
	}

	@Test
	void logoutRedirecionaParaLogin() throws Exception {
		mockMvc.perform(post("/logout").with(user("participante").roles("PARTICIPANTE")).with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login?logout"));
	}

	@Test
	void cargaInicialNaoDuplicaDadosAoExecutarNovamente() throws Exception {
		long perfis = perfilRepository.count();
		long usuarios = usuarioRepository.count();
		long categorias = categoriaRepository.count();
		long eventos = eventoRepository.count();
		long atividades = atividadeRepository.count();

		dataInitializer.run();

		assertThat(perfilRepository.count()).isEqualTo(perfis);
		assertThat(usuarioRepository.count()).isEqualTo(usuarios);
		assertThat(categoriaRepository.count()).isEqualTo(categorias);
		assertThat(eventoRepository.count()).isEqualTo(eventos);
		assertThat(atividadeRepository.count()).isEqualTo(atividades);

		assertThat(perfis).isGreaterThanOrEqualTo(3);
		assertThat(usuarios).isGreaterThanOrEqualTo(3);
		assertThat(categorias).isGreaterThanOrEqualTo(2);
		assertThat(eventos).isGreaterThanOrEqualTo(2);
		assertThat(atividades).isGreaterThanOrEqualTo(2);

		assertThat(usuarioRepository.findByEmail(adminEmail)).isPresent();
		assertThat(usuarioRepository.findByEmail(organizadorEmail)).isPresent();
		assertThat(usuarioRepository.findByEmail(participanteEmail)).isPresent();
		assertThat(perfilRepository.findByNome("ROLE_ADMIN")).isPresent();
		assertThat(perfilRepository.findByNome("ROLE_ORGANIZADOR")).isPresent();
		assertThat(perfilRepository.findByNome("ROLE_PARTICIPANTE")).isPresent();
	}

	@Test
	void migraPerfisLegadosSemCriarDuplicatas() {
		Perfil legado = new Perfil();
		legado.setNome("PARTICIPANTE");
		perfilRepository.saveAndFlush(legado);

		Usuario usuario = new Usuario();
		usuario.setNome("Usuario Legado");
		usuario.setEmail("legado@eventif.local");
		usuario.setSenha("$2a$10$hashdepreenchimento");
		usuario.setAtivo(Boolean.TRUE);
		usuario.setPerfis(new HashSet<>(Set.of(legado)));
		usuarioRepository.saveAndFlush(usuario);

		dataInitializer.run();

		assertThat(perfilRepository.findByNome("PARTICIPANTE")).isEmpty();
		assertThat(perfilRepository.findByNome("ROLE_PARTICIPANTE")).isPresent();

		Usuario atualizado = usuarioRepository.findByEmail("legado@eventif.local").orElseThrow();
		assertThat(atualizado.getPerfis()).extracting(Perfil::getNome).containsOnly("ROLE_PARTICIPANTE");
	}

	@TestConfiguration
	static class EndpointsConfig {

		@Bean
		OrganizadorEndpoint organizadorEndpoint() {
			return new OrganizadorEndpoint();
		}

		@Bean
		AdminEndpoint adminEndpoint() {
			return new AdminEndpoint();
		}

	}

	@RestController
	static class OrganizadorEndpoint {

		@GetMapping("/organizador/teste")
		String teste() {
			return "ok-organizador";
		}

	}

	@RestController
	static class AdminEndpoint {

		@GetMapping("/admin/teste")
		String teste() {
			return "ok-admin";
		}

	}

}
