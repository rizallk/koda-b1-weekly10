package com.koda.kodadesk.exception;

import java.net.URI;
import java.time.OffsetDateTime;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import com.koda.kodadesk.category.exception.CategoryNotFoundException;
import com.koda.kodadesk.category.exception.CategoryRuleViolationException;
import com.koda.kodadesk.category.exception.InvalidCategoryRequestException;
import com.koda.kodadesk.storage.exception.AttachmentException;
import com.koda.kodadesk.storage.exception.AttachmentNotFoundException;
import com.koda.kodadesk.team.exception.InvalidSupportTeamRequestException;
import com.koda.kodadesk.team.exception.SupportTeamNotFoundException;
import com.koda.kodadesk.team.exception.SupportTeamRuleViolationException;
import com.koda.kodadesk.ticket.comment.exception.TicketCommentNotFoundException;
import com.koda.kodadesk.ticket.comment.exception.TicketCommentRuleViolationException;
import com.koda.kodadesk.ticket.exception.InvalidTicketRequestException;
import com.koda.kodadesk.ticket.exception.TicketNotFoundException;
import com.koda.kodadesk.ticket.exception.TicketRuleViolationException;
import com.koda.kodadesk.user.exception.InvalidUserRequestException;
import com.koda.kodadesk.user.exception.UserNotFoundException;
import com.koda.kodadesk.user.exception.UserRuleViolationException;

import jakarta.persistence.OptimisticLockException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;

@RestControllerAdvice
public class GlobalExceptionHandler {

  @ExceptionHandler({
      TicketNotFoundException.class,
      TicketCommentNotFoundException.class,
      AttachmentNotFoundException.class,
      CategoryNotFoundException.class,
      SupportTeamNotFoundException.class,
      UserNotFoundException.class
  })
  public ProblemDetail handleNotFound(RuntimeException ex, HttpServletRequest request) {
    return buildProblem(HttpStatus.NOT_FOUND, "Resource Not Found", ex.getMessage(), request);
  }

  @ExceptionHandler({
      TicketRuleViolationException.class,
      TicketCommentRuleViolationException.class,
      InvalidTicketRequestException.class,
      InvalidCategoryRequestException.class,
      InvalidSupportTeamRequestException.class,
      InvalidUserRequestException.class,
      HttpMessageNotReadableException.class,
      MethodArgumentTypeMismatchException.class,
      MissingServletRequestParameterException.class
  })
  public ProblemDetail handleBadRequest(Exception ex, HttpServletRequest request) {
    String message = (ex instanceof HttpMessageNotReadableException)
        ? "Format JSON atau nilai field pada request body tidak valid."
        : ex.getMessage();
    return buildProblem(HttpStatus.BAD_REQUEST, "Bad Request", message, request);
  }

  @ExceptionHandler(AttachmentException.class)
  public ProblemDetail handleAttachmentException(AttachmentException ex, HttpServletRequest request) {
    HttpStatus status = ex.getStatus() != null ? ex.getStatus() : HttpStatus.BAD_REQUEST;
    return buildProblem(status, status.getReasonPhrase(), ex.getMessage(), request);
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ProblemDetail handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
    String details = ex.getBindingResult().getFieldErrors().stream()
        .map(err -> err.getField() + ": " + err.getDefaultMessage())
        .collect(Collectors.joining("; "));
    return buildProblem(HttpStatus.BAD_REQUEST, "Validation Failed", details, request);
  }

  @ExceptionHandler(ConstraintViolationException.class)
  public ProblemDetail handleConstraintViolation(ConstraintViolationException ex, HttpServletRequest request) {
    return buildProblem(HttpStatus.BAD_REQUEST, "Constraint Violation", ex.getMessage(), request);
  }

  @ExceptionHandler(MaxUploadSizeExceededException.class)
  public ProblemDetail handleMaxUploadSize(MaxUploadSizeExceededException ex, HttpServletRequest request) {
    return buildProblem(HttpStatus.CONTENT_TOO_LARGE, "File Too Large",
        "Ukuran file melebihi batas maksimal yang diizinkan", request);
  }

  @ExceptionHandler(AuthenticationException.class)
  public ProblemDetail handleUnauthorized(AuthenticationException ex, HttpServletRequest request) {
    return buildProblem(HttpStatus.UNAUTHORIZED, "Unauthorized", ex.getMessage(), request);
  }

  @ExceptionHandler(AccessDeniedException.class)
  public ProblemDetail handleForbidden(AccessDeniedException ex, HttpServletRequest request) {
    return buildProblem(HttpStatus.FORBIDDEN, "Access Denied", ex.getMessage(), request);
  }

  @ExceptionHandler({
      OptimisticLockingFailureException.class,
      OptimisticLockException.class,
      CategoryRuleViolationException.class,
      SupportTeamRuleViolationException.class,
      UserRuleViolationException.class,
  })
  public ProblemDetail handleConflict(Exception ex, HttpServletRequest request) {
    String message = (ex instanceof OptimisticLockingFailureException || ex instanceof OptimisticLockException)
        ? "Data telah dimodifikasi oleh transaksi lain. Muat ulang data terbaru dan coba lagi."
        : ex.getMessage();
    return buildProblem(HttpStatus.CONFLICT, "Conflict", message, request);
  }

  @ExceptionHandler(DataIntegrityViolationException.class)
  public ProblemDetail handleDataIntegrityViolation(DataIntegrityViolationException ex, HttpServletRequest request) {
    return buildProblem(
        HttpStatus.CONFLICT,
        "Data Conflict",
        "Operasi melanggar integritas data. Pastikan tidak ada data duplikat atau relasi aktif yang menghalangi.",
        request);
  }

  private ProblemDetail buildProblem(HttpStatus status, String title, String detail, HttpServletRequest request) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
    problem.setTitle(title);
    problem.setInstance(URI.create(request.getRequestURI()));
    problem.setProperty("timestamp", OffsetDateTime.now());
    return problem;
  }
}