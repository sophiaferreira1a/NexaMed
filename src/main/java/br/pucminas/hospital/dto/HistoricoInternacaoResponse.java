package br.pucminas.hospital.dto;

import java.time.LocalDate;

public record HistoricoInternacaoResponse(
        String internacaoId,
        String pacienteId,
        String quartoId,
        String numeroQuarto,
        LocalDate dataEntrada,
        LocalDate dataSaida
) {
}
