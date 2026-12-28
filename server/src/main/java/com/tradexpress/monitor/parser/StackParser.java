package com.tradexpress.monitor.parser;

import java.util.List;

/** Reads the plain-text stack trace of one language. Unknown lines are skipped. */
interface StackParser {
  /** The {@code telemetry.sdk.language} values this parser understands. */
  List<String> languages();

  /** An empty package list means: everything that is not a known library is application code. */
  ParsedStack parse(String stacktrace, List<String> appPackages);
}
