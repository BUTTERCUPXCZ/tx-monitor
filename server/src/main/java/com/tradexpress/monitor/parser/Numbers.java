package com.tradexpress.monitor.parser;

final class Numbers {
  private static final int MAX_DIGITS = 9;

  private Numbers() {}

  /** Returns null for text that is not a reasonable line or column number. */
  static Integer parse(String text) {
    boolean valid =
        text != null
            && !text.isEmpty()
            && text.length() <= MAX_DIGITS
            && text.chars().allMatch(c -> c >= '0' && c <= '9');
    return valid ? Integer.valueOf(text) : null;
  }
}
