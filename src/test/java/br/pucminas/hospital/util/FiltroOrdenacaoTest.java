package br.pucminas.hospital.util;

import br.pucminas.hospital.model.AtEmergencia;
import br.pucminas.hospital.model.Atendimento;
import br.pucminas.hospital.model.ConRotina;
import br.pucminas.hospital.model.enums.Prioridade;
import br.pucminas.hospital.model.enums.SituacaoConsulta;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class FiltroOrdenacaoTest {

    private List<Atendimento> atendimentos;
    private Atendimento a1, a2, a3, e1, e2, e3;

    private ConRotina rotina(String id, String paciente, String profissional, SituacaoConsulta situacao) {
        ConRotina c = new ConRotina();
        c.setId(id);
        c.setPacienteId(paciente);
        c.setProfissionalId(profissional);
        c.setSituacao(situacao);
        c.setData(LocalDate.of(2026, 11, 10));
        c.setHorario(LocalTime.of(9, 0));
        return c;
    }

    private AtEmergencia emergencia(String id, Prioridade prioridade, LocalTime horario) {
        AtEmergencia e = new AtEmergencia();
        e.setId(id);
        e.setPacienteId("p1");
        e.setProfissionalId("m1");
        e.setPrioridade(prioridade);
        e.setData(LocalDate.of(2026, 11, 10));
        e.setHorario(horario);
        return e;
    }

    @BeforeEach
    void setUp() {
        a1 = rotina("a1", "p1", "m1", SituacaoConsulta.AGENDADA);
        a2 = rotina("a2", "p2", "m1", SituacaoConsulta.CONCLUIDA);
        a3 = rotina("a3", "p1", "m2", SituacaoConsulta.CONCLUIDA);
        e1 = emergencia("e1", Prioridade.BAIXA, LocalTime.of(8, 0));
        e2 = emergencia("e2", Prioridade.CRITICA, LocalTime.of(10, 0));
        e3 = emergencia("e3", Prioridade.CRITICA, LocalTime.of(9, 0));
        atendimentos = List.of(a1, a2, a3, e1, e2, e3);
    }

    // ---------- filtrar ----------

    @Test
    void filtraPorPaciente() {
        assertEquals(List.of(a1, a3, e1, e2, e3),
                FiltroOrdenacao.filtrar(atendimentos, CriteriosAtendimento.doPaciente("p1")));
        assertEquals(List.of(a2), FiltroOrdenacao.filtrar(atendimentos, CriteriosAtendimento.doPaciente("p2")));
    }

    @Test
    void filtraPorProfissional() {
        assertEquals(List.of(a3), FiltroOrdenacao.filtrar(atendimentos, CriteriosAtendimento.doProfissional("m2")));
    }

    @Test
    void filtraPorSituacaoIgnorandoMaiusculas() {
        assertEquals(List.of(a2, a3), FiltroOrdenacao.filtrar(atendimentos, CriteriosAtendimento.naSituacao("concluida")));
    }

    @Test
    void combinaCriteriosComE() {
        var criterio = FiltroOrdenacao.todos(CriteriosAtendimento.doPaciente("p1"),
                CriteriosAtendimento.naSituacao("CONCLUIDA"));
        assertEquals(List.of(a3), FiltroOrdenacao.filtrar(atendimentos, criterio));
    }

    @Test
    void criterioNuloOuIgnoradoDevolveTodos() {
        assertEquals(atendimentos, FiltroOrdenacao.filtrar(atendimentos, null));
        assertEquals(atendimentos, FiltroOrdenacao.filtrar(atendimentos, FiltroOrdenacao.todos((java.util.function.Predicate<Atendimento>) null)));
    }

    @Test
    void listaVaziaOuNulaDevolveListaVazia() {
        assertTrue(FiltroOrdenacao.filtrar(new ArrayList<Atendimento>(), CriteriosAtendimento.doPaciente("p1")).isEmpty());
        assertTrue(FiltroOrdenacao.filtrar(null, CriteriosAtendimento.doPaciente("p1")).isEmpty());
    }

    @Test
    void nenhumResultado() {
        assertTrue(FiltroOrdenacao.filtrar(atendimentos, CriteriosAtendimento.doPaciente("inexistente")).isEmpty());
    }

    @Test
    void filtrarNaoAlteraAListaOriginal() {
        List<Atendimento> original = new ArrayList<>(atendimentos);
        FiltroOrdenacao.filtrar(original, CriteriosAtendimento.doPaciente("p2"));
        assertEquals(atendimentos, original);
    }

    // ---------- ordenar ----------

    @Test
    void emergenciasPorPrioridadeDaMaisUrgenteComEmpatePorHorario() {
        List<AtEmergencia> emergencias = List.of(
                (AtEmergencia) e1, (AtEmergencia) e2, (AtEmergencia) e3);
        List<AtEmergencia> ordenadas = FiltroOrdenacao.ordenar(emergencias, CriteriosAtendimento.emergenciaPorPrioridade());
        assertEquals(List.of(e3, e2, e1), ordenadas);
    }

    @Test
    void ordenaPorOutroCriterioSemMudarAListaOriginal() {
        List<Atendimento> original = new ArrayList<>(List.of(e2, e1, e3));
        List<Atendimento> ordenada = FiltroOrdenacao.ordenar(original, Comparator.comparing(Atendimento::getHorario));
        assertEquals(List.of(e1, e3, e2), ordenada);
        assertEquals(List.of(e2, e1, e3), original);
    }

    @Test
    void ordenarListaComUmElementoOuNula() {
        assertEquals(List.of(a1), FiltroOrdenacao.ordenar(List.of(a1), Comparator.comparing(Atendimento::getId)));
        assertTrue(FiltroOrdenacao.ordenar(null, Comparator.comparing(Atendimento::getId)).isEmpty());
    }

    @Test
    void comparadorNuloMantemAOrdem() {
        assertEquals(atendimentos, FiltroOrdenacao.ordenar(atendimentos, null));
    }

    // ---------- mapear, paraCada, agrupar ----------

    @Test
    void mapeiaIds() {
        assertEquals(List.of("a1", "a2", "a3"), FiltroOrdenacao.mapear(List.of(a1, a2, a3), Atendimento::getId));
    }

    @Test
    void paraCadaExecutaAcaoEmTodos() {
        List<String> visitados = new ArrayList<>();
        FiltroOrdenacao.paraCada(List.of(a1, a2), a -> visitados.add(a.getId()));
        assertEquals(List.of("a1", "a2"), visitados);
    }

    @Test
    void agrupaPorProfissional() {
        Map<String, List<Atendimento>> grupos = FiltroOrdenacao.agrupar(List.of(a1, a2, a3), Atendimento::getProfissionalId);
        assertEquals(List.of(a1, a2), grupos.get("m1"));
        assertEquals(List.of(a3), grupos.get("m2"));
    }

    @Test
    void contaPorChave() {
        Map<String, Long> contagem = FiltroOrdenacao.contarPor(atendimentos, CriteriosAtendimento::modalidade);
        assertEquals(3L, contagem.get("ROTINA"));
        assertEquals(3L, contagem.get("EMERGENCIA"));
    }
}
