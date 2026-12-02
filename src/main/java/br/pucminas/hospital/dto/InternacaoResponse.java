package br.pucminas.hospital.dto;

import java.time.LocalDate;

public record InternacaoResponse(
        String id,
        String pacienteId,
        String profissionalId,
        String quartoId,
        String numeroQuarto,
        LocalDate dataEntrada,
        LocalDate dataPrevistaAlta,
        LocalDate dataSaida,
        String observacoes,
        boolean ativa
) {
}
