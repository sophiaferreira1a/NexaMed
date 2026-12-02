package br.pucminas.hospital.model;

import br.pucminas.hospital.exception.RegraNegocioException;
import br.pucminas.hospital.model.enums.TipoQuarto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class QuartoTest {

    private Quarto quarto;

    @BeforeEach
    void setUp() {
        quarto = new Quarto();
        quarto.setNumId("101");
        quarto.setCapacidadeMax(2);
        quarto.setTipo(TipoQuarto.ENFERMARIA);
        quarto.setOcupacaoAtual(0);
        quarto.atualizarSituacao();
    }

    @Test
    void deveIndicarVagaQuandoOcupacaoMenorQueCapacidade() {
        assertTrue(quarto.temVagaDisponivel());
        assertEquals(2, quarto.getVagasDisponiveis());
    }

    @Test
    void deveIndicarSemVagaQuandoQuartoCheio() {
        quarto.setOcupacaoAtual(2);
        quarto.atualizarSituacao();

        assertFalse(quarto.temVagaDisponivel());
        assertEquals(0, quarto.getVagasDisponiveis());
    }

    @Test
    void ocuparDeveAumentarOcupacaoAteCapacidade() {
        quarto.ocupar();

        assertEquals(1, quarto.getOcupacaoAtual());
        assertTrue(quarto.temVagaDisponivel());
    }

    @Test
    void ocuparDeveLancarExcecaoAoUltrapassarCapacidade() {
        quarto.ocupar();
        quarto.ocupar();

        RegraNegocioException ex = assertThrows(RegraNegocioException.class, quarto::ocupar);
        assertTrue(ex.getMessage().contains("101"));
        assertEquals(2, quarto.getOcupacaoAtual());
    }

    @Test
    void liberarDeveDiminuirOcupacaoENaoPermitirNegativa() {
        quarto.ocupar();
        quarto.liberar();

        assertEquals(0, quarto.getOcupacaoAtual());

        RegraNegocioException ex = assertThrows(RegraNegocioException.class, quarto::liberar);
        assertTrue(ex.getMessage().contains("101"));
    }
}
