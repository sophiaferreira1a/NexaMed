package br.pucminas.hospital.model;

import br.pucminas.hospital.exception.RegraNegocioException;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;

@Getter
@Setter
@Document(collection = "internacoes")
public class Internacao {
    @Id
    private String id;
    /** Referência ao paciente (equivalente MongoDB ao relacionamento ManyToOne). */
    @NotBlank
    private String pacienteId;
    @NotBlank
    private String profissionalId;
    /** Referência ao quarto (equivalente MongoDB ao relacionamento ManyToOne). */
    @NotBlank
    private String quartoId;
    private LocalDate dataEntrada;
    private LocalDate dataPrevistaAlta;
    /** Data de saída/alta efetiva; nula enquanto a internação estiver ativa. */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private LocalDate dataEfetivaAlta;
    private String observacoes;

    /** Alias de domínio para a data de saída da internação. */
    @JsonProperty(value = "dataSaida", access = JsonProperty.Access.READ_ONLY)
    public LocalDate getDataSaida() {
        return dataEfetivaAlta;
    }

    public boolean isAtiva() {
        return dataEfetivaAlta == null;
    }

    /** Alias mantido para compatibilidade com código existente. */
    public boolean ativa() {
        return isAtiva();
    }

    public void darAlta(LocalDate data) {
        if (!isAtiva()) {
            throw new RegraNegocioException("Esta internação já recebeu alta.");
        }
        if (data.isBefore(dataEntrada)) {
            throw new RegraNegocioException("A data de alta não pode ser anterior à data de entrada.");
        }
        dataEfetivaAlta = data;
    }
}
