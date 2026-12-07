package br.pucminas.hospital.service;

import br.pucminas.hospital.dto.AtualizarAtendimentoRequest;
import br.pucminas.hospital.dto.EncaminhamentoRequest;
import br.pucminas.hospital.dto.ReagendamentoRequest;
import br.pucminas.hospital.exception.AtendimentoIndisponivelException;
import br.pucminas.hospital.exception.RecursoNaoEncontradoException;
import br.pucminas.hospital.exception.RegraNegocioException;
import br.pucminas.hospital.model.AtEmergencia;
import br.pucminas.hospital.model.Atendimento;
import br.pucminas.hospital.model.ClinicoGeral;
import br.pucminas.hospital.model.ConEspecializada;
import br.pucminas.hospital.model.ConRotina;
import br.pucminas.hospital.model.Consulta;
import br.pucminas.hospital.model.ProCirurgico;
import br.pucminas.hospital.model.Profissional;
import br.pucminas.hospital.model.enums.SituacaoConsulta;
import br.pucminas.hospital.model.enums.SituacaoEmergencia;
import br.pucminas.hospital.model.enums.SituacaoProcedimento;
import br.pucminas.hospital.repository.AtendimentoRepository;
import br.pucminas.hospital.util.CriteriosAtendimento;
import br.pucminas.hospital.util.FiltroOrdenacao;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

@Service
public class AtendimentoService {

    private static final Map<String, Class<? extends Atendimento>> TIPOS = Map.of(
            "ROTINA", ConRotina.class,
            "ESPECIALIZADA", ConEspecializada.class,
            "EMERGENCIA", AtEmergencia.class,
            "CIRURGICO", ProCirurgico.class);

    private final AtendimentoRepository repository;
    private final PacienteService pacienteService;
    private final ProfissionalService profissionalService;

    public AtendimentoService(AtendimentoRepository repository,
                            PacienteService pacienteService,
                            ProfissionalService profissionalService) {
        this.repository = repository;
        this.pacienteService = pacienteService;
        this.profissionalService = profissionalService;
    }


    public Atendimento criarConsulta(Atendimento atendimento) {
        if (atendimento instanceof ProCirurgico) {
            throw new RegraNegocioException(
                    "Procedimentos cirúrgicos são cadastrados em /profissionais/{id}/procedimentos.");
        }
        return criar(atendimento);
    }

    public Atendimento criarProcedimento(String profissionalId, Atendimento atendimento) {
        if (!(atendimento instanceof ProCirurgico)) {
            throw new RegraNegocioException("O corpo da requisição deve ter \"tipo\": \"CIRURGICO\".");
        }
        atendimento.setProfissionalId(profissionalId);
        return criar(atendimento);
    }

    private Atendimento criar(Atendimento atendimento) {
        pacienteService.buscar(atendimento.getPacienteId());
        Profissional profissional = profissionalService.buscar(atendimento.getProfissionalId());

        atendimento.validarCondicoes(profissional);
        verificarAgenda(atendimento, atendimento.getData(), atendimento.getHorario(), null);

        atendimento.setId(null);
        return repository.save(atendimento);
    }

    /** Lista consultas (sem procedimentos), com filtros opcionais por paciente, profissional, modalidade e situação. */
    public List<Atendimento> listarConsultas(String pacienteId, String profissionalId, String tipo, String situacao) {
        Class<? extends Atendimento> classe = tipo == null ? null : converterTipo(tipo);
        if (classe == ProCirurgico.class) {
            throw new RegraNegocioException("Procedimentos cirúrgicos são listados em /profissionais/{id}/procedimentos.");
        }
        Predicate<Atendimento> criterio = FiltroOrdenacao.todos(
                CriteriosAtendimento.apenasConsultas(),
                pacienteId == null ? null : CriteriosAtendimento.doPaciente(pacienteId),
                profissionalId == null ? null : CriteriosAtendimento.doProfissional(profissionalId),
                classe == null ? null : CriteriosAtendimento.daModalidade(classe),
                situacao == null ? null : CriteriosAtendimento.naSituacao(situacao));
        return FiltroOrdenacao.filtrar(repository.findAll(), criterio);
    }

    /**
     * Atendimentos de emergência, do mais urgente para o menos urgente.
     * Com "situacao" dá para separar os que aguardam avaliação dos já iniciados ou concluídos.
     */
    public List<AtEmergencia> listarEmergencias(String situacao) {
        SituacaoEmergencia filtro = situacao == null ? null : converter(SituacaoEmergencia.class, situacao);
        List<AtEmergencia> emergencias = FiltroOrdenacao.mapear(
                FiltroOrdenacao.filtrar(repository.findAll(), CriteriosAtendimento.daModalidade(AtEmergencia.class)),
                x -> (AtEmergencia) x);
        return FiltroOrdenacao.ordenar(
                FiltroOrdenacao.filtrar(emergencias, e -> filtro == null || e.getSituacao() == filtro),
                CriteriosAtendimento.emergenciaPorPrioridade());
    }

    public Atendimento buscarConsulta(String id) {
        Atendimento a = buscar(id);
        if (a instanceof ProCirurgico) {
            throw new RecursoNaoEncontradoException("Consulta não encontrada: " + id);
        }
        return a;
    }

    public Atendimento reagendar(String consultaId, ReagendamentoRequest req) {
        Atendimento original = buscarConsulta(consultaId);
        if (!(original instanceof Consulta consulta)) {
            throw new RegraNegocioException("Somente consultas de rotina ou especializadas podem ser reagendadas.");
        }
        return criar(consulta.criarReagendamento(req.data(), req.horario()));
    }

    public Atendimento encaminhar(String consultaId, EncaminhamentoRequest req) {
        Atendimento origem = buscarConsulta(consultaId);
        if (!(origem instanceof ConRotina rotina)) {
            throw new RegraNegocioException("Só é possível encaminhar a partir de uma consulta de rotina.");
        }
        if (!(profissionalService.buscar(rotina.getProfissionalId()) instanceof ClinicoGeral)) {
            throw new RegraNegocioException("Somente o clínico geral pode encaminhar para atendimento especializado.");
        }
        if (!rotina.permiteEncaminhamento()) {
            throw new RegraNegocioException("O encaminhamento só pode ser feito durante ou após a consulta"
                    + " (situação atual: " + rotina.getSituacao() + ").");
        }

        ConEspecializada especializada = new ConEspecializada();
        especializada.setPacienteId(rotina.getPacienteId());
        especializada.setProfissionalId(req.profissionalId());
        especializada.setEspecialidade(req.especialidade());
        especializada.setData(req.data());
        especializada.setHorario(req.horario());
        especializada.setConsultaOrigemId(rotina.getId());
        return criar(especializada);
    }

    public List<Atendimento> listarProcedimentos(String profissionalId) {
        profissionalService.buscar(profissionalId);
        return repository.findByProfissionalId(profissionalId).stream()
                .filter(a -> a instanceof ProCirurgico).toList();
    }

    public Atendimento buscarProcedimento(String profissionalId, String id) {
        Atendimento a = buscar(id);
        if (!(a instanceof ProCirurgico) || !profissionalId.equals(a.getProfissionalId())) {
            throw new RecursoNaoEncontradoException("Procedimento não encontrado: " + id);
        }
        return a;
    }

    public List<Atendimento> listarConsultasDoProfissional(String profissionalId, String situacao) {
        profissionalService.buscar(profissionalId);
        return FiltroOrdenacao.filtrar(repository.findByProfissionalId(profissionalId), FiltroOrdenacao.todos(
                CriteriosAtendimento.apenasConsultas(),
                situacao == null ? null : CriteriosAtendimento.naSituacao(situacao)));
    }

    public Atendimento atualizar(Atendimento atendimento, AtualizarAtendimentoRequest req) {
        LocalDate novaData = req.data() != null ? req.data() : atendimento.getData();
        LocalTime novoHorario = req.horario() != null ? req.horario() : atendimento.getHorario();

        if (!novaData.equals(atendimento.getData()) || !novoHorario.equals(atendimento.getHorario())) {
            verificarAgenda(atendimento, novaData, novoHorario, atendimento.getId());
            atendimento.alterarAgendamento(novaData, novoHorario);
        }
        if (req.observacoes() != null) {
            atendimento.registrarObservacoes(req.observacoes());
        }
        if (req.temDadosCirurgicos()) {
            if (!(atendimento instanceof ProCirurgico cirurgico)) {
                throw new RegraNegocioException("Descrição, tipo de cirurgia e observações pré e pós-operatórias"
                        + " valem apenas para procedimentos cirúrgicos.");
            }
            if (req.descricaoProcedimento() != null || req.tipoCirurgia() != null) {
                cirurgico.alterarDadosDoProcedimento(req.descricaoProcedimento(), req.tipoCirurgia());
            }
            if (req.observacoesPreOp() != null) {
                cirurgico.registrarObservacoesPreOp(req.observacoesPreOp());
            }
            if (req.observacoesPosOp() != null) {
                cirurgico.registrarObservacoesPosOp(req.observacoesPosOp());
            }
        }
        return repository.save(atendimento);
    }

    public Atendimento alterarSituacao(Atendimento atendimento, String valor) {
        if (atendimento instanceof Consulta consulta) {
            consulta.alterarSituacao(converter(SituacaoConsulta.class, valor));
        } else if (atendimento instanceof AtEmergencia emergencia) {
            emergencia.alterarSituacao(converter(SituacaoEmergencia.class, valor));
        } else if (atendimento instanceof ProCirurgico cirurgico) {
            cirurgico.alterarSituacao(converter(SituacaoProcedimento.class, valor));
        }
        return repository.save(atendimento);
    }

    private Atendimento buscar(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Atendimento não encontrado: " + id));
    }
    private void verificarAgenda(Atendimento atendimento, LocalDate data, LocalTime horario, String ignorarId) {
        String quando = " em " + data + " às " + horario + ".";

        if (!profissionalService.estaDisponivel(atendimento.getProfissionalId(), data, horario, ignorarId)) {
            throw new AtendimentoIndisponivelException("O profissional já possui um atendimento" + quando);
        }
        boolean pacienteOcupado = repository.findByPacienteIdAndDataAndHorario(atendimento.getPacienteId(), data, horario)
                .stream()
                .anyMatch(a -> a.ocupaHorario() && !a.getId().equals(ignorarId));
        if (pacienteOcupado) {
            throw new AtendimentoIndisponivelException("O paciente já possui outro atendimento simultâneo" + quando);
        }
        
        if (atendimento instanceof ProCirurgico cirurgico && cirurgico.getSalaCirurgica() != null) {
            boolean salaOcupada = repository.buscarPorSalaNoHorario(cirurgico.getSalaCirurgica(), data, horario)
                    .stream()
                    .anyMatch(a -> a.ocupaHorario() && !a.getId().equals(ignorarId));
            if (salaOcupada) {
                throw new AtendimentoIndisponivelException("A sala " + cirurgico.getSalaCirurgica()
                        + " já está reservada" + quando);
            }
        }
    }

    private Class<? extends Atendimento> converterTipo(String tipo) {
        Class<? extends Atendimento> classe = TIPOS.get(tipo.trim().toUpperCase());
        if (classe == null) {
            throw new RegraNegocioException("Tipo inválido: " + tipo + ". Valores aceitos: " + TIPOS.keySet());
        }
        return classe;
    }

    private <E extends Enum<E>> E converter(Class<E> tipo, String valor) {
        try {
            return Enum.valueOf(tipo, valor.trim().toUpperCase());
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new RegraNegocioException("Situação inválida: " + valor
                    + ". Valores aceitos: " + Arrays.toString(tipo.getEnumConstants()));
        }
    }
}
