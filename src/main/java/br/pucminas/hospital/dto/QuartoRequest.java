package br.pucminas.hospital.dto;

import br.pucminas.hospital.model.enums.TipoQuarto;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record QuartoRequest(
        @NotBlank String numId,
        int andar,
        @Min(1) int capacidadeMax,
        @NotNull TipoQuarto tipo
) {
}
