package br.pucminas.hospital.exception;

public class QuartoSemVagasException extends RuntimeException {
    public QuartoSemVagasException(String identificadorQuarto) {
        super("O quarto " + identificadorQuarto + " não possui vagas disponíveis para internação.");
    }
}
