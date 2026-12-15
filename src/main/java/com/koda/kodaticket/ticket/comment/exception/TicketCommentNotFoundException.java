package com.koda.kodaticket.ticket.comment.exception;

public class TicketCommentNotFoundException extends RuntimeException {

  public TicketCommentNotFoundException(String message) {
    super(message);
  }

  public TicketCommentNotFoundException(String message, Throwable cause) {
    super(message, cause);
  }
}