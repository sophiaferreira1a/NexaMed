package br.pucminas.hospital.service;

import br.pucminas.hospital.dto.HistoricoInternacaoResponse;
import br.pucminas.hospital.exception.InternacaoAtivaException;
import br.pucminas.hospital.exception.QuartoSemVagasException;
import br.pucminas.hospital.exception.RecursoNaoEncontradoException;
import br.pucminas.hospital.exception.RegraNegocioException;
import br.pucminas.hospital.model.Internacao;
import br.pucminas.hospital.model.Paciente;
import br.pucminas.hospital.model.Quarto;
import br.pucminas.hospital.model.enums.TipoQuarto;
import br.pucminas.hospital.repository.InternacaoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InternacaoServiceTest {

    @Mock
    private InternacaoRepository repository;
    @Mock
    private PacienteService pacienteService;
    @Mock
    private ProfissionalService profissionalService;
    @Mock
    private QuartoService quartoService;

    @InjectMocks
    private InternacaoService service;

    private Paciente paciente;
    private Quarto quarto;

    @BeforeEach
    void setUp() {
        paciente = new Paciente();
        paciente.setId("p1");
        paciente.setNome("Maria");

        quarto = new Quarto();
        quarto.setId("q1");
        quarto.setNumId("101");
        quarto.setCapacidadeMax(2);
        quarto.setOcupacaoAtual(0);
        quarto.setTipo(TipoQuarto.ENFERMARIA);
        quarto.atualizarSituacao();
    }

    @Test
    void deveInternarComSucesso() {
        when(pacienteService.buscar("p1")).thenReturn(paciente);
        when(quartoService.buscar("q1")).thenReturn(quarto);
        when(repository.existsByPacienteIdAndDataEfetivaAltaIsNull("p1")).thenReturn(false);
        when(quartoService.ocupar("q1")).thenReturn(quarto);
        when(repository.save(any(Internacao.class))).thenAnswer(inv -> {
            Internacao i = inv.getArgument(0);
            i.setId("i1");
            return i;
        });

        Internacao internacao = service.internar("p1", "q1");

        assertNotNull(internacao.getId());
        assertEquals("p1", internacao.getPacienteId());
        assertEquals("q1", internacao.getQuartoId());
        assertEquals(LocalDate.now(), internacao.getDataEntrada());
        assertNull(internacao.getDataSaida());
        assertTrue(internacao.isAtiva());
        verify(quartoService).ocupar("q1");
        verify(repository).save(any(Internacao.class));
    }

    @Test
    void deveRegistrarAltaELiberarVaga() {
        Internacao ativa = new Internacao();
        ativa.setId("i1");
        ativa.setPacienteId("p1");
        ativa.setQuartoId("q1");
        ativa.setDataEntrada(LocalDate.now().minusDays(2));

        when(repository.findById("i1")).thenReturn(Optional.of(ativa));
        when(repository.save(any(Internacao.class))).thenAnswer(inv -> inv.getArgument(0));

        Internacao encerrada = service.darAlta("i1");

        assertFalse(encerrada.isAtiva());
        assertEquals(LocalDate.now(), encerrada.getDataSaida());
        verify(quartoService).liberar("q1");
        verify(repository, never()).delete(any());
        verify(repository, never()).deleteById(any());
    }

    @Test
    void deveImpedirInternacaoSimultaneaDoMesmoPaciente() {
        when(pacienteService.buscar("p1")).thenReturn(paciente);
        when(quartoService.buscar("q1")).thenReturn(quarto);
        when(repository.existsByPacienteIdAndDataEfetivaAltaIsNull("p1")).thenReturn(true);

        assertThrows(InternacaoAtivaException.class, () -> service.internar("p1", "q1"));
        verify(quartoService, never()).ocupar(any());
        verify(repository, never()).save(any());
    }

    @Test
    void deveLancarExcecaoAoInternarEmQuartoSemVagas() {
        quarto.setOcupacaoAtual(2);
        quarto.atualizarSituacao();
        when(pacienteService.buscar("p1")).thenReturn(paciente);
        when(quartoService.buscar("q1")).thenReturn(quarto);
        when(repository.existsByPacienteIdAndDataEfetivaAltaIsNull("p1")).thenReturn(false);

        QuartoSemVagasException ex = assertThrows(QuartoSemVagasException.class, () -> service.internar("p1", "q1"));
        assertTrue(ex.getMessage().contains("101"));
        verify(quartoService, never()).ocupar(any());
        verify(repository, never()).save(any());
    }

    @Test
    void deveFalharAoDarAltaEmInternacaoInexistente() {
        when(repository.findById("inexistente")).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class, () -> service.darAlta("inexistente"));
        verify(quartoService, never()).liberar(any());
    }

    @Test
    void deveFalharAoDarAltaEmInternacaoJaEncerrada() {
        Internacao encerrada = new Internacao();
        encerrada.setId("i1");
        encerrada.setPacienteId("p1");
        encerrada.setQuartoId("q1");
        encerrada.setDataEntrada(LocalDate.now().minusDays(5));
        encerrada.setDataEfetivaAlta(LocalDate.now().minusDays(1));

        when(repository.findById("i1")).thenReturn(Optional.of(encerrada));

        assertThrows(RegraNegocioException.class, () -> service.darAlta("i1"));
        verify(quartoService, never()).liberar(any());
        verify(repository, never()).save(any());
    }

    @Test
    void deveManterHistoricoAposAlta() {
        Internacao encerrada = new Internacao();
        encerrada.setId("i1");
        encerrada.setPacienteId("p1");
        encerrada.setQuartoId("q1");
        encerrada.setDataEntrada(LocalDate.now().minusDays(3));
        encerrada.setDataEfetivaAlta(LocalDate.now().minusDays(1));

        when(pacienteService.buscar("p1")).thenReturn(paciente);
        when(repository.findByPacienteId("p1")).thenReturn(List.of(encerrada));
        when(quartoService.buscar("q1")).thenReturn(quarto);

        List<HistoricoInternacaoResponse> historico = service.listarHistoricoPorPaciente("p1");

        assertEquals(1, historico.size());
        HistoricoInternacaoResponse item = historico.get(0);
        assertEquals("i1", item.internacaoId());
        assertEquals(LocalDate.now().minusDays(3), item.dataEntrada());
        assertEquals(LocalDate.now().minusDays(1), item.dataSaida());
        assertEquals("101", item.numeroQuarto());
        verify(repository, never()).delete(any());
        verify(repository, never()).deleteById(any());
    }
}
