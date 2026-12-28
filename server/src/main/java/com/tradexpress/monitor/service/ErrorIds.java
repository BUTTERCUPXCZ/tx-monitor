package com.tradexpress.monitor.service;

import com.tradexpress.monitor.dto.RawError;
import java.util.Arrays;

/**
 * Creates the ID that OpenTelemetry does not provide. Within a trace the time is left out, so the
 * same error sent as a log and as a span event gets one ID. Outside a trace the time tells repeats
 * apart.
 */
final class ErrorIds {
  private ErrorIds() {}

  static String create(long projectId, RawError raw, String type, String message) {
    boolean traced = raw.traceId() != null && raw.spanId() != null;
    return Sha256.of(
        Arrays.asList(
            Long.toString(projectId),
            traced ? raw.traceId() : "",
            traced ? raw.spanId() : Long.toString(raw.occurredAtNanos()),
            type,
            message));
  }
}
