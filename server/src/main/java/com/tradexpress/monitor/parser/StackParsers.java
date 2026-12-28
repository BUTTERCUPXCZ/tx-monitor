package com.tradexpress.monitor.parser;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/** Picks the parser for a language. */
@Component
public class StackParsers {
  private final Map<String, StackParser> byLanguage = new HashMap<>();

  StackParsers(List<StackParser> parsers) {
    parsers.forEach(parser -> parser.languages().forEach(name -> byLanguage.put(name, parser)));
  }

  public ParsedStack parse(String language, String stacktrace, List<String> appPackages) {
    StackParser parser = language == null ? null : byLanguage.get(language);
    return parser == null || stacktrace == null
        ? ParsedStack.EMPTY
        : parser.parse(stacktrace, appPackages);
  }
}
