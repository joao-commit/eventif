package br.edu.ifce.eventif.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifce.eventif.dto.EventoForm;
import br.edu.ifce.eventif.enums.StatusEvento;
import br.edu.ifce.eventif.exception.AcessoNegadoException;
import br.edu.ifce.eventif.exception.PeriodoInvalidoException;
import br.edu.ifce.eventif.exception.RecursoNaoEncontradoException;
import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.model.Categoria;
import br.edu.ifce.eventif.model.Evento;
import br.edu.ifce.eventif.model.Usuario;
import br.edu.ifce.eventif.repository.AtividadeRepository;
import br.edu.ifce.eventif.repository.CategoriaRepository;
import br.edu.ifce.eventif.repository.EventoRepository;
import br.edu.ifce.eventif.repository.InscricaoRepository;
import br.edu.ifce.eventif.repository.UsuarioRepository;

@Service
public class EventoService {

	private static final DateTimeFormatter FORMATO_DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

	private final EventoRepository eventoRepository;

	private final CategoriaRepository categoriaRepository;

	private final UsuarioRepository usuarioRepository;

	private final AtividadeRepository atividadeRepository;

	private final InscricaoRepository inscricaoRepository;

	public EventoService(EventoRepository eventoRepository, CategoriaRepository categoriaRepository,
			UsuarioRepository usuarioRepository, AtividadeRepository atividadeRepository,
			InscricaoRepository inscricaoRepository) {
		this.eventoRepository = eventoRepository;
		this.categoriaRepository = categoriaRepository;
		this.usuarioRepository = usuarioRepository;
		this.atividadeRepository = atividadeRepository;
		this.inscricaoRepository = inscricaoRepository;
	}

	/**
	 * Cria um evento em rascunho. O organizador vem do usuario autenticado
	 * (informado pelo controller), nunca do formulario.
	 */
	@Transactional
	public Evento criar(EventoForm form, Long organizadorId) {
		validarDados(form);
		validarPeriodo(form.getDataInicio(), form.getDataFim());
		Categoria categoria = buscarCategoria(form.getCategoriaId());
		Usuario organizador = buscarOrganizador(organizadorId);

		Evento evento = new Evento();
		preencher(evento, form, categoria);
		evento.setOrganizador(organizador);
		evento.setStatus(StatusEvento.RASCUNHO);
		return eventoRepository.save(evento);
	}

	/**
	 * Atualiza um evento garantindo que ele pertence ao organizador informado.
	 * Eventos encerrados sao somente leitura; o status nunca vem do formulario.
	 */
	@Transactional
	public Evento atualizar(Long eventoId, EventoForm form, Long organizadorId) {
		Evento evento = buscarDoOrganizador(eventoId, organizadorId);
		validarEditavel(evento);
		return atualizarDados(evento, form);
	}

	/**
	 * Mantido para chamadas internas que ja resolveram o evento. A area do
	 * organizador usa a sobrecarga com {@code organizadorId}, que aplica a
	 * verificacao de propriedade.
	 */
	@Transactional
	public Evento atualizar(Long eventoId, EventoForm form) {
		Evento evento = buscarEntidade(eventoId);
		validarEditavel(evento);
		return atualizarDados(evento, form);
	}

	private Evento atualizarDados(Evento evento, EventoForm form) {
		validarDados(form);
		validarPeriodo(form.getDataInicio(), form.getDataFim());
		Categoria categoria = buscarCategoria(form.getCategoriaId());

		preencher(evento, form, categoria);
		return eventoRepository.save(evento);
	}

	/**
	 * Publica um evento que ainda esta em rascunho. A transicao de status e
	 * validada no servico, portanto nao pode ser feita pulando etapas.
	 */
	@Transactional
	public Evento publicar(Long eventoId, Long organizadorId) {
		Evento evento = buscarDoOrganizador(eventoId, organizadorId);
		if (evento.getStatus() != StatusEvento.RASCUNHO) {
			throw new RegraNegocioException("Somente eventos em rascunho podem ser publicados.");
		}

		evento.setStatus(StatusEvento.PUBLICADO);
		return eventoRepository.save(evento);
	}

	/**
	 * Encerra um evento publicado, liberando as regras que dependem do
	 * encerramento (por exemplo, emissao de certificados).
	 */
	@Transactional
	public Evento encerrar(Long eventoId, Long organizadorId) {
		Evento evento = buscarDoOrganizador(eventoId, organizadorId);
		if (evento.getStatus() != StatusEvento.PUBLICADO) {
			throw new RegraNegocioException("Somente eventos publicados podem ser encerrados.");
		}

		evento.setStatus(StatusEvento.ENCERRADO);
		return eventoRepository.save(evento);
	}

	/**
	 * Alteracao generica de status usada por rotinas internas e testes. As
	 * transicoes permitidas continuam sendo as do ciclo de vida do evento:
	 * RASCUNHO -> PUBLICADO -> ENCERRADO.
	 */
	@Transactional
	public Evento alterarStatus(Long eventoId, StatusEvento status) {
		Evento evento = buscarEntidade(eventoId);
		validarTransicao(evento.getStatus(), status);
		evento.setStatus(status);
		return eventoRepository.save(evento);
	}

	@Transactional(readOnly = true)
	public Evento buscarPorId(Long eventoId) {
		return buscarEntidade(eventoId);
	}

	/**
	 * Busca um evento do organizador autenticado. Se o identificador pertencer a
	 * outro organizador, a operacao e recusada com acesso negado (HTTP 403).
	 */
	@Transactional(readOnly = true)
	public Evento buscarDoOrganizador(Long eventoId, Long organizadorId) {
		Evento evento = buscarEntidade(eventoId);
		if (organizadorId == null || !organizadorId.equals(evento.getOrganizador().getId())) {
			throw new AcessoNegadoException("Voce nao tem permissao para acessar este evento.");
		}
		return evento;
	}

	/** Busca o evento do organizador e recusa a edicao quando ele esta encerrado. */
	@Transactional(readOnly = true)
	public Evento buscarParaEdicao(Long eventoId, Long organizadorId) {
		Evento evento = buscarDoOrganizador(eventoId, organizadorId);
		validarEditavel(evento);
		return evento;
	}

	/**
	 * Busca um evento visivel na area publica. Eventos em rascunho ou encerrados
	 * nao sao expostos, mesmo que o identificador seja conhecido.
	 */
	@Transactional(readOnly = true)
	public Evento buscarPublicadoPorId(Long eventoId) {
		Evento evento = buscarEntidade(eventoId);
		if (evento.getStatus() != StatusEvento.PUBLICADO) {
			throw new RecursoNaoEncontradoException("Evento nao encontrado ou ainda nao publicado.");
		}
		return evento;
	}

	/**
	 * Saldo de vagas do evento. A capacidade e compartilhada por todas as
	 * atividades (RN05), por isso a conta usa o total de inscricoes do evento.
	 */
	@Transactional(readOnly = true)
	public long vagasRestantes(Evento evento) {
		long ocupadas = inscricaoRepository.countByAtividadeEventoId(evento.getId());
		return Math.max(0L, evento.getVagas() - ocupadas);
	}

	/** Listagem publica: apenas eventos publicados, opcionalmente por categoria. */
	@Transactional(readOnly = true)
	public Page<Evento> listarPublicados(Long categoriaId, Pageable pageable) {
		if (categoriaId == null) {
			return eventoRepository.findByStatus(StatusEvento.PUBLICADO, pageable);
		}
		return eventoRepository.findByStatusAndCategoriaId(StatusEvento.PUBLICADO, categoriaId, pageable);
	}

	/** Eventos do organizador autenticado (painel do organizador). */
	@Transactional(readOnly = true)
	public List<Evento> listarDoOrganizador(Long organizadorId) {
		return eventoRepository.findByOrganizadorId(organizadorId);
	}

	/**
	 * Exclui um evento do organizador. A exclusao so e permitida enquanto o
	 * evento e rascunho e nao possui atividades cadastradas.
	 */
	@Transactional
	public void excluir(Long eventoId, Long organizadorId) {
		Evento evento = buscarDoOrganizador(eventoId, organizadorId);
		excluirEvento(evento);
	}

	/**
	 * Mantido para chamadas internas que ja resolveram o evento. A area do
	 * organizador usa a sobrecarga com {@code organizadorId}, que aplica a
	 * verificacao de propriedade.
	 */
	@Transactional
	public void excluir(Long eventoId) {
		excluirEvento(buscarEntidade(eventoId));
	}

	private void excluirEvento(Evento evento) {
		if (evento.getStatus() != StatusEvento.RASCUNHO) {
			throw new RegraNegocioException("Somente eventos em rascunho podem ser excluidos.");
		}
		if (atividadeRepository.existsByEventoId(evento.getId())) {
			throw new RegraNegocioException(
					"Nao e possivel excluir um evento que possui atividades cadastradas.");
		}
		eventoRepository.delete(evento);
	}

	/**
	 * RN02 (parte do evento): a data e hora final deve ser igual ou posterior a
	 * data e hora inicial.
	 */
	private void validarPeriodo(LocalDateTime dataInicio, LocalDateTime dataFim) {
		if (dataInicio == null || dataFim == null) {
			throw new PeriodoInvalidoException(
					"As datas e horas de inicio e fim do evento sao obrigatorias.");
		}
		if (dataFim.isBefore(dataInicio)) {
			throw new PeriodoInvalidoException("A data e hora de fim do evento ("
					+ dataFim.format(FORMATO_DATA_HORA)
					+ ") deve ser igual ou posterior a data e hora de inicio ("
					+ dataInicio.format(FORMATO_DATA_HORA) + ").");
		}
	}

	/**
	 * Reforca no servico as mesmas regras declaradas no formulario. Isso protege
	 * chamadas diretas ao servico e evita dados invalidos mesmo sem a camada web.
	 */
	private void validarDados(EventoForm form) {
		if (form == null) {
			throw new RegraNegocioException("Os dados do evento sao obrigatorios.");
		}
		if (form.getTitulo() == null || form.getTitulo().isBlank()) {
			throw new RegraNegocioException("O titulo e obrigatorio.");
		}
		if (form.getDescricao() == null || form.getDescricao().isBlank()) {
			throw new RegraNegocioException("A descricao e obrigatoria.");
		}
		if (form.getLocal() == null || form.getLocal().isBlank()) {
			throw new RegraNegocioException("O local e obrigatorio.");
		}
		if (form.getCargaHoraria() == null || form.getCargaHoraria() <= 0) {
			throw new RegraNegocioException("A carga horaria deve ser maior que zero.");
		}
		if (form.getVagas() == null || form.getVagas() < 0) {
			throw new RegraNegocioException("O numero de vagas nao pode ser negativo.");
		}
		if (form.getCategoriaId() == null) {
			throw new RegraNegocioException("A categoria e obrigatoria.");
		}
	}

	private void validarEditavel(Evento evento) {
		if (evento.getStatus() == StatusEvento.ENCERRADO) {
			throw new RegraNegocioException("Eventos encerrados nao podem ser editados.");
		}
	}

	private void validarTransicao(StatusEvento atual, StatusEvento novo) {
		if (novo == null) {
			throw new RegraNegocioException("O status e obrigatorio.");
		}
		if (atual == novo) {
			return;
		}
		boolean permitida = (atual == StatusEvento.RASCUNHO && novo == StatusEvento.PUBLICADO)
				|| (atual == StatusEvento.PUBLICADO && novo == StatusEvento.ENCERRADO);
		if (!permitida) {
			throw new RegraNegocioException(
					"Transicao de status invalida: " + atual + " para " + novo + ".");
		}
	}

	private Categoria buscarCategoria(Long categoriaId) {
		return categoriaRepository.findById(categoriaId)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Categoria nao encontrada."));
	}

	private Usuario buscarOrganizador(Long organizadorId) {
		if (organizadorId == null) {
			throw new RecursoNaoEncontradoException("Organizador nao encontrado.");
		}
		return usuarioRepository.findById(organizadorId)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Organizador nao encontrado."));
	}

	private Evento buscarEntidade(Long eventoId) {
		return eventoRepository.findById(eventoId)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Evento nao encontrado."));
	}

	private void preencher(Evento evento, EventoForm form, Categoria categoria) {
		evento.setTitulo(form.getTitulo().trim());
		evento.setDescricao(form.getDescricao().trim());
		evento.setLocal(form.getLocal().trim());
		evento.setDataInicio(form.getDataInicio());
		evento.setDataFim(form.getDataFim());
		evento.setCargaHoraria(form.getCargaHoraria());
		evento.setVagas(form.getVagas());
		evento.setCategoria(categoria);
	}

}
