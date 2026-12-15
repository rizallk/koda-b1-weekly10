package com.koda.kodaticket.category.exception;

public class InvalidCategoryRequestException extends RuntimeException {
  public InvalidCategoryRequestException(String message) {
    super(message);
  }
}
