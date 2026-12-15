package com.koda.kodaticket.category.exception;

public class CategoryRuleViolationException extends RuntimeException {

  public CategoryRuleViolationException(String message) {
    super(message);
  }

  public CategoryRuleViolationException(String message, Throwable cause) {
    super(message, cause);
  }
}