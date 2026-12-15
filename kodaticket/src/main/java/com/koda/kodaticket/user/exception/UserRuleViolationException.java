package com.koda.kodaticket.user.exception;

public class UserRuleViolationException extends RuntimeException {
  public UserRuleViolationException(String message) {
    super(message);
  }

  public UserRuleViolationException(String message, Throwable cause) {
    super(message, cause);
  }
}