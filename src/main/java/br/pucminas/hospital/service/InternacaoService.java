package br.pucminas.hospital.service;

import br.pucminas.hospital.dto.AtualizarInternacaoRequest;
import br.pucminas.hospital.dto.HistoricoInternacaoResponse;
import br.pucminas.hospital.exception.InternacaoAtivaException;
import br.pucminas.hospital.exception.QuartoSemVagasException;
import br.pucminas.hospital.exception.RecursoNaoEncontradoException;
import br.pucminas.hospital.exception.RegraNegocioException;
import br.pucminas.hospital.model.Internacao;
import br.pucminas.hospital.model.Quarto;
import br.pucminas.hospital.repository.InternacaoRepository;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class InternacaoService {

    private final InternacaoRepository repository;
    private final PacienteService pacienteService;
    private final ProfissionalService profissionalService;
    private final QuartoService quartoService;

    public InternacaoService(InternacaoRepository repository,
                             PacienteService pacienteService,
                             ProfissionalService profissionalService,
                             QuartoService quartoService) {
        this.repository = repository;
        this.pacienteService = pacienteService;
        this.profissionalService = profissionalService;
        this.quartoService = quartoService;
    }

    /**
     * Interna um paciente em um quarto.
     * Concorrência: usa lock otimista do Quarto (@Version). Se duas requisições disputarem a última vaga,
     * a primeira persiste a ocupação e a segunda falha com OptimisticLockingFailureException, tratada como conflito.
     * Em MongoDB standalone não há transação multi-documento nativa aqui; por isso a persistência usa compensação
     * (desfaz ocupação se o save da internação falhar) para manter consistência.
     */
    public Internacao internar(String pacienteId, String quartoId) {
        pacienteService.buscar(pacienteId);
        Quarto quarto = quartoService.buscar(quartoId);

        if (repository.existsByPacienteIdAndDataEfetivaAltaIsNull(pacienteId)) {
            throw new InternacaoAtivaException(pacienteId);
        }
        if (!quarto.temVagaDisponivel()) {
            throw new QuartoSemVagasException(quarto.getNumId() != null ? quarto.getNumId() : quartoId);
        }

        try {
            quartoService.ocupar(quartoId);
        } catch (OptimisticLockingFailureException | RegraNegocioException e) {
            Quarto quartoAtual = quartoService.buscar(quartoId);
            if (!quartoAtual.temVagaDisponivel()) {
                throw new QuartoSemVagasException(quartoAtual.getNumId() != null ? quartoAtual.getNumId() : quartoId);
            }
            throw e;
        }

        Internacao internacao = new Internacao();
        internacao.setPacienteId(pacienteId);
        internacao.setQuartoId(quartoId);
        internacao.setDataEntrada(LocalDate.now());
        internacao.setDataEfetivaAlta(null);

        try {
            return repository.save(internacao);
        } catch (RuntimeException e) {
            quartoService.liberar(quartoId);
            throw e;
        }
    }

    public Internacao criar(Internacao internacao) {
        pacienteService.buscar(internacao.getPacienteId());
        if (internacao.getProfissionalId() != null && !internacao.getProfissionalId().isBlank()) {
            profissionalService.buscar(internacao.getProfissionalId());
        }

        if (repository.existsByPacienteIdAndDataEfetivaAltaIsNull(internacao.getPacienteId())) {
            throw new InternacaoAtivaException(internacao.getPacienteId());
        }
        if (internacao.getDataEntrada() == null) {
            internacao.setDataEntrada(LocalDate.now());
        }
        if (internacao.getDataPrevistaAlta() != null
                && internacao.getDataPrevistaAlta().isBefore(internacao.getDataEntrada())) {
            throw new RegraNegocioException("A data prevista de alta não pode ser anterior à data de entrada.");
        }

        Quarto quarto = quartoService.buscar(internacao.getQuartoId());
        if (!quarto.temVagaDisponivel()) {
            throw new QuartoSemVagasException(quarto.getNumId() != null ? quarto.getNumId() : internacao.getQuartoId());
        }

        try {
            quartoService.ocupar(internacao.getQuartoId());
        } catch (OptimisticLockingFailureException | RegraNegocioException e) {
            Quarto quartoAtual = quartoService.buscar(internacao.getQuartoId());
            if (!quartoAtual.temVagaDisponivel()) {
                throw new QuartoSemVagasException(quartoAtual.getNumId() != null ? quartoAtual.getNumId() : internacao.getQuartoId());
            }
            throw e;
        }

        internacao.setId(null);
        internacao.setDataEfetivaAlta(null);
        try {
            return repository.save(internacao);
        } catch (RuntimeException e) {
            quartoService.liberar(internacao.getQuartoId());
            throw e;
        }
    }

    public List<Internacao> listar(String pacienteId) {
        return pacienteId == null ? repository.findAll() : repository.findByPacienteId(pacienteId);
    }

    public Internacao buscar(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Internação não encontrada: " + id));
    }

    public Internacao atualizar(String id, AtualizarInternacaoRequest req) {
        Internacao internacao = buscar(id);
        if (req.dataPrevistaAlta() != null) {
            if (req.dataPrevistaAlta().isBefore(internacao.getDataEntrada())) {
                throw new RegraNegocioException("A data prevista de alta não pode ser anterior à data de entrada.");
            }
            internacao.setDataPrevistaAlta(req.dataPrevistaAlta());
        }
        if (req.observacoes() != null) {
            internacao.setObservacoes(req.observacoes());
        }
        return repository.save(internacao);
    }

    public Internacao darAlta(String internacaoId) {
        return darAlta(internacaoId, LocalDate.now());
    }

    public Internacao darAlta(String id, LocalDate data) {
        Internacao internacao = buscar(id); // 404 se não existir
        internacao.darAlta(data); // falha se já tiver alta
        Internacao salva = repository.save(internacao);
        try {
            quartoService.liberar(internacao.getQuartoId());
        } catch (RuntimeException e) {
            // compensação: preserva histórico e evita estado inconsistente (alta registrada com leito ocupado)
            salva.setDataEfetivaAlta(null);
            repository.save(salva);
            throw e;
        }
        return salva;
    }

    public List<HistoricoInternacaoResponse> listarHistoricoPorPaciente(String pacienteId) {
        pacienteService.buscar(pacienteId);
        return repository.findByPacienteId(pacienteId).stream()
                .map(this::paraHistorico)
                .toList();
    }

    public List<HistoricoInternacaoResponse> listarHistoricoPorQuarto(String quartoId) {
        quartoService.buscar(quartoId);
        return repository.findByQuartoId(quartoId).stream()
                .map(this::paraHistorico)
                .toList();
    }

    private HistoricoInternacaoResponse paraHistorico(Internacao internacao) {
        String numeroQuarto = internacao.getQuartoId();
        try {
            Quarto quarto = quartoService.buscar(internacao.getQuartoId());
            numeroQuarto = quarto.getNumId();
        } catch (RuntimeException ignored) {
            // mantém o id do quarto caso o registro do quarto não esteja disponível
        }
        return new HistoricoInternacaoResponse(
                internacao.getId(),
                internacao.getPacienteId(),
                internacao.getQuartoId(),
                numeroQuarto,
                internacao.getDataEntrada(),
                internacao.getDataSaida()
        );
    }
}
