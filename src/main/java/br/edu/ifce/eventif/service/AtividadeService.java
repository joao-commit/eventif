package br.edu.ifce.eventif.service;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifce.eventif.dto.AtividadeDetalheDTO;
import br.edu.ifce.eventif.dto.AtividadeForm;
import br.edu.ifce.eventif.exception.AcessoNegadoException;
import br.edu.ifce.eventif.exception.PeriodoInvalidoException;
import br.edu.ifce.eventif.exception.RecursoNaoEncontradoException;
import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.model.Atividade;
import br.edu.ifce.eventif.model.Evento;
import br.edu.ifce.eventif.repository.AtividadeRepository;
import br.edu.ifce.eventif.repository.EventoRepository;
import br.edu.ifce.eventif.repository.InscricaoRepository;

@Service
public class AtividadeService {

	private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	private final AtividadeRepository atividadeRepository;

	private final EventoRepository eventoRepository;

	private final InscricaoRepository inscricaoRepository;

	public AtividadeService(AtividadeRepository atividadeRepository, EventoRepository eventoRepository,
			InscricaoRepository inscricaoRepository) {
		this.atividadeRepository = atividadeRepository;
		this.eventoRepository = eventoRepository;
		this.inscricaoRepository = inscricaoRepository;
	}

	@Transactional
	public Atividade criar(AtividadeForm form) {
		validarDados(form);
		return criar(form, buscarEvento(form.getEventoId()));
	}

	/**
	 * Cria uma atividade no evento do organizador autenticado. O evento e
	 * validado antes de qualquer gravacao, portanto um organizador nao consegue
	 * cadastrar atividades em eventos de terceiros.
	 */
	@Transactional
	public Atividade criar(AtividadeForm form, Long organizadorId) {
		validarDados(form);
		return criar(form, buscarEventoDoOrganizador(form.getEventoId(), organizadorId));
	}

	private Atividade criar(AtividadeForm form, Evento evento) {
		validarDados(form);
		validarHorario(form.getInicio(), form.getFim(), evento);

		Atividade atividade = new Atividade();
		preencher(atividade, form, evento);
		return atividadeRepository.save(atividade);
	}

	@Transactional
	public Atividade atualizar(Long atividadeId, AtividadeForm form) {
		validarDados(form);
		Atividade atividade = buscarEntidade(atividadeId);
		Evento evento = atividade.getEvento();
		if (!evento.getId().equals(form.getEventoId())) {
			evento = buscarEvento(form.getEventoId());
		}
		validarHorario(form.getInicio(), form.getFim(), evento);

		preencher(atividade, form, evento);
		return atividadeRepository.save(atividade);
	}

	/**
	 * Atualiza uma atividade garantindo que tanto a atividade atual quanto o
	 * evento de destino pertencem ao organizador autenticado.
	 */
	@Transactional
	public Atividade atualizar(Long atividadeId, AtividadeForm form, Long organizadorId) {
		Atividade atividade = buscarDoOrganizador(atividadeId, organizadorId);
		Evento evento = atividade.getEvento();
		if (!evento.getId().equals(form.getEventoId())) {
			evento = buscarEventoDoOrganizador(form.getEventoId(), organizadorId);
		}
		validarDados(form);
		validarHorario(form.getInicio(), form.getFim(), evento);

		preencher(atividade, form, evento);
		return atividadeRepository.save(atividade);
	}

	@Transactional(readOnly = true)
	public Atividade buscarPorId(Long atividadeId) {
		return buscarEntidade(atividadeId);
	}

	/**
	 * Busca a atividade apenas se ela pertencer a um evento do organizador
	 * autenticado. Tentativas sobre atividades alheias recebem HTTP 403.
	 */
	@Transactional(readOnly = true)
	public Atividade buscarDoOrganizador(Long atividadeId, Long organizadorId) {
		Atividade atividade = buscarEntidade(atividadeId);
		verificarPropriedade(atividade.getEvento(), organizadorId);
		return atividade;
	}

	@Transactional(readOnly = true)
	public List<Atividade> listarPorEvento(Long eventoId) {
		return atividadeRepository.findByEventoIdOrderByInicioAsc(eventoId);
	}

	/** Lista as atividades do evento somente para o organizador proprietario. */
	@Transactional(readOnly = true)
	public List<Atividade> listarDoOrganizador(Long eventoId, Long organizadorId) {
		buscarEventoDoOrganizador(eventoId, organizadorId);
		return listarPorEvento(eventoId);
	}

	/**
	 * Monta a visao publica das atividades do evento com o total de inscricoes
	 * de cada uma. O saldo de vagas e do evento (RN05), nao da atividade.
	 */
	@Transactional(readOnly = true)
	public List<AtividadeDetalheDTO> listarDetalhesPorEvento(Long eventoId) {
		if (!eventoRepository.existsById(eventoId)) {
			throw new RecursoNaoEncontradoException("Evento nao encontrado.");
		}

		return atividadeRepository.findByEventoIdOrderByInicioAsc(eventoId).stream()
				.map(atividade -> new AtividadeDetalheDTO(atividade.getId(), atividade.getTitulo(),
						atividade.getTipo(), atividade.getMinistrante(), atividade.getInicio(), atividade.getFim(),
						inscricaoRepository.countByAtividadeId(atividade.getId())))
				.toList();
	}

	@Transactional
	public void excluir(Long atividadeId) {
		excluirAtividade(buscarEntidade(atividadeId));
	}

	/** Exclui a atividade somente se o organizador for dono do evento dela. */
	@Transactional
	public void excluir(Long atividadeId, Long organizadorId) {
		excluirAtividade(buscarDoOrganizador(atividadeId, organizadorId));
	}

	private void excluirAtividade(Atividade atividade) {
		if (inscricaoRepository.existsByAtividadeId(atividade.getId())) {
			throw new RegraNegocioException(
					"Nao e possivel excluir uma atividade que possui inscricoes.");
		}
		atividadeRepository.delete(atividade);
	}

	/**
	 * RN02 (parte da atividade): a atividade deve terminar depois de comecar e
	 * estar inteiramente dentro do periodo do evento.
	 */
	private void validarHorario(LocalDateTime inicio, LocalDateTime fim, Evento evento) {
		if (inicio == null || fim == null) {
			throw new PeriodoInvalidoException("O inicio e o fim da atividade sao obrigatorios.");
		}
		if (!fim.isAfter(inicio)) {
			throw new PeriodoInvalidoException("O fim da atividade deve ser posterior ao inicio.");
		}

		LocalDateTime inicioEvento = evento.getDataInicio().atStartOfDay();
		LocalDateTime fimEvento = evento.getDataFim().atTime(LocalTime.MAX);
		if (inicio.isBefore(inicioEvento) || fim.isAfter(fimEvento)) {
			throw new PeriodoInvalidoException("A atividade deve estar dentro do periodo do evento (de "
					+ evento.getDataInicio().format(FORMATO_DATA) + " a " + evento.getDataFim().format(FORMATO_DATA)
					+ ").");
		}
	}

	private Evento buscarEvento(Long eventoId) {
		return eventoRepository.findById(eventoId)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Evento nao encontrado."));
	}

	private Evento buscarEventoDoOrganizador(Long eventoId, Long organizadorId) {
		if (eventoId == null) {
			throw new RegraNegocioException("A atividade deve estar vinculada a um evento.");
		}
		Evento evento = buscarEvento(eventoId);
		verificarPropriedade(evento, organizadorId);
		return evento;
	}

	private void verificarPropriedade(Evento evento, Long organizadorId) {
		if (organizadorId == null || !organizadorId.equals(evento.getOrganizador().getId())) {
			throw new AcessoNegadoException(
					"Voce nao tem permissao para gerenciar atividades deste evento.");
		}
	}

	private void validarDados(AtividadeForm form) {
		if (form == null) {
			throw new RegraNegocioException("Os dados da atividade sao obrigatorios.");
		}
		if (form.getEventoId() == null) {
			throw new RegraNegocioException("A atividade deve estar vinculada a um evento.");
		}
	}

	private Atividade buscarEntidade(Long atividadeId) {
		return atividadeRepository.findById(atividadeId)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Atividade nao encontrada."));
	}

	private void preencher(Atividade atividade, AtividadeForm form, Evento evento) {
		atividade.setTitulo(form.getTitulo().trim());
		atividade.setTipo(form.getTipo());
		atividade.setMinistrante(form.getMinistrante().trim());
		atividade.setInicio(form.getInicio());
		atividade.setFim(form.getFim());
		atividade.setEvento(evento);
	}

}
