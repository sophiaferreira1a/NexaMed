package br.pucminas.hospital.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<Map<String, Object>> naoEncontrado(RecursoNaoEncontradoException e) {
        return resposta(HttpStatus.NOT_FOUND, "RECURSO_NAO_ENCONTRADO", e.getMessage());
    }

    @ExceptionHandler(RegraNegocioException.class)
    public ResponseEntity<Map<String, Object>> regraNegocio(RegraNegocioException e) {
        return resposta(HttpStatus.UNPROCESSABLE_ENTITY, "REGRA_NEGOCIO", e.getMessage());
    }

    @ExceptionHandler(AtendimentoIndisponivelException.class)
    public ResponseEntity<Map<String, Object>> atendimentoIndisponivel(AtendimentoIndisponivelException e) {
        return resposta(HttpStatus.UNPROCESSABLE_ENTITY, "ATENDIMENTO_INDISPONIVEL", e.getMessage());
    }

    @ExceptionHandler(ProfissionalIncompativelException.class)
    public ResponseEntity<Map<String, Object>> profissionalIncompativel(ProfissionalIncompativelException e) {
        return resposta(HttpStatus.UNPROCESSABLE_ENTITY, "PROFISSIONAL_INCOMPATIVEL", e.getMessage());
    }

    @ExceptionHandler(RequisicaoInvalidaException.class)
    public ResponseEntity<Map<String, Object>> requisicaoInvalida(RequisicaoInvalidaException e) {
        return resposta(HttpStatus.BAD_REQUEST, "REQUISICAO_INVALIDA", e.getMessage());
    }

    @ExceptionHandler(QuartoSemVagasException.class)
    public ResponseEntity<Map<String, Object>> quartoSemVagas(QuartoSemVagasException e) {
        return resposta(HttpStatus.CONFLICT, "QUARTO_SEM_VAGAS", e.getMessage());
    }

    @ExceptionHandler(InternacaoAtivaException.class)
    public ResponseEntity<Map<String, Object>> internacaoAtiva(InternacaoAtivaException e) {
        return resposta(HttpStatus.CONFLICT, "INTERNACAO_ATIVA", e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> validacao(MethodArgumentNotValidException e) {
        String msg = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return resposta(HttpStatus.BAD_REQUEST, "VALIDACAO", msg);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> jsonInvalido(HttpMessageNotReadableException e) {
        return resposta(HttpStatus.BAD_REQUEST, "JSON_INVALIDO",
                "JSON inválido. Confira o campo \"tipo\", enums e formatos de data (AAAA-MM-DD) e hora (HH:mm).");
    }

    private ResponseEntity<Map<String, Object>> resposta(HttpStatus status, String erro, String mensagem) {
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("timestamp", LocalDateTime.now().toString());
        corpo.put("status", status.value());
        corpo.put("erro", erro);
        corpo.put("mensagem", mensagem);
        return ResponseEntity.status(status).body(corpo);
    }
}
