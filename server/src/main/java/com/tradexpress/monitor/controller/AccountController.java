package com.tradexpress.monitor.controller;

import com.tradexpress.monitor.dto.AccountRequests.NewAdmin;
import com.tradexpress.monitor.dto.AccountRequests.PasswordChange;
import com.tradexpress.monitor.dto.AccountRequests.PasswordReset;
import com.tradexpress.monitor.dto.AccountRequests.SignIn;
import com.tradexpress.monitor.dto.AccountView;
import com.tradexpress.monitor.dto.NewSignIn;
import com.tradexpress.monitor.dto.SetupStatus;
import com.tradexpress.monitor.security.AccountService;
import com.tradexpress.monitor.security.SignedIn;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("api")
@RequestMapping("/api/v1/account")
public class AccountController {
  private final AccountService accounts;

  public AccountController(AccountService accounts) {
    this.accounts = accounts;
  }

  @GetMapping
  public AccountView account(@AuthenticationPrincipal SignedIn person) {
    return person.email() == null
        ? new AccountView(true, null, null, null)
        : new AccountView(false, person.name(), person.email(), person.role());
  }

  @GetMapping("/setup")
  public SetupStatus setup() {
    return new SetupStatus(accounts.needsAdmin());
  }

  @PostMapping("/setup")
  @ResponseStatus(HttpStatus.CREATED)
  public NewSignIn createAdmin(@Valid @RequestBody NewAdmin admin) {
    return new NewSignIn(accounts.createAdmin(admin));
  }

  @PostMapping("/sign-in")
  public NewSignIn signIn(@Valid @RequestBody SignIn request) {
    return new NewSignIn(accounts.signIn(request));
  }

  @PostMapping("/reset-password")
  public NewSignIn resetPassword(@Valid @RequestBody PasswordReset reset) {
    return new NewSignIn(accounts.resetPassword(reset));
  }

  @PostMapping("/password")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void changePassword(
      @AuthenticationPrincipal SignedIn person, @Valid @RequestBody PasswordChange change) {
    accounts.changePassword(person, change);
  }

  @PostMapping("/sign-out")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void signOut(@AuthenticationPrincipal SignedIn person) {
    accounts.signOut(person);
  }
}
