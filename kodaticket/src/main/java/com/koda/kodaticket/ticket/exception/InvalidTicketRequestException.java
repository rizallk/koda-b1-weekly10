package com.koda.kodaticket.ticket.exception;

public class InvalidTicketRequestException extends RuntimeException {

  public InvalidTicketRequestException(String message) {
    super(message);
  }

  public InvalidTicketRequestException(String message, Throwable cause) {
    super(message, cause);
  }
}