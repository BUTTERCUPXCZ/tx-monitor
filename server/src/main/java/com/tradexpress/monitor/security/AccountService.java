package com.tradexpress.monitor.security;

import com.tradexpress.monitor.dto.AccountRequests.NewAdmin;
import com.tradexpress.monitor.dto.AccountRequests.PasswordChange;
import com.tradexpress.monitor.dto.AccountRequests.PasswordReset;
import com.tradexpress.monitor.dto.AccountRequests.SignIn;
import com.tradexpress.monitor.exception.AccountException;
import com.tradexpress.monitor.repository.AccountRepository;
import com.tradexpress.monitor.repository.AccountRepository.Credentials;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Supplier;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The admin account and its sign-ins. */
@Service
public class AccountService {
  private static final Duration BLOCK = Duration.ofMinutes(15);
  private static final Duration SIGNED_IN = Duration.ofDays(30);
  private static final int STRENGTH = 12;

  /** BCrypt ignores everything after this. */
  private static final int MAX_PASSWORD_BYTES = 72;

  private final AccountRepository accounts;
  private final AccessTokenService tokens;
  private final BCryptPasswordEncoder passwords = new BCryptPasswordEncoder(STRENGTH);

  /** Compared when the email is unknown, so that the answer takes equally long. */
  private final String unusedHash = passwords.encode(AccessTokenService.random());

  public AccountService(AccountRepository accounts, AccessTokenService tokens) {
    this.accounts = accounts;
    this.tokens = tokens;
  }

  public boolean needsAdmin() {
    return accounts.isEmpty();
  }

  /** Creates the first account and signs it in. Returns the token of the sign-in. */
  @Transactional
  public String createAdmin(NewAdmin admin) {
    requireAccessToken(admin.accessToken());
    accounts.lock();
    if (!accounts.isEmpty()) {
      throw AccountException.alreadySetUp();
    }
    return addSignIn(
        accounts.addAdmin(admin.name().strip(), clean(admin.email()), hash(admin.password())));
  }

  public String signIn(SignIn request) {
    return addSignIn(
        check(clean(request.email()), request.password(), AccountException::wrongSignIn));
  }

  public void signOut(SignedIn person) {
    accounts.deleteSignIn(person.signInId());
  }

  /** Ends the other sign-ins of this person. */
  public void changePassword(SignedIn person, PasswordChange change) {
    long id = check(person.email(), change.currentPassword(), AccountException::wrongPassword);
    accounts.changePassword(id, hash(change.newPassword()), person.signInId());
  }

  /** For a forgotten password: whoever can read the server's settings may set a new one. */
  public String resetPassword(PasswordReset reset) {
    requireAccessToken(reset.accessToken());
    long id = accounts.findId(clean(reset.email())).orElseThrow(AccountException::unknownEmail);
    accounts.changePassword(id, hash(reset.password()), 0);
    return addSignIn(id);
  }

  /** The access token signs in only while there is no account. */
  public Optional<SignedIn> find(String token) {
    if (!AccessTokenService.isWellFormed(token)) {
      return Optional.empty();
    }
    Optional<SignedIn> person =
        accounts
            .findSession(AccessTokenService.hash(token))
            .map(s -> new SignedIn(s.signInId(), s.name(), s.email(), s.role()));
    if (person.isEmpty() && tokens.isValid(token) && accounts.isEmpty()) {
      return Optional.of(SignedIn.SETUP);
    }
    return person;
  }

  private void requireAccessToken(String token) {
    if (!tokens.isValid(token)) {
      throw AccountException.wrongAccessToken();
    }
  }

  private long check(String email, String password, Supplier<AccountException> wrong) {
    Optional<Credentials> found = accounts.startAttempt(email, BLOCK);
    if (found.isEmpty() && accounts.findId(email).isPresent()) {
      throw AccountException.blocked();
    }
    String expected = found.map(Credentials::passwordHash).orElse(unusedHash);
    if (!passwords.matches(password, expected) || found.isEmpty()) {
      throw wrong.get();
    }
    accounts.clearAttempts(found.get().id());
    return found.get().id();
  }

  private String addSignIn(long userId) {
    String token = AccessTokenService.random();
    accounts.addSignIn(userId, AccessTokenService.hash(token), SIGNED_IN);
    return token;
  }

  private String hash(String password) {
    if (password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
      throw AccountException.passwordTooLong();
    }
    return passwords.encode(password);
  }

  private static String clean(String email) {
    return email.strip().toLowerCase(Locale.ROOT);
  }
}
