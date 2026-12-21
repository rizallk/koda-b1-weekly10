package com.koda.kodadesk.ticket.exception;

public class TicketRuleViolationException extends RuntimeException {

  public TicketRuleViolationException(String message) {
    super(message);
  }

  public TicketRuleViolationException(String message, Throwable cause) {
    super(message, cause);
  }
}