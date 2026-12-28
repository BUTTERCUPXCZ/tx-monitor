package com.tradexpress.monitor.security;

/**
 * Who sent a request.
 *
 * @param signInId zero for the access token, which works only while no account exists
 */
public record SignedIn(long signInId, String name, String email, String role) {
  static final SignedIn SETUP = new SignedIn(0, null, null, "ADMIN");
}
