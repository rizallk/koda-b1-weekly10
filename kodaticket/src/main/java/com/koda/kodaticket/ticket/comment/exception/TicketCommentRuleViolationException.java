package com.koda.kodaticket.ticket.comment.exception;

public class TicketCommentRuleViolationException extends RuntimeException {

  public TicketCommentRuleViolationException(String message) {
    super(message);
  }

  public TicketCommentRuleViolationException(String message, Throwable cause) {
    super(message, cause);
  }
}