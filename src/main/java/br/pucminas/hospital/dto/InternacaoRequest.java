package br.pucminas.hospital.dto;

import jakarta.validation.constraints.NotBlank;

import java.time.LocalDate;

public record InternacaoRequest(
        @NotBlank String pacienteId,
        @NotBlank String quartoId,
        String profissionalId,
        LocalDate dataEntrada,
        LocalDate dataPrevistaAlta,
        String observacoes
) {
}
