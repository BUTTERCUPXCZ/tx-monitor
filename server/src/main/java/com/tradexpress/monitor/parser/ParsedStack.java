package com.tradexpress.monitor.parser;

import java.util.List;

/**
 * A stack trace with the newest call first.
 *
 * @param causeType the type of the innermost cause, when the language reports one
 */
public record ParsedStack(List<StackFrame> frames, String causeType) {
  public static final ParsedStack EMPTY = new ParsedStack(List.of(), null);

  public List<StackFrame> appFrames() {
    return frames.stream().filter(StackFrame::inApp).toList();
  }
}
