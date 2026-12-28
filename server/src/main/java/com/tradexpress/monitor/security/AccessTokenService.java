package com.tradexpress.monitor.security;

import com.tradexpress.monitor.repository.AccessTokenRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;

/**
 * Checks the access token from the server's settings, which creates the admin account and resets a
 * forgotten password. Tokens are long random values, so a plain SHA-256 hash protects them.
 */
@Service
public class AccessTokenService {
  private static final Pattern FORMAT = Pattern.compile("txt_[0-9a-f]{64}");

  private static final SecureRandom RANDOM = new SecureRandom();
  private static final int RANDOM_BYTES = 32;

  private final AccessTokenRepository tokens;

  public AccessTokenService(AccessTokenRepository tokens) {
    this.tokens = tokens;
  }

  public void register(String name, String token) {
    tokens.addIfAbsent(name, hash(token));
  }

  public boolean isValid(String token) {
    if (!isWellFormed(token)) {
      return false;
    }
    String hash = hash(token);
    boolean active = tokens.isActive(hash);
    if (active) {
      tokens.markUsed(hash);
    }
    return active;
  }

  static boolean isWellFormed(String token) {
    return FORMAT.matcher(token).matches();
  }

  static String random() {
    byte[] bytes = new byte[RANDOM_BYTES];
    RANDOM.nextBytes(bytes);
    return "txt_" + HexFormat.of().formatHex(bytes);
  }

  static String hash(String token) {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      return HexFormat.of().formatHex(digest.digest(token.getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("Every Java runtime has SHA-256", e);
    }
  }
}
