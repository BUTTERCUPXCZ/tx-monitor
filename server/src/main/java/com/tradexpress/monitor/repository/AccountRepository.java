package com.tradexpress.monitor.repository;

import java.time.Duration;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** People and their sign-ins. Passwords and tokens are stored as hashes only. */
@Repository
public class AccountRepository {
  private static final int ATTEMPTS = 5;

  private final JdbcClient jdbc;

  public AccountRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  public record Credentials(long id, String passwordHash) {}

  public record Session(long signInId, String name, String email, String role) {}

  public boolean isEmpty() {
    return !jdbc.sql("SELECT EXISTS (SELECT 1 FROM users)").query(Boolean.class).single();
  }

  /** Makes others wait until the transaction ends, so two people cannot both be the first. */
  public void lock() {
    jdbc.sql("LOCK TABLE users IN EXCLUSIVE MODE").update();
  }

  public long addAdmin(String name, String email, String passwordHash) {
    return jdbc.sql(
            """
            INSERT INTO users (name, email, password_hash, role) VALUES (?, ?, ?, 'ADMIN')
            RETURNING id
            """)
        .params(name, email, passwordHash)
        .query(Long.class)
        .single();
  }

  public Optional<Long> findId(String email) {
    return jdbc.sql("SELECT id FROM users WHERE email = ?")
        .param(email)
        .query(Long.class)
        .optional();
  }

  /**
   * Counts an attempt before the password is compared, so many at once cannot pass the limit. Empty
   * when the email is unknown or blocked. The last allowed attempt starts the block.
   */
  public Optional<Credentials> startAttempt(String email, Duration block) {
    return jdbc.sql(
            """
            UPDATE users
               SET failed_attempts = CASE WHEN blocked_until IS NULL THEN failed_attempts + 1
                                          ELSE 1 END,
                   blocked_until = CASE WHEN blocked_until IS NULL AND failed_attempts + 1 >= ?
                                        THEN now() + ? * INTERVAL '1 second' END
             WHERE email = ? AND (blocked_until IS NULL OR blocked_until <= now())
            RETURNING id, password_hash
            """)
        .params(ATTEMPTS, block.toSeconds(), email)
        .query(Credentials.class)
        .optional();
  }

  public void clearAttempts(long userId) {
    jdbc.sql("UPDATE users SET failed_attempts = 0, blocked_until = NULL WHERE id = ?")
        .param(userId)
        .update();
  }

  /** Also ends every sign-in of this person, except the given one. */
  public void changePassword(long userId, String passwordHash, long keptSignInId) {
    jdbc.sql(
            """
            WITH changed AS (
              UPDATE users SET password_hash = ?, failed_attempts = 0, blocked_until = NULL
               WHERE id = ?)
            DELETE FROM sign_ins WHERE user_id = ? AND id <> ?
            """)
        .params(passwordHash, userId, userId, keptSignInId)
        .update();
  }

  public void addSignIn(long userId, String tokenHash, Duration valid) {
    jdbc.sql(
            """
            INSERT INTO sign_ins (user_id, token_hash, expires_at)
            VALUES (?, ?, now() + ? * INTERVAL '1 second')
            """)
        .params(userId, tokenHash, valid.toSeconds())
        .update();
  }

  public Optional<Session> findSession(String tokenHash) {
    return jdbc.sql(
            """
            SELECT s.id AS sign_in_id, u.name, u.email, u.role
              FROM sign_ins s JOIN users u ON u.id = s.user_id
             WHERE s.token_hash = ? AND s.expires_at > now()
            """)
        .param(tokenHash)
        .query(Session.class)
        .optional();
  }

  public void deleteSignIn(long signInId) {
    jdbc.sql("DELETE FROM sign_ins WHERE id = ?").param(signInId).update();
  }

  public void deleteExpiredSignIns() {
    jdbc.sql("DELETE FROM sign_ins WHERE expires_at <= now()").update();
  }
}
