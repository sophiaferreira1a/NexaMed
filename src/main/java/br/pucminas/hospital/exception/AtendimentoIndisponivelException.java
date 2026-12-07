package br.pucminas.hospital.exception;

public class AtendimentoIndisponivelException extends RegraNegocioException {
    public AtendimentoIndisponivelException(String mensagem) {
        super(mensagem);
    }
}
