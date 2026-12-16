package com.koda.kodaticket.storage.exception;

import org.springframework.http.HttpStatus;

public class AttachmentException extends RuntimeException {

  private final HttpStatus status;

  public AttachmentException(HttpStatus status, String message) {
    super(message);
    this.status = status;
  }

  public AttachmentException(String message) {
    this(HttpStatus.BAD_REQUEST, message);
  }

  public AttachmentException(String message, Throwable cause) {
    super(message, cause);
    this.status = HttpStatus.INTERNAL_SERVER_ERROR;
  }

  public AttachmentException(HttpStatus status, String message, Throwable cause) {
    super(message, cause);
    this.status = status;
  }

  public HttpStatus getStatus() {
    return status;
  }
}