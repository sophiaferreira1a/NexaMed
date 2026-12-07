package br.pucminas.hospital.service;

import br.pucminas.hospital.model.AtEmergencia;
import br.pucminas.hospital.model.Atendimento;
import br.pucminas.hospital.model.ClinicoGeral;
import br.pucminas.hospital.model.ConEspecializada;
import br.pucminas.hospital.model.ConRotina;
import br.pucminas.hospital.model.ProCirurgico;
import br.pucminas.hospital.model.Profissional;
import br.pucminas.hospital.model.Quarto;
import br.pucminas.hospital.model.enums.SituacaoConsulta;
import br.pucminas.hospital.model.enums.SituacaoEmergencia;
import br.pucminas.hospital.model.enums.SituacaoProcedimento;
import br.pucminas.hospital.model.enums.TipoQuarto;
import br.pucminas.hospital.service.IndicadoresService.AtendimentosProfissional;
import br.pucminas.hospital.service.IndicadoresService.QuartosIndicador;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class IndicadoresServiceTest {

    private List<Atendimento> atendimentos;

    private <T extends Atendimento> T preenche(T a, String profissional, LocalDate data) {
        a.setPacienteId("p1");
        a.setProfissionalId(profissional);
        a.setData(data);
        a.setHorario(LocalTime.of(9, 0));
        return a;
    }

    private ConRotina rotina(String prof, LocalDate data, SituacaoConsulta s) {
        ConRotina c = preenche(new ConRotina(), prof, data);
        c.setSituacao(s);
        return c;
    }

    private Profissional profissional(String id, String nome) {
        Profissional p = new ClinicoGeral();
        p.setId(id);
        p.setNome(nome);
        return p;
    }

    private Quarto quarto(int capacidade, int ocupacao) {
        Quarto q = new Quarto();
        q.setNumId("1");
        q.setCapacidadeMax(capacidade);
        q.setTipo(TipoQuarto.ENFERMARIA);
        q.setOcupacaoAtual(ocupacao);
        q.atualizarSituacao();
        return q;
    }

    @BeforeEach
    void setUp() {
        ConEspecializada esp = preenche(new ConEspecializada(), "m2", LocalDate.of(2026, 11, 15));
        esp.setSituacao(SituacaoConsulta.CONCLUIDA);
        AtEmergencia emerg = preenche(new AtEmergencia(), "m2", LocalDate.of(2026, 11, 20));
        emerg.setSituacao(SituacaoEmergencia.CONCLUIDO);
        ProCirurgico cirurgia = preenche(new ProCirurgico(), "m3", LocalDate.of(2026, 11, 15));
        cirurgia.setSituacao(SituacaoProcedimento.CONCLUIDO);

        atendimentos = List.of(
                rotina("m1", LocalDate.of(2026, 11, 1), SituacaoConsulta.CONCLUIDA),   // início do período
                rotina("m1", LocalDate.of(2026, 11, 30), SituacaoConsulta.CONCLUIDA),  // fim do período
                rotina("m1", LocalDate.of(2026, 12, 1), SituacaoConsulta.CONCLUIDA),   // fora do período
                rotina("m1", LocalDate.of(2026, 11, 10), SituacaoConsulta.AGENDADA),   // não realizada
                rotina("m1", LocalDate.of(2026, 11, 11), SituacaoConsulta.CANCELADA),  // não realizada
                esp, emerg, cirurgia);
    }

    // ---------- consultas realizadas em um período ----------

    @Test
    void contaConsultasRealizadasNoPeriodoComExtremosInclusos() {
        // rotina(1/11) + rotina(30/11) + especializada + emergência = 4; cirurgia não conta como consulta
        assertEquals(4, IndicadoresService.consultasRealizadas(atendimentos,
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)));
    }

    @Test
    void periodoSemConsultasDevolveZero() {
        assertEquals(0, IndicadoresService.consultasRealizadas(atendimentos,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 31)));
    }

    @Test
    void semPeriodoContaTodasAsRealizadas() {
        assertEquals(5, IndicadoresService.consultasRealizadas(atendimentos, null, null));
    }

    @Test
    void listaVaziaDevolveZero() {
        assertEquals(0, IndicadoresService.consultasRealizadas(List.of(), null, null));
    }

    // ---------- atendimentos por modalidade ----------

    @Test
    void contaAtendimentosPorModalidade() {
        Map<String, Long> r = IndicadoresService.atendimentosPorModalidade(atendimentos);
        assertEquals(5L, r.get("ROTINA"));
        assertEquals(1L, r.get("ESPECIALIZADA"));
        assertEquals(1L, r.get("EMERGENCIA"));
        assertEquals(1L, r.get("CIRURGICO"));
    }

    @Test
    void modalidadesSemAtendimentoAparecemComZero() {
        Map<String, Long> r = IndicadoresService.atendimentosPorModalidade(List.of());
        assertEquals(4, r.size());
        assertTrue(r.values().stream().allMatch(v -> v == 0L));
    }

    // ---------- quartos disponíveis e ocupados ----------

    @Test
    void contaQuartosDisponiveisEOcupados() {
        QuartosIndicador r = IndicadoresService.quartos(List.of(quarto(2, 0), quarto(2, 1), quarto(2, 2), quarto(1, 1)));
        assertEquals(2, r.disponiveis());
        assertEquals(2, r.ocupados());
        assertEquals(4, r.total());
    }

    @Test
    void semQuartosTudoZero() {
        QuartosIndicador r = IndicadoresService.quartos(List.of());
        assertEquals(new QuartosIndicador(0, 0, 0), r);
    }

    // ---------- atendimentos por profissional ----------

    @Test
    void contaAtendimentosPorProfissionalEmOrdemDecrescenteIncluindoQuemTemZero() {
        List<Profissional> profissionais = List.of(
                profissional("m1", "Ana"), profissional("m2", "Bruno"),
                profissional("m3", "Carla"), profissional("m4", "Davi"));

        List<AtendimentosProfissional> r = IndicadoresService.atendimentosPorProfissional(atendimentos, profissionais);

        assertEquals(List.of(
                new AtendimentosProfissional("m1", "Ana", 5),
                new AtendimentosProfissional("m2", "Bruno", 2),
                new AtendimentosProfissional("m3", "Carla", 1),
                new AtendimentosProfissional("m4", "Davi", 0)), r);
    }
}
