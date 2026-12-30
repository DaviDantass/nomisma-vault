package com.davidantasdev.nomismavault.shared;

import jakarta.validation.ConstraintViolationException;
import java.sql.SQLException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Traduz exceções para {@link ProblemDetail} (RFC 9457).
 *
 * <p>Só o que é realmente inesperado vira 500; a causa vai para o log, nunca para o cliente.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  private static final String UNIQUE_VIOLATION = "23505";
  private static final String FOREIGN_KEY_VIOLATION = "23503";
  private static final String DATA_EXCEPTION_CLASS = "22";

  public record InvalidField(String field, String message) {}

  @ExceptionHandler(AuthenticationException.class)
  ProblemDetail handleAuthentication(AuthenticationException ex) {
    return problem(
        HttpStatus.UNAUTHORIZED,
        ex instanceof BadCredentialsException
            ? "Email ou senha inválidos"
            : "Autenticação necessária");
  }

  @ExceptionHandler(AccessDeniedException.class)
  ProblemDetail handleAccessDenied(AccessDeniedException ex) {
    return problem(HttpStatus.FORBIDDEN, "Acesso negado");
  }

  @ExceptionHandler({ResourceNotFoundException.class, MarketDataNotFoundException.class})
  ProblemDetail handleNotFound(RuntimeException ex) {
    return problem(HttpStatus.NOT_FOUND, ex.getMessage());
  }

  @ExceptionHandler(TooManyAttemptsException.class)
  ResponseEntity<ProblemDetail> handleTooManyAttempts(TooManyAttemptsException ex) {
    return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
        .header(HttpHeaders.RETRY_AFTER, String.valueOf(ex.getRetryAfter().toSeconds()))
        .body(problem(HttpStatus.TOO_MANY_REQUESTS, ex.getMessage()));
  }

  @ExceptionHandler(ConflictException.class)
  ProblemDetail handleConflict(ConflictException ex) {
    return problem(HttpStatus.CONFLICT, ex.getMessage());
  }

  @ExceptionHandler(BusinessException.class)
  ProblemDetail handleBusiness(BusinessException ex) {
    return problem(HttpStatus.BAD_REQUEST, ex.getMessage());
  }

  /** O limite atingido é o nosso com o provedor, não o do cliente; por isso não é 429. */
  @ExceptionHandler({MarketDataUnavailableException.class, MarketDataRateLimitException.class})
  ProblemDetail handleProviderFailure(RuntimeException ex) {
    return problem(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage());
  }

  @ExceptionHandler(PropertyReferenceException.class)
  ProblemDetail handleUnknownSort(PropertyReferenceException ex) {
    return problem(HttpStatus.BAD_REQUEST, "Campo de ordenação inválido");
  }

  @ExceptionHandler(ConstraintViolationException.class)
  ProblemDetail handleConstraintViolation(ConstraintViolationException ex) {
    return invalidFields(
        ex.getConstraintViolations().stream()
            .map(
                violation -> {
                  String path = violation.getPropertyPath().toString();
                  return new InvalidField(
                      path.substring(path.lastIndexOf('.') + 1), violation.getMessage());
                })
            .toList());
  }

  /** Última defesa: duas requisições simultâneas podem passar pela mesma verificação prévia. */
  @ExceptionHandler(DataIntegrityViolationException.class)
  ProblemDetail handleDataIntegrity(DataIntegrityViolationException ex) {
    String state =
        ex.getMostSpecificCause() instanceof SQLException sql && sql.getSQLState() != null
            ? sql.getSQLState()
            : "";
    if (state.equals(UNIQUE_VIOLATION) || state.equals(FOREIGN_KEY_VIOLATION)) {
      return problem(HttpStatus.CONFLICT, "A operação conflita com dados existentes");
    }
    if (state.startsWith(DATA_EXCEPTION_CLASS)) {
      return problem(HttpStatus.BAD_REQUEST, "Valor fora do limite permitido");
    }
    return handleUnexpected(ex);
  }

  @ExceptionHandler(Exception.class)
  ProblemDetail handleUnexpected(Exception ex) {
    log.error("Unexpected error", ex);
    return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno do servidor");
  }

  @Override
  protected ResponseEntity<Object> handleMethodArgumentNotValid(
      MethodArgumentNotValidException ex,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    ProblemDetail body =
        invalidFields(
            ex.getBindingResult().getFieldErrors().stream()
                .map(error -> new InvalidField(error.getField(), error.getDefaultMessage()))
                .toList());
    return new ResponseEntity<>(body, headers, status);
  }

  /** Erros do próprio Spring MVC: JSON malformado, tipo errado, rota ou método inexistente. */
  @Override
  protected ResponseEntity<Object> handleExceptionInternal(
      Exception ex, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
    if (status.is5xxServerError()) {
      log.error("Unexpected error", ex);
    }
    String detail =
        switch (status.value()) {
          case 400 -> "Requisição malformada ou parâmetro inválido";
          case 404 -> "Rota não encontrada";
          case 405 -> "Método não permitido nesta rota";
          case 406, 415 -> "Formato não suportado; use application/json";
          default -> status.is5xxServerError() ? "Erro interno do servidor" : "Requisição inválida";
        };
    return new ResponseEntity<>(problem(status, detail), headers, status);
  }

  private static ProblemDetail invalidFields(List<InvalidField> fields) {
    ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "Erro de validação");
    problem.setProperty("fieldErrors", fields);
    return problem;
  }

  private static ProblemDetail problem(HttpStatusCode status, String detail) {
    return ProblemDetail.forStatusAndDetail(status, detail);
  }
}
