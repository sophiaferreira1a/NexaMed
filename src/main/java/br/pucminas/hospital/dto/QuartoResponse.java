package br.pucminas.hospital.dto;

import br.pucminas.hospital.model.enums.SituacaoQuarto;
import br.pucminas.hospital.model.enums.TipoQuarto;

public record QuartoResponse(
        String id,
        String numId,
        int andar,
        int capacidadeMax,
        int ocupacaoAtual,
        int vagasDisponiveis,
        TipoQuarto tipo,
        SituacaoQuarto situacao
) {
}
