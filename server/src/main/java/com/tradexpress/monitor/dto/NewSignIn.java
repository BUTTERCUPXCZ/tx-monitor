package com.tradexpress.monitor.dto;

/** Sent once after signing in. The server keeps only a hash of the token. */
public record NewSignIn(String token) {
  @Override
  public String toString() {
    return "NewSignIn";
  }
}
