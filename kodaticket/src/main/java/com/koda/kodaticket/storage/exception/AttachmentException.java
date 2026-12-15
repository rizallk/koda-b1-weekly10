package com.koda.kodaticket.storage.exception;

import org.springframework.http.HttpStatus;

import lombok.Getter;

@Getter
public class AttachmentException extends RuntimeException {
  private final HttpStatus status;

  public AttachmentException(HttpStatus status, String message) {
    super(message);
    this.status = status;
  }

  // public HttpStatus getStatus() {
  // return status;
  // }
}