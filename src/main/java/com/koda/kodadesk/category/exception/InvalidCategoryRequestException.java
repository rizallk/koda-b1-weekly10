package com.koda.kodadesk.category.exception;

public class InvalidCategoryRequestException extends RuntimeException {
  public InvalidCategoryRequestException(String message) {
    super(message);
  }

  public InvalidCategoryRequestException(String message, Throwable cause) {
    super(message, cause);
  }
}