package com.tradexpress.monitor.repository;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Stores hashes only; a token cannot be read back. */
@Repository
public class AccessTokenRepository {
  private final JdbcClient jdbc;

  public AccessTokenRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  public void addIfAbsent(String name, String hash) {
    jdbc.sql("INSERT INTO access_tokens (name, token_hash) VALUES (?, ?) ON CONFLICT DO NOTHING")
        .params(name, hash)
        .update();
  }

  public boolean isActive(String hash) {
    return jdbc.sql(
            "SELECT EXISTS (SELECT 1 FROM access_tokens WHERE token_hash = ? AND revoked_at IS NULL)")
        .param(hash)
        .query(Boolean.class)
        .single();
  }

  /** Written at most once a minute, so reading issues does not cause constant writes. */
  public void markUsed(String hash) {
    jdbc.sql(
            """
            UPDATE access_tokens SET last_used_at = now() WHERE token_hash = ?
              AND (last_used_at IS NULL OR last_used_at < now() - INTERVAL '1 minute')
            """)
        .param(hash)
        .update();
  }
}
