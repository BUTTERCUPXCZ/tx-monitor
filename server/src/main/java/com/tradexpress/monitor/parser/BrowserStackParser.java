package com.tradexpress.monitor.parser;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/** Reads JavaScript traces from Chrome, Edge, Firefox, Safari and Node.js. */
@Component
class BrowserStackParser implements StackParser {
  /** {@code at name (url:line:column)}, with or without the name. */
  private static final Pattern CHROME =
      Pattern.compile("^\\s*at (?:(.+?) \\()?([^\\s()]+):(\\d{1,9}):(\\d{1,9})\\)?$");

  /** {@code name@url:line:column}. */
  private static final Pattern FIREFOX =
      Pattern.compile("^([^@\\s]*)@([^\\s]+):(\\d{1,9}):(\\d{1,9})$");

  private static final Pattern ORIGIN = Pattern.compile("^[a-z][a-z+.-]*://[^/]*/?");
  private static final Pattern BUILD_HASH =
      Pattern.compile("[-.](?=[\\w-]*\\d)[\\w-]{8}(?=\\.m?js$)");
  private static final int MAX_LINE = 2_000;

  @Override
  public List<String> languages() {
    return List.of("webjs", "nodejs");
  }

  @Override
  public ParsedStack parse(String stacktrace, List<String> appPackages) {
    List<StackFrame> frames = new ArrayList<>();
    for (String line : (Iterable<String>) stacktrace.lines()::iterator) {
      if (line.length() > MAX_LINE) {
        continue;
      }
      Matcher match = CHROME.matcher(line);
      if (!match.find()) {
        match = FIREFOX.matcher(line);
        if (!match.find()) {
          continue;
        }
      }
      String url = match.group(2);
      frames.add(
          new StackFrame(
              functionName(match.group(1)),
              fileName(url),
              Numbers.parse(match.group(3)),
              Numbers.parse(match.group(4)),
              isApp(url, appPackages)));
    }
    return new ParsedStack(List.copyOf(frames), null);
  }

  private static String functionName(String name) {
    if (name == null || name.isBlank()) {
      return "<anonymous>";
    }
    return name.replaceFirst("^(?:async |new )", "").replaceFirst("^async\\*", "");
  }

  /** Drops the site address and the hash that bundlers add, because both change between builds. */
  private static String fileName(String url) {
    return BUILD_HASH.matcher(ORIGIN.matcher(url).replaceFirst("")).replaceFirst("");
  }

  private static boolean isApp(String url, List<String> appPackages) {
    boolean library =
        url.contains("/node_modules/")
            || url.contains("/@vite/")
            || url.contains("-extension://")
            || url.startsWith("node:")
            || url.startsWith("<");
    return !library
        && (appPackages.isEmpty() || appPackages.stream().anyMatch(name -> url.contains(name)));
  }
}
