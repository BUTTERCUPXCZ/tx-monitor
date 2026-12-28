package com.tradexpress.monitor.service;

import com.tradexpress.monitor.dto.ErrorMessage;
import com.tradexpress.monitor.dto.Grouping;
import com.tradexpress.monitor.parser.ParsedStack;
import com.tradexpress.monitor.parser.StackFrame;
import com.tradexpress.monitor.parser.StackParsers;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;

/**
 * Decides which errors belong together. The first rule that applies wins: the developer's own
 * fingerprint, the application's stack frames, the type with the message, the message alone.
 */
@Service
public class GroupingService {
  static final String CUSTOM = "txmonitor.fingerprint";
  private static final int MAX_FRAMES = 5;
  private static final int MAX_TITLE = 300;
  private static final Pattern CHANGING =
      Pattern.compile("\\b0x[0-9a-fA-F]+\\b|\\b(?=[a-fA-F]*\\d)[0-9a-fA-F]{8,}\\b|\\d+");

  private final StackParsers parsers;

  public GroupingService(StackParsers parsers) {
    this.parsers = parsers;
  }

  public Grouping group(ErrorMessage error, List<String> appPackages) {
    ParsedStack stack = parsers.parse(error.language(), error.stacktrace(), appPackages);
    List<StackFrame> frames = stack.appFrames();
    return new Grouping(fingerprint(error, stack, frames), title(error), location(error, frames));
  }

  private static String fingerprint(
      ErrorMessage error, ParsedStack stack, List<StackFrame> frames) {
    List<String> parts = new ArrayList<>();
    String custom = error.attributes().get(CUSTOM);
    if (custom != null) {
      parts.add("custom");
      parts.add(custom);
    } else if (!frames.isEmpty()) {
      parts.add("stack");
      parts.add(error.exceptionType());
      parts.add(stack.causeType());
      frames.stream()
          .map(frame -> frame.file() + "#" + frame.function())
          .distinct()
          .limit(MAX_FRAMES)
          .forEach(parts::add);
    } else if (error.exceptionType() != null) {
      parts.add("type");
      parts.add(error.exceptionType());
      parts.add(withoutChangingParts(error.message()));
    } else {
      parts.add("message");
      parts.add(withoutChangingParts(error.message()));
    }
    return Sha256.of(parts);
  }

  private static String withoutChangingParts(String message) {
    return message == null ? null : CHANGING.matcher(message).replaceAll("#");
  }

  private static String title(ErrorMessage error) {
    String message = Objects.requireNonNullElse(error.message(), "").strip();
    String firstLine = message.lines().findFirst().orElse("");
    if (firstLine.isEmpty()) {
      return Objects.requireNonNullElse(error.exceptionType(), "Unknown error");
    }
    return firstLine.length() <= MAX_TITLE ? firstLine : firstLine.substring(0, MAX_TITLE);
  }

  private static String location(ErrorMessage error, List<StackFrame> frames) {
    if (!frames.isEmpty()) {
      return frames.getFirst().file() + " in " + frames.getFirst().function();
    }
    return error.attributes().getOrDefault("http.route", error.attributes().get("logger.name"));
  }
}
