package br.pucminas.hospital.controller;

import br.pucminas.hospital.service.IndicadoresService;
import br.pucminas.hospital.service.IndicadoresService.AtendimentosProfissional;
import br.pucminas.hospital.service.IndicadoresService.QuartosIndicador;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/indicadores")
public class IndicadoresController {

    private final IndicadoresService service;

    public IndicadoresController(IndicadoresService service) {
        this.service = service;
    }

    /** Ex.: /indicadores/consultas-realizadas?inicio=2026-11-01&fim=2026-11-30 (datas opcionais, extremos inclusos). */
    @GetMapping("/consultas-realizadas")
    public Map<String, Long> consultasRealizadas(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        return Map.of("total", service.consultasRealizadas(inicio, fim));
    }

    @GetMapping("/por-modalidade")
    public Map<String, Long> porModalidade() {
        return service.atendimentosPorModalidade();
    }

    @GetMapping("/quartos")
    public QuartosIndicador quartos() {
        return service.quartos();
    }

    @GetMapping("/por-profissional")
    public List<AtendimentosProfissional> porProfissional() {
        return service.atendimentosPorProfissional();
    }
}
