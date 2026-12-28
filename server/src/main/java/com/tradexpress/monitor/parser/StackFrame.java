package com.tradexpress.monitor.parser;

/**
 * One line of a stack trace.
 *
 * @param file the file or class as shown to the developer
 * @param inApp true for the application's own code, false for libraries
 */
public record StackFrame(
    String function, String file, Integer line, Integer column, boolean inApp) {}
