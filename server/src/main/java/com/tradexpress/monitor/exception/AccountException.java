package com.tradexpress.monitor.exception;

import org.springframework.http.HttpStatus;

/** A refused account request. The message is shown to the person. */
public class AccountException extends RuntimeException {
  private final HttpStatus status;

  private AccountException(HttpStatus status, String message) {
    super(message);
    this.status = status;
  }

  /** The same for an unknown email, so nobody can find out which accounts exist. */
  public static AccountException wrongSignIn() {
    return new AccountException(HttpStatus.UNAUTHORIZED, "The email or password is wrong");
  }

  public static AccountException wrongPassword() {
    return new AccountException(HttpStatus.BAD_REQUEST, "The current password is wrong");
  }

  public static AccountException blocked() {
    return new AccountException(
        HttpStatus.TOO_MANY_REQUESTS, "Too many wrong passwords. Try again in 15 minutes");
  }

  public static AccountException wrongAccessToken() {
    return new AccountException(HttpStatus.UNAUTHORIZED, "The access token is not accepted");
  }

  public static AccountException unknownEmail() {
    return new AccountException(HttpStatus.NOT_FOUND, "No account has this email");
  }

  public static AccountException alreadySetUp() {
    return new AccountException(HttpStatus.CONFLICT, "The admin account already exists");
  }

  public static AccountException passwordTooLong() {
    return new AccountException(HttpStatus.BAD_REQUEST, "The password is too long");
  }

  public HttpStatus status() {
    return status;
  }
}
