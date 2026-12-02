package br.pucminas.hospital.controller;

import br.pucminas.hospital.exception.GlobalExceptionHandler;
import br.pucminas.hospital.exception.QuartoSemVagasException;
import br.pucminas.hospital.service.InternacaoService;
import br.pucminas.hospital.service.QuartoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(InternacaoController.class)
@Import(GlobalExceptionHandler.class)
class InternacaoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private InternacaoService internacaoService;

    @MockBean
    private QuartoService quartoService;

    @Test
    void deveRetornar409QuandoQuartoSemVagas() throws Exception {
        when(internacaoService.criar(any())).thenThrow(new QuartoSemVagasException("101"));

        mockMvc.perform(post("/internacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "pacienteId": "p1",
                                  "quartoId": "q1"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.erro").value("QUARTO_SEM_VAGAS"))
                .andExpect(jsonPath("$.mensagem").value("O quarto 101 não possui vagas disponíveis para internação."));
    }
}
