package com.tradexpress.monitor.parser;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Reads Java traces. When the first exception has no application frames, the frames of its causes
 * are used.
 */
@Component
class JavaStackParser implements StackParser {
  private static final Pattern FRAME =
      Pattern.compile("^\\s*at (?:[^\\s/(]*/){0,2}([^\\s/(]+)\\.([^\\s.(]+)\\(([^)]*)\\)");
  private static final Pattern CAUSE = Pattern.compile("^Caused by: ([\\w.$]+)");
  private static final Pattern GENERATED = Pattern.compile("\\$\\$.*$");
  private static final Pattern NUMBER = Pattern.compile("\\$\\d+");
  private static final List<String> LIBRARIES =
      List.of(
          "java.",
          "javax.",
          "jdk.",
          "sun.",
          "com.sun.",
          "jakarta.",
          "kotlin.",
          "scala.",
          "org.springframework.",
          "org.apache.",
          "org.hibernate.",
          "org.postgresql.",
          "org.flywaydb.",
          "org.slf4j.",
          "ch.qos.logback.",
          "com.zaxxer.",
          "com.fasterxml.",
          "tools.jackson.",
          "com.google.",
          "io.opentelemetry.",
          "io.netty.",
          "io.grpc.",
          "io.micrometer.",
          "reactor.",
          "okhttp3.",
          "net.bytebuddy.",
          "org.junit.",
          "org.mockito.");

  @Override
  public List<String> languages() {
    return List.of("java");
  }

  @Override
  public ParsedStack parse(String stacktrace, List<String> appPackages) {
    List<List<StackFrame>> sections = new ArrayList<>();
    sections.add(new ArrayList<>());
    String cause = null;
    for (String line : (Iterable<String>) stacktrace.lines()::iterator) {
      Matcher causeLine = CAUSE.matcher(line);
      if (causeLine.find()) {
        cause = causeLine.group(1);
        sections.add(new ArrayList<>());
        continue;
      }
      Matcher frame = FRAME.matcher(line);
      if (frame.find()) {
        sections.getLast().add(frame(frame, appPackages));
      }
    }
    List<StackFrame> chosen =
        sections.stream()
            .filter(frames -> frames.stream().anyMatch(StackFrame::inApp))
            .findFirst()
            .orElse(sections.getFirst());
    return new ParsedStack(List.copyOf(chosen), cause);
  }

  private static StackFrame frame(Matcher match, List<String> appPackages) {
    // Proxies and lambdas get numbers that change between runs.
    String type = NUMBER.matcher(GENERATED.matcher(match.group(1)).replaceAll("")).replaceAll("");
    String method = NUMBER.matcher(GENERATED.matcher(match.group(2)).replaceAll("")).replaceAll("");
    String source = match.group(3);
    int colon = source.lastIndexOf(':');
    return new StackFrame(
        method,
        type,
        colon < 0 ? null : Numbers.parse(source.substring(colon + 1)),
        null,
        isApp(type, appPackages));
  }

  private static boolean isApp(String type, List<String> appPackages) {
    if (!appPackages.isEmpty()) {
      return appPackages.stream()
          .anyMatch(name -> type.equals(name) || type.startsWith(name + "."));
    }
    return LIBRARIES.stream().noneMatch(type::startsWith);
  }
}
