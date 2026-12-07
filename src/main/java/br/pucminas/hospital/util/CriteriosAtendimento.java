package br.pucminas.hospital.util;

import br.pucminas.hospital.model.AtEmergencia;
import br.pucminas.hospital.model.Atendimento;
import br.pucminas.hospital.model.ConEspecializada;
import br.pucminas.hospital.model.ConRotina;
import br.pucminas.hospital.model.ProCirurgico;
import br.pucminas.hospital.model.enums.Prioridade;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.Set;
import java.util.function.Predicate;

public final class CriteriosAtendimento {

    private static final Set<String> SITUACOES_REALIZADAS = Set.of("CONCLUIDA", "CONCLUIDO");

    private CriteriosAtendimento() {
    }

    public static Predicate<Atendimento> doPaciente(String pacienteId) {
        return a -> pacienteId != null && pacienteId.equals(a.getPacienteId());
    }

    public static Predicate<Atendimento> doProfissional(String profissionalId) {
        return a -> profissionalId != null && profissionalId.equals(a.getProfissionalId());
    }

    public static Predicate<Atendimento> naSituacao(String situacao) {
        return a -> situacao != null && a.situacaoAtual().name().equalsIgnoreCase(situacao.trim());
    }

    public static Predicate<Atendimento> daModalidade(Class<? extends Atendimento> classe) {
        return classe::isInstance;
    }

    public static Predicate<Atendimento> apenasConsultas() {
        return a -> !(a instanceof ProCirurgico);
    }

    public static Predicate<Atendimento> noPeriodo(LocalDate inicio, LocalDate fim) {
        return a -> a.getData() != null
                && (inicio == null || !a.getData().isBefore(inicio))
                && (fim == null || !a.getData().isAfter(fim));
    }

    public static Predicate<Atendimento> realizado() {
        return a -> SITUACOES_REALIZADAS.contains(a.situacaoAtual().name());
    }

    public static Comparator<AtEmergencia> emergenciaPorPrioridade() {
        return Comparator.<AtEmergencia, Prioridade>comparing(AtEmergencia::getPrioridade, Comparator.reverseOrder())
                .thenComparing(Atendimento::getData)
                .thenComparing(Atendimento::getHorario);
    }

    public static String modalidade(Atendimento a) {
        if (a instanceof ConRotina) return "ROTINA";
        if (a instanceof ConEspecializada) return "ESPECIALIZADA";
        if (a instanceof AtEmergencia) return "EMERGENCIA";
        if (a instanceof ProCirurgico) return "CIRURGICO";
        return "OUTRO";
    }
}
