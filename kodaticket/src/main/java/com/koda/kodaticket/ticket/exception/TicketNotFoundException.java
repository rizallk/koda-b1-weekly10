package com.koda.kodaticket.ticket.exception;

public class TicketNotFoundException extends RuntimeException {
  public TicketNotFoundException(long id) {
    super("Ticket with ID" + id + "was not found");
  }
}
