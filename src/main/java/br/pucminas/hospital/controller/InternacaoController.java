package br.pucminas.hospital.controller;

import br.pucminas.hospital.dto.AltaRequest;
import br.pucminas.hospital.dto.HistoricoInternacaoResponse;
import br.pucminas.hospital.dto.InternacaoRequest;
import br.pucminas.hospital.dto.InternacaoResponse;
import br.pucminas.hospital.model.Internacao;
import br.pucminas.hospital.model.Quarto;
import br.pucminas.hospital.service.InternacaoService;
import br.pucminas.hospital.service.QuartoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Internações não são removidas (histórico): encerre com PUT /{id}/alta. */
@RestController
@RequestMapping("/internacoes")
public class InternacaoController {

    private final InternacaoService service;
    private final QuartoService quartoService;

    public InternacaoController(InternacaoService service, QuartoService quartoService) {
        this.service = service;
        this.quartoService = quartoService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public InternacaoResponse criar(@Valid @RequestBody InternacaoRequest request) {
        Internacao internacao = new Internacao();
        internacao.setPacienteId(request.pacienteId());
        internacao.setQuartoId(request.quartoId());
        internacao.setProfissionalId(request.profissionalId());
        internacao.setDataEntrada(request.dataEntrada());
        internacao.setDataPrevistaAlta(request.dataPrevistaAlta());
        internacao.setObservacoes(request.observacoes());
        return paraResponse(service.criar(internacao));
    }

    @GetMapping
    public List<InternacaoResponse> listar(@RequestParam(required = false) String pacienteId) {
        return service.listar(pacienteId).stream().map(this::paraResponse).toList();
    }

    @GetMapping("/{id}")
    public InternacaoResponse buscar(@PathVariable String id) {
        return paraResponse(service.buscar(id));
    }

    @PutMapping("/{id}")
    public InternacaoResponse atualizar(@PathVariable String id, @RequestBody br.pucminas.hospital.dto.AtualizarInternacaoRequest req) {
        return paraResponse(service.atualizar(id, req));
    }

    @PutMapping("/{id}/alta")
    public InternacaoResponse darAlta(@PathVariable String id, @RequestBody(required = false) AltaRequest req) {
        Internacao internacao = (req == null || req.data() == null)
                ? service.darAlta(id)
                : service.darAlta(id, req.data());
        return paraResponse(internacao);
    }

    @PatchMapping("/{id}/alta")
    public InternacaoResponse darAltaPatch(@PathVariable String id, @Valid @RequestBody AltaRequest req) {
        return paraResponse(service.darAlta(id, req.data()));
    }

    @GetMapping("/paciente/{pacienteId}")
    public List<HistoricoInternacaoResponse> historicoPorPaciente(@PathVariable String pacienteId) {
        return service.listarHistoricoPorPaciente(pacienteId);
    }

    @GetMapping("/quarto/{quartoId}")
    public List<HistoricoInternacaoResponse> historicoPorQuarto(@PathVariable String quartoId) {
        return service.listarHistoricoPorQuarto(quartoId);
    }

    private InternacaoResponse paraResponse(Internacao internacao) {
        String numeroQuarto = internacao.getQuartoId();
        try {
            Quarto quarto = quartoService.buscar(internacao.getQuartoId());
            numeroQuarto = quarto.getNumId();
        } catch (RuntimeException ignored) {
            // mantém identificador quando quarto não estiver disponível
        }
        return new InternacaoResponse(
                internacao.getId(),
                internacao.getPacienteId(),
                internacao.getProfissionalId(),
                internacao.getQuartoId(),
                numeroQuarto,
                internacao.getDataEntrada(),
                internacao.getDataPrevistaAlta(),
                internacao.getDataSaida(),
                internacao.getObservacoes(),
                internacao.isAtiva()
        );
    }
}
