package com.koda.kodaticket.exception;

import java.io.UncheckedIOException;
import java.util.stream.Collectors;

import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import com.koda.kodaticket.category.exception.InvalidCategoryRequestException;
import com.koda.kodaticket.common.filter.CorrelationIdFilter;
import com.koda.kodaticket.storage.exception.AttachmentException;
import com.koda.kodaticket.ticket.exception.InvalidTicketRequestException;
import com.koda.kodaticket.ticket.exception.TicketNotFoundException;
import com.koda.kodaticket.ticket.exception.TicketRuleViolationException;

import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class GlobalExceptionHandler {

  // Attachment Validation
  @ExceptionHandler(AttachmentException.class)
  public ResponseEntity<ProblemDetail> handleAttachment(AttachmentException e) {
    return problem(e.getStatus(), e.getMessage());
  }

  // Resource Not Found (Ticket / Category / Entity JPA)
  @ExceptionHandler({ TicketNotFoundException.class, EntityNotFoundException.class })
  public ResponseEntity<ProblemDetail> handleNotFound(RuntimeException e) {
    return problem(HttpStatus.NOT_FOUND, e.getMessage());
  }

  // Invalid Request (Ticket / Category / Argumen tidak valid)
  @ExceptionHandler({
      InvalidTicketRequestException.class,
      InvalidCategoryRequestException.class,
      IllegalArgumentException.class
  })
  public ResponseEntity<ProblemDetail> handleInvalidRequest(RuntimeException e) {
    return problem(HttpStatus.BAD_REQUEST, e.getMessage());
  }

  // Bean Validation (@Valid)
  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ProblemDetail> handleValidation(MethodArgumentNotValidException e) {
    String message = e.getBindingResult().getFieldErrors().stream()
        .map(err -> err.getField() + ": " + err.getDefaultMessage())
        .collect(Collectors.joining("; "));
    return problem(HttpStatus.BAD_REQUEST, message);
  }

  // JSON / Enum Parsing Error (misal nilai priority atau status tidak valid)
  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<ProblemDetail> handleUnreadableMessage(HttpMessageNotReadableException e) {
    return problem(HttpStatus.BAD_REQUEST, "Format request JSON atau nilai enum tidak valid");
  }

  // Business rule validation
  @ExceptionHandler(TicketRuleViolationException.class)
  public ResponseEntity<ProblemDetail> handleBusinessRule(TicketRuleViolationException e) {
    return problem(HttpStatus.valueOf(422), e.getMessage());
  }

  // Conflict state (misal Category masih dipakai oleh Ticket saat DELETE)
  @ExceptionHandler(IllegalStateException.class)
  public ResponseEntity<ProblemDetail> handleIllegalState(IllegalStateException e, HttpServletRequest request) {
    log.warn("Conflict pada {} {}: {}", request.getMethod(), request.getRequestURI(), e.getMessage());
    return problem(HttpStatus.CONFLICT, "Data Conflict", e.getMessage());
  }

  // Database constraint conflict (FK / Unique constraint)
  @ExceptionHandler(DataIntegrityViolationException.class)
  public ResponseEntity<ProblemDetail> handleDataIntegrity(
      DataIntegrityViolationException e,
      HttpServletRequest request) {
    log.warn("Database integrity violation pada {} {}: {}", request.getMethod(), request.getRequestURI(),
        e.getMessage());
    return problem(
        HttpStatus.CONFLICT,
        "Data Conflict",
        "Operasi ditolak karena data masih terhubung atau melanggar batasan integritas database");
  }

  // Maximum upload size
  @ExceptionHandler(MaxUploadSizeExceededException.class)
  public ResponseEntity<ProblemDetail> handleUploadSize(MaxUploadSizeExceededException e) {
    return problem(HttpStatus.CONTENT_TOO_LARGE, "Upload exceeds the allowed size");
  }

  // Missing multipart file
  @ExceptionHandler(MissingServletRequestPartException.class)
  public ResponseEntity<ProblemDetail> handleMissingPart(MissingServletRequestPartException e) {
    return problem(HttpStatus.BAD_REQUEST, "Required multipart part is missing");
  }

  // File system error
  @ExceptionHandler(UncheckedIOException.class)
  public ResponseEntity<ProblemDetail> handleStorageError(UncheckedIOException e) {
    log.error("File processing I/O failure", e);
    return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Unable to process file");
  }

  // =================================
  private ResponseEntity<ProblemDetail> problem(HttpStatus status, String message) {
    return problem(status, null, message);
  }

  private ResponseEntity<ProblemDetail> problem(HttpStatus status, String title, String message) {
    ProblemDetail detail = ProblemDetail.forStatusAndDetail(status, message);
    if (title != null) {
      detail.setTitle(title);
    }

    String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
    if (correlationId != null) {
      detail.setProperty("correlationId", correlationId);
    }

    return ResponseEntity
        .status(status)
        .contentType(MediaType.APPLICATION_PROBLEM_JSON)
        .body(detail);
  }
}