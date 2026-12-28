package com.tradexpress.monitor.parser;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/** Reads Python traces. Python prints the newest call last, and the reported error last. */
@Component
class PythonStackParser implements StackParser {
  private static final Pattern FRAME =
      Pattern.compile("^\\s*File \"([^\"]+)\", line (\\d{1,9})(?:, in (.+))?$");
  private static final String START = "Traceback (most recent call last)";
  private static final int SHOWN_PATH_PARTS = 2;

  @Override
  public List<String> languages() {
    return List.of("python");
  }

  @Override
  public ParsedStack parse(String stacktrace, List<String> appPackages) {
    List<StackFrame> frames = new ArrayList<>();
    for (String line : (Iterable<String>) stacktrace.lines()::iterator) {
      if (line.startsWith(START)) {
        frames.clear();
        continue;
      }
      Matcher match = FRAME.matcher(line);
      if (match.find()) {
        String path = match.group(1).replace('\\', '/');
        String function = match.group(3) == null ? "<module>" : match.group(3).strip();
        frames.add(
            new StackFrame(
                function,
                shorten(path),
                Numbers.parse(match.group(2)),
                null,
                isApp(path, appPackages)));
      }
    }
    return new ParsedStack(List.copyOf(frames.reversed()), null);
  }

  private static boolean isApp(String path, List<String> appPackages) {
    boolean library =
        path.startsWith("<")
            || path.contains("/site-packages/")
            || path.contains("/dist-packages/")
            || path.contains("/lib/python3");
    return !library
        && (appPackages.isEmpty()
            || appPackages.stream()
                .anyMatch(name -> path.contains("/" + name.replace('.', '/') + "/")));
  }

  /** Keeps the last folder and the file, so the same code gives the same text on every machine. */
  private static String shorten(String path) {
    int start = path.length();
    for (int i = 0; i < SHOWN_PATH_PARTS && start > 0; i++) {
      start = path.lastIndexOf('/', start - 1);
    }
    return path.substring(Math.max(start, -1) + 1);
  }
}
