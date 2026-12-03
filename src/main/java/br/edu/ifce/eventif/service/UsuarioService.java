package br.edu.ifce.eventif.service;

import java.util.List;
import java.util.Locale;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifce.eventif.dto.UsuarioForm;
import br.edu.ifce.eventif.exception.EmailJaCadastradoException;
import br.edu.ifce.eventif.exception.RecursoNaoEncontradoException;
import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.model.Perfil;
import br.edu.ifce.eventif.model.Usuario;
import br.edu.ifce.eventif.repository.PerfilRepository;
import br.edu.ifce.eventif.repository.UsuarioRepository;

@Service
public class UsuarioService {

	private static final String PERFIL_PARTICIPANTE = "ROLE_PARTICIPANTE";

	private static final String PERFIL_ORGANIZADOR = "ROLE_ORGANIZADOR";

	private final UsuarioRepository usuarioRepository;

	private final PerfilRepository perfilRepository;

	private final PasswordEncoder passwordEncoder;

	public UsuarioService(UsuarioRepository usuarioRepository, PerfilRepository perfilRepository,
			PasswordEncoder passwordEncoder) {
		this.usuarioRepository = usuarioRepository;
		this.perfilRepository = perfilRepository;
		this.passwordEncoder = passwordEncoder;
	}

	/**
	 * Cadastra um usuario aplicando a RN01 (email unico). O email e normalizado
	 * (sem espacos e em minusculas) para evitar duplicidades por diferenca de
	 * caixa. A senha recebida em texto puro e convertida em hash BCrypt.
	 *
	 * <p>Todo cadastro publico recebe automaticamente o perfil PARTICIPANTE;
	 * perfis adicionais sao atribuidos depois pelo administrador.</p>
	 */
	@Transactional
	public Usuario cadastrar(UsuarioForm form) {
		String email = normalizarEmail(form.getEmail());
		if (usuarioRepository.existsByEmail(email)) {
			throw new EmailJaCadastradoException();
		}

		Usuario usuario = new Usuario();
		usuario.setNome(form.getNome().trim());
		usuario.setEmail(email);
		usuario.setSenha(passwordEncoder.encode(form.getSenha()));
		usuario.setAtivo(Boolean.TRUE);
		usuario.getPerfis().add(obterOuCriarPerfilParticipante());
		return usuarioRepository.save(usuario);
	}

	@Transactional(readOnly = true)
	public Usuario buscarPorId(Long usuarioId) {
		return usuarioRepository.findById(usuarioId)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Usuario nao encontrado."));
	}

	@Transactional(readOnly = true)
	public Usuario buscarPorEmail(String email) {
		return usuarioRepository.findByEmail(normalizarEmail(email))
				.orElseThrow(() -> new RecursoNaoEncontradoException("Usuario nao encontrado."));
	}

	@Transactional(readOnly = true)
	public List<Usuario> listarAtivos() {
		return usuarioRepository.findByAtivoTrue();
	}

	/**
	 * Lista todos os usuarios para o painel administrativo. Diferente de
	 * {@link #listarAtivos()}, inclui contas desativadas para que o
	 * administrador veja a situacao de cada uma.
	 */
	@Transactional(readOnly = true)
	public List<Usuario> listarTodos() {
		return usuarioRepository.findAllByOrderByNomeAsc();
	}

	/**
	 * Concede o perfil ORGANIZADOR. A relacao e um {@link java.util.Set}, mas a
	 * verificacao evita que uma acao repetida seja tratada como sucesso sem
	 * alteracao real e mantem a operacao idempotente do ponto de vista do banco.
	 */
	@Transactional
	public Usuario concederOrganizador(Long usuarioId) {
		Usuario usuario = buscarPorId(usuarioId);
		if (possuiPerfil(usuario, PERFIL_ORGANIZADOR)) {
			throw new RegraNegocioException(
					"O usuario " + usuario.getNome() + " ja possui o perfil ORGANIZADOR.");
		}

		usuario.getPerfis().add(obterPerfil(PERFIL_ORGANIZADOR));
		return usuarioRepository.save(usuario);
	}

	/**
	 * Retira o perfil ORGANIZADOR sem tocar em ADMIN ou PARTICIPANTE. Se o
	 * usuario ficaria sem nenhum perfil, o PARTICIPANTE (perfil padrao do
	 * cadastro) e garantido, para que a conta continue utilizavel. O perfil
	 * ADMIN nunca e removido por esta operacao, preservando o acesso
	 * administrativo.
	 */
	@Transactional
	public Usuario removerOrganizador(Long usuarioId) {
		Usuario usuario = buscarPorId(usuarioId);
		if (!possuiPerfil(usuario, PERFIL_ORGANIZADOR)) {
			throw new RegraNegocioException(
					"O usuario " + usuario.getNome() + " nao possui o perfil ORGANIZADOR.");
		}

		usuario.getPerfis().removeIf(perfil -> PERFIL_ORGANIZADOR.equals(perfil.getNome()));
		garantirPerfilParticipante(usuario);
		return usuarioRepository.save(usuario);
	}

	/** Adiciona um perfil ao usuario; usado pelo administrador. */
	@Transactional
	public Usuario atribuirPerfil(Long usuarioId, String nomePerfil) {
		Usuario usuario = buscarPorId(usuarioId);
		Perfil perfil = perfilRepository.findByNome(nomePerfil.trim())
				.orElseThrow(() -> new RecursoNaoEncontradoException("Perfil nao encontrado: " + nomePerfil + "."));
		usuario.getPerfis().add(perfil);
		return usuarioRepository.save(usuario);
	}

	/** Desativa o usuario sem apagar seu historico de inscricoes. */
	@Transactional
	public void desativar(Long usuarioId) {
		Usuario usuario = buscarPorId(usuarioId);
		usuario.setAtivo(Boolean.FALSE);
		usuarioRepository.save(usuario);
	}

	/**
	 * O perfil PARTICIPANTE e criado na carga inicial, mas o cadastro publico nao
	 * depende dela: se o perfil ainda nao existir, ele e criado aqui.
	 */
	private Perfil obterOuCriarPerfilParticipante() {
		return perfilRepository.findByNome(PERFIL_PARTICIPANTE).orElseGet(() -> {
			Perfil perfil = new Perfil();
			perfil.setNome(PERFIL_PARTICIPANTE);
			return perfilRepository.save(perfil);
		});
	}

	/**
	 * Ao retirar o ultimo perfil, a conta permaneceria autenticavel mas sem
	 * nenhuma autorizacao. Nesse caso o PARTICIPANTE e readicionado.
	 */
	private void garantirPerfilParticipante(Usuario usuario) {
		if (usuario.getPerfis().isEmpty()) {
			usuario.getPerfis().add(obterOuCriarPerfilParticipante());
		}
	}

	private boolean possuiPerfil(Usuario usuario, String nomePerfil) {
		return usuario.getPerfis().stream().anyMatch(perfil -> nomePerfil.equals(perfil.getNome()));
	}

	private Perfil obterPerfil(String nomePerfil) {
		return perfilRepository.findByNome(nomePerfil)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Perfil nao encontrado: " + nomePerfil + "."));
	}

	private String normalizarEmail(String email) {
		return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
	}

}
