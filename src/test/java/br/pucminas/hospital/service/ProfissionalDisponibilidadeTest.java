package br.pucminas.hospital.service;

import br.pucminas.hospital.model.ConRotina;
import br.pucminas.hospital.model.enums.SituacaoConsulta;
import br.pucminas.hospital.repository.AtendimentoRepository;
import br.pucminas.hospital.repository.InternacaoRepository;
import br.pucminas.hospital.repository.ProfissionalRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProfissionalDisponibilidadeTest {

    private static final LocalDate DATA = LocalDate.of(2026, 11, 20);
    private static final LocalTime HORA = LocalTime.of(14, 0);

    @Mock
    private ProfissionalRepository repository;
    @Mock
    private AtendimentoRepository atendimentoRepository;
    @Mock
    private InternacaoRepository internacaoRepository;

    @InjectMocks
    private ProfissionalService service;

    private ConRotina rotina(String id, SituacaoConsulta situacao) {
        ConRotina r = new ConRotina();
        r.setId(id);
        r.setSituacao(situacao);
        return r;
    }

    @Test
    void deveEstarLivreSemAtendimentosNoHorario() {
        when(atendimentoRepository.findByProfissionalIdAndDataAndHorario("p1", DATA, HORA)).thenReturn(List.of());
        assertTrue(service.estaDisponivel("p1", DATA, HORA, null));
    }

    @Test
    void deveEstarOcupadoComAtendimentoAgendadoNoHorario() {
        when(atendimentoRepository.findByProfissionalIdAndDataAndHorario("p1", DATA, HORA))
                .thenReturn(List.of(rotina("a1", SituacaoConsulta.AGENDADA)));
        assertFalse(service.estaDisponivel("p1", DATA, HORA, null));
    }

    @Test
    void deveEstarLivreQuandoAtendimentoFoiCancelado() {
        when(atendimentoRepository.findByProfissionalIdAndDataAndHorario("p1", DATA, HORA))
                .thenReturn(List.of(rotina("a1", SituacaoConsulta.CANCELADA)));
        assertTrue(service.estaDisponivel("p1", DATA, HORA, null));
    }

    @Test
    void deveIgnorarOProprioAtendimentoAoRemarcar() {
        when(atendimentoRepository.findByProfissionalIdAndDataAndHorario("p1", DATA, HORA))
                .thenReturn(List.of(rotina("a1", SituacaoConsulta.CONFIRMADA)));
        assertTrue(service.estaDisponivel("p1", DATA, HORA, "a1"));
    }
}
