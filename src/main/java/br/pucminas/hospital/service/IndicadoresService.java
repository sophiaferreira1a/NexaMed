package br.pucminas.hospital.service;

import br.pucminas.hospital.exception.RegraNegocioException;
import br.pucminas.hospital.model.Atendimento;
import br.pucminas.hospital.model.Profissional;
import br.pucminas.hospital.model.Quarto;
import br.pucminas.hospital.model.enums.SituacaoQuarto;
import br.pucminas.hospital.repository.AtendimentoRepository;
import br.pucminas.hospital.repository.ProfissionalRepository;
import br.pucminas.hospital.repository.QuartoRepository;
import br.pucminas.hospital.util.CriteriosAtendimento;
import br.pucminas.hospital.util.FiltroOrdenacao;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Indicadores gerenciais. O cálculo fica em métodos estáticos puros (fáceis de testar). */
@Service
public class IndicadoresService {

    public record QuartosIndicador(long disponiveis, long ocupados, long total) {
    }

    public record AtendimentosProfissional(String profissionalId, String nome, long total) {
    }

    private final AtendimentoRepository atendimentoRepository;
    private final QuartoRepository quartoRepository;
    private final ProfissionalRepository profissionalRepository;

    public IndicadoresService(AtendimentoRepository atendimentoRepository,
                              QuartoRepository quartoRepository,
                              ProfissionalRepository profissionalRepository) {
        this.atendimentoRepository = atendimentoRepository;
        this.quartoRepository = quartoRepository;
        this.profissionalRepository = profissionalRepository;
    }

    // ---------- usados pelos endpoints (buscam os dados) ----------

    public long consultasRealizadas(LocalDate inicio, LocalDate fim) {
        if (inicio != null && fim != null && inicio.isAfter(fim)) {
            throw new RegraNegocioException("A data inicial não pode ser depois da data final.");
        }
        return consultasRealizadas(atendimentoRepository.findAll(), inicio, fim);
    }

    public Map<String, Long> atendimentosPorModalidade() {
        return atendimentosPorModalidade(atendimentoRepository.findAll());
    }

    public QuartosIndicador quartos() {
        return quartos(quartoRepository.findAll());
    }

    public List<AtendimentosProfissional> atendimentosPorProfissional() {
        return atendimentosPorProfissional(atendimentoRepository.findAll(), profissionalRepository.findAll());
    }

    // ---------- cálculo puro ----------

    /** Consultas (sem cirurgias) concluídas dentro do período, extremos inclusos. */
    public static long consultasRealizadas(List<Atendimento> atendimentos, LocalDate inicio, LocalDate fim) {
        return FiltroOrdenacao.filtrar(atendimentos, FiltroOrdenacao.todos(
                CriteriosAtendimento.apenasConsultas(),
                CriteriosAtendimento.realizado(),
                CriteriosAtendimento.noPeriodo(inicio, fim))).size();
    }

    /** Sempre devolve as 4 modalidades, mesmo as que têm zero atendimentos. */
    public static Map<String, Long> atendimentosPorModalidade(List<Atendimento> atendimentos) {
        Map<String, Long> contagem = FiltroOrdenacao.contarPor(atendimentos, CriteriosAtendimento::modalidade);
        Map<String, Long> resultado = new LinkedHashMap<>();
        for (String modalidade : List.of("ROTINA", "ESPECIALIZADA", "EMERGENCIA", "CIRURGICO")) {
            resultado.put(modalidade, contagem.getOrDefault(modalidade, 0L));
        }
        return resultado;
    }

    /** Ocupado = situação OCUPADO (sem vaga); disponível = ainda tem vaga. */
    public static QuartosIndicador quartos(List<Quarto> quartos) {
        Map<SituacaoQuarto, Long> contagem = FiltroOrdenacao.contarPor(quartos, Quarto::getSituacao);
        long disponiveis = contagem.getOrDefault(SituacaoQuarto.DISPONIVEL, 0L);
        long ocupados = contagem.getOrDefault(SituacaoQuarto.OCUPADO, 0L);
        return new QuartosIndicador(disponiveis, ocupados, disponiveis + ocupados);
    }

    /** Todos os profissionais aparecem (inclusive com 0), do que mais atendeu para o que menos atendeu. */
    public static List<AtendimentosProfissional> atendimentosPorProfissional(List<Atendimento> atendimentos,
                                                                              List<Profissional> profissionais) {
        Map<String, Long> contagem = FiltroOrdenacao.contarPor(
                FiltroOrdenacao.filtrar(atendimentos, a -> a.getProfissionalId() != null),
                Atendimento::getProfissionalId);
        List<AtendimentosProfissional> lista = FiltroOrdenacao.mapear(profissionais,
                p -> new AtendimentosProfissional(p.getId(), p.getNome(), contagem.getOrDefault(p.getId(), 0L)));
        return FiltroOrdenacao.ordenar(lista, Comparator.comparingLong(AtendimentosProfissional::total).reversed()
                .thenComparing(AtendimentosProfissional::nome));
    }
}
