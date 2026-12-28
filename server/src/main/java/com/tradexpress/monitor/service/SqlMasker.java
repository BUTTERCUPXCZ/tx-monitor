package com.tradexpress.monitor.service;

import java.util.regex.Pattern;

/** Replaces the values in an SQL text, so that only its shape is kept. */
final class SqlMasker {
  private static final Pattern VALUES =
      Pattern.compile("'(?:[^']|'')*+'?|(?<![\\w$\"])\\d[\\w.]*+");

  private SqlMasker() {}

  static String mask(String sql) {
    return VALUES.matcher(sql).replaceAll("?");
  }
}
