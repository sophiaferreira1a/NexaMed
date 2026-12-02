package br.pucminas.hospital.exception;

public class InternacaoAtivaException extends RuntimeException {
    public InternacaoAtivaException(String pacienteId) {
        super("O paciente " + pacienteId + " já possui uma internação ativa.");
    }
}
