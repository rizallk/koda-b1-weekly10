package com.koda.kodaticket.team.exception;

public class SupportTeamNotFoundException extends RuntimeException {

  public SupportTeamNotFoundException(String message) {
    super(message);
  }

  public SupportTeamNotFoundException(String message, Throwable cause) {
    super(message, cause);
  }
}