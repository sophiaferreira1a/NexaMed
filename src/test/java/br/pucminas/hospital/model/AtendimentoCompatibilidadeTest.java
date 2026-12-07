package br.pucminas.hospital.model;

import br.pucminas.hospital.exception.ProfissionalIncompativelException;
import br.pucminas.hospital.exception.RegraNegocioException;
import br.pucminas.hospital.model.enums.Especialidade;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AtendimentoCompatibilidadeTest {

    private final ClinicoGeral clinico = new ClinicoGeral();
    private final Cirurgiao cirurgiao = new Cirurgiao();

    private Especialista especialista(Especialidade area) {
        Especialista e = new Especialista();
        e.setEspecialidade(area);
        return e;
    }

    private ConRotina rotina() {
        ConRotina r = new ConRotina();
        r.setMotivo("Check-up");
        return r;
    }

    private ConEspecializada especializada(Especialidade area) {
        ConEspecializada e = new ConEspecializada();
        e.setEspecialidade(area);
        return e;
    }

    private ProCirurgico cirurgia(String sala) {
        ProCirurgico p = new ProCirurgico();
        p.setDescricaoProcedimento("Apendicectomia");
        p.setTipoCirurgia("Eletiva");
        p.setSalaCirurgica(sala);
        return p;
    }

    @Test
    void deveAceitarConsultaDeRotinaComClinicoGeral() {
        assertDoesNotThrow(() -> rotina().validarCondicoes(clinico));
    }

    @Test
    void deveRecusarConsultaDeRotinaComEspecialista() {
        assertThrows(ProfissionalIncompativelException.class,
                () -> rotina().validarCondicoes(especialista(Especialidade.CARDIOLOGIA)));
    }

    @Test
    void deveAceitarEspecializadaComEspecialistaDaMesmaArea() {
        assertDoesNotThrow(() -> especializada(Especialidade.CARDIOLOGIA)
                .validarCondicoes(especialista(Especialidade.CARDIOLOGIA)));
    }

    @Test
    void deveRecusarEspecializadaComEspecialistaDeOutraArea() {
        ProfissionalIncompativelException ex = assertThrows(ProfissionalIncompativelException.class,
                () -> especializada(Especialidade.CARDIOLOGIA).validarCondicoes(especialista(Especialidade.ORTOPEDIA)));
        assertTrue(ex.getMessage().contains("CARDIOLOGIA"));
    }

    @Test
    void deveRecusarEspecializadaComClinicoGeral() {
        assertThrows(ProfissionalIncompativelException.class,
                () -> especializada(Especialidade.NEUROLOGIA).validarCondicoes(clinico));
    }

    @Test
    void deveRecusarCirurgiaComProfissionalNaoHabilitado() {
        assertThrows(ProfissionalIncompativelException.class,
                () -> cirurgia("SALA-1").validarCondicoes(clinico));
    }

    @Test
    void deveAceitarCirurgiaComCirurgiaoEComSala() {
        assertDoesNotThrow(() -> cirurgia("SALA-1").validarCondicoes(cirurgiao));
    }

    @Test
    void deveExigirSalaCirurgica() {
        RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                () -> cirurgia(null).validarCondicoes(cirurgiao));
        assertTrue(ex.getMessage().contains("sala cirúrgica"));
    }
}
