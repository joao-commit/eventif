package br.edu.ifce.eventif.service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifce.eventif.dto.CertificadoDTO;
import br.edu.ifce.eventif.dto.MinhaInscricaoDTO;
import br.edu.ifce.eventif.enums.StatusEvento;
import br.edu.ifce.eventif.exception.AcessoNegadoException;
import br.edu.ifce.eventif.exception.CancelamentoNaoPermitidoException;
import br.edu.ifce.eventif.exception.CertificadoNaoDisponivelException;
import br.edu.ifce.eventif.exception.EventoNaoPublicadoException;
import br.edu.ifce.eventif.exception.InscricaoDuplicadaException;
import br.edu.ifce.eventif.exception.RecursoNaoEncontradoException;
import br.edu.ifce.eventif.exception.VagasEsgotadasException;
import br.edu.ifce.eventif.model.Atividade;
import br.edu.ifce.eventif.model.Evento;
import br.edu.ifce.eventif.model.Inscricao;
import br.edu.ifce.eventif.model.Usuario;
import br.edu.ifce.eventif.repository.AtividadeRepository;
import br.edu.ifce.eventif.repository.EventoRepository;
import br.edu.ifce.eventif.repository.InscricaoRepository;
import br.edu.ifce.eventif.repository.UsuarioRepository;

@Service
public class InscricaoService {

	private final InscricaoRepository inscricaoRepository;

	private final AtividadeRepository atividadeRepository;

	private final EventoRepository eventoRepository;

	private final UsuarioRepository usuarioRepository;

	public InscricaoService(InscricaoRepository inscricaoRepository, AtividadeRepository atividadeRepository,
			EventoRepository eventoRepository, UsuarioRepository usuarioRepository) {
		this.inscricaoRepository = inscricaoRepository;
		this.atividadeRepository = atividadeRepository;
		this.eventoRepository = eventoRepository;
		this.usuarioRepository = usuarioRepository;
	}

	/**
	 * Inscreve o usuario autenticado em uma atividade. O {@code usuarioId} deve
	 * ser obtido da sessao pelo controller, nunca de um campo do formulario.
	 *
	 * <p>As regras RN03, RN04 e RN05 sao aplicadas aqui. Para evitar condicao de
	 * corrida no controle de vagas, a linha do evento e bloqueada para escrita
	 * antes da contagem; assim, duas inscricoes simultaneas no mesmo evento sao
	 * serializadas. A restricao de unicidade do banco cobre a RN04 em caso de
	 * concorrencia.</p>
	 */
	@Transactional
	public Inscricao inscrever(Long usuarioId, Long atividadeId) {
		Usuario usuario = usuarioRepository.findById(usuarioId)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Usuario nao encontrado."));
		if (!Boolean.TRUE.equals(usuario.getAtivo())) {
			throw new AcessoNegadoException("Usuario inativo nao pode se inscrever em atividades.");
		}

		Atividade atividade = atividadeRepository.findById(atividadeId)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Atividade nao encontrada."));

		Long eventoId = atividade.getEvento().getId();
		Evento evento = eventoRepository.findByIdForUpdate(eventoId)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Evento nao encontrado."));

		// RN03: somente eventos publicados aceitam inscricao.
		if (evento.getStatus() != StatusEvento.PUBLICADO) {
			throw new EventoNaoPublicadoException();
		}

		// RN04: um participante so pode ter uma inscricao por atividade.
		if (inscricaoRepository.existsByUsuarioIdAndAtividadeId(usuarioId, atividadeId)) {
			throw new InscricaoDuplicadaException();
		}

		// RN05: as vagas sao a capacidade total do evento, somando todas as
		// atividades. A contagem ocorre com o evento bloqueado.
		long ocupadas = inscricaoRepository.countByAtividadeEventoId(eventoId);
		if (ocupadas >= evento.getVagas()) {
			throw new VagasEsgotadasException();
		}

		Inscricao inscricao = new Inscricao();
		inscricao.setUsuario(usuario);
		inscricao.setAtividade(atividade);
		inscricao.setDataHora(LocalDateTime.now());
		inscricao.setPresente(Boolean.FALSE);

		try {
			return inscricaoRepository.saveAndFlush(inscricao);
		}
		catch (DataIntegrityViolationException ex) {
			// Corrida entre duas requisicoes do mesmo participante: o banco
			// barrou a segunda pela restricao de unicidade.
			throw new InscricaoDuplicadaException();
		}
	}

	/**
	 * RN06: cancela a inscricao do proprio participante somente antes do inicio
	 * da atividade. O {@code usuarioId} vem da sessao, garantindo que ninguem
	 * cancele a inscricao de outra pessoa.
	 */
	@Transactional
	public void cancelar(Long usuarioId, Long inscricaoId) {
		Inscricao inscricao = buscarEntidade(inscricaoId);
		if (!inscricao.getUsuario().getId().equals(usuarioId)) {
			throw new AcessoNegadoException("Voce nao pode cancelar a inscricao de outro participante.");
		}
		if (!LocalDateTime.now().isBefore(inscricao.getAtividade().getInicio())) {
			throw new CancelamentoNaoPermitidoException();
		}
		inscricaoRepository.delete(inscricao);
	}

	/** Registro de presenca, usado pelo organizador para liberar o certificado. */
	@Transactional
	public Inscricao registrarPresenca(Long inscricaoId, boolean presente) {
		Inscricao inscricao = buscarEntidade(inscricaoId);
		inscricao.setPresente(presente);
		return inscricaoRepository.save(inscricao);
	}

	/**
	 * Lista os inscritos de uma atividade para o organizador proprietario do
	 * evento. Atividades de eventos de terceiros sao recusadas com HTTP 403.
	 */
	@Transactional(readOnly = true)
	public List<Inscricao> listarDaAtividade(Long atividadeId, Long organizadorId) {
		buscarAtividadeDoOrganizador(atividadeId, organizadorId);
		return inscricaoRepository.findByAtividadeId(atividadeId);
	}

	/**
	 * Atualiza a presenca de todos os inscritos da atividade de uma so vez. A
	 * lista recebida contem os identificadores das inscricoes marcadas; qualquer
	 * identificador que nao pertenca a esta atividade e recusado, impedindo que
	 * um organizador altere inscricoes de eventos alheios.
	 */
	@Transactional
	public int registrarPresencas(Long atividadeId, Long organizadorId, List<Long> inscricoesPresentes) {
		buscarAtividadeDoOrganizador(atividadeId, organizadorId);

		List<Inscricao> inscricoes = inscricaoRepository.findByAtividadeId(atividadeId);
		Set<Long> presentes = inscricoesPresentes == null ? Set.of() : new HashSet<>(inscricoesPresentes);
		Set<Long> idsDaAtividade = new HashSet<>();
		for (Inscricao inscricao : inscricoes) {
			idsDaAtividade.add(inscricao.getId());
		}

		if (!idsDaAtividade.containsAll(presentes)) {
			throw new AcessoNegadoException(
					"Foram informadas inscricoes que nao pertencem a esta atividade.");
		}

		for (Inscricao inscricao : inscricoes) {
			inscricao.setPresente(presentes.contains(inscricao.getId()));
		}
		inscricaoRepository.saveAll(inscricoes);
		return inscricoes.size();
	}

	@Transactional(readOnly = true)
	public List<Inscricao> listarDoUsuario(Long usuarioId) {
		return inscricaoRepository.findByUsuarioId(usuarioId);
	}

	/**
	 * Monta a tela "Minhas Inscricoes" com evento, atividade, horario e
	 * situacao da presenca. O {@code usuarioId} vem da sessao autenticada; a
	 * consulta e sempre limitada a esse participante. O cancelamento so e
	 * indicado como disponivel antes do inicio da atividade (RN06).
	 */
	@Transactional(readOnly = true)
	public List<MinhaInscricaoDTO> listarMinhasInscricoes(Long usuarioId) {
		LocalDateTime agora = LocalDateTime.now();
		return inscricaoRepository.findByUsuarioId(usuarioId).stream()
				.map(inscricao -> new MinhaInscricaoDTO(inscricao.getId(),
						inscricao.getAtividade().getEvento().getId(),
						inscricao.getAtividade().getEvento().getTitulo(),
						inscricao.getAtividade().getId(), inscricao.getAtividade().getTitulo(),
						inscricao.getAtividade().getTipo(), inscricao.getAtividade().getInicio(),
						inscricao.getAtividade().getFim(), Boolean.TRUE.equals(inscricao.getPresente()),
						agora.isBefore(inscricao.getAtividade().getInicio()),
						inscricao.getAtividade().getEvento().getStatus()))
				.sorted(Comparator.comparing(MinhaInscricaoDTO::inicio))
				.toList();
	}

	/**
	 * Identificadores das atividades em que o participante autenticado ja esta
	 * inscrito; usado apenas para exibir o estado correto do botao de inscricao.
	 */
	@Transactional(readOnly = true)
	public Set<Long> listarAtividadeIdsDoUsuario(Long usuarioId) {
		return inscricaoRepository.findByUsuarioId(usuarioId).stream()
				.map(inscricao -> inscricao.getAtividade().getId())
				.collect(Collectors.toSet());
	}

	@Transactional(readOnly = true)
	public List<Inscricao> listarDaAtividade(Long atividadeId) {
		return inscricaoRepository.findByAtividadeId(atividadeId);
	}

	/**
	 * RN07: so gera o certificado quando o evento esta encerrado e o participante
	 * possui presenca em pelo menos uma atividade desse evento.
	 *
	 * <p>O {@code usuarioId} vem da sessao autenticada. Como a consulta e sempre
	 * limitada a esse participante, ninguem consegue emitir o certificado de
	 * outra pessoa. Os dados sao lidos das inscricoes, atividades, evento e
	 * usuario; nao existe entidade JPA de certificado.</p>
	 */
	@Transactional(readOnly = true)
	public CertificadoDTO gerarCertificado(Long usuarioId, Long eventoId) {
		Usuario usuario = usuarioRepository.findById(usuarioId)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Usuario nao encontrado."));
		Evento evento = eventoRepository.findById(eventoId)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Evento nao encontrado."));

		if (evento.getStatus() != StatusEvento.ENCERRADO) {
			throw new CertificadoNaoDisponivelException(
					"O certificado so pode ser emitido para eventos encerrados.");
		}

		List<CertificadoDTO.AtividadeCertificado> atividadesComPresenca = inscricaoRepository
				.findByUsuarioId(usuarioId).stream()
				.filter(inscricao -> Boolean.TRUE.equals(inscricao.getPresente()))
				.map(Inscricao::getAtividade)
				.filter(atividade -> atividade.getEvento().getId().equals(eventoId))
				.sorted(Comparator.comparing(Atividade::getInicio).thenComparing(Atividade::getTitulo))
				.map(atividade -> new CertificadoDTO.AtividadeCertificado(atividade.getTitulo(),
						atividade.getInicio(), atividade.getFim()))
				.toList();

		if (atividadesComPresenca.isEmpty()) {
			throw new CertificadoNaoDisponivelException(
					"O certificado exige presenca em pelo menos uma atividade do evento.");
		}

		return new CertificadoDTO(usuario.getNome(), evento.getTitulo(), evento.getDataInicio(),
				evento.getDataFim(), atividadesComPresenca);
	}

	private Atividade buscarAtividadeDoOrganizador(Long atividadeId, Long organizadorId) {
		Atividade atividade = atividadeRepository.findById(atividadeId)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Atividade nao encontrada."));
		if (organizadorId == null
				|| !organizadorId.equals(atividade.getEvento().getOrganizador().getId())) {
			throw new AcessoNegadoException(
					"Voce nao tem permissao para gerenciar as inscricoes desta atividade.");
		}
		return atividade;
	}

	private Inscricao buscarEntidade(Long inscricaoId) {
		return inscricaoRepository.findById(inscricaoId)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Inscricao nao encontrada."));
	}

}
