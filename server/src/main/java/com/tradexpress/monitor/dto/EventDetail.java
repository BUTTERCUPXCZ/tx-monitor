package com.tradexpress.monitor.dto;

import com.tradexpress.monitor.parser.StackFrame;
import java.util.List;

/** One stored error with its stack trace split into frames, newest call first. */
public record EventDetail(long id, Long issueId, ErrorMessage error, List<StackFrame> frames) {}
