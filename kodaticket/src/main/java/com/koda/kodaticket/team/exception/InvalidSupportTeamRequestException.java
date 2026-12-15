package com.koda.kodaticket.team.exception;

public class InvalidSupportTeamRequestException extends RuntimeException {

  public InvalidSupportTeamRequestException(String message) {
    super(message);
  }

  public InvalidSupportTeamRequestException(String message, Throwable cause) {
    super(message, cause);
  }
}