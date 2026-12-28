package com.tradexpress.monitor.dto;

import java.util.List;

/**
 * How much space the saved data takes. Null means that it could not be measured now.
 *
 * @param freeBytes what is left on the disk of the telemetry database
 * @param eventsPerIssue how many copies of one error are kept with their details
 */
public record StorageView(
    Long freeBytes, Long diskBytes, int eventsPerIssue, List<Part> parts, List<App> apps) {

  public enum Kind {
    ERRORS,
    REQUESTS,
    LOGS,
    METRICS,
    /** Messages in Kafka, which are kept some days after they were saved. */
    MESSAGES,
    /** Issues, accounts, dashboards, alerts and uptime results. */
    OTHER
  }

  /** One kind of data. Rows and days are null where they say nothing. */
  public record Part(Kind kind, Long bytes, Long rows, Integer days) {}

  /** What one app saved. The bytes are its share of the rows, so they are an estimate. */
  public record App(
      long projectId,
      String name,
      long bytes,
      long errors,
      Long requests,
      Long logs,
      Long metrics) {}
}
