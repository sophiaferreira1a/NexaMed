package br.pucminas.hospital.exception;

import br.pucminas.hospital.model.Internacao;
import br.pucminas.hospital.model.Paciente;
import br.pucminas.hospital.model.Quarto;
import br.pucminas.hospital.model.enums.TipoQuarto;
import br.pucminas.hospital.repository.InternacaoRepository;
import br.pucminas.hospital.service.InternacaoService;
import br.pucminas.hospital.service.PacienteService;
import br.pucminas.hospital.service.ProfissionalService;
import br.pucminas.hospital.service.QuartoService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class QuartoSemVagasExceptionTest {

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

    @Test
    void deveLancarQuartoSemVagasExceptionAoInternarEmQuartoLotado() {
        Paciente paciente = new Paciente();
        paciente.setId("p2");

        Quarto quarto = new Quarto();
        quarto.setId("q1");
        quarto.setNumId("101");
        quarto.setCapacidadeMax(1);
        quarto.setTipo(TipoQuarto.APARTAMENTO);
        quarto.setOcupacaoAtual(1); // última vaga já ocupada
        quarto.atualizarSituacao();

        when(pacienteService.buscar("p2")).thenReturn(paciente);
        when(quartoService.buscar("q1")).thenReturn(quarto);
        when(repository.existsByPacienteIdAndDataEfetivaAltaIsNull("p2")).thenReturn(false);

        QuartoSemVagasException ex = assertThrows(QuartoSemVagasException.class,
                () -> service.internar("p2", "q1")); // nova tentativa

        assertTrue(ex.getMessage().contains("101"));
        verify(quartoService, never()).ocupar(any());
        verify(repository, never()).save(any(Internacao.class));
    }
}
