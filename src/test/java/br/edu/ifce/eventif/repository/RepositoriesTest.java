package br.edu.ifce.eventif.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import br.edu.ifce.eventif.enums.StatusEvento;
import br.edu.ifce.eventif.enums.TipoAtividade;
import br.edu.ifce.eventif.model.Atividade;
import br.edu.ifce.eventif.model.Categoria;
import br.edu.ifce.eventif.model.Evento;
import br.edu.ifce.eventif.model.Inscricao;
import br.edu.ifce.eventif.model.Perfil;
import br.edu.ifce.eventif.model.Usuario;

@DataJpaTest
class RepositoriesTest {

	@Autowired
	private UsuarioRepository usuarios;

	@Autowired
	private PerfilRepository perfis;

	@Autowired
	private CategoriaRepository categorias;

	@Autowired
	private EventoRepository eventos;

	@Autowired
	private AtividadeRepository atividades;

	@Autowired
	private InscricaoRepository inscricoes;

	private Usuario participante;
	private Categoria categoria;
	private Evento evento;
	private Atividade atividade;

	@BeforeEach
	void prepararDados() {
		Perfil perfil = new Perfil();
		perfil.setNome("PARTICIPANTE");
		perfis.save(perfil);

		Usuario organizador = new Usuario();
		organizador.setNome("Organizador");
		organizador.setEmail("organizador@ifce.edu.br");
		organizador.setSenha("$2a$10$hashdepreenchimento");
		usuarios.save(organizador);

		participante = new Usuario();
		participante.setNome("Participante");
		participante.setEmail("participante@ifce.edu.br");
		participante.setSenha("$2a$10$hashdepreenchimento");
		participante.setPerfis(Set.of(perfil));
		usuarios.save(participante);

		categoria = new Categoria();
		categoria.setNome("Tecnologia");
		categorias.save(categoria);

		evento = new Evento();
		evento.setTitulo("Semana de TI");
		evento.setDescricao("Evento de tecnologia");
		evento.setLocal("Auditorio");
		evento.setDataInicio(LocalDate.now());
		evento.setDataFim(LocalDate.now().plusDays(2));
		evento.setCargaHoraria(20);
		evento.setVagas(100);
		evento.setStatus(StatusEvento.PUBLICADO);
		evento.setCategoria(categoria);
		evento.setOrganizador(organizador);
		eventos.save(evento);

		atividade = new Atividade();
		atividade.setTitulo("Palestra de Java");
		atividade.setTipo(TipoAtividade.PALESTRA);
		atividade.setMinistrante("Professor");
		atividade.setInicio(LocalDateTime.now().plusHours(1));
		atividade.setFim(LocalDateTime.now().plusHours(2));
		atividade.setEvento(evento);
		atividades.save(atividade);

		Inscricao inscricao = new Inscricao();
		inscricao.setDataHora(LocalDateTime.now());
		inscricao.setUsuario(participante);
		inscricao.setAtividade(atividade);
		inscricoes.save(inscricao);
	}

	@Test
	void encontraUsuarioPorEmail() {
		assertThat(usuarios.findByEmail("participante@ifce.edu.br")).isPresent();
		assertThat(usuarios.findByEmail("inexistente@ifce.edu.br")).isEmpty();
		assertThat(usuarios.existsByEmail("participante@ifce.edu.br")).isTrue();
		assertThat(usuarios.findByAtivoTrue()).hasSize(2);
	}

	@Test
	void consultaEventosPorStatusECategoriaComPaginacao() {
		Page<Evento> porStatus = eventos.findByStatus(StatusEvento.PUBLICADO, PageRequest.of(0, 10));
		assertThat(porStatus.getTotalElements()).isEqualTo(1);
		assertThat(porStatus.getContent().get(0).getCategoria().getNome()).isEqualTo("Tecnologia");
		assertThat(porStatus.getContent().get(0).getOrganizador().getNome()).isEqualTo("Organizador");

		Page<Evento> porCategoria = eventos.findByCategoriaId(categoria.getId(), PageRequest.of(0, 10));
		assertThat(porCategoria.getTotalElements()).isEqualTo(1);

		Page<Evento> porStatusECategoria = eventos.findByStatusAndCategoriaId(StatusEvento.PUBLICADO,
				categoria.getId(), PageRequest.of(0, 10));
		assertThat(porStatusECategoria.getTotalElements()).isEqualTo(1);

		assertThat(eventos.findByOrganizadorId(evento.getOrganizador().getId())).hasSize(1);
	}

	@Test
	void listaAtividadesDoEvento() {
		assertThat(atividades.findByEventoIdOrderByInicioAsc(evento.getId())).hasSize(1);
	}

	@Test
	void consultaInscricoesEControlaVagas() {
		assertThat(inscricoes.findByAtividadeId(atividade.getId())).hasSize(1);
		assertThat(inscricoes.findByUsuarioId(participante.getId())).hasSize(1);

		assertThat(inscricoes.findByUsuarioIdAndAtividadeId(participante.getId(), atividade.getId())).isPresent();
		assertThat(inscricoes.existsByUsuarioIdAndAtividadeId(participante.getId(), atividade.getId())).isTrue();
		assertThat(inscricoes.existsByUsuarioIdAndAtividadeId(evento.getOrganizador().getId(), atividade.getId()))
				.isFalse();

		assertThat(inscricoes.countByAtividadeId(atividade.getId())).isEqualTo(1);
		assertThat(inscricoes.countByAtividadeEventoId(evento.getId())).isEqualTo(1);
	}

}
