package br.pucminas.hospital.service;

import br.pucminas.hospital.model.Quarto;
import br.pucminas.hospital.model.enums.TipoQuarto;
import br.pucminas.hospital.repository.QuartoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class QuartoServiceTest {

    @Mock
    private QuartoRepository repository;

    @InjectMocks
    private QuartoService service;

    private Quarto quartoComVaga;
    private Quarto quartoCheio;

    @BeforeEach
    void setUp() {
        quartoComVaga = new Quarto();
        quartoComVaga.setId("q1");
        quartoComVaga.setNumId("101");
        quartoComVaga.setCapacidadeMax(2);
        quartoComVaga.setOcupacaoAtual(1);
        quartoComVaga.setTipo(TipoQuarto.ENFERMARIA);
        quartoComVaga.atualizarSituacao();

        quartoCheio = new Quarto();
        quartoCheio.setId("q2");
        quartoCheio.setNumId("102");
        quartoCheio.setCapacidadeMax(1);
        quartoCheio.setOcupacaoAtual(1);
        quartoCheio.setTipo(TipoQuarto.APARTAMENTO);
        quartoCheio.atualizarSituacao();
    }

    @Test
    void listarQuartosDisponiveisDeveRetornarApenasQuartosComVaga() {
        when(repository.findAll()).thenReturn(List.of(quartoComVaga, quartoCheio));

        List<Quarto> disponiveis = service.listarQuartosDisponiveis();

        assertEquals(1, disponiveis.size());
        assertEquals("101", disponiveis.get(0).getNumId());
        assertTrue(disponiveis.stream().allMatch(Quarto::temVagaDisponivel));
        verify(repository).findAll();
    }

    @Test
    void listarQuartosDisponiveisDeveRetornarListaVaziaQuandoTodosCheios() {
        quartoComVaga.setOcupacaoAtual(2);
        quartoComVaga.atualizarSituacao();
        when(repository.findAll()).thenReturn(List.of(quartoComVaga, quartoCheio));

        List<Quarto> disponiveis = service.listarQuartosDisponiveis();

        assertTrue(disponiveis.isEmpty());
    }
}
