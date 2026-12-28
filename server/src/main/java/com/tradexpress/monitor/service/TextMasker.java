package com.tradexpress.monitor.service;

import java.util.List;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/** Masks known private patterns in free text. It lowers the risk but cannot catch everything. */
@Component
public class TextMasker {
  private static final List<Rule> RULES =
      List.of(
          rule("\\beyJ[\\w-]{5,2000}+\\.[\\w-]{5,4000}+\\.[\\w-]*+", "[token]"),
          rule("(?i)\\b(bearer|basic)\\s{1,5}[\\w.~+/=-]{8,4000}+", "$1 [token]"),
          rule(
              "(?i)\\b([\\w-]{0,40}(?:password|passwd|secret|token|api[_-]?key|authorization|cookie)"
                  + "[\"']?\\s{0,3}[:=]\\s{0,3}[\"']?)[^\\s\"',;&})]{1,2000}",
              "$1[secret]"),
          rule("(?i)(\\b[a-z][a-z0-9+.-]{1,20}://)[^\\s/@]{1,200}@", "$1"),
          rule("(\\b(?:https?|wss?)://[^\\s?#)\"']{1,2000})[?#][^\\s:)\"']*", "$1"),
          rule(
              "\\b((?:GET|HEAD|POST|PUT|PATCH|DELETE|OPTIONS) /[^\\s?\"]{0,2000})\\?[^\\s\"]*",
              "$1"),
          rule(
              "(?<![\\w.])(?!(?:0|10|127|192\\.168|172\\.(?:1[6-9]|2\\d|3[01]))\\.)"
                  + "\\d{1,3}(?:\\.\\d{1,3}){3}(?!\\.?\\w)",
              "[ip]"),
          rule("[\\w.%+-]{1,64}@[A-Za-z0-9-]{1,63}(?:\\.[A-Za-z0-9-]{1,63}){1,5}", "[email]"),
          rule("(?i)\\b[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}\\b", "[id]"),
          rule(
              "(?i)(?<![\\w$])(?:[₱$€£¥]|\\b(?:PHP|USD|EUR|JPY|CNY)\\s?)\\d[\\d,]*+(?:\\.\\d++)?",
              "[amount]"),
          // Without a currency, only what can hardly be anything else. Tariff codes such as 8528.52
          // look like amounts and are needed to fix errors, so a bare number of that size stays.
          rule(
              "(?i)\\b((?:amount|total|subtotal|price|paid|payment|balance|cost|fee|salary)"
                  + "[\"']?\\s{0,3}(?:[:=]|is|of|was)?\\s{0,3}[\"']?)\\d[\\d,]*+\\.\\d{2}(?![\\d.])",
              "$1[amount]"),
          rule("(?<![\\w.,])(?:\\d{1,3}(?:,\\d{3})++|\\d{5,12})\\.\\d{2}(?![\\w.])", "[amount]"),
          rule("(?<![\\w.])\\+?\\d(?:[ -]?\\d){8,40}+", "[number]"));

  public String mask(String text) {
    String result = text;
    for (Rule rule : RULES) {
      result = rule.pattern().matcher(result).replaceAll(rule.replacement());
    }
    return result;
  }

  private static Rule rule(String pattern, String replacement) {
    return new Rule(Pattern.compile(pattern), replacement);
  }

  private record Rule(Pattern pattern, String replacement) {}
}
