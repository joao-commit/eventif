package br.edu.ifce.eventif.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.ifce.eventif.model.Perfil;

public interface PerfilRepository extends JpaRepository<Perfil, Long> {

	/** Busca o perfil pelo nome persistido (ex.: ROLE_ADMIN, ROLE_ORGANIZADOR). */
	Optional<Perfil> findByNome(String nome);

	/** Verifica se o perfil ja existe antes de cadastra-lo. */
	boolean existsByNome(String nome);

	/** Lista os perfis em ordem alfabetica para exibicao. */
	List<Perfil> findAllByOrderByNomeAsc();

}
