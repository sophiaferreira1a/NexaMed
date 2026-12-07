package br.pucminas.hospital.exception;

public class ProfissionalIncompativelException extends RegraNegocioException {
    public ProfissionalIncompativelException(String mensagem) {
        super(mensagem);
    }
}