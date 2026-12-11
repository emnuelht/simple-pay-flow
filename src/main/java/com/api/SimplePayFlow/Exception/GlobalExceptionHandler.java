package com.api.SimplePayFlow.Exception;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.api.SimplePayFlow.Records.ErrorRes;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // Erros da aplicação: 404, 409, 422
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorRes> handleApi(ApiException ex, HttpServletRequest req) {
        return build(ex.getStatus(), ex.getMessage(), ex.getDetails(), req);
    }

    // @Valid falhou no corpo da requisição
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorRes> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest req) {
        List<String> details = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .toList();

        return build(HttpStatus.BAD_REQUEST, "Dados inválidos", details, req);
    }

    // JSON mal formatado ou com tipo errado
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorRes> handleUnreadable(HttpMessageNotReadableException ex, HttpServletRequest req) {
        return build(HttpStatus.BAD_REQUEST, "Corpo da requisição inválido", List.of(), req);
    }

    // Duas requisições alteraram o mesmo registro ao mesmo tempo (@Version)
    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<ErrorRes> handleConcurrency(OptimisticLockingFailureException ex, HttpServletRequest req) {
        return build(HttpStatus.CONFLICT, "O registro foi alterado por outra requisição, tente novamente", List.of(), req);
    }

    // Qualquer outra coisa
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorRes> handleGeneric(Exception ex, HttpServletRequest req) {
        // Erros do próprio Spring (rota inexistente, método HTTP errado...) já sabem o seu status
        if (ex instanceof ErrorResponse springError) {
            HttpStatusCode status = springError.getStatusCode();
            return build(status, springError.getBody().getDetail(), List.of(), req);
        }

        log.error("Erro inesperado em {} {}", req.getMethod(), req.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno no servidor", List.of(), req);
    }

    private ResponseEntity<ErrorRes> build(HttpStatusCode status, String message, List<String> details,
            HttpServletRequest req) {
        HttpStatus resolved = HttpStatus.resolve(status.value());
        String error = resolved != null ? resolved.getReasonPhrase() : "Error";

        ErrorRes body = new ErrorRes(
                LocalDateTime.now(),
                status.value(),
                error,
                message,
                details,
                req.getRequestURI());

        return ResponseEntity.status(status).body(body);
    }
}