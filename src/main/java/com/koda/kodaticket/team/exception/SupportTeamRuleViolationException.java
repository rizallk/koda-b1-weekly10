package com.koda.kodaticket.team.exception;

public class SupportTeamRuleViolationException extends RuntimeException {

  public SupportTeamRuleViolationException(String message) {
    super(message);
  }

  public SupportTeamRuleViolationException(String message, Throwable cause) {
    super(message, cause);
  }
}