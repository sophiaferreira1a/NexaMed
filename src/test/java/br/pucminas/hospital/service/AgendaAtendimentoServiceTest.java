package br.pucminas.hospital.service;

import br.pucminas.hospital.exception.AtendimentoIndisponivelException;
import br.pucminas.hospital.exception.ProfissionalIncompativelException;
import br.pucminas.hospital.exception.RegraNegocioException;
import br.pucminas.hospital.model.Atendimento;
import br.pucminas.hospital.model.Cirurgiao;
import br.pucminas.hospital.model.ClinicoGeral;
import br.pucminas.hospital.model.ConEspecializada;
import br.pucminas.hospital.model.ConRotina;
import br.pucminas.hospital.model.Especialista;
import br.pucminas.hospital.model.ProCirurgico;
import br.pucminas.hospital.model.enums.Especialidade;
import br.pucminas.hospital.model.enums.SituacaoConsulta;
import br.pucminas.hospital.model.enums.SituacaoProcedimento;
import br.pucminas.hospital.repository.AtendimentoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AgendaAtendimentoServiceTest {

    private static final LocalDate DATA = LocalDate.of(2026, 11, 20);
    private static final LocalTime HORA = LocalTime.of(14, 0);

    @Mock
    private AtendimentoRepository repository;
    @Mock
    private PacienteService pacienteService;
    @Mock
    private ProfissionalService profissionalService;

    @InjectMocks
    private AtendimentoService service;

    private ClinicoGeral clinico;
    private Cirurgiao cirurgiao;
    private Especialista cardiologista;

    @BeforeEach
    void setUp() {
        clinico = new ClinicoGeral();
        clinico.setId("clinico-1");
        cirurgiao = new Cirurgiao();
        cirurgiao.setId("cirurgiao-1");
        cardiologista = new Especialista();
        cardiologista.setId("esp-1");
        cardiologista.setEspecialidade(Especialidade.CARDIOLOGIA);

        lenient().when(profissionalService.buscar("clinico-1")).thenReturn(clinico);
        lenient().when(profissionalService.buscar("cirurgiao-1")).thenReturn(cirurgiao);
        lenient().when(profissionalService.buscar("esp-1")).thenReturn(cardiologista);
        lenient().when(profissionalService.estaDisponivel(anyString(), any(), any(), any())).thenReturn(true);
        lenient().when(repository.findByPacienteIdAndDataAndHorario(anyString(), any(), any())).thenReturn(List.of());
        lenient().when(repository.buscarPorSalaNoHorario(anyString(), any(), any())).thenReturn(List.of());
        lenient().when(repository.save(any(Atendimento.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private ConRotina rotina(String pacienteId) {
        ConRotina r = new ConRotina();
        r.setPacienteId(pacienteId);
        r.setProfissionalId("clinico-1");
        r.setData(DATA);
        r.setHorario(HORA);
        r.setMotivo("Check-up");
        return r;
    }

    private ProCirurgico cirurgia(String pacienteId, String sala) {
        ProCirurgico p = new ProCirurgico();
        p.setPacienteId(pacienteId);
        p.setData(DATA);
        p.setHorario(HORA);
        p.setDescricaoProcedimento("Apendicectomia");
        p.setTipoCirurgia("Eletiva");
        p.setSalaCirurgica(sala);
        return p;
    }

    @Test
    void deveImpedirDoisAtendimentosDoProfissionalNoMesmoHorario() {
        when(profissionalService.estaDisponivel(eq("clinico-1"), eq(DATA), eq(HORA), any())).thenReturn(false);

        AtendimentoIndisponivelException ex = assertThrows(AtendimentoIndisponivelException.class,
                () -> service.criarConsulta(rotina("pac-1")));

        assertTrue(ex.getMessage().contains("profissional"));
        verify(repository, never()).save(any());
    }

    @Test
    void deveImpedirPacienteComAtendimentoSimultaneo() {
        ConRotina outro = rotina("pac-1");
        outro.setId("a-outro");
        outro.setProfissionalId("esp-1");
        when(repository.findByPacienteIdAndDataAndHorario("pac-1", DATA, HORA)).thenReturn(List.of(outro));

        AtendimentoIndisponivelException ex = assertThrows(AtendimentoIndisponivelException.class,
                () -> service.criarConsulta(rotina("pac-1")));

        assertTrue(ex.getMessage().contains("paciente"));
        verify(repository, never()).save(any());
    }

    @Test
    void deveLiberarHorarioDoPacienteQuandoAtendimentoAnteriorFoiCancelado() {
        ConRotina cancelado = rotina("pac-1");
        cancelado.setId("a-cancelado");
        cancelado.setSituacao(SituacaoConsulta.CANCELADA);
        when(repository.findByPacienteIdAndDataAndHorario("pac-1", DATA, HORA)).thenReturn(List.of(cancelado));

        assertDoesNotThrow(() -> service.criarConsulta(rotina("pac-1")));
        verify(repository).save(any(ConRotina.class));
    }

    @Test
    void deveImpedirCirurgiaComSalaJaReservada() {
        ProCirurgico ocupada = cirurgia("pac-2", "SALA-2");
        ocupada.setId("a-sala");
        when(repository.buscarPorSalaNoHorario("SALA-2", DATA, HORA)).thenReturn(List.of(ocupada));

        AtendimentoIndisponivelException ex = assertThrows(AtendimentoIndisponivelException.class,
                () -> service.criarProcedimento("cirurgiao-1", cirurgia("pac-1", "SALA-2")));

        assertTrue(ex.getMessage().contains("SALA-2"));
        verify(repository, never()).save(any());
    }

    @Test
    void deveLiberarSalaQuandoProcedimentoAnteriorFoiCancelado() {
        ProCirurgico cancelada = cirurgia("pac-2", "SALA-2");
        cancelada.setId("a-sala");
        cancelada.setSituacao(SituacaoProcedimento.CANCELADO);
        when(repository.buscarPorSalaNoHorario("SALA-2", DATA, HORA)).thenReturn(List.of(cancelada));

        assertDoesNotThrow(() -> service.criarProcedimento("cirurgiao-1", cirurgia("pac-1", "SALA-2")));
        verify(repository).save(any(ProCirurgico.class));
    }

    @Test
    void deveRecusarCirurgiaComProfissionalNaoHabilitado() {
        ProCirurgico c = cirurgia("pac-1", "SALA-1");
        assertThrows(ProfissionalIncompativelException.class,
                () -> service.criarProcedimento("clinico-1", c));
        verify(repository, never()).save(any());
    }

    @Test
    void deveExigirSalaParaCirurgia() {
        RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                () -> service.criarProcedimento("cirurgiao-1", cirurgia("pac-1", null)));
        assertTrue(ex.getMessage().contains("sala cirúrgica"));
    }

    @Test
    void deveRecusarEspecializadaComEspecialistaDeOutraArea() {
        ConEspecializada ortopedia = new ConEspecializada();
        ortopedia.setPacienteId("pac-1");
        ortopedia.setProfissionalId("esp-1");
        ortopedia.setEspecialidade(Especialidade.ORTOPEDIA);
        ortopedia.setData(DATA);
        ortopedia.setHorario(HORA);

        assertThrows(ProfissionalIncompativelException.class, () -> service.criarConsulta(ortopedia));
        verify(repository, never()).save(any());
    }
}
