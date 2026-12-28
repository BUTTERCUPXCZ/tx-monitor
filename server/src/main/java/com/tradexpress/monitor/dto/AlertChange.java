package com.tradexpress.monitor.dto;

import java.time.Instant;

/** Tells listeners that an alert started or ended, with a text that can be shown as it is. */
public record AlertChange(
    String type, int version, Kind kind, long ruleId, long projectId, String title, Instant at) {
  public static final String TYPE = "alert.changed";
  public static final int VERSION = 1;

  public enum Kind {
    STARTED,
    ENDED
  }

  public static AlertChange started(AlertRule rule, double value, Instant at) {
    String title =
        switch (rule.kind()) {
          case SLOW ->
              "%s is slow: %,.0f ms, your limit is %,.0f ms"
                  .formatted(rule.projectName(), value, rule.threshold());
          case FAILING ->
              "%s fails often: %.0f%% of requests, your limit is %.0f%%"
                  .formatted(rule.projectName(), value, rule.threshold());
          case DOWN -> "%s is down: %.0f checks in a row failed".formatted(rule.checkName(), value);
        };
    return of(Kind.STARTED, rule, title, at);
  }

  public static AlertChange ended(AlertRule rule, Instant at) {
    String title =
        switch (rule.kind()) {
          case SLOW -> rule.projectName() + " is no longer slow";
          case FAILING -> rule.projectName() + " no longer fails often";
          case DOWN -> rule.checkName() + " is up again";
        };
    return of(Kind.ENDED, rule, title, at);
  }

  private static AlertChange of(Kind kind, AlertRule rule, String title, Instant at) {
    return new AlertChange(TYPE, VERSION, kind, rule.id(), rule.projectId(), title, at);
  }
}
