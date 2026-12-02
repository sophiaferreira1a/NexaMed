package br.pucminas.hospital.controller;

import br.pucminas.hospital.dto.QuartoRequest;
import br.pucminas.hospital.dto.QuartoResponse;
import br.pucminas.hospital.model.Quarto;
import br.pucminas.hospital.model.enums.TipoQuarto;
import br.pucminas.hospital.service.QuartoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/quartos")
public class QuartoController {

    private final QuartoService service;

    public QuartoController(QuartoService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public QuartoResponse criar(@Valid @RequestBody QuartoRequest request) {
        return paraResponse(service.criar(paraEntidade(request)));
    }

    /** Filtros opcionais: ?tipo=ENFERMARIA|APARTAMENTO|UTI&disponiveis=true */
    @GetMapping
    public List<QuartoResponse> listar(@RequestParam(required = false) TipoQuarto tipo,
                                       @RequestParam(defaultValue = "false") boolean disponiveis) {
        return service.listar(tipo, disponiveis).stream().map(this::paraResponse).toList();
    }

    @GetMapping("/disponiveis")
    public List<QuartoResponse> listarDisponiveis() {
        return service.listarQuartosDisponiveis().stream().map(this::paraResponse).toList();
    }

    @GetMapping("/{id}")
    public QuartoResponse buscar(@PathVariable String id) {
        return paraResponse(service.buscar(id));
    }

    @PutMapping("/{id}")
    public QuartoResponse atualizar(@PathVariable String id, @Valid @RequestBody QuartoRequest request) {
        return paraResponse(service.atualizar(id, paraEntidade(request)));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletar(@PathVariable String id) {
        service.deletar(id);
    }

    private Quarto paraEntidade(QuartoRequest request) {
        Quarto quarto = new Quarto();
        quarto.setNumId(request.numId());
        quarto.setAndar(request.andar());
        quarto.setCapacidadeMax(request.capacidadeMax());
        quarto.setTipo(request.tipo());
        return quarto;
    }

    private QuartoResponse paraResponse(Quarto quarto) {
        return new QuartoResponse(
                quarto.getId(),
                quarto.getNumId(),
                quarto.getAndar(),
                quarto.getCapacidadeMax(),
                quarto.getOcupacaoAtual(),
                quarto.getVagasDisponiveis(),
                quarto.getTipo(),
                quarto.getSituacao()
        );
    }
}
