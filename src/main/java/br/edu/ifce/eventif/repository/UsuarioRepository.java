package br.edu.ifce.eventif.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.ifce.eventif.model.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

	/** Busca o usuario pelo email, ja carregando os perfis para a autenticacao. */
	@EntityGraph(attributePaths = { "perfis" })
	Optional<Usuario> findByEmail(String email);

	/** Verifica se o email ja esta cadastrado antes de salvar. */
	boolean existsByEmail(String email);

	/** Lista apenas os usuarios ativos. */
	List<Usuario> findByAtivoTrue();

	/**
	 * Lista todos os usuarios em ordem alfabetica, ja carregando os perfis. A
	 * tela administrativa acessa a colecao depois que a transacao terminou, e
	 * o open-in-view esta desligado.
	 */
	@EntityGraph(attributePaths = { "perfis" })
	List<Usuario> findAllByOrderByNomeAsc();

}
