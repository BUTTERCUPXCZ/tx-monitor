package com.tradexpress.monitor.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** What the account addresses accept. The texts leave out secrets, so no log can show them. */
public final class AccountRequests {
  private static final int LONGEST = 200;
  private static final int SHORTEST_PASSWORD = 12;

  private AccountRequests() {}

  /**
   * @param accessToken the token from the server's settings, which only its owner knows
   */
  public record NewAdmin(
      @NotNull @Size(max = LONGEST) String accessToken,
      @NotBlank @Size(max = 100) String name,
      @NotBlank @Email @Size(max = 254) String email,
      @NotNull @Size(min = SHORTEST_PASSWORD, max = LONGEST) String password) {
    @Override
    public String toString() {
      return "NewAdmin";
    }
  }

  public record SignIn(
      @NotNull @Size(max = 254) String email, @NotNull @Size(max = LONGEST) String password) {
    @Override
    public String toString() {
      return "SignIn";
    }
  }

  /** For a forgotten password. */
  public record PasswordReset(
      @NotNull @Size(max = LONGEST) String accessToken,
      @NotNull @Size(max = 254) String email,
      @NotNull @Size(min = SHORTEST_PASSWORD, max = LONGEST) String password) {
    @Override
    public String toString() {
      return "PasswordReset";
    }
  }

  public record PasswordChange(
      @NotNull @Size(max = LONGEST) String currentPassword,
      @NotNull @Size(min = SHORTEST_PASSWORD, max = LONGEST) String newPassword) {
    @Override
    public String toString() {
      return "PasswordChange";
    }
  }
}
