package br.edu.ifce.eventif.service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifce.eventif.dto.EventoForm;
import br.edu.ifce.eventif.enums.StatusEvento;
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

	private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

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
		validarPeriodo(form.getDataInicio(), form.getDataFim());
		Categoria categoria = buscarCategoria(form.getCategoriaId());
		Usuario organizador = usuarioRepository.findById(organizadorId)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Organizador nao encontrado."));

		Evento evento = new Evento();
		preencher(evento, form, categoria);
		evento.setOrganizador(organizador);
		evento.setStatus(StatusEvento.RASCUNHO);
		return eventoRepository.save(evento);
	}

	/**
	 * Atualiza os dados do evento. O organizador e o status atual sao mantidos;
	 * a troca de status acontece em {@link #alterarStatus(Long, StatusEvento)}.
	 */
	@Transactional
	public Evento atualizar(Long eventoId, EventoForm form) {
		validarPeriodo(form.getDataInicio(), form.getDataFim());
		Evento evento = buscarEntidade(eventoId);
		Categoria categoria = buscarCategoria(form.getCategoriaId());

		preencher(evento, form, categoria);
		return eventoRepository.save(evento);
	}

	@Transactional
	public Evento alterarStatus(Long eventoId, StatusEvento status) {
		Evento evento = buscarEntidade(eventoId);
		evento.setStatus(status);
		return eventoRepository.save(evento);
	}

	@Transactional(readOnly = true)
	public Evento buscarPorId(Long eventoId) {
		return buscarEntidade(eventoId);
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

	@Transactional
	public void excluir(Long eventoId) {
		Evento evento = buscarEntidade(eventoId);
		if (atividadeRepository.existsByEventoId(eventoId)) {
			throw new RegraNegocioException(
					"Nao e possivel excluir um evento que possui atividades cadastradas.");
		}
		eventoRepository.delete(evento);
	}

	/**
	 * RN02 (parte do evento): a data final deve ser igual ou posterior a data
	 * inicial.
	 */
	private void validarPeriodo(LocalDate dataInicio, LocalDate dataFim) {
		if (dataInicio == null || dataFim == null) {
			throw new PeriodoInvalidoException("As datas de inicio e fim do evento sao obrigatorias.");
		}
		if (dataFim.isBefore(dataInicio)) {
			throw new PeriodoInvalidoException("A data de fim do evento (" + dataFim.format(FORMATO_DATA)
					+ ") deve ser igual ou posterior a data de inicio (" + dataInicio.format(FORMATO_DATA) + ").");
		}
	}

	private Categoria buscarCategoria(Long categoriaId) {
		return categoriaRepository.findById(categoriaId)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Categoria nao encontrada."));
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
