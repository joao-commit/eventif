package br.edu.ifce.eventif.service;

import java.util.List;
import java.util.Locale;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifce.eventif.model.Usuario;
import br.edu.ifce.eventif.repository.UsuarioRepository;

/**
 * Carrega o usuario pelo email e converte os perfis em authorities. Os nomes
 * persistidos ja seguem o formato ROLE_NOME, portanto o prefixo nao e
 * acrescentado novamente.
 */
@Service
public class UsuarioDetailsService implements UserDetailsService {

	private final UsuarioRepository usuarioRepository;

	public UsuarioDetailsService(UsuarioRepository usuarioRepository) {
		this.usuarioRepository = usuarioRepository;
	}

	@Override
	@Transactional(readOnly = true)
	public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
		String email = normalizarEmail(username);
		Usuario usuario = usuarioRepository.findByEmail(email)
				.orElseThrow(() -> new UsernameNotFoundException("Usuario nao encontrado."));

		List<GrantedAuthority> authorities = usuario.getPerfis().stream()
				.map(perfil -> new SimpleGrantedAuthority(perfil.getNome()))
				.map(GrantedAuthority.class::cast)
				.toList();

		return User.withUsername(usuario.getEmail())
				.password(usuario.getSenha())
				.disabled(!Boolean.TRUE.equals(usuario.getAtivo()))
				.authorities(authorities)
				.build();
	}

	private String normalizarEmail(String email) {
		return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
	}

}
