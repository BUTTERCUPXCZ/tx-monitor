package com.tradexpress.monitor.exception;

public class NotFoundException extends RuntimeException {
  public NotFoundException() {
    super("It does not exist or was deleted");
  }
}
